package main

import (
	"net/http"
	"split-wise/internal/httputil"
	"split-wise/internal/progression"
)

func (api *API) progressionHandler(res http.ResponseWriter, req *http.Request) {
	summary, err := progression.Read(api.db.WithContext(req.Context()), currentUser(req))
	if err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, summary)
}
