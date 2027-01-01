package main

import (
	"context"
	"errors"
	"net/http"
	"strings"
	"time"

	"split-wise/internal/auth"
	"split-wise/internal/avatar"
	"split-wise/internal/group"
	"split-wise/internal/httputil"
	"split-wise/internal/invitation"
	"split-wise/internal/user"

	"gorm.io/gorm"
	"gorm.io/gorm/clause"
)

type publicProfile struct {
	ID        uint           `json:"id"`
	Name      string         `json:"name"`
	Avatar    *avatar.Config `json:"avatar,omitempty"`
	CreatedAt time.Time      `json:"createdAt"`
	IsFriend  bool           `json:"isFriend"`
}
type sharedProfileGroup struct {
	ID       uint   `json:"id"`
	Name     string `json:"name"`
	Currency string `json:"currency"`
}
type publicProfileDetails struct {
	publicProfile
	SharedGroups     []sharedProfileGroup `json:"sharedGroups"`
	SharedGroupsMore bool                 `json:"sharedGroupsMore"`
}
type invitePreview struct {
	OwnInvite     bool      `json:"ownInvite"`
	Kind          string    `json:"kind"`
	Name          string    `json:"name"`
	GroupID       *uint     `json:"groupId,omitempty"`
	Currency      string    `json:"currency,omitempty"`
	MemberCount   int64     `json:"memberCount"`
	ExpiresAt     time.Time `json:"expiresAt"`
	AlreadyMember bool      `json:"alreadyMember"`
}

type inviteToken struct {
	Token string `json:"token"`
}

// Owner/group locks use the same order for issuance, revocation and acceptance.
func (api *API) manageInvite(res http.ResponseWriter, req *http.Request) {
	action := func(tx *gorm.DB, g *group.Group) (any, error) {
		query := tx.Where("owner_id = ? AND kind = ? AND revoked_at IS NULL", currentUser(req), "friend")
		kind := "friend"
		var groupID *uint
		if g != nil {
			kind = "group"
			groupID = &g.ID
			query = tx.Where("group_id = ? AND kind = ? AND revoked_at IS NULL", g.ID, kind)
		}
		var existing invitation.Invitation
		err := query.First(&existing).Error
		if err != nil && !errors.Is(err, gorm.ErrRecordNotFound) {
			return nil, err
		}
		if req.Method == http.MethodGet {
			if err != nil || !existing.ExpiresAt.After(time.Now()) {
				return nil, problem(http.StatusNotFound, "No active invitation")
			}
			return existing, nil
		}
		if err == nil {
			if err := tx.Model(&existing).Update("revoked_at", time.Now()).Error; err != nil {
				return nil, err
			}
		}
		if req.Method == http.MethodDelete {
			return nil, nil
		}
		token, err := auth.Token()
		hash := auth.TokenHash(token)
		if err != nil {
			return nil, err
		}
		record := invitation.Invitation{
			OwnerID:   currentUser(req),
			GroupID:   groupID,
			Kind:      kind,
			TokenHash: hash,
			ExpiresAt: time.Now().Add(7 * 24 * time.Hour),
		}
		if err := tx.Create(&record).Error; err != nil {
			return nil, err
		}
		return struct {
			invitation.Invitation
			Token string `json:"token"`
		}{record, token}, nil
	}
	var result any
	var err error
	if req.PathValue("id") != "" {
		result, err = api.withGroup(req, true, action)
	} else {
		err = api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
			var owner user.User
			if err := tx.Clauses(clause.Locking{Strength: "UPDATE"}).Select("id").First(&owner,
				currentUser(req)).Error; err != nil {
				return err
			}
			result, err = action(tx, nil)
			return err
		})
	}
	if err != nil {
		writeAPIError(res, err)
		return
	}
	if req.Method == http.MethodDelete {
		res.WriteHeader(http.StatusNoContent)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, result)
}

func readInvite(tx *gorm.DB, token string) (invitation.Invitation, error) {
	var invite invitation.Invitation
	if len(token) != 43 {
		return invite, problem(http.StatusNotFound, "Invitation unavailable")
	}
	err := tx.Where("token_hash = ?", auth.TokenHash(token)).First(&invite).Error
	if err != nil {
		return invite, err
	}
	if invite.RevokedAt != nil || !invite.ExpiresAt.After(time.Now()) {
		return invite, problem(http.StatusGone, "Invitation expired or revoked")
	}
	return invite, nil
}

