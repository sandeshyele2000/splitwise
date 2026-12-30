package main

import (
	"bytes"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestInvitePresentationAssets(t *testing.T) {
	mux := http.NewServeMux()
	mux.HandleFunc("GET /invite-assets/{asset}", serveInviteAsset)
	for _, name := range []string{"invite.css", "mascot.png", "figtree.ttf"} {
		res := httptest.NewRecorder()
		mux.ServeHTTP(res, httptest.NewRequest("GET", "/invite-assets/"+name, nil))
		if res.Code != 200 || res.Body.Len() == 0 || res.Header().Get("X-Content-Type-Options") != "nosniff" {
			t.Fatalf("asset %s: status %d, headers %v", name, res.Code, res.Header())
		}
	}
	res := httptest.NewRecorder()
	mux.ServeHTTP(res, httptest.NewRequest("GET", "/invite-assets/OFL.txt", nil))
	if res.Code != 404 {
		t.Fatalf("unexpected asset accessible: %d", res.Code)
	}
	var page bytes.Buffer
	err := invitePage.Execute(&page, struct{ Title, Message string }{"<script>alert(1)</script>", "Expired"})
	if err != nil {
		t.Fatal(err)
	}
	if strings.Contains(page.String(), "<script>") || !strings.Contains(page.String(), "invite.css") {
		t.Fatal("page must escape invitation text and load embedded styling")
	}
}
