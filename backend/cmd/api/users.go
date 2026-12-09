package main

import (
	"errors"
	"log"
	"net/http"
	"net/mail"
	"strings"
	"unicode/utf8"

	"split-wise/internal/auth"
	"split-wise/internal/httputil"
	"split-wise/internal/user"

	"gorm.io/gorm"
)

type createUserRequest struct {
	Password string `json:"password"`
	Name     string `json:"name"`
	Email    string `json:"email"`
}

func (api *API) getUserByIDHandler(res http.ResponseWriter, req *http.Request) {
	id, err := parseID(req.PathValue("id"))
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, "Invalid user ID")
		return
	}

	var record user.User
	if err := api.db.WithContext(req.Context()).First(&record, "id = ?", id).Error; err != nil {
		if errors.Is(err, gorm.ErrRecordNotFound) {
			httputil.WriteError(res, http.StatusNotFound, "User not found")
			return
		}
		log.Printf("Failed to fetch user: %v", err)
		httputil.WriteError(res, http.StatusInternalServerError, "Failed to fetch user")
		return
	}

	httputil.WriteJSON(res, http.StatusOK, record)
}

func (api *API) getAllUsersHandler(res http.ResponseWriter, req *http.Request) {
	limit, offset, err := pagination(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}

	users := make([]user.User, 0)
	if err := api.db.WithContext(req.Context()).Order("id ASC").Limit(limit).Offset(offset).Find(&users).Error; err != nil {
		log.Printf("Failed to fetch users: %v", err)
		httputil.WriteError(res, http.StatusInternalServerError, "Failed to fetch users")
		return
	}

	httputil.WriteJSON(res, http.StatusOK, users)
}

func (api *API) createUserHandler(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[createUserRequest](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}

	input.Name = strings.TrimSpace(input.Name)
	input.Email = strings.ToLower(strings.TrimSpace(input.Email))
	if input.Name == "" || input.Email == "" {
		httputil.WriteError(res, http.StatusBadRequest, "Name and email are required")
		return
	}
	if utf8.RuneCountInString(input.Name) > 100 || utf8.RuneCountInString(input.Email) > 255 {
		httputil.WriteError(res, http.StatusBadRequest, "Name must be at most 100 characters and email at most 255 characters")
		return
	}
	address, err := mail.ParseAddress(input.Email)
	if err != nil || address.Address != input.Email {
		httputil.WriteError(res, http.StatusBadRequest, "Invalid email address")
		return
	}

	if len(input.Password) < 12 || len(input.Password) > 128 {
		httputil.WriteError(res, http.StatusBadRequest, "Password must contain 12 to 128 bytes")
		return
	}
	hash, err := auth.HashPassword(input.Password)
	if err != nil {
		writeAPIError(res, err)
		return
	}
	record := user.User{Name: input.Name, Email: input.Email, PasswordHash: hash}
	if err := api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
		return tx.Create(&record).Error
	}); err != nil {
		if errors.Is(err, gorm.ErrDuplicatedKey) {
			httputil.WriteError(res, http.StatusConflict, "Email already exists")
			return
		}
		log.Printf("Failed to create user: %v", err)
		httputil.WriteError(res, http.StatusInternalServerError, "Could not create user")
		return
	}

	httputil.WriteJSON(res, http.StatusCreated, record)
}
