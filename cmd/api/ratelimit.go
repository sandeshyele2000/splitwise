package main

import (
	"net"
	"net/http"
	"sync"
	"time"

	"split-wise/internal/httputil"
)

// Limit expensive public authentication attempts by socket peer, without trusting
// spoofable forwarding headers. Multi-instance deployments need a shared limiter.
func authRateLimit(next http.Handler) http.Handler {
	type window struct {
		count int
		until time.Time
	}
	var mu sync.Mutex
	peers := make(map[string]window)
	return http.HandlerFunc(func(res http.ResponseWriter, req *http.Request) {
		if req.Method != "POST" || (req.URL.Path != "/api/auth/login" && req.URL.Path != "/api/auth/register" && req.URL.Path != "/api/users") {
			next.ServeHTTP(res, req)
			return
		}
		peer, _, err := net.SplitHostPort(req.RemoteAddr)
		if err != nil {
			peer = req.RemoteAddr
		}
		now := time.Now()
		mu.Lock()
		for ip, w := range peers {
			if !now.Before(w.until) {
				delete(peers, ip)
			}
		}
		w, exists := peers[peer]
		allowed := true
		if !exists {
			if len(peers) >= 4096 {
				allowed = false
			} else {
				w.until = now.Add(time.Minute)
			}
		}
		if w.count >= 10 {
			allowed = false
		}
		if allowed {
			w.count++
			peers[peer] = w
		}
		mu.Unlock()
		if !allowed {
			res.Header().Set("Retry-After", "60")
			httputil.WriteError(res, http.StatusTooManyRequests, "Too many authentication attempts; retry in one minute")
			return
		}
		next.ServeHTTP(res, req)
	})
}
