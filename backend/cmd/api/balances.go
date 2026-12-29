package main

import (
	"errors"
	"fmt"
	"math"
	"net/http"
	"net/url"

	"split-wise/internal/expense"
	"split-wise/internal/group"
	"split-wise/internal/httputil"
	"split-wise/internal/progression"

	"gorm.io/gorm"
)

// groupBalanceRows is the shared all-time balance calculation. Keep amounts as
// PostgreSQL numeric so each caller can choose its own output representation.
func groupBalanceRows(tx *gorm.DB, groupID uint) *gorm.DB {
	return tx.Raw(`
SELECT user_id, paid, owed, settled_paid, settled_received,
        paid - owed + settled_paid - settled_received AS net
        FROM (
          SELECT m.user_id,
          COALESCE((SELECT sum(e.amount) FROM expenses e WHERE e.group_id=m.group_id AND
        e.paid_by=m.user_id),0) AS paid,
          COALESCE((SELECT sum(s.amount) FROM expense_shares s JOIN expenses e ON e.id=s.expense_id
        WHERE e.group_id=m.group_id AND s.user_id=m.user_id),0) AS owed,
          COALESCE((SELECT sum(s.amount) FROM settlements s WHERE s.group_id=m.group_id AND
        s.from_user_id=m.user_id),0) AS settled_paid,
          COALESCE((SELECT sum(s.amount) FROM settlements s WHERE s.group_id=m.group_id AND
        s.to_user_id=m.user_id),0) AS settled_received
          FROM group_members m WHERE m.group_id=?
        ) totals ORDER BY user_id ASC
`, groupID)
}

func groupBalances(tx *gorm.DB, groupID uint) ([]expense.Balance, error) {
	records := make([]expense.Balance, 0)
	// Scanning rejects int64 overflow; analytics instead casts numeric to text.
	err := groupBalanceRows(tx, groupID).Scan(&records).Error
	if err != nil {
		return nil, err
	}
	for _, b := range records {
		if b.Net == math.MinInt64 {
			return nil, fmt.Errorf("group balance exceeds supported range")
		}
	}
	return records, nil
}

func (api *API) balancesHandler(res http.ResponseWriter, req *http.Request) {
	values, err := url.ParseQuery(req.URL.RawQuery)
	mode := expense.OptimizationMode(values.Get("optimization"))
	if err != nil ||
		(values.Has("optimization") && (len(values["optimization"]) != 1 ||
			(mode != expense.OptimizationAuto &&
				mode != expense.OptimizationExact &&
				mode != expense.OptimizationGreedy))) {
		httputil.WriteError(res, http.StatusBadRequest, "optimization must be auto, exact, or greedy, specified once")
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		balances, err := groupBalances(tx, g.ID)
		if err != nil {
			return nil, err
		}
		plan, err := expense.OptimizeSuggestions(req.Context(), balances, mode)
		if errors.Is(err, expense.ErrOptimizationLimit) {
			return nil, &apiError{
				status:  http.StatusUnprocessableEntity,
				message: err.Error(),
				code:    "optimization_limit",
			}
		}
		if err != nil {
			return nil, err
		}
		return struct {
			Currency            string                      `json:"currency"`
			Balances            []expense.Balance           `json:"balances"`
			SuggestedPayments   []expense.Payment           `json:"suggestedPayments"`
			PaymentOptimization expense.PaymentOptimization `json:"paymentOptimization"`
		}{g.Currency, balances, plan.Payments, plan.Optimization}, nil
	})
}

func (api *API) createSettlementHandler(res http.ResponseWriter, req *http.Request) {
	input, err := httputil.DecodeJSON[expense.Payment](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return
	}
	if input.Amount <= 0 || input.Amount > expense.MaxAmount || input.FromUserID == 0 || input.ToUserID == 0 ||
		input.FromUserID == input.ToUserID ||
		uint64(input.FromUserID) > 1<<63-1 ||
		uint64(input.ToUserID) > 1<<63-1 {
		httputil.WriteError(res, http.StatusBadRequest, "Provide distinct member IDs and a valid positive amount")
		return
	}
	api.groupAction(res, req, http.StatusCreated, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		if currentUser(req) != input.FromUserID && currentUser(req) != g.OwnerID {
			return nil, problem(http.StatusForbidden, "Only the payer or group owner can record a settlement")
		}
		balances, err := groupBalances(tx, g.ID)
		if err != nil {
			return nil, err
		}
		var from, to int64
		for _, b := range balances {
			if b.UserID == input.FromUserID {
				from = b.Net
			}
			if b.UserID == input.ToUserID {
				to = b.Net
			}
		}
		if from >= 0 || to <= 0 || input.Amount > to || from > -input.Amount {
			return nil, problem(http.StatusConflict, "Settlement exceeds the outstanding debtor or creditor balance")
		}
		record := expense.Settlement{
			GroupID:    g.ID,
			FromUserID: input.FromUserID,
			ToUserID:   input.ToUserID,
			Amount:     input.Amount,
			CreatedBy:  currentUser(req),
		}
		if err := tx.Create(&record).Error; err != nil {
			return nil, err
		}
		if err := progression.Grant(tx, record.CreatedBy, record.ID, "settlement"); err != nil {
			return nil, err
		}
		return &record, appendLedgerEvent(
			tx,
			g.ID,
			currentUser(req),
			record.ID,
			"settlement_created",
			map[uint]int64{record.FromUserID: record.Amount, record.ToUserID: -record.Amount},
		)
	})
}

func (api *API) listSettlementsHandler(res http.ResponseWriter, req *http.Request) {
	limit, offset, err := pagination(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		records := make([]expense.Settlement, 0)
		err := tx.Where("group_id = ?", g.ID).Order("id DESC").Limit(limit).Offset(offset).Find(&records).Error
		return records, err
	})
}

func (api *API) deleteSettlementHandler(res http.ResponseWriter, req *http.Request) {
	id, err := parseID(req.PathValue("settlementID"))
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, "Invalid settlement ID")
		return
	}
	api.groupAction(res, req, http.StatusNoContent, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		var record expense.Settlement
		if err := tx.First(&record, "id = ? AND group_id = ?", id, g.ID).Error; err != nil {
			return nil, err
		}
		if record.CreatedBy != currentUser(req) && g.OwnerID != currentUser(req) {
			return nil, problem(http.StatusForbidden, "Only the recorder or owner can undo a settlement")
		}
		var latest expense.Settlement
		if err := tx.Where("group_id = ?", g.ID).Order("id DESC").First(&latest).Error; err != nil {
			return nil, err
		}
		if record.ID != latest.ID {
			return nil, problem(http.StatusConflict, "Only the latest settlement can be undone")
		}
		if err := progression.Revoke(tx, record.ID, "settlement"); err != nil {
			return nil, err
		}
		if err := tx.Delete(&record).Error; err != nil {
			return nil, err
		}
		return nil, appendLedgerEvent(
			tx,
			g.ID,
			currentUser(req),
			record.ID,
			"settlement_undone",
			map[uint]int64{record.FromUserID: -record.Amount, record.ToUserID: record.Amount},
		)
	})
}
