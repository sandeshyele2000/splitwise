package main

import (
	"bytes"
	"embed"
	"html/template"
	"net/http"
	"os"
	"regexp"
	"strings"
	"time"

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
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>{{.Title}} · SplitEasy</title>
<link rel="stylesheet" href="/invite-assets/invite.css">
</head>
<body>
<main>
<div class="brand">SplitEasy</div>
<img src="/invite-assets/mascot.png" width="160" height="160" alt="">
<h1>{{.Title}}</h1>
<p>{{.Message}}</p>
<div class="steps">
<h2>Continue in SplitEasy</h2>
<p>Already installed? Reopen the original invitation with supported links enabled,
 or paste this page’s address into <strong>Join from invite</strong> in the app.</p>
<p>New here? Install the SplitEasy build provided by the sender, then reopen this invitation.</p>
</div>
<p class="note">You’ll sign in and confirm before joining.
 Opening this page or installing the app never accepts an invitation automatically.</p>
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
		"form-action 'none'; style-src 'self'; img-src 'self'; font-src 'self'"))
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

//go:embed invite-assets/*
var inviteAssets embed.FS

func serveInviteAsset(res http.ResponseWriter, req *http.Request) {
	name := req.PathValue("asset")
	types := map[string]string{
		"invite.css":  "text/css; charset=utf-8",
		"figtree.ttf": "font/ttf",
		"mascot.png":  "image/png",
	}
	contentType, ok := types[name]
	if !ok {
		http.NotFound(res, req)
		return
	}
	data, err := inviteAssets.ReadFile("invite-assets/" + name)
	if err != nil {
		http.NotFound(res, req)
		return
	}
	res.Header().Set("Content-Type", contentType)
	res.Header().Set("X-Content-Type-Options", "nosniff")
	res.Header().Set("Cache-Control", "public, max-age=3600")
	http.ServeContent(res, req, name, time.Time{}, bytes.NewReader(data))
}
