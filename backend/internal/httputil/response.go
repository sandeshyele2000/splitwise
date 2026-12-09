package httputil

import (
	"encoding/json"
	"log"
	"net/http"
)

const (
	ContentType          = "Content-Type"
	ContentTypeJSON      = "application/json"
	ContentTypeTextPlain = "text/plain; charset=utf-8"
)

func WriteJSON(res http.ResponseWriter, status int, value any) {
	body, err := json.Marshal(value)
	if err != nil {
		log.Printf("Failed to marshal response: %v", err)
		WriteError(res, http.StatusInternalServerError, "Failed to encode response")
		return
	}

	res.Header().Set(ContentType, ContentTypeJSON)
	res.WriteHeader(status)
	if _, err := res.Write(append(body, '\n')); err != nil {
		log.Printf("Failed to write response: %v", err)
	}
}

func WriteError(res http.ResponseWriter, status int, message string) {
	WriteJSON(res, status, struct {
		Error string `json:"error"`
	}{Error: message})
}
