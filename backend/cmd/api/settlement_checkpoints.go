package main

import (
	"errors"
	"net/http"
	"net/url"
	"time"

	"split-wise/internal/expense"
	"split-wise/internal/group"
	"split-wise/internal/httputil"

	"gorm.io/gorm"
	"gorm.io/gorm/clause"
)

// The current checkpoint covers an insertion-ordered prefix, never expense dates.
type settlementCheckpoint struct {
	GroupID             uint      `json:"-" gorm:"primaryKey"`
	EventID             uint      `json:"id"`
	ThroughExpenseID    uint      `json:"-"`
	ThroughSettlementID uint      `json:"-"`
	ExpenseCount        int64     `json:"expenseCount"`
	SettledAt           time.Time `json:"settledAt" gorm:"default:clock_timestamp()"`
}

// Called inside the financial write transaction while its group row is locked.
func updateSettlementCheckpoint(tx *gorm.DB, event ledgerEvent) error {
	invalid := tx.Where("group_id = ?", event.GroupID)
	switch event.Kind {
	case "expense_updated", "expense_deleted":
		if err := invalid.Where("through_expense_id >= ?", event.RecordID).
			Delete(&settlementCheckpoint{}).Error; err != nil {
			return err
		}
	case "settlement_undone":
		if err := invalid.Where("through_settlement_id >= ?", event.RecordID).
			Delete(&settlementCheckpoint{}).Error; err != nil {
			return err
		}
	}
	var outstanding int64
	if err := tx.Table("(?) AS balances", groupBalanceRows(tx, event.GroupID)).
		Where("net <> 0").Count(&outstanding).Error; err != nil {
		return err
	}
	if outstanding != 0 {
		return nil
	}
	var checkpoint settlementCheckpoint
	if err := tx.Model(&expense.Expense{}).
		Select("COUNT(*) AS expense_count, COALESCE(MAX(id), 0) AS through_expense_id").
		Where("group_id = ?", event.GroupID).Scan(&checkpoint).Error; err != nil {
		return err
	}
	if checkpoint.ExpenseCount == 0 {
		return tx.Where("group_id = ?", event.GroupID).Delete(&settlementCheckpoint{}).Error
	}
	checkpoint.GroupID = event.GroupID
	checkpoint.EventID = event.ID
	if err := tx.Model(&expense.Settlement{}).Select("COALESCE(MAX(id), 0)").
		Where("group_id = ?", event.GroupID).Scan(&checkpoint.ThroughSettlementID).Error; err != nil {
		return err
	}
	return tx.Clauses(clause.OnConflict{
		Columns: []clause.Column{{Name: "group_id"}},
		DoUpdates: clause.AssignmentColumns([]string{
			"event_id", "through_expense_id", "through_settlement_id", "expense_count", "settled_at",
		}),
	}).Create(&checkpoint).Error
}

type expenseHistoryPage struct {
	Checkpoint *settlementCheckpoint `json:"checkpoint"`
	Expenses   []expense.Expense     `json:"expenses"`
	NextOffset *int                  `json:"nextOffset"`
}

func (api *API) expenseHistoryHandler(res http.ResponseWriter, req *http.Request) {
	limit, offset, err := pagination(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}
	values, err := url.ParseQuery(req.URL.RawQuery)
	section := values.Get("section")
	if section == "" {
		section = "current"
	}
	if err != nil || len(values["section"]) > 1 || len(values["checkpointId"]) > 1 ||
		(section != "current" && section != "settled") {
		httputil.WriteError(res, http.StatusBadRequest, "Choose current or settled expense history")
		return
	}
	var expected uint64
	if values.Has("checkpointId") && values.Get("checkpointId") != "0" {
		expected, err = parseID(values.Get("checkpointId"))
		if err != nil {
			httputil.WriteError(res, http.StatusBadRequest, "Invalid checkpoint")
			return
		}
	}
	if section == "settled" && (!values.Has("checkpointId") || expected == 0) {
		httputil.WriteError(res, http.StatusBadRequest, "Choose a settlement checkpoint")
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		var checkpoint settlementCheckpoint
		err := tx.Where("group_id = ?", g.ID).First(&checkpoint).Error
		if err != nil && !errors.Is(err, gorm.ErrRecordNotFound) {
			return nil, err
		}
		page := expenseHistoryPage{Expenses: []expense.Expense{}}
		if err == nil {
			page.Checkpoint = &checkpoint
		}
		if values.Has("checkpointId") && uint64(checkpoint.EventID) != expected {
			return nil, problem(http.StatusConflict, "Expense history changed. Refresh to continue.")
		}
		query := tx.Where("group_id = ?", g.ID)
		if page.Checkpoint != nil {
			if section == "settled" {
				query = query.Where("id <= ?", checkpoint.ThroughExpenseID)
			} else {
				query = query.Where("id > ?", checkpoint.ThroughExpenseID)
			}
		}
		if err := query.Preload("Shares", func(db *gorm.DB) *gorm.DB { return db.Order("user_id ASC") }).
			Order("id DESC").Limit(limit + 1).Offset(offset).Find(&page.Expenses).Error; err != nil {
			return nil, err
		}
		if len(page.Expenses) > limit {
			next := offset + limit
			page.NextOffset = &next
			page.Expenses = page.Expenses[:limit]
		}
		return page, nil
	})
}
