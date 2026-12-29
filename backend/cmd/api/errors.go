package main

import (
	"errors"
	"log"
	"net/http"

	"split-wise/internal/group"
	"split-wise/internal/httputil"

	"gorm.io/gorm"
	"gorm.io/gorm/clause"
)

type apiError struct {
	status  int
	message string
	code    string
}

func (e *apiError) Error() string              { return e.message }
func problem(status int, message string) error { return &apiError{status: status, message: message} }

func writeAPIError(res http.ResponseWriter, err error) {
	var specific *apiError
	switch {
	case errors.As(err, &specific):
		httputil.WriteJSON(res, specific.status, struct {
			Error string `json:"error"`
			Code  string `json:"code,omitempty"`
		}{Error: specific.message, Code: specific.code})
	case errors.Is(err, gorm.ErrRecordNotFound):
		httputil.WriteError(res, http.StatusNotFound, "Record not found")
	case errors.Is(err, gorm.ErrDuplicatedKey):
		httputil.WriteError(res, http.StatusConflict, "Record already exists")
	case errors.Is(err, gorm.ErrForeignKeyViolated):
		httputil.WriteError(res, http.StatusNotFound, "Referenced user or group not found")
	default:
		log.Printf("API operation failed: %v", err)
		httputil.WriteError(res, http.StatusInternalServerError, "Internal server error")
	}
}

// All mutations and ledger snapshots serialize on the group row. This prevents
// races between settlement validation, expense writes and membership removal.
func (api *API) groupAction(
	res http.ResponseWriter,
	req *http.Request,
	status int,
	ownerOnly bool,
	action func(*gorm.DB, *group.Group) (any, error),
) {
	result, err := api.withGroup(req, ownerOnly, action)
	if err != nil {
		writeAPIError(res, err)
		return
	}
	if status == http.StatusNoContent {
		res.WriteHeader(status)
		return
	}
	httputil.WriteJSON(res, status, result)
}

// withGroup shares authorization and transaction locking with non-JSON responses.
func (api *API) withGroup(
	req *http.Request,
	ownerOnly bool,
	action func(*gorm.DB, *group.Group) (any, error),
) (any, error) {
	id, err := parseID(req.PathValue("id"))
	if err != nil {
		return nil, problem(http.StatusBadRequest, "Invalid group ID")
	}
	var result any
	err = api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
		var record group.Group
		if err := tx.Clauses(clause.Locking{Strength: "UPDATE"}).First(&record, "id = ?", id).Error; err != nil {
			return err
		}
		var count int64
		if err := tx.Model(&group.GroupMember{}).Where("group_id = ? AND user_id = ?", id,
			currentUser(req)).Count(&count).Error; err != nil {
			return err
		}
		if count == 0 {
			return problem(http.StatusForbidden, "Group membership required")
		}
		if ownerOnly && record.OwnerID != currentUser(req) {
			return problem(http.StatusForbidden, "Only the group owner can perform this action")
		}
		var err error
		result, err = action(tx, &record)
		return err
	})
	return result, err
}
