package expense

import (
	"database/sql/driver"
	"encoding/json"
	"errors"
	"fmt"
	"time"
)

// Date is a calendar date without a timezone, serialized as YYYY-MM-DD.
type Date string

func ParseDate(value string) (Date, error) {
	parsed, err := time.Parse(time.DateOnly, value)
	if err != nil || parsed.Year() < 1 {
		return "", errors.New("date must be a valid YYYY-MM-DD calendar date")
	}
	return Date(value), nil
}

func (d *Date) UnmarshalJSON(data []byte) error {
	var value string
	if err := json.Unmarshal(data, &value); err != nil {
		return err
	}
	parsed, err := ParseDate(value)
	if err != nil {
		return err
	}
	*d = parsed
	return nil
}

func (d *Date) Scan(value any) error {
	var text string
	switch value := value.(type) {
	case time.Time:
		text = value.Format(time.DateOnly)
	case string:
		text = value
	case []byte:
		text = string(value)
	default:
		return fmt.Errorf("cannot scan %T as a date", value)
	}
	parsed, err := ParseDate(text)
	if err == nil {
		*d = parsed
	}
	return err
}

func (d Date) Value() (driver.Value, error) {
	if _, err := ParseDate(string(d)); err != nil {
		return nil, err
	}
	return string(d), nil
}
