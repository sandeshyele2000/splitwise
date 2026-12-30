package main

import (
	"fmt"
	"testing"
)

func TestAddFriendRequiresSharedGroupAndIsMutualAndIdempotent(t *testing.T) {
	api := testAPI(t)
	owner, ownerToken := fixtureUser(t, api, "Owner")
	member, memberToken := fixtureUser(t, api, "Member")
	_, outsiderToken := fixtureUser(t, api, "Outsider")
	path := fmt.Sprintf("/api/friends/%d", member.ID)
	request(t, api, "", "POST", path, "", 401)
	request(t, api, outsiderToken, "POST", path, "", 403)
	request(t, api, memberToken, "POST", path, "", 400)
	request(t, api, ownerToken, "POST", "/api/friends/invalid", "", 400)
	request(t, api, ownerToken, "POST", path, "", 403)
	g := fixtureGroup(t, api, ownerToken)
	addMember(t, api, ownerToken, g.ID, member.ID, 201)
	request(t, api, ownerToken, "POST", path, "", 204)
	request(t, api, ownerToken, "POST", path, "", 204)
	request(t, api, memberToken, "POST", fmt.Sprintf("/api/friends/%d", owner.ID), "", 204)
	for _, session := range []string{ownerToken, memberToken} {
		profiles := decode[[]publicProfile](t, request(t, api, session, "GET", "/api/friends", "", 200))
		if len(profiles) != 1 || !profiles[0].IsFriend {
			t.Fatal("expected one mutual friendship")
		}
	}
	profile := decode[publicProfile](t, request(t, api, ownerToken, "GET",
		fmt.Sprintf("/api/profiles/%d", member.ID), "", 200))
	if !profile.IsFriend {
		t.Fatal("profile did not reflect friendship")
	}
}
