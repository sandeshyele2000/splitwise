package main

import (
	"encoding/json"
	"strings"
	"testing"

	"split-wise/internal/avatar"
	"split-wise/internal/user"
)

func TestAvatarSaveIsolationAndRevision(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "AvatarOwner")
	_, otherToken := fixtureUser(t, api, "AvatarOther")
	config := avatar.Config{Version: 1, Face: "round", Skin: "tan", Hair: "curls", HairColor: "ink", Eyes: "bright", Mouth: "grin", Outfit: "hoodie", OutfitColor: "blue", Accessory: "round_glasses", Background: "mint"}
	revision := int64(0)
	body := func() string {
		value, err := json.Marshal(saveAvatarRequest{Avatar: config, Version: &revision})
		if err != nil {
			t.Fatal(err)
		}
		return string(value)
	}
	request(t, api, "", "PUT", "/api/me/avatar", body(), 401)
	saved := decode[user.User](t, request(t, api, token, "PUT", "/api/me/avatar", body(), 200))
	if saved.ID != owner.ID || saved.Avatar == nil || *saved.Avatar != config || saved.AvatarVersion != 1 {
		t.Fatalf("incorrect saved profile: %+v", saved)
	}
	replay := decode[user.User](t, request(t, api, token, "PUT", "/api/me/avatar", body(), 200))
	if replay.AvatarVersion != 1 {
		t.Fatal("retry changed revision")
	}
	config.Hair = "bun"
	request(t, api, token, "PUT", "/api/me/avatar", body(), 409)
	revision = 1
	request(t, api, token, "PUT", "/api/me/avatar", body(), 200)
	profile := decode[user.User](t, request(t, api, token, "GET", "/api/me", "", 200))
	if profile.AvatarVersion != 2 || profile.Avatar.Hair != "bun" {
		t.Fatal("saved avatar not returned by profile")
	}
	other := decode[user.User](t, request(t, api, otherToken, "GET", "/api/me", "", 200))
	if other.Avatar != nil || other.AvatarVersion != 0 {
		t.Fatal("modified another user")
	}
	for _, invalid := range []string{`{}`, `{"version":0}`, strings.Replace(body(), `"bun"`, `"unknown"`, 1), strings.Replace(body(), `"version":1`, `"version":2`, 1), strings.Replace(body(), `"face":`, `"extra":true,"face":`, 1), strings.Replace(body(), `"version":1`, `"version":null`, 1), strings.Replace(body(), `"version":1`, `"version":0`, 1)} {
		request(t, api, token, "PUT", "/api/me/avatar", invalid, 400)
	}
}

func TestExpressiveAvatarPersistsCustomColorAndNose(t *testing.T) {
	api := testAPI(t)
	_, token := fixtureUser(t, api, "ExpressiveAvatar")
	body := `{"version":0,"avatar":{"version":2,"face":"heart","skin":"brown","hair":"braids","hairColor":"ink","hairColorHex":"#a10fbf","eyes":"wink","nose":"wide","mouth":"soft","outfit":"sari","outfitColor":"violet","accessory":"hoops","background":"sand"}}`
	saved := decode[user.User](t, request(t, api, token, "PUT", "/api/me/avatar", body, 200))
	if saved.Avatar.HairColorHex != "#A10FBF" || saved.Avatar.Nose != "wide" || saved.AvatarVersion != 1 {
		t.Fatalf("invalid expressive avatar: %+v", saved.Avatar)
	}
	replay := decode[user.User](t, request(t, api, token, "PUT", "/api/me/avatar", body, 200))
	if replay.AvatarVersion != 1 {
		t.Fatal("normalized retry must not bump revision")
	}
	profile := decode[user.User](t, request(t, api, token, "GET", "/api/me", "", 200))
	if *profile.Avatar != *saved.Avatar {
		t.Fatal("custom avatar did not persist")
	}
}
