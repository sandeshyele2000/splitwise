package main

import (
	"net/http"

	"split-wise/internal/httputil"
)

type firstUseResponse struct {
	Completed []string `json:"completed"`
}

func (api *API) firstUseHandler(res http.ResponseWriter, req *http.Request) {
	completed := []string{}
	if err := api.db.WithContext(req.Context()).Table("first_use_progress").
		Where("user_id = ?", currentUser(req)).Order("guide").Pluck("guide", &completed).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, firstUseResponse{completed})
}

func (api *API) completeFirstUseHandler(res http.ResponseWriter, req *http.Request) {
	guide := req.PathValue("guide")
	switch guide {
	case "home-v1", "groups-v1", "ledger-v1":
	default:
		httputil.WriteError(res, http.StatusBadRequest, "Unknown guide")
		return
	}
	if err := api.db.WithContext(req.Context()).Exec(
		"INSERT INTO first_use_progress (user_id, guide) VALUES (?, ?) ON CONFLICT DO NOTHING",
		currentUser(req), guide,
	).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	res.WriteHeader(http.StatusNoContent)
}
