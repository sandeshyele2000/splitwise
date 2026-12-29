package main

import (
	"math/big"

	"split-wise/internal/avatar"
	"split-wise/internal/group"
	"split-wise/internal/user"

	"gorm.io/gorm"
)

type memberPreview struct {
	UserID uint           `json:"userId"`
	Name   string         `json:"name"`
	Avatar *avatar.Config `json:"avatar,omitempty"`
}

type groupSummary struct {
	group.Group
	Members     []memberPreview `json:"members"`
	MemberCount int             `json:"memberCount"`
	Owed        string          `json:"owed"`
	Receivable  string          `json:"receivable"`
}

// Enrich only authorized, paginated groups. Query count is independent of page size.
func summarizeGroups(tx *gorm.DB, groups []group.Group, viewer uint) ([]groupSummary, error) {
	result := make([]groupSummary, len(groups))
	if len(groups) == 0 {
		return result, nil
	}
	ids := make([]uint, 0, len(groups))
	positions := make(map[uint]int, len(groups))
	for i, g := range groups {
		ids = append(ids, g.ID)
		positions[g.ID] = i
		result[i] = groupSummary{Group: g, Members: []memberPreview{}, Owed: "0", Receivable: "0"}
	}
	var members []group.GroupMember
	if err := tx.Select("group_id", "user_id").Where("group_id IN ?", ids).
		Order("group_id, user_id").Find(&members).Error; err != nil {
		return nil, err
	}
	var previewIDs []uint
	for _, member := range members {
		summary := &result[positions[member.GroupID]]
		summary.MemberCount++
		if len(summary.Members) < 3 {
			summary.Members = append(summary.Members, memberPreview{UserID: member.UserID})
			previewIDs = append(previewIDs, member.UserID)
		}
	}
	var people []user.User
	if len(previewIDs) > 0 {
		if err := tx.Select("id", "name", "avatar").Where("id IN ?", previewIDs).
			Find(&people).Error; err != nil {
			return nil, err
		}
	}
	profiles := make(map[uint]user.User, len(people))
	for _, person := range people {
		profiles[person.ID] = person
	}
	for i := range result {
		for j := range result[i].Members {
			member := &result[i].Members[j]
			member.Name = profiles[member.UserID].Name
			member.Avatar = profiles[member.UserID].Avatar
		}
	}
	nets := make(map[uint]*big.Int, len(groups))
	for _, id := range ids {
		nets[id] = new(big.Int)
	}
	sources := []struct {
		query *gorm.DB
		sign  int64
	}{
		{tx.Table("expenses").Select("group_id, SUM(amount)::text AS amount").
			Where("paid_by = ?", viewer), 1},
		{tx.Table("settlements").Select("group_id, SUM(amount)::text AS amount").
			Where("from_user_id = ?", viewer), 1},
		{tx.Table("settlements").Select("group_id, SUM(amount)::text AS amount").
			Where("to_user_id = ?", viewer), -1},
		{tx.Table("expenses").Select("group_id, SUM(s.amount)::text AS amount").
			Joins("JOIN expense_shares s ON s.expense_id = expenses.id").
			Where("s.user_id = ?", viewer), -1},
	}
	for _, source := range sources {
		var rows []struct {
			GroupID uint
			Amount  string
		}
		if err := source.query.Where("group_id IN ?", ids).Group("group_id").Scan(&rows).Error; err != nil {
			return nil, err
		}
		for _, row := range rows {
			amount, ok := new(big.Int).SetString(row.Amount, 10)
			if !ok {
				return nil, problem(500, "Unable to calculate group balances")
			}
			amount.Mul(amount, big.NewInt(source.sign))
			nets[row.GroupID].Add(nets[row.GroupID], amount)
		}
	}
	for i := range result {
		net := nets[result[i].ID]
		if net.Sign() < 0 {
			result[i].Owed = new(big.Int).Abs(net).String()
		} else {
			result[i].Receivable = net.String()
		}
	}
	return result, nil
}
