package main

import (
	"bytes"
	"fmt"
	"image"
	"image/png"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestPhotoRejectsUnsupportedContent(t *testing.T) {
	req := httptest.NewRequest("PUT", "/", strings.NewReader("<svg></svg>"))
	req.SetPathValue("photoID", "00000000-0000-4000-8000-000000000000")
	res := httptest.NewRecorder()
	(&API{}).uploadExpensePhoto(res, req)
	assertResponse(t, res, 400)
}

func TestExpenseNotesAndPhotos(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "Photo owner")
	_, outsider := fixtureUser(t, api, "Outsider")
	g := fixtureGroup(t, api, token)
	id := "00000000-0000-4000-8000-000000000000"
	path := fmt.Sprintf("/api/groups/%d/photos/%s", g.ID, id)
	var photo bytes.Buffer
	if err := png.Encode(&photo, image.NewRGBA(image.Rect(0, 0, 2, 2))); err != nil {
		t.Fatal(err)
	}
	upload := func(token string) *httptest.ResponseRecorder {
		req := httptest.NewRequest("PUT", path, bytes.NewReader(photo.Bytes()))
		req.Header.Set("Authorization", "Bearer "+token)
		res := httptest.NewRecorder()
		api.routes().ServeHTTP(res, req)
		return res
	}
	assertResponse(t, upload(outsider), 403)
	assertResponse(t, upload(token), 200)
	assertResponse(t, upload(token), 200)
	for _, auth := range []string{token, outsider} {
		req := httptest.NewRequest("GET", path, nil)
		req.Header.Set("Authorization", "Bearer "+auth)
		result := httptest.NewRecorder()
		api.routes().ServeHTTP(result, req)
		if auth == token {
			if result.Code != 200 {
				t.Fatalf("photo status = %d", result.Code)
			}
			if !bytes.Equal(result.Body.Bytes(), photo.Bytes()) {
				t.Fatal("photo bytes changed")
			}
		} else {
			assertResponse(t, result, 403)
		}
	}
	body := fmt.Sprintf(`{"description":"Receipt","paidBy":%d,"amount":100,"splitType":"equal",
        "participants":[{"userId":%d}],"notes":"Dinner notes","photos":["%s"]}`, owner.ID, owner.ID, id)
	res := keyedExpenseRequest(api, token, fmt.Sprintf("/api/groups/%d/expenses", g.ID), body, "photo-test")
	assertResponse(t, res, 201)
	if !strings.Contains(res.Body.String(), "Dinner notes") || !strings.Contains(res.Body.String(), id) {
		t.Fatal("missing notes or photo")
	}
}
