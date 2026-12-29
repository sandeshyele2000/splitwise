package main

import (
	"html/template"
	"net/http"
	"os"
	"regexp"
	"strings"

	"split-wise/internal/httputil"

	"golang.org/x/time/rate"
)

func (api *API) inviteWork(next http.HandlerFunc) http.HandlerFunc {
	api.inviteLimiterOnce.Do(func() { api.inviteLimiter = rate.NewLimiter(50, 100) })
	return func(res http.ResponseWriter, req *http.Request) {
		res.Header().Set("Cache-Control", "no-store")
		res.Header().Set("Referrer-Policy", "no-referrer")
		if !api.inviteLimiter.Allow() {
			res.Header().Set("Retry-After", "1")
			httputil.WriteError(res, 429, "Too many invitation requests; retry shortly")
			return
		}
		next(res, req)
	}
}

var invitePage = template.Must(template.New("invite").Parse(`
<!doctype html>
<html lang="en">
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>SplitEasy invitation</title>
<body>
<main>
<h1>{{.Title}}</h1>
<p>{{.Message}}</p>
<p>If SplitEasy is installed, reopen the original invitation with supported links enabled, or paste
        this page’s address into Join from invite in the app.</p>
<p>Otherwise, install the SplitEasy build provided by the sender, then reopen the invitation.
        Installation does not accept the invitation automatically.</p>
<p>Sign in and confirm before joining. Opening this page does not accept the invitation.</p>
</main>
</body>
</html>
`))

func (api *API) inviteLanding(res http.ResponseWriter, req *http.Request) {
	preview, err := api.invitePreview(req, req.PathValue("token"))
	status, title, message := 200, "SplitEasy invitation", ""
	if err != nil || preview.Kind != req.PathValue("kind") {
		status = 404
		title = "Invitation unavailable"
		message = "Ask the sender for a fresh invitation."
	} else {
		title = "Join " + preview.Name
		if preview.Kind == "friend" {
			title = "Connect with " + preview.Name
		}
		message = "This invitation expires on " + preview.ExpiresAt.UTC().Format("2 January 2006") + "."
	}
	res.Header().Set("Content-Type", "text/html; charset=utf-8")
	res.Header().Set("Content-Security-Policy", ("default-src 'none'; frame-ancestors 'none'; base-uri 'none'; " +
		"form-action 'none'"))
	res.WriteHeader(status)
	_ = invitePage.Execute(res, struct{ Title, Message string }{title, message})
}

var certificateFingerprint = regexp.MustCompile(`^[0-9A-F]{2}(:[0-9A-F]{2}){31}$`)

func (api *API) assetLinks(res http.ResponseWriter, req *http.Request) {
	fingerprints := strings.FieldsFunc(
		strings.ToUpper(os.Getenv("ANDROID_APP_SHA256")),
		func(r rune) bool { return r == ',' || r == ' ' || r == '\n' },
	)
	if len(fingerprints) == 0 {
		httputil.WriteError(res, 503, "Android link verification is not configured")
		return
	}
	for _, fingerprint := range fingerprints {
		if !certificateFingerprint.MatchString(fingerprint) {
			httputil.WriteError(res, 503, "Invalid Android link verification configuration")
			return
		}
	}
	httputil.WriteJSON(
		res,
		200,
		[]any{
			map[string]any{
				"relation": []string{"delegate_permission/common.handle_all_urls"},
				"target": map[string]any{
					"namespace":                "android_app",
					"package_name":             "com.sandesh.spliteasy",
					"sha256_cert_fingerprints": fingerprints,
				},
			},
		},
	)
}
