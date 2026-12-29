package main

import (
	"bytes"
	"fmt"
	"log"
	"net/http"
	"net/http/httptest"
	"split-wise/internal/invitation"
	"strings"
	"testing"
	"time"
)

func issueInvite(t *testing.T, api *API, session, path string) string {
	t.Helper()
	response := request(t, api, session, "POST", path, "", 200)
	token := decode[struct {
		Token string `json:"token"`
	}](t, response).Token
	if len(token) != 43 {
		t.Fatal("missing invite token")
	}
	return token
}
func tokenBody(token string) string { return fmt.Sprintf(`{"token":%q}`, token) }
func TestFriendInvitationAndPrivateProfiles(t *testing.T) {
	api := testAPI(t)
	owner, a := fixtureUser(t, api, "Owner")
	friend, b := fixtureUser(t, api, "Friend")
	_, c := fixtureUser(t, api, "Stranger")
	path := fmt.Sprintf("/api/profiles/%d", owner.ID)
	request(t, api, c, "GET", path, "", 403)
	token := issueInvite(t, api, a, "/api/me/friend-invite")
	preview := request(t, api, "", "POST", "/api/invites/preview", tokenBody(token), 200)
	if strings.Contains(preview.Body.String(), "email") || strings.Contains(preview.Body.String(), "avatar") {
		t.Fatal("public preview leaked identity")
	}
	request(t, api, "", "POST", "/api/invites/accept", tokenBody(token), 401)
	request(t, api, a, "POST", "/api/invites/accept", tokenBody(token), 409)
	for range 2 {
		request(t, api, b, "POST", "/api/invites/accept", tokenBody(token), 200)
	}
	for _, session := range []string{a, b} {
		profiles := decode[[]publicProfile](t, request(t, api, session, "GET", "/api/friends", "", 200))
		if len(profiles) != 1 || !profiles[0].IsFriend {
			t.Fatal("friendship must be mutual and unique")
		}
	}
	profile := request(t, api, b, "GET", path, "", 200)
	if strings.Contains(profile.Body.String(), "email") {
		t.Fatal("profile leaked email")
	}
	created := decode[struct {
		ID uint `json:"id"`
	}](t, request(t, api, a, "POST", "/api/groups",
		fmt.Sprintf(`{"name":"Friends","currency":"USD","friendIds":[%d]}`, friend.ID), 201))
	request(t, api, b, "GET", fmt.Sprintf("/api/groups/%d", created.ID), "", 200)
	request(t, api, c, "GET", path, "", 403)
	request(t, api, a, "DELETE", "/api/me/friend-invite", "", 204)
	request(t, api, c, "POST", "/api/invites/accept", tokenBody(token), 410)
	request(t, api, b, "GET", path, "", 200) // Revoking the link never removes friendship.
}
func TestGroupInvitationExpiryRevocationAndCapacity(t *testing.T) {
	api := testAPI(t)
	owner, a := fixtureUser(t, api, "Owner")
	member, b := fixtureUser(t, api, "Member")
	_, c := fixtureUser(t, api, "Outsider")
	g := fixtureGroup(t, api, a)
	manage := fmt.Sprintf("/api/groups/%d/invite", g.ID)
	request(t, api, b, "POST", manage, "", 403)
	first := issueInvite(t, api, a, manage)
	for range 2 {
		request(t, api, b, "POST", "/api/invites/accept", tokenBody(first), 200)
	}
	request(t, api, b, "POST", manage, "", 403)
	profile := request(t, api, b, "GET", fmt.Sprintf("/api/profiles/%d", owner.ID), "", 200)
	if strings.Contains(profile.Body.String(), "email") {
		t.Fatal("shared profile leaked email")
	}
	second := issueInvite(t, api, a, manage)
	request(t, api, c, "POST", "/api/invites/accept", tokenBody(first), 410)
	if err := api.db.Model(&invitation.Invitation{}).Where("group_id = ? AND revoked_at IS NULL",
		g.ID).Update("expires_at", time.Now().Add(-time.Minute)).Error; err != nil {
		t.Fatal(err)
	}
	request(t, api, c, "POST", "/api/invites/accept", tokenBody(second), 410)
	third := issueInvite(t, api, a, manage)
	for i := 0; i < 98; i++ {
		person, _ := fixtureUser(t, api, fmt.Sprintf("Person%d", i))
		addMember(t, api, a, g.ID, person.ID, 201)
	}
	request(t, api, c, "POST", "/api/invites/accept", tokenBody(third), 409)
	request(
		t,
		api,
		b,
		"POST",
		"/api/invites/accept",
		tokenBody(third),
		200,
	) // Already joined still succeeds at capacity.
	request(t, api, c, "GET", fmt.Sprintf("/api/groups/%d", g.ID), "", 403)
	request(
		t,
		api,
		a,
		"POST",
		fmt.Sprintf("/api/groups/%d/friends", g.ID),
		fmt.Sprintf(`{"userIds":[%d]}`, member.ID),
		403,
	)
}
func TestInvitationLandingAndAssetLinks(t *testing.T) {
	api := testAPI(t)
	_, session := fixtureUser(t, api, "Owner")
	token := issueInvite(t, api, session, "/api/me/friend-invite")
	page := httptest.NewRecorder()
	api.routes().ServeHTTP(page, httptest.NewRequest("GET", "/invite/friend/"+token, nil))
	if page.Code != 200 {
		t.Fatal(page.Code)
	}
	if !strings.Contains(page.Body.String(), "Connect with Owner") ||
		page.Header().Get("Referrer-Policy") != "no-referrer" {
		t.Fatal("missing safe landing")
	}
	wrong := httptest.NewRecorder()
	api.routes().ServeHTTP(wrong, httptest.NewRequest("GET", "/invite/group/"+token, nil))
	if wrong.Code != 404 {
		t.Fatal(wrong.Code)
	}
	request(t, api, "", "POST", "/api/invites/preview", `{"token":"bad"}`, 404)
	t.Setenv("ANDROID_APP_SHA256", "")
	request(t, api, "", "GET", "/.well-known/assetlinks.json", "", 503)
	t.Setenv("ANDROID_APP_SHA256", strings.TrimSuffix(strings.Repeat("AB:", 32), ":"))
	response := request(t, api, "", "GET", "/.well-known/assetlinks.json", "", 200)
	if !strings.Contains(response.Body.String(), "com.sandesh.spliteasy") {
		t.Fatal("missing app association")
	}
}
func TestInviteTokensAreRedactedFromRequestLogs(t *testing.T) {
	var output bytes.Buffer
	original := log.Writer()
	log.SetOutput(&output)
	defer log.SetOutput(original)
	handler := requestLog(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) { w.WriteHeader(204) }))
	response := httptest.NewRecorder()
	handler.ServeHTTP(response, httptest.NewRequest("GET", "/invite/group/private-token?secret=value", nil))
	if response.Code != 204 || strings.Contains(output.String(), "private-token") ||
		strings.Contains(output.String(), "value") {
		t.Fatal("invite token leaked into access log")
	}
}
