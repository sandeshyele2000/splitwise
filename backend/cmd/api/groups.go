package main

import (
	"database/sql"
	"errors"
	"net/http"
	"strings"
	"time"
	"unicode/utf8"

	"split-wise/internal/avatar"
	"split-wise/internal/expense"
	"split-wise/internal/group"
	"split-wise/internal/httputil"

	"gorm.io/gorm"
)

type createGroupRequest struct {
	FriendIDs []uint `json:"friendIds,omitempty"`
	Name      string `json:"name"`
	Currency  string `json:"currency"`
}
type addGroupMemberRequest struct {
	UserID uint64 `json:"userId"`
}

func validName(name string) bool { return name != "" && utf8.RuneCountInString(name) <= 100 }
func validCurrency(currency string) bool {
	switch currency {
	case "INR", "USD", "EUR", "GBP", "CAD", "AUD", "JPY":
		return true
	}
	return false
}

func (api *API) createGroupHandler(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[createGroupRequest](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	input.Name = strings.TrimSpace(input.Name)
	input.Currency = strings.ToUpper(strings.TrimSpace(input.Currency))
	if input.Currency == "" {
		input.Currency = "INR"
	}
	if !validName(input.Name) || !validCurrency(input.Currency) {
		httputil.WriteError(
			res,
			http.StatusBadRequest,
			"Provide a name of 1 to 100 characters and a supported currency",
		)
		return
	}
	record := group.Group{Name: input.Name, Currency: input.Currency, OwnerID: currentUser(req)}
	err = api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
		if err := validateFriends(tx, currentUser(req), input.FriendIDs); err != nil {
			return err
		}
		if err := tx.Create(&record).Error; err != nil {
			return err
		}
		return addMembers(tx, record.ID, append([]uint{record.OwnerID}, input.FriendIDs...))
	})
	if err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusCreated, record)
}

func (api *API) listGroupsHandler(res http.ResponseWriter, req *http.Request) {
	limit, offset, err := pagination(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}
	var summaries []groupSummary
	err = api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
		records := make([]group.Group, 0)
		membership := tx.Model(&group.GroupMember{}).Select("group_id").Where("user_id = ?", currentUser(req))
		if err := tx.Where("id IN (?)", membership).Order("id ASC").Limit(limit).Offset(offset).
			Find(&records).Error; err != nil {
			return err
		}
		var err error
		summaries, err = summarizeGroups(tx, records, currentUser(req))
		return err
	}, &sql.TxOptions{Isolation: sql.LevelRepeatableRead, ReadOnly: true})
	if err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, summaries)
}

func (api *API) getGroupHandler(res http.ResponseWriter, req *http.Request) {
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		summaries, err := summarizeGroups(tx, []group.Group{*g}, currentUser(req))
		if err != nil {
			return nil, err
		}
		return summaries[0], nil
	})
}

func (api *API) updateGroupHandler(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[struct {
		Name string `json:"name"`
	}](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	input.Name = strings.TrimSpace(input.Name)
	if !validName(input.Name) {
		httputil.WriteError(res, http.StatusBadRequest, "Name must contain 1 to 100 characters")
		return
	}
	api.groupAction(res, req, http.StatusOK, true, func(tx *gorm.DB, g *group.Group) (any, error) {
		g.Name = input.Name
		return g, tx.Model(g).Update("name", input.Name).Error
	})
}

// Member identities are scoped to the authorized group, without exposing email.
type groupMemberProfile struct {
	group.GroupMember
	Name          string         `json:"name"`
	Avatar        *avatar.Config `json:"avatar,omitempty"`
	AvatarVersion int64          `json:"avatarVersion"`
}

func (api *API) getGroupMembersHandler(res http.ResponseWriter, req *http.Request) {
	limit, offset, err := pagination(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		records := make([]group.GroupMember, 0)
		err := tx.Preload("User", func(query *gorm.DB) *gorm.DB {
			return query.Select("id", "name", "avatar", "avatar_version")
		}).Where("group_id = ?", g.ID).Order("user_id ASC").Limit(limit).Offset(offset).Find(&records).Error
		if err != nil {
			return nil, err
		}
		profiles := make([]groupMemberProfile, 0, len(records))
		for _, record := range records {
			profiles = append(
				profiles,
				groupMemberProfile{
					GroupMember:   record,
					Name:          record.User.Name,
					Avatar:        record.User.Avatar,
					AvatarVersion: record.User.AvatarVersion,
				},
			)
		}
		return profiles, nil
	})
}

