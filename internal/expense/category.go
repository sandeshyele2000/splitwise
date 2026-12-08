package expense

import (
	"encoding/json"
	"errors"
)

type Category string

const CategoryOther Category = "other"

func (c *Category) UnmarshalJSON(data []byte) error {
	var value string
	if err := json.Unmarshal(data, &value); err != nil {
		return err
	}
	switch value {
	case "food", "transport", "accommodation", "groceries", "utilities", "entertainment", "shopping", "other":
		*c = Category(value)
		return nil
	default:
		return errors.New("unsupported expense category")
	}
}
