package expense

import (
	"encoding/json"
	"testing"
)

func TestCategoryDecodesWithoutCaseSensitivity(t *testing.T) {
	for _, value := range []string{`"OTHER"`, `" Other "`, `"other"`} {
		var category Category
		if err := json.Unmarshal([]byte(value), &category); err != nil || category != CategoryOther {
			t.Fatalf("%s: %q %v", value, category, err)
		}
	}
	var category Category
	if json.Unmarshal([]byte(`"unknown"`), &category) == nil {
		t.Fatal("accepted unknown category")
	}
}

func TestCategoryDetailNormalizesOptionalLabels(t *testing.T) {
	for _, value := range []string{"  Medical  Care ", "MEDICAL\tCARE", "medical care"} {
		if got := NormalizeCategoryDetail(value); got != "medical care" {
			t.Fatalf("%q: %q", value, got)
		}
	}
	if NormalizeCategoryDetail(" \n\t ") != "" {
		t.Fatal("blank detail must be optional")
	}
}
