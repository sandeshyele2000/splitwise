package main

import (
	"encoding/json"
	"go/ast"
	"go/parser"
	"go/token"
	"io"
	"net/http"
	"net/http/httptest"
	"net/http/httputil"
	"net/url"
	"strconv"
	"strings"
	"testing"
)

func TestDocumentationThroughProxy(t *testing.T) {
	backend := httptest.NewServer(requestLog((&API{}).routes()))
	defer backend.Close()
	target, err := url.Parse(backend.URL)
	if err != nil {
		t.Fatal(err)
	}
	proxy := httptest.NewServer(http.StripPrefix("/splitwise", httputil.NewSingleHostReverseProxy(target)))
	defer proxy.Close()

	for _, base := range []string{backend.URL, proxy.URL + "/splitwise"} {
		t.Run(base, func(t *testing.T) {
			// Follow the relative redirect exactly as a browser does. Neither
			// authentication nor a database is needed to read documentation.
			response, err := http.Get(base + "/docs")
			if err != nil {
				t.Fatal(err)
			}
			body, err := io.ReadAll(response.Body)
			response.Body.Close()
			if err != nil {
				t.Fatal(err)
			}
			if response.StatusCode != 200 || response.Request.URL.String() != base+"/docs/" ||
				!strings.Contains(string(body), "swagger-ui-bundle.js") {
				t.Fatalf("documentation redirect failed: status=%d url=%s", response.StatusCode, response.Request.URL)
			}
			if response.Header.Get("Cache-Control") != "no-store" {
				t.Fatal("documentation must not cache credentials or responses")
			}
			for _, resource := range []struct{ path, contentType, contains string }{
				{"openapi.json", "application/json", "Shared Expense API"},
				{"swagger-ui.css", "text/css", "swagger-ui"},
				{"swagger-ui-bundle.js", "javascript", "SwaggerUIBundle"},
				{"swagger-initializer.js", "javascript", "validatorUrl: null"},
			} {
				response, err := http.Get(base + "/docs/" + resource.path)
				if err != nil {
					t.Fatal(err)
				}
				data, readErr := io.ReadAll(response.Body)
				response.Body.Close()
				if readErr != nil {
					t.Fatal(readErr)
				}
				if response.StatusCode != 200 ||
					!strings.Contains(response.Header.Get("Content-Type"), resource.contentType) ||
					!strings.Contains(string(data), resource.contains) {
					t.Fatalf(
						"invalid docs asset %s: status=%d type=%s",
						resource.path,
						response.StatusCode,
						response.Header.Get("Content-Type"),
					)
				}
			}
			response, err = http.Get(base + "/docs/index.html")
			if err != nil {
				t.Fatal(err)
			}
			response.Body.Close()
			if response.Request.URL.String() != base+"/docs/" {
				t.Fatalf("index redirect lost prefix: %s", response.Request.URL)
			}
			// The server selected by the initializer is the parent of docs/.
			specURL, _ := url.Parse(base + "/docs/openapi.json")
			apiURL := specURL.ResolveReference(&url.URL{Path: "../"})
			response, err = http.Get(strings.TrimSuffix(apiURL.String(), "/") + "/api/health")
			if err != nil {
				t.Fatal(err)
			}
			data, readErr := io.ReadAll(response.Body)
			response.Body.Close()
			if readErr != nil || response.StatusCode != 200 || string(data) != "Server is running\n" {
				t.Fatalf("proxy API base failed: status=%d data=%q err=%v", response.StatusCode, data, readErr)
			}
		})
	}
}

func TestDocumentationRedirectAndMissingAssets(t *testing.T) {
	api := &API{}
	res := httptest.NewRecorder()
	api.routes().ServeHTTP(res, httptest.NewRequest("GET", "/docs", nil))
	if res.Code != http.StatusTemporaryRedirect || res.Header().Get("Location") != "docs/" {
		t.Fatalf("expected prefix-safe redirect, got %d %q", res.Code, res.Header().Get("Location"))
	}
	for _, path := range []string{"/docs/missing.js", "/docs/handler.go", "/docs/README.md", "/docs/%2e%2e/go.mod"} {
		res = httptest.NewRecorder()
		api.routes().ServeHTTP(res, httptest.NewRequest("GET", path, nil))
		if res.Code != http.StatusNotFound {
			t.Fatalf("unexpected documentation path exposed: %s => %d", path, res.Code)
		}
	}
}

func documentationSpec(t *testing.T) map[string]any {
	t.Helper()
	res := httptest.NewRecorder()
	(&API{}).routes().ServeHTTP(res, httptest.NewRequest("GET", "/docs/openapi.json", nil))
	assertResponse(t, res, http.StatusOK)
	var spec map[string]any
	if err := json.Unmarshal(res.Body.Bytes(), &spec); err != nil {
		t.Fatal(err)
	}
	return spec
}

