package httputil

import (
	"net/http/httptest"
	"strings"
	"testing"
)

func TestDecodeJSON(t *testing.T) {
	for _, test := range []struct {
		name, body, contentType string
		valid                   bool
	}{
		{"valid", `{"name":"Alice"}`, "application/json", true},
		{"charset", `{"name":"Alice"}`, "application/json; charset=utf-8", true},
		{"omitted content type", `{"name":"Alice"}`, "", true},
		{"wrong content type", `{"name":"Alice"}`, "text/plain", false},
		{"empty body", "", "application/json", false},
		{"null", "null", "application/json", false},
		{"malformed", `{"name":`, "application/json", false},
		{"unknown field", `{"id":1}`, "application/json", false},
		{"second object", `{"name":"Alice"} {}`, "application/json", false},
		{"trailing garbage", `{"name":"Alice"} x`, "application/json", false},
	} {
		t.Run(test.name, func(t *testing.T) {
			req := httptest.NewRequest("POST", "/", strings.NewReader(test.body))
			req.Header.Set(ContentType, test.contentType)
			value, err := DecodeJSON[struct {
				Name string `json:"name"`
			}](httptest.NewRecorder(), req)
			if (err == nil) != test.valid {
				t.Fatalf("valid = %v, error = %v", test.valid, err)
			}
			if test.valid && value.Name != "Alice" {
				t.Fatalf("unexpected decoded value: %+v", value)
			}
		})
	}
}
