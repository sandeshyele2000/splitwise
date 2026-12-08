// Package apidocs serves the embedded OpenAPI contract and Swagger UI assets.
package apidocs

import (
	"embed"
	"io/fs"
	"net/http"

	"split-wise/internal/httputil"
)

//go:embed openapi.json static/*
var content embed.FS

// Handler serves paths relative to /docs/. Everything is included in the binary,
// so the UI needs no network access beyond the server hosting the API.
func Handler() http.Handler {
	assets, err := fs.Sub(content, "static")
	if err != nil {
		panic(err)
	}
	files := http.FileServerFS(assets)
	return http.HandlerFunc(func(res http.ResponseWriter, req *http.Request) {
		if req.URL.Path == "/openapi.json" {
			spec, err := content.ReadFile("openapi.json")
			if err != nil {
				httputil.WriteError(res, http.StatusInternalServerError, "API specification unavailable")
				return
			}
			res.Header().Set("Content-Type", "application/json")
			_, _ = res.Write(spec)
			return
		}
		files.ServeHTTP(res, req)
	})
}
