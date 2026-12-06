package main

import (
	"context"
	"fmt"
	"net/http"
	"time"

	"split-wise/internal/httputil"
)

func healthHandler(res http.ResponseWriter, req *http.Request) {
	res.Header().Set(httputil.ContentType, httputil.ContentTypeTextPlain)
	fmt.Fprintln(res, "Server is running")
}

func (api *API) readyHandler(res http.ResponseWriter, req *http.Request) {
	ctx, cancel := context.WithTimeout(req.Context(), 2*time.Second)
	defer cancel()
	pool, err := api.db.DB()
	if err == nil {
		err = pool.PingContext(ctx)
	}
	if err != nil {
		httputil.WriteError(res, http.StatusServiceUnavailable, "Database unavailable")
		return
	}
	httputil.WriteJSON(res, http.StatusOK, map[string]string{"status": "ready"})
}
