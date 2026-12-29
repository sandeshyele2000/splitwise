// Package avatar defines the versioned, asset-independent avatar saved on a profile.
package avatar

import (
	"encoding/hex"
	"slices"
)

type Config struct {
	Version      int    `json:"version"`
	Expression   string `json:"expression,omitempty"`
	Face         string `json:"face,omitempty"`
	Body         string `json:"body,omitempty"`
	Skin         string `json:"skin"`
	Hair         string `json:"hair"`
	HairColor    string `json:"hairColor"`
	HairColorHex string `json:"hairColorHex,omitempty"`
	Nose         string `json:"nose,omitempty"`
	Eyes         string `json:"eyes,omitempty"`
	EyeColor     string `json:"eyeColor,omitempty"`
	Mouth        string `json:"mouth,omitempty"`
	Outfit       string `json:"outfit"`
	OutfitColor  string `json:"outfitColor"`
	Accessory    string `json:"accessory"`
	Background   string `json:"background"`
}

// V1–V3 retain their original contracts. V4 stores a coordinated expression
// and a fixed nose; legacy facial selectors cannot override an expression.
func (c Config) Valid() bool {
	if c.Version < 1 || c.Version > 4 {
		return false
	}
	if !slices.Contains([]string{"porcelain", "peach", "golden", "tan", "brown", "deep"}, c.Skin) ||
		!slices.Contains([]string{"ink", "brown", "chestnut", "gold", "silver", "coral"}, c.HairColor) ||
		!slices.Contains([]string{"blue", "green", "pink", "yellow", "violet", "slate"}, c.OutfitColor) ||
		!(slices.Contains([]string{"none", "round_glasses", "square_glasses", "hoops"}, c.Accessory) ||
			c.Version == 4 && c.Accessory == "sunglasses") ||
		!slices.Contains([]string{"sky", "mint", "rose", "sand", "lilac", "cloud"}, c.Background) {
		return false
	}
	if c.Version == 4 {
		if c.Face != "" || c.Nose != "" || c.Eyes != "" || c.Mouth != "" {
			return false
		}
		if !slices.Contains(
			[]string{
				"neutral",
				"soft_smile",
				"unimpressed",
				"side_eye",
				"curious",
				"surprised",
				"wink",
				"laugh",
				"worried",
				"starstruck",
				"happy_tears",
				"heart_eyes",
			},
			c.Expression,
		) {
			return false
		}
	} else {
		if c.Expression != "" {
			return false
		}
		if c.Version < 3 && (c.EyeColor != "" || c.Body != "" || !slices.Contains([]string{"smile",
			"grin", "soft"}, c.Mouth)) {
			return false
		}
		if c.Version == 1 {
			return c.Nose == "" && c.HairColorHex == "" &&
				slices.Contains([]string{"round", "oval", "angular"}, c.Face) &&
				slices.Contains([]string{"none", "crop", "sweep", "curls", "long", "bun"}, c.Hair) &&
				slices.Contains([]string{"bright", "almond", "happy"}, c.Eyes) &&
				slices.Contains([]string{"crew", "hoodie", "collar"}, c.Outfit)
		}
		if c.Version == 2 && !slices.Contains([]string{"round", "oval", "angular", "square", "heart", "wide"}, c.Face) {
			return false
		}
		if c.Version == 3 && c.Face != "" {
			return false
		}
		eyes := []string{"bright", "almond", "happy", "wide", "wink", "sleepy", "focused", "sparkle"}
		if c.Version == 3 {
			eyes = append(eyes, "round", "gentle", "curious", "side_glance", "surprised")
		}
		if !slices.Contains(eyes, c.Eyes) ||
			!slices.Contains([]string{"smile", "grin", "soft", "neutral", "pout", "laugh", "ooh"}, c.Mouth) ||
			!slices.Contains([]string{"button", "round", "wide", "pointed", "bridge", "small"}, c.Nose) {
			return false
		}
	}
	if c.Version >= 3 && !slices.Contains([]string{"slim", "regular", "broad"}, c.Body) {
		return false
	}
	return validHairColor(c.HairColorHex) &&
		slices.Contains([]string{"", "ink", "brown", "amber", "green", "teal", "blue"}, c.EyeColor) &&
		slices.Contains(
			[]string{
				"none",
				"crop",
				"sweep",
				"curls",
				"long",
				"bun",
				"pixie",
				"bob",
				"braids",
				"ponytail",
				"afro",
				"locs",
				"mohawk",
				"wavy",
			},
			c.Hair,
		) &&
		slices.Contains(
			[]string{
				"crew",
				"hoodie",
				"collar",
				"kurta",
				"sari",
				"sherwani",
				"kimono",
				"hanbok",
				"agbada",
				"blazer",
				"denim_jacket",
				"athleisure",
			},
			c.Outfit,
		)
}

func validHairColor(value string) bool {
	if value == "" {
		return true
	}
	if len(value) != 7 || value[0] != '#' {
		return false
	}
	_, err := hex.DecodeString(value[1:])
	return err == nil
}
