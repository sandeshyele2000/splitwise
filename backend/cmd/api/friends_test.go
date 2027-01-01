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

func TestRemoveFriendIsScopedMutualIdempotentAndPreservesGroups(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "RemoveOwner")
	member, memberToken := fixtureUser(t, api, "RemoveMember")
	_, outsider := fixtureUser(t, api, "RemoveOutsider")
	g := fixtureGroup(t, api, token)
	addMember(t, api, token, g.ID, member.ID, 201)
	path := fmt.Sprintf("/api/friends/%d", member.ID)
	request(t, api, token, "POST", path, "", 204)
	request(t, api, "", "DELETE", path, "", 401)
	request(t, api, memberToken, "DELETE", path, "", 400)
	request(t, api, token, "DELETE", "/api/friends/invalid", "", 400)
	request(t, api, outsider, "DELETE", path, "", 204)
	before := decode[[]publicProfile](t, request(t, api, token, "GET", "/api/friends", "", 200))
	if len(before) != 1 {
		t.Fatal("outsider changed another friendship")
	}
	request(t, api, token, "DELETE", path, "", 204)
	request(t, api, token, "DELETE", path, "", 204)
	for _, session := range []string{token, memberToken} {
		friends := decode[[]publicProfile](t, request(t, api, session, "GET", "/api/friends", "", 200))
		if len(friends) != 0 {
			t.Fatal("mutual friendship remains")
		}
	}
	members := decode[[]map[string]any](t, request(t, api, token, "GET",
		fmt.Sprintf("/api/groups/%d/members", g.ID), "", 200))
	if len(members) != 2 {
		t.Fatal("friend removal changed group membership")
	}
	profile := decode[publicProfile](t, request(t, api, memberToken, "GET",
		fmt.Sprintf("/api/profiles/%d", owner.ID), "", 200))
	if profile.IsFriend {
		t.Fatal("profile still shows removed friendship")
	}
}

func TestProfileSharedGroupsExcludePrivateMemberships(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "SharedOwner")
	member, memberToken := fixtureUser(t, api, "SharedMember")
	_, outsiderToken := fixtureUser(t, api, "SharedOutsider")
	common := fixtureGroup(t, api, token)
	addMember(t, api, token, common.ID, member.ID, 201)
	fixtureGroup(t, api, token)
	fixtureGroup(t, api, memberToken)
	path := fmt.Sprintf("/api/profiles/%d", member.ID)
	request(t, api, "", "GET", path, "", 401)
	request(t, api, outsiderToken, "GET", path, "", 403)
	details := decode[publicProfileDetails](t, request(t, api, token, "GET", path, "", 200))
	if len(details.SharedGroups) != 1 || details.SharedGroups[0].ID != common.ID || details.SharedGroupsMore {
		t.Fatalf("unexpected shared groups: %+v", details.SharedGroups)
	}
	request(t, api, token, "POST", fmt.Sprintf("/api/friends/%d", member.ID), "", 204)
	request(t, api, token, "DELETE", fmt.Sprintf("/api/groups/%d/members/%d", common.ID, member.ID), "", 204)
	details = decode[publicProfileDetails](t, request(t, api, token, "GET", path, "", 200))
	if len(details.SharedGroups) != 0 || details.ID != member.ID || !details.IsFriend {
		t.Fatal("removed membership leaked into shared groups or friendship was lost", owner.ID)
	}
}
