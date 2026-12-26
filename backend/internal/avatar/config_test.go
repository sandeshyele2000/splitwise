package avatar

import "testing"

func TestLegacyAndExpressiveConfiguration(t *testing.T) {
	legacy := Config{Version: 1, Face: "round", Skin: "tan", Hair: "curls", HairColor: "ink", Eyes: "bright", Mouth: "grin", Outfit: "hoodie", OutfitColor: "blue", Accessory: "none", Background: "mint"}
	if !legacy.Valid() {
		t.Fatal("legacy avatars must remain valid")
	}
	modern := legacy
	modern.Version = 2
	modern.Nose = "wide"
	modern.HairColorHex = "#a10Fbf"
	modern.Face = "heart"
	modern.Hair = "braids"
	modern.Eyes = "wink"
	modern.Outfit = "sari"
	if !modern.Valid() {
		t.Fatal("expanded config rejected")
	}
	for _, color := range []string{"#123", "#12345678", "123456", "#GGGGGG", "red", "#12345Z"} {
		candidate := modern
		candidate.HairColorHex = color
		if candidate.Valid() {
			t.Errorf("accepted invalid hair color %q", color)
		}
	}
	for _, field := range []string{"nose", "face", "eyes", "hair", "outfit", "version"} {
		candidate := modern
		switch field {
		case "nose":
			candidate.Nose = ""
		case "face":
			candidate.Face = "unknown"
		case "eyes":
			candidate.Eyes = "unknown"
		case "hair":
			candidate.Hair = "unknown"
		case "outfit":
			candidate.Outfit = "unknown"
		case "version":
			candidate.Version = 3
		}
		if candidate.Valid() {
			t.Errorf("accepted invalid %s", field)
		}
	}
	modern.Version = 1
	if modern.Valid() {
		t.Fatal("v2 choices must not masquerade as v1")
	}
}