func (api *API) addGroupMemberHandler(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[addGroupMemberRequest](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	if input.UserID == 0 || input.UserID > 1<<63-1 {
		httputil.WriteError(res, http.StatusBadRequest, "Invalid user ID")
		return
	}
	api.groupAction(res, req, http.StatusCreated, true, func(tx *gorm.DB, g *group.Group) (any, error) {
		var count int64
		if err := tx.Model(&group.GroupMember{}).Where("group_id = ?", g.ID).Count(&count).Error; err != nil {
			return nil, err
		}
		if count >= 100 {
			return nil, problem(http.StatusConflict, "Groups support at most 100 members")
		}
		member := group.GroupMember{GroupID: g.ID, UserID: uint(input.UserID), JoinedAt: time.Now()}
		err := tx.Create(&member).Error
		if errors.Is(err, gorm.ErrDuplicatedKey) {
			return nil, problem(http.StatusConflict, "User is already a group member")
		}
		return member, err
	})
}

func (api *API) removeGroupMemberHandler(res http.ResponseWriter, req *http.Request) {
	userID, err := parseID(req.PathValue("userID"))
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, "Invalid user ID")
		return
	}
	api.groupAction(res, req, http.StatusNoContent, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		if g.OwnerID == uint(userID) {
			return nil, problem(http.StatusConflict, "The owner cannot leave the group")
		}
		if g.OwnerID != currentUser(req) && uint(userID) != currentUser(req) {
			return nil, problem(http.StatusForbidden, "Only the owner or departing member can remove membership")
		}
		var membership group.GroupMember
		if err := tx.First(&membership, "group_id = ? AND user_id = ?", g.ID, userID).Error; err != nil {
			return nil, err
		}
		// Preserve financial history and balance calculations. Former participants remain members.
		var count int64
		if err := tx.Model(&expense.Expense{}).
			Where(("group_id = ? AND (paid_by = ? OR id IN (SELECT expense_id FROM " +
				"expense_shares WHERE user_id = ?))"), g.ID, userID, userID).Count(&count).Error; err != nil {
			return nil, err
		}
		if count > 0 {
			return nil, problem(http.StatusConflict, "Members with expense history cannot be removed")
		}
		if err := tx.Model(&expense.Settlement{}).
			Where("group_id = ? AND (from_user_id = ? OR to_user_id = ?)", g.ID, userID, userID).Count(&count).
			Error; err != nil {
			return nil, err
		}
		if count > 0 {
			return nil, problem(http.StatusConflict, "Members with settlement history cannot be removed")
		}
		return nil, tx.Delete(&membership).Error
	})
}

func (api *API) deleteGroupHandler(res http.ResponseWriter, req *http.Request) {
	api.groupAction(res, req, http.StatusNoContent, true, func(tx *gorm.DB, g *group.Group) (any, error) {
		var count int64
		if err := tx.Model(&expense.Expense{}).Where("group_id = ?", g.ID).Count(&count).Error; err != nil {
			return nil, err
		}
		if count > 0 {
			return nil, problem(http.StatusConflict, "Groups with financial history cannot be deleted")
		}
		if err := tx.Model(&expense.Settlement{}).Where("group_id = ?", g.ID).Count(&count).Error; err != nil {
			return nil, err
		}
		if count > 0 {
			return nil, problem(http.StatusConflict, "Groups with financial history cannot be deleted")
		}
		if err := tx.Where("group_id = ?", g.ID).Delete(&group.GroupMember{}).Error; err != nil {
			return nil, err
		}
		return nil, tx.Delete(g).Error
	})
}
