package main

import (
	"context"
	"errors"
	"net/http"
	"strings"
	"time"

	"split-wise/internal/auth"
	"split-wise/internal/httputil"
	"split-wise/internal/user"

	"gorm.io/gorm"
)

type userContextKey struct{}

func currentUser(req *http.Request) uint {
	id, _ := req.Context().Value(userContextKey{}).(uint)
	return id
}

func (api *API) authenticated(next http.HandlerFunc) http.HandlerFunc {
	return func(res http.ResponseWriter, req *http.Request) {
		parts := strings.Fields(req.Header.Get("Authorization"))
		if len(parts) != 2 || !strings.EqualFold(parts[0], "Bearer") || len(parts[1]) != 43 {
			httputil.WriteError(res, http.StatusUnauthorized, "Valid bearer token required")
			return
		}
		var session auth.Session
		err := api.db.WithContext(req.Context()).
			First(&session, "token_hash = ? AND expires_at > ?", auth.TokenHash(parts[1]), time.Now()).
			Error
		if errors.Is(err, gorm.ErrRecordNotFound) {
			httputil.WriteError(res, http.StatusUnauthorized, "Session expired or invalid")
			return
		}
		if err != nil {
			writeAPIError(res, err)
			return
		}
		next(res, req.WithContext(context.WithValue(req.Context(), userContextKey{}, session.UserID)))
	}
}

// Bound simultaneous password derivations to avoid unbounded CPU consumption.
var passwordSlots = make(chan struct{}, 4)

func passwordWork(next http.HandlerFunc) http.HandlerFunc {
	return func(res http.ResponseWriter, req *http.Request) {
		select {
		case passwordSlots <- struct{}{}:
			defer func() { <-passwordSlots }()
			next(res, req)
		default:
			httputil.WriteError(res, http.StatusTooManyRequests, "Too many authentication requests; try again shortly")
		}
	}
}

func (api *API) loginHandler(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[struct {
		Email    string `json:"email"`
		Password string `json:"password"`
	}](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	if len(input.Password) < 12 || len(input.Password) > 128 {
		httputil.WriteError(res, http.StatusUnauthorized, "Invalid email or password")
		return
	}
	var person user.User
	err = api.db.WithContext(req.Context()).
		Where("lower(email) = ?", strings.ToLower(strings.TrimSpace(input.Email))).
		First(&person).
		Error
	if err != nil && !errors.Is(err, gorm.ErrRecordNotFound) {
		writeAPIError(res, err)
		return
	}
	hash := person.PasswordHash
	if hash == "" {
		hash = "pbkdf2-sha256$600000$AAAAAAAAAAAAAAAAAAAAAA$AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
	}
	valid := auth.CheckPassword(hash, input.Password)
	if !valid || person.PasswordHash == "" {
		httputil.WriteError(res, http.StatusUnauthorized, "Invalid email or password")
		return
	}
	token, err := auth.Token()
	if err != nil {
		writeAPIError(res, err)
		return
	}
	session := auth.Session{
		TokenHash: auth.TokenHash(token),
		UserID:    person.ID,
		ExpiresAt: time.Now().Add(7 * 24 * time.Hour),
	}
	if err := api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
		return tx.Create(&session).Error
	}); err != nil {
		writeAPIError(res, err)
		return
	}
	res.Header().Set("Cache-Control", "no-store")
	httputil.WriteJSON(res, http.StatusOK, struct {
		Token     string    `json:"token"`
		ExpiresAt time.Time `json:"expiresAt"`
		User      user.User `json:"user"`
	}{token, session.ExpiresAt, person})
}

func (api *API) logoutHandler(res http.ResponseWriter, req *http.Request) {
	token := strings.Fields(req.Header.Get("Authorization"))[1]
	if err := api.db.WithContext(req.Context()).Delete(&auth.Session{}, "token_hash = ?",
		auth.TokenHash(token)).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	res.WriteHeader(http.StatusNoContent)
}

func (api *API) meHandler(res http.ResponseWriter, req *http.Request) {
	var person user.User
	if err := api.db.WithContext(req.Context()).First(&person, "id = ?", currentUser(req)).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, person)
}