func TestOpenAPIReferencesAndRouteCoverage(t *testing.T) {
	spec := documentationSpec(t)
	if spec["openapi"] != "3.0.4" {
		t.Fatalf("unexpected OpenAPI version: %v", spec["openapi"])
	}
	var checkReferences func(any)
	checkReferences = func(value any) {
		switch value := value.(type) {
		case map[string]any:
			if reference, ok := value["$ref"].(string); ok {
				if !strings.HasPrefix(reference, "#/") {
					t.Fatalf("unexpected external reference: %s", reference)
				}
				var resolved any = spec
				for _, part := range strings.Split(strings.TrimPrefix(reference, "#/"), "/") {
					object, ok := resolved.(map[string]any)
					if !ok {
						t.Fatalf("invalid reference: %s", reference)
					}
					resolved, ok = object[part]
					if !ok {
						t.Fatalf("missing reference: %s", reference)
					}
				}
			}
			for _, child := range value {
				checkReferences(child)
			}
		case []any:
			for _, child := range value {
				checkReferences(child)
			}
		}
	}
	checkReferences(spec)

	file, err := parser.ParseFile(token.NewFileSet(), "routes.go", nil, 0)
	if err != nil {
		t.Fatal(err)
	}
	routes := make(map[string]bool)
	ast.Inspect(file, func(node ast.Node) bool {
		call, ok := node.(*ast.CallExpr)
		if !ok || len(call.Args) == 0 {
			return true
		}
		selector, ok := call.Fun.(*ast.SelectorExpr)
		if !ok || (selector.Sel.Name != "HandleFunc" && selector.Sel.Name != "Handle") {
			return true
		}
		literal, ok := call.Args[0].(*ast.BasicLit)
		if !ok || literal.Kind != token.STRING {
			return true
		}
		pattern, err := strconv.Unquote(literal.Value)
		if err != nil {
			t.Fatal(err)
		}
		if strings.Contains(pattern, " /api/") {
			routes[pattern] = true
		}
		return true
	})
	if len(routes) == 0 {
		t.Fatal("no API routes discovered")
	}
	public := map[string]bool{
		"GET /api/health":           true,
		"GET /api/ready":            true,
		"POST /api/auth/register":   true,
		"POST /api/auth/login":      true,
		"POST /api/invites/preview": true,
	}
	operationIDs := make(map[string]bool)
	for path, item := range spec["paths"].(map[string]any) {
		for method, operation := range item.(map[string]any) {
			pattern := strings.ToUpper(method) + " " + path
			if !routes[pattern] {
				t.Errorf("documented route is not registered: %s", pattern)
			}
			delete(routes, pattern)
			op := operation.(map[string]any)
			id, _ := op["operationId"].(string)
			if id == "" || operationIDs[id] {
				t.Errorf("missing or duplicate operation ID: %s", pattern)
			}
			operationIDs[id] = true
			security, overridden := op["security"]
			if public[pattern] {
				if !overridden || len(security.([]any)) != 0 {
					t.Errorf("public route requires auth in docs: %s", pattern)
				}
			} else if overridden {
				t.Errorf("protected route overrides global auth: %s", pattern)
			}
			if len(op["responses"].(map[string]any)) == 0 {
				t.Errorf("no response contract for %s", pattern)
			}
			pathParameters := make(map[string]bool)
			for _, entry := range optionalArray(op["parameters"]) {
				parameter := entry.(map[string]any)
				if reference, ok := parameter["$ref"].(string); ok {
					components := spec["components"].(map[string]any)
					parameters := components["parameters"].(map[string]any)
					parameter = parameters[strings.TrimPrefix(reference, "#/components/parameters/")].(map[string]any)
				}
				if parameter["in"] == "path" && parameter["required"] == true {
					pathParameters[parameter["name"].(string)] = true
				}
			}
			for _, segment := range strings.Split(path, "/") {
				if strings.HasPrefix(segment, "{") && !pathParameters[strings.Trim(segment, "{}")] {
					t.Errorf("missing required path parameter %s for %s", segment, pattern)
				}
			}
		}
	}
	for route := range routes {
		t.Errorf("API route missing from OpenAPI: %s", route)
	}
	security := spec["security"].([]any)
	if len(security) != 1 || security[0].(map[string]any)["BearerAuth"] == nil {
		t.Fatal("missing default bearer security")
	}
	bearer := spec["components"].(map[string]any)["securitySchemes"].(map[string]any)["BearerAuth"].(map[string]any)
	if bearer["type"] != "http" || bearer["scheme"] != "bearer" {
		t.Fatalf("invalid bearer scheme: %+v", bearer)
	}
}

func optionalArray(value any) []any {
	if value == nil {
		return nil
	}
	return value.([]any)
}
