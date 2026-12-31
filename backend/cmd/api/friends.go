package main

import (
	"net/http"

	"split-wise/internal/invitation"
)

// addFriend allows shared-group members to connect without exchanging an invite.
func (api *API) addFriend(res http.ResponseWriter, req *http.Request) {
	id, err := parseID(req.PathValue("id"))
	if err != nil || uint(id) == currentUser(req) {
		writeAPIError(res, problem(http.StatusBadRequest, "Invalid friend ID"))
		return
	}
	low, high := orderedUsers(uint(id), currentUser(req))
	tx := api.db.WithContext(req.Context())
	// Check membership in the insertion itself so revoked access cannot authorize a later write.
	result := tx.Exec(`INSERT INTO friendships (user_low, user_high)
		SELECT ?, ? WHERE EXISTS (
			SELECT 1 FROM group_members a JOIN group_members b ON a.group_id = b.group_id
			WHERE a.user_id = ? AND b.user_id = ?
		) ON CONFLICT DO NOTHING`, low, high, currentUser(req), id)
	if result.Error != nil {
		writeAPIError(res, result.Error)
		return
	}
	if result.RowsAffected == 0 {
		var count int64
		if err := tx.Model(&invitation.Friendship{}).
			Where("user_low = ? AND user_high = ?", low, high).Count(&count).Error; err != nil {
			writeAPIError(res, err)
			return
		}
		if count == 0 {
			writeAPIError(res, problem(http.StatusForbidden, "Shared group required"))
			return
		}
	}
	res.WriteHeader(http.StatusNoContent)
}

// removeFriend only changes the authenticated user's mutual friendship, never group membership.
func (api *API) removeFriend(res http.ResponseWriter, req *http.Request) {
	id, err := parseID(req.PathValue("id"))
	if err != nil || uint(id) == currentUser(req) {
		writeAPIError(res, problem(http.StatusBadRequest, "Invalid friend ID"))
		return
	}
	low, high := orderedUsers(uint(id), currentUser(req))
	if err := api.db.WithContext(req.Context()).Where("user_low = ? AND user_high = ?", low, high).
		Delete(&invitation.Friendship{}).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	res.WriteHeader(http.StatusNoContent)
}
