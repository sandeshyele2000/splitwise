// Package avatar defines the versioned, asset-independent avatar saved on a profile.
package avatar

import (
	"encoding/hex"
	"slices"
)

type Config struct {
	Version      int    `json:"version"`
	Face         string `json:"face"`
	Skin         string `json:"skin"`
	Hair         string `json:"hair"`
	HairColor    string `json:"hairColor"`
	HairColorHex string `json:"hairColorHex,omitempty"`
	Nose         string `json:"nose,omitempty"`
	Eyes         string `json:"eyes"`
	Mouth        string `json:"mouth"`
	Outfit       string `json:"outfit"`
	OutfitColor  string `json:"outfitColor"`
	Accessory    string `json:"accessory"`
	Background   string `json:"background"`
}

// Version 1 remains readable and writable with its original choices. Version 2
// adds geometry choices and an optional opaque sRGB hair color, never asset paths.
func (c Config) Valid() bool {
	if c.Version != 1 && c.Version != 2 {
		return false
	}
	if !slices.Contains([]string{"porcelain", "peach", "golden", "tan", "brown", "deep"}, c.Skin) ||
		!slices.Contains([]string{"ink", "brown", "chestnut", "gold", "silver", "coral"}, c.HairColor) ||
		!slices.Contains([]string{"smile", "grin", "soft"}, c.Mouth) ||
		!slices.Contains([]string{"blue", "green", "pink", "yellow", "violet", "slate"}, c.OutfitColor) ||
		!slices.Contains([]string{"none", "round_glasses", "square_glasses", "hoops"}, c.Accessory) ||
		!slices.Contains([]string{"sky", "mint", "rose", "sand", "lilac", "cloud"}, c.Background) {
		return false
	}
	if c.Version == 1 {
		return c.Nose == "" && c.HairColorHex == "" &&
			slices.Contains([]string{"round", "oval", "angular"}, c.Face) &&
			slices.Contains([]string{"none", "crop", "sweep", "curls", "long", "bun"}, c.Hair) &&
			slices.Contains([]string{"bright", "almond", "happy"}, c.Eyes) &&
			slices.Contains([]string{"crew", "hoodie", "collar"}, c.Outfit)
	}
	return validHairColor(c.HairColorHex) &&
		slices.Contains([]string{"round", "oval", "angular", "square", "heart", "wide"}, c.Face) &&
		slices.Contains([]string{"none", "crop", "sweep", "curls", "long", "bun", "pixie", "bob", "braids", "ponytail", "afro", "locs", "mohawk", "wavy"}, c.Hair) &&
		slices.Contains([]string{"bright", "almond", "happy", "wide", "wink", "sleepy", "focused", "sparkle"}, c.Eyes) &&
		slices.Contains([]string{"button", "round", "wide", "pointed", "bridge", "small"}, c.Nose) &&
		slices.Contains([]string{"crew", "hoodie", "collar", "kurta", "sari", "sherwani", "kimono", "hanbok", "agbada", "blazer", "denim_jacket", "athleisure"}, c.Outfit)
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