// Public previews remain usable before sign-in; a valid current session adds only
// relationship flags, never a directory of group members or personal balances.
func (api *API) optionalInviteSession(next http.HandlerFunc) http.HandlerFunc {
	return func(res http.ResponseWriter, req *http.Request) {
		parts := strings.Fields(req.Header.Get("Authorization"))
		if len(parts) == 2 && strings.EqualFold(parts[0], "Bearer") && len(parts[1]) == 43 {
			var session auth.Session
			err := api.db.WithContext(req.Context()).
				Where("token_hash = ? AND expires_at > ?", auth.TokenHash(parts[1]), time.Now()).
				First(&session).
				Error
			if err != nil && !errors.Is(err, gorm.ErrRecordNotFound) {
				writeAPIError(res, err)
				return
			}
			if err == nil {
				req = req.WithContext(context.WithValue(req.Context(), userContextKey{}, session.UserID))
			}
		}
		next(res, req)
	}
}

func (api *API) previewInvite(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[inviteToken](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	preview, err := api.invitePreview(req, input.Token)
	if err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, preview)
}
func (api *API) invitePreview(req *http.Request, token string) (invitePreview, error) {
	tx := api.db.WithContext(req.Context())
	invite, err := readInvite(tx, token)
	if err != nil {
		return invitePreview{}, err
	}
	result := invitePreview{Kind: invite.Kind, GroupID: invite.GroupID, ExpiresAt: invite.ExpiresAt}
	if invite.GroupID != nil {
		var g group.Group
		if err := tx.First(&g, *invite.GroupID).Error; err != nil {
			return result, err
		}
		result.Name = g.Name
		result.Currency = g.Currency
		err = tx.Model(&group.GroupMember{}).Where("group_id = ?", g.ID).Count(&result.MemberCount).Error
	} else {
		var owner user.User
		err = tx.Select("id", "name").First(&owner, invite.OwnerID).Error
		result.Name = owner.Name
	}
	if err != nil {
		return result, err
	}
	result.OwnInvite = invite.OwnerID == currentUser(req)
	if currentUser(req) != 0 {
		var count int64
		if invite.GroupID != nil {
			err = tx.Model(&group.GroupMember{}).
				Where("group_id = ? AND user_id = ?", *invite.GroupID, currentUser(req)).
				Count(&count).
				Error
		} else {
			low, high := orderedUsers(invite.OwnerID, currentUser(req))
			err = tx.Model(&invitation.Friendship{}).Where("user_low = ? AND user_high = ?", low, high).
				Count(&count).Error
		}
		result.AlreadyMember = count > 0
	}
	return result, err
}
func (api *API) acceptInvite(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[inviteToken](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	var result invitePreview
	err = api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
		record, err := readInvite(tx, input.Token)
		if err != nil {
			return err
		}
		if record.GroupID != nil {
			var g group.Group
			if err := tx.Clauses(clause.Locking{Strength: "UPDATE"}).First(&g, *record.GroupID).Error; err != nil {
				return err
			}
			// Reread after acquiring the lock shared with revoke and all group mutations.
			if _, err := readInvite(tx, input.Token); err != nil {
				return err
			}
			if err := addMembers(tx, g.ID, []uint{currentUser(req)}); err != nil {
				return err
			}
			result = invitePreview{
				Kind:          "group",
				GroupID:       &g.ID,
				Name:          g.Name,
				AlreadyMember: true,
				ExpiresAt:     record.ExpiresAt,
			}
		} else {
			ids := []uint{record.OwnerID, currentUser(req)}
			var owners []user.User
			if err := tx.Clauses(clause.Locking{Strength: "UPDATE"}).Select("id").Where("id IN ?", ids).
				Order("id").Find(&owners).Error; err != nil {
				return err
			}
			if _, err := readInvite(tx, input.Token); err != nil {
				return err
			}
			if record.OwnerID == currentUser(req) {
				return problem(http.StatusConflict, "This is your own friend invitation")
			}
			low, high := orderedUsers(record.OwnerID, currentUser(req))
			if err := tx.Clauses(clause.OnConflict{DoNothing: true}).
				Create(&invitation.Friendship{UserLow: low, UserHigh: high}).Error; err != nil {
				return err
			}
			result = invitePreview{Kind: "friend", Name: "Friend added", AlreadyMember: true,
				ExpiresAt: record.ExpiresAt}
		}
		return nil
	})
	if err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, result)
}
func orderedUsers(a, b uint) (uint, uint) {
	if a > b {
		return b, a
	}
	return a, b
}

