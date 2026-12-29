package avatar

import "testing"

func TestLegacyAndExpressiveConfiguration(t *testing.T) {
	legacy := Config{
		Version:     1,
		Face:        "round",
		Skin:        "tan",
		Hair:        "curls",
		HairColor:   "ink",
		Eyes:        "bright",
		Mouth:       "grin",
		Outfit:      "hoodie",
		OutfitColor: "blue",
		Accessory:   "none",
		Background:  "mint",
	}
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

func TestBodyConfigurationRemovesFaceChoice(t *testing.T) {
	c := Config{
		Version:     3,
		Body:        "regular",
		Skin:        "tan",
		Hair:        "curls",
		HairColor:   "ink",
		Eyes:        "round",
		Nose:        "button",
		Mouth:       "laugh",
		Outfit:      "hoodie",
		OutfitColor: "blue",
		Accessory:   "none",
		Background:  "mint",
	}
	for _, body := range []string{"slim", "regular", "broad"} {
		c.Body = body
		if !c.Valid() {
			t.Fatalf("invalid body %s", body)
		}
	}
	for _, eyes := range []string{"round", "gentle", "curious", "side_glance", "surprised"} {
		c.Eyes = eyes
		if !c.Valid() {
			t.Fatalf("invalid eyes %s", eyes)
		}
	}
	c.Face = "round"
	if c.Valid() {
		t.Fatal("V3 must not accept face selection")
	}
	c.Face = ""
	c.Body = ""
	if c.Valid() {
		t.Fatal("V3 requires body")
	}
	c.Body = "unknown"
	if c.Valid() {
		t.Fatal("unknown body accepted")
	}
	c.Body = "regular"
	c.Version = 2
	if c.Valid() {
		t.Fatal("V3 fields accepted as V2")
	}
}

func TestEyeColorValidation(t *testing.T) {
	c := Config{
		Version:     3,
		Body:        "regular",
		Skin:        "tan",
		Hair:        "curls",
		HairColor:   "ink",
		Eyes:        "round",
		Nose:        "button",
		Mouth:       "laugh",
		Outfit:      "hoodie",
		OutfitColor: "blue",
		Accessory:   "none",
		Background:  "mint",
	}
	for _, color := range []string{"", "ink", "brown", "amber", "green", "teal", "blue"} {
		c.EyeColor = color
		if !c.Valid() {
			t.Fatalf("rejected eye color %q", color)
		}
	}
	c.EyeColor = "unknown"
	if c.Valid() {
		t.Fatal("unknown eye color accepted")
	}
}

func TestCoordinatedExpressions(t *testing.T) {
	c := Config{
		Version:     4,
		Body:        "regular",
		Skin:        "peach",
		Hair:        "sweep",
		HairColor:   "brown",
		EyeColor:    "ink",
		Outfit:      "crew",
		OutfitColor: "blue",
		Accessory:   "none",
		Background:  "sky",
	}
	for _, expression := range []string{"neutral", "soft_smile", "unimpressed", "side_eye", "curious",
		"surprised", "wink", "laugh", "worried", "starstruck", "happy_tears", "heart_eyes"} {
		c.Expression = expression
		if !c.Valid() {
			t.Fatalf("rejected %s", expression)
		}
	}
	for _, change := range []func(*Config){
		func(c *Config) { c.Expression = "unknown" }, func(c *Config) { c.Nose = "button" },
		func(c *Config) { c.Eyes = "round" }, func(c *Config) { c.Mouth = "smile" },
		func(c *Config) { c.Face = "round" }, func(c *Config) { c.Body = "" }, func(c *Config) { c.Version = 3 },
	} {
		candidate := c
		change(&candidate)
		if candidate.Valid() {
			t.Fatalf("accepted invalid V4: %+v", candidate)
		}
	}
}

func TestSunglassesCatalogCompatibility(t *testing.T) {
	c := Config{
		Version:     4,
		Body:        "regular",
		Expression:  "soft_smile",
		Skin:        "peach",
		Hair:        "sweep",
		HairColor:   "brown",
		Outfit:      "crew",
		OutfitColor: "blue",
		Accessory:   "sunglasses",
		Background:  "sky",
	}
	if !c.Valid() {
		t.Fatal("V4 sunglasses rejected")
	}
	c.Version = 3
	c.Expression = ""
	c.Eyes = "bright"
	c.Mouth = "smile"
	c.Nose = "button"
	if c.Valid() {
		t.Fatal("legacy schema must retain its accessory catalog")
	}
	c.Version = 4
	c.Expression = "soft_smile"
	c.Eyes = ""
	c.Mouth = ""
	c.Nose = ""
	c.Accessory = "future"
	if c.Valid() {
		t.Fatal("unknown accessory accepted")
	}
}
