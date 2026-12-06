package httputil

import (
	"encoding/json"
	"errors"
	"io"
	"mime"
	"net/http"
)

var ErrUnsupportedMediaType = errors.New("unsupported media type")

func DecodeJSON[T any](res http.ResponseWriter, req *http.Request) (T, error) {
	var result T

	// Keep accepting omitted Content-Type for existing clients.
	if contentType := req.Header.Get(ContentType); contentType != "" {
		mediaType, _, err := mime.ParseMediaType(contentType)
		if err != nil || mediaType != ContentTypeJSON {
			return result, ErrUnsupportedMediaType
		}
	}

	req.Body = http.MaxBytesReader(res, req.Body, 1<<20)
	defer req.Body.Close()

	decoder := json.NewDecoder(req.Body)
	decoder.DisallowUnknownFields()

	var value *T
	if err := decoder.Decode(&value); err != nil {
		return result, err
	}

	if value == nil {
		return result, errors.New("request body must not be null")
	}

	if err := decoder.Decode(&struct{}{}); err != io.EOF {
		if err == nil {
			return result, errors.New("request must contain a single JSON value")
		}
		return result, err
	}

	return *value, nil
}
