package main

import (
	"errors"
	"net/http"
	"strconv"

	"split-wise/internal/httputil"
)

// PostgreSQL BIGINT IDs must fit in a signed 64-bit integer.
func parseID(value string) (uint64, error) {
	id, err := strconv.ParseUint(value, 10, 63)
	if err != nil || id == 0 {
		return 0, errors.New("ID must be a positive integer")
	}
	return id, nil
}

func pagination(req *http.Request) (limit, offset int, err error) {
	limit = 20
	query := req.URL.Query()
	if query.Has("limit") {
		limit, err = strconv.Atoi(query.Get("limit"))
		if err != nil || limit < 1 || limit > 100 {
			return 0, 0, errors.New("limit must be between 1 and 100")
		}
	}
	if query.Has("offset") {
		offset, err = strconv.Atoi(query.Get("offset"))
		if err != nil || offset < 0 {
			return 0, 0, errors.New("offset must be a non-negative integer")
		}
	}
	return limit, offset, nil
}

func writeDecodeError(res http.ResponseWriter, err error) {
	var sizeError *http.MaxBytesError
	if errors.As(err, &sizeError) {
		httputil.WriteError(res, http.StatusRequestEntityTooLarge, "Request body exceeds 1 MiB")
		return
	}
	if errors.Is(err, httputil.ErrUnsupportedMediaType) {
		httputil.WriteError(res, http.StatusUnsupportedMediaType, "Content-Type must be application/json")
		return
	}
	httputil.WriteError(res, http.StatusBadRequest, "Invalid request body")
}
