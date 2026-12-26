package main

import (
	"errors"
	"net/http"
	"strings"

	"split-wise/internal/avatar"
	"split-wise/internal/httputil"
	"split-wise/internal/user"

	"gorm.io/gorm"
	"gorm.io/gorm/clause"
)

var errAvatarConflict = errors.New("Avatar changed on another device. Reopen the editor to load it")

type saveAvatarRequest struct {
	Avatar  avatar.Config `json:"avatar"`
	Version *int64        `json:"version"`
}

func (api *API) saveAvatarHandler(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[saveAvatarRequest](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	if input.Version == nil || *input.Version < 0 || !input.Avatar.Valid() {
		httputil.WriteError(res, http.StatusBadRequest, "A supported avatar and nonnegative version are required")
		return
	}
	input.Avatar.HairColorHex = strings.ToUpper(input.Avatar.HairColorHex)
	var person user.User
	err = api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
		if err := tx.Clauses(clause.Locking{Strength: "UPDATE"}).First(&person, currentUser(req)).Error; err != nil {
			return err
		}
		// A repeated save after an uncertain response is safe and does not bump the revision.
		if person.Avatar != nil && *person.Avatar == input.Avatar {
			return nil
		}
		if person.AvatarVersion != *input.Version {
			return errAvatarConflict
		}
		person.Avatar = &input.Avatar
		person.AvatarVersion++
		return tx.Model(&person).Select("Avatar", "AvatarVersion").Updates(&person).Error
	})
	if errors.Is(err, errAvatarConflict) {
		httputil.WriteError(res, http.StatusConflict, err.Error())
		return
	}
	if err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, person)
}