// Call only while holding the group lock (or while creating an uncommitted group).
func addMembers(tx *gorm.DB, groupID uint, ids []uint) error {
	var existing []group.GroupMember
	if err := tx.Where("group_id = ?", groupID).Find(&existing).Error; err != nil {
		return err
	}
	present := make(map[uint]bool, len(existing))
	for _, m := range existing {
		present[m.UserID] = true
	}
	var additions []group.GroupMember
	for _, id := range ids {
		if !present[id] {
			additions = append(additions, group.GroupMember{GroupID: groupID, UserID: id, JoinedAt: time.Now()})
			present[id] = true
		}
	}
	if len(present) > 100 {
		return problem(http.StatusConflict, "Groups support at most 100 members")
	}
	if len(additions) == 0 {
		return nil
	}
	return tx.Create(&additions).Error
}
func validateFriends(tx *gorm.DB, viewer uint, ids []uint) error {
	for _, id := range ids {
		if id == 0 || uint64(id) > 1<<63-1 {
			return problem(http.StatusBadRequest, "Invalid friend ID")
		}
	}
	if len(ids) > 99 {
		return problem(http.StatusBadRequest, "Select at most 99 friends")
	}
	if len(ids) == 0 {
		return nil
	}
	var relations []invitation.Friendship
	if err := tx.Where("(user_low = ? AND user_high IN ?) OR (user_high = ? AND user_low IN ?)",
		viewer, ids, viewer, ids).Find(&relations).Error; err != nil {
		return err
	}
	valid := map[uint]bool{}
	for _, f := range relations {
		valid[f.UserLow] = true
		valid[f.UserHigh] = true
	}
	for _, id := range ids {
		if id == viewer || !valid[id] {
			return problem(http.StatusForbidden, "Only your friends can be selected")
		}
	}
	return nil
}
func (api *API) addFriendsToGroup(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[struct {
		UserIDs []uint `json:"userIds"`
	}](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	api.groupAction(res, req, http.StatusNoContent, true, func(tx *gorm.DB, g *group.Group) (any, error) {
		if err := validateFriends(tx, currentUser(req), input.UserIDs); err != nil {
			return nil, err
		}
		return nil, addMembers(tx, g.ID, input.UserIDs)
	})
}
func (api *API) listFriends(res http.ResponseWriter, req *http.Request) {
	limit, offset, err := pagination(req)
	if err != nil {
		writeAPIError(res, problem(400, err.Error()))
		return
	}
	var people []user.User
	err = api.db.WithContext(req.Context()).Select("id", "name", "avatar", "created_at").Where("id IN (?) OR id IN (?)",
		api.db.Model(&invitation.Friendship{}).Select("user_low").Where("user_high = ?", currentUser(req)),
		api.db.Model(&invitation.Friendship{}).
			Select("user_high").
			Where("user_low = ?", currentUser(req)),
	).
		Order("id").Limit(limit).Offset(offset).Find(&people).Error
	if err != nil {
		writeAPIError(res, err)
		return
	}
	profiles := make([]publicProfile, 0, len(people))
	for _, p := range people {
		profiles = append(profiles, publicProfile{p.ID, p.Name, p.Avatar, p.CreatedAt, true})
	}
	httputil.WriteJSON(res, 200, profiles)
}
func (api *API) getPublicProfile(res http.ResponseWriter, req *http.Request) {
	id, err := parseID(req.PathValue("id"))
	if err != nil {
		writeAPIError(res, problem(400, "Invalid user ID"))
		return
	}
	tx := api.db.WithContext(req.Context())
	low, high := orderedUsers(uint(id), currentUser(req))
	var friends, shared int64
	if err := tx.Model(&invitation.Friendship{}).Where("user_low = ? AND user_high = ?", low, high).
		Count(&friends).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	if uint(id) != currentUser(req) && friends == 0 {
		if err := tx.Model(&group.GroupMember{}).Where("user_id = ? AND group_id IN (?)", id,
			tx.Model(&group.GroupMember{}).Select("group_id").Where("user_id = ?", currentUser(req))).
			Count(&shared).Error; err != nil {
			writeAPIError(res, err)
			return
		}
		if shared == 0 {
			writeAPIError(res, problem(403, "Friendship or shared group required"))
			return
		}
	}
	var p user.User
	if err := tx.Select("id", "name", "avatar", "created_at").First(&p, id).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	// Return only the intersection of current memberships. Never expose either user's private groups.
	groups := make([]sharedProfileGroup, 0)
	mine := tx.Model(&group.GroupMember{}).Select("group_id").Where("user_id = ?", currentUser(req))
	theirs := tx.Model(&group.GroupMember{}).Select("group_id").Where("user_id = ?", id)
	if err := tx.Model(&group.Group{}).Select("id", "name", "currency").
		Where("id IN (?) AND id IN (?)", mine, theirs).Order("id ASC").Limit(101).Find(&groups).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	more := len(groups) > 100
	if more {
		groups = groups[:100]
	}
	httputil.WriteJSON(res, 200, publicProfileDetails{
		publicProfile: publicProfile{p.ID, p.Name, p.Avatar, p.CreatedAt, friends > 0},
		SharedGroups:  groups, SharedGroupsMore: more,
	})
}
