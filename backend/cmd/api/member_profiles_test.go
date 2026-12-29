package main

import (
	"fmt"
	"strings"
	"testing"
)

func TestMemberProfilesAreGroupScopedAndIncludeAvatars(t *testing.T) {
	api := testAPI(t)
	_, ownerToken := fixtureUser(t, api, "Owner")
	member, memberToken := fixtureUser(t, api, "Member")
	_, outsiderToken := fixtureUser(t, api, "Outsider")
	g := fixtureGroup(t, api, ownerToken)
	addMember(t, api, ownerToken, g.ID, member.ID, 201)
	avatarBody := (`{"version":0,"avatar":{"version":4,"body":"regular",` +
		`"expression":"soft_smile","eyeColor":"blue","skin":"peach",` +
		`"hair":"sweep","hairColor":"brown","outfit":"crew",` +
		`"outfitColor":"blue","accessory":"sunglasses",` +
		`"background":"sky"}}`)
	request(t, api, memberToken, "PUT", "/api/me/avatar", avatarBody, 200)
	path := fmt.Sprintf("/api/groups/%d/members?limit=100", g.ID)
	for _, token := range []string{ownerToken, memberToken} {
		response := request(t, api, token, "GET", path, "", 200)
		profiles := decode[[]groupMemberProfile](t, response)
		if len(profiles) != 2 {
			t.Fatalf("unexpected members: %d", len(profiles))
		}
		var found bool
		for _, profile := range profiles {
			if profile.UserID == member.ID {
				found = true
				if profile.Name != "Member" || profile.Avatar == nil || profile.Avatar.Accessory != "sunglasses" ||
					profile.AvatarVersion != 1 {
					t.Fatal("member profile missing saved identity")
				}
			}
		}
		if !found {
			t.Fatal("member missing")
		}
		for _, private := range []string{"email", "password", "PasswordHash", "Outsider"} {
			if strings.Contains(response.Body.String(), private) {
				t.Fatalf("profile response exposed %s", private)
			}
		}
	}
	request(t, api, outsiderToken, "GET", path, "", 403)
	request(t, api, "", "GET", path, "", 401)
	page := decode[[]groupMemberProfile](
		t,
		request(t, api, ownerToken, "GET", fmt.Sprintf("/api/groups/%d/members?limit=1&offset=1", g.ID), "", 200),
	)
	if len(page) != 1 || page[0].UserID != member.ID {
		t.Fatal("profile pagination changed")
	}
}
