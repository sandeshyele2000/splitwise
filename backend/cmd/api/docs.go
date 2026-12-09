package main

import (
	"net/http"

	"split-wise/internal/apidocs"
)

func (api *API) registerDocumentationRoutes(mux *http.ServeMux) {
	mux.HandleFunc("GET /docs", func(res http.ResponseWriter, req *http.Request) {
		// Keep this relative: an absolute /docs/ redirect loses proxy prefixes.
		res.Header().Set("Location", "docs/")
		res.WriteHeader(http.StatusTemporaryRedirect)
	})
	mux.Handle("GET /docs/", http.StripPrefix("/docs", apidocs.Handler()))
}
