package expense

import (
	"encoding/json"
	"errors"
	"strings"
)

type Category string

const CategoryOther Category = "other"

func (c *Category) UnmarshalJSON(data []byte) error {
	var value string
	if err := json.Unmarshal(data, &value); err != nil {
		return err
	}
	value = strings.ToLower(strings.TrimSpace(value))
	if !ValidCategory(value) {
		return errors.New("unsupported expense category")
	}
	*c = Category(value)
	return nil
}

func ValidCategory(value string) bool {
	switch value {
	case "food", "transport", "accommodation", "groceries", "utilities", "entertainment", "shopping", "other":
		return true
	default:
		return false
	}
}

// NormalizeCategoryDetail groups optional Other labels independent of case/spacing.
func NormalizeCategoryDetail(value string) string {
	return strings.ToLower(strings.Join(strings.Fields(value), " "))
}
