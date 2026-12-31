package main

import "testing"

func TestFirstUseProgressIsDurableIsolatedAndIdempotent(t *testing.T) {
	api := testAPI(t)
	_, token := fixtureUser(t, api, "FirstUse")
	_, other := fixtureUser(t, api, "OtherGuideUser")
	request(t, api, "", "GET", "/api/me/first-use", "", 401)
	request(t, api, "", "PUT", "/api/me/first-use/home-v1", "", 401)
	request(t, api, token, "PUT", "/api/me/first-use/unknown", "", 400)
	request(t, api, token, "PUT", "/api/me/first-use/home-v1", "", 204)
	request(t, api, token, "PUT", "/api/me/first-use/home-v1", "", 204)
	got := decode[firstUseResponse](t, request(t, api, token, "GET", "/api/me/first-use", "", 200))
	if len(got.Completed) != 1 || got.Completed[0] != "home-v1" {
		t.Fatalf("progress: %#v", got)
	}
	isolated := decode[firstUseResponse](t, request(t, api, other, "GET", "/api/me/first-use", "", 200))
	if len(isolated.Completed) != 0 {
		t.Fatalf("progress leaked: %#v", isolated)
	}
}
