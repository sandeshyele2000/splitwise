package main

import (
	"net/http"
	"strconv"
	"time"

	"split-wise/internal/expense"
	"split-wise/internal/group"
	"split-wise/internal/httputil"

	"gorm.io/gorm"
)

type budgetRequest struct {
	Category string       `json:"category"`
	From     expense.Date `json:"from"`
	To       expense.Date `json:"to"`
	Amount   int64        `json:"amount"`
}

type budget struct {
	ID       uint         `json:"id"`
	GroupID  uint         `json:"groupId"`
	Category string       `json:"category"`
	FromDate expense.Date `json:"from"          gorm:"type:date"`
	ToDate   expense.Date `json:"to"            gorm:"type:date"`
	Amount   int64        `json:"amount,string"`
	Version  int64        `json:"version"`
}

type budgetProgress struct {
	budget
	Currency           string `json:"currency"`
	Spent              string `json:"spent"`
	Remaining          string `json:"remaining"`
	UtilizationPercent string `json:"utilizationPercent"`
}

func decodeBudget(res http.ResponseWriter, req *http.Request) (budgetRequest, bool) {
	input, err := httputil.DecodeJSON[budgetRequest](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return input, false
	}
	if input.Category == "" {
		input.Category = "all"
	}
	from, fromErr := time.Parse(time.DateOnly, string(input.From))
	to, toErr := time.Parse(time.DateOnly, string(input.To))
	if (input.Category != "all" && !expense.ValidCategory(input.Category)) || fromErr != nil || toErr != nil ||
		!to.After(from) ||
		to.After(from.AddDate(0, 0, 366)) ||
		input.Amount <= 0 ||
		input.Amount > expense.MaxAmount {
		httputil.WriteError(
			res,
			http.StatusBadRequest,
			("Provide a valid category, a date range of 1–366 days, and a " +
				"positive budget amount within the expense limit"),
		)
		return input, false
	}
	return input, true
}

func readBudgetProgress(tx *gorm.DB, g *group.Group, b budget) (budgetProgress, error) {
	result := budgetProgress{budget: b, Currency: g.Currency}
	db := tx.Table("expenses").
		Where("group_id = ? AND expense_date >= ? AND expense_date < ?", g.ID, b.FromDate, b.ToDate)
	if b.Category != "all" {
		db = db.Where("category = ?", b.Category)
	}
	var total struct{ Spent, Remaining, UtilizationPercent string }
	err := db.Select(`COALESCE(sum(amount),0)::text AS spent,
        (?::numeric - COALESCE(sum(amount),0))::text AS remaining,
        round(COALESCE(sum(amount),0) * 100 / ?::numeric, 2)::text AS utilization_percent`,
		b.Amount, b.Amount).Scan(&total).Error
	result.Spent, result.Remaining, result.UtilizationPercent = total.Spent, total.Remaining, total.UtilizationPercent
	return result, err
}

func (api *API) createBudgetHandler(res http.ResponseWriter, req *http.Request) {
	input, ok := decodeBudget(res, req)
	if !ok {
		return
	}
	api.groupAction(res, req, http.StatusCreated, true, func(tx *gorm.DB, g *group.Group) (any, error) {
		b := budget{
			GroupID:  g.ID,
			Category: input.Category,
			FromDate: input.From,
			ToDate:   input.To,
			Amount:   input.Amount,
			Version:  1,
		}
		if err := tx.Create(&b).Error; err != nil {
			return nil, err
		}
		return readBudgetProgress(tx, g, b)
	})
}

func (api *API) listBudgetsHandler(res http.ResponseWriter, req *http.Request) {
	limit, offset, err := pagination(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		var budgets []budget
		if err := tx.Where("group_id = ?", g.ID).Order("id DESC").Limit(limit).Offset(offset).
			Find(&budgets).Error; err != nil {
			return nil, err
		}
		result := make([]budgetProgress, 0, len(budgets))
		for _, b := range budgets {
			progress, err := readBudgetProgress(tx, g, b)
			if err != nil {
				return nil, err
			}
			result = append(result, progress)
		}
		return result, nil
	})
}

func loadBudget(tx *gorm.DB, req *http.Request, g *group.Group) (budget, error) {
	var b budget
	id, err := parseID(req.PathValue("budgetID"))
	if err != nil {
		return b, problem(http.StatusBadRequest, "Invalid budget ID")
	}
	err = tx.First(&b, "id = ? AND group_id = ?", id, g.ID).Error
	return b, err
}

func checkBudgetVersion(req *http.Request, b budget) error {
	values := req.Header.Values("Budget-Version")
	if len(values) != 1 {
		return problem(http.StatusBadRequest, "Provide one Budget-Version header")
	}
	version, err := strconv.ParseInt(values[0], 10, 64)
	if err != nil || version <= 0 {
		return problem(http.StatusBadRequest, "Budget-Version must be a positive integer")
	}
	if version != b.Version {
		return &apiError{
			status:  http.StatusConflict,
			message: "This budget has changed; reload it before retrying",
			code:    "budget_version_conflict",
		}
	}
	return nil
}

func (api *API) getBudgetHandler(res http.ResponseWriter, req *http.Request) {
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		b, err := loadBudget(tx, req, g)
		if err != nil {
			return nil, err
		}
		return readBudgetProgress(tx, g, b)
	})
}

func (api *API) updateBudgetHandler(res http.ResponseWriter, req *http.Request) {
	input, ok := decodeBudget(res, req)
	if !ok {
		return
	}
	api.groupAction(res, req, http.StatusOK, true, func(tx *gorm.DB, g *group.Group) (any, error) {
		b, err := loadBudget(tx, req, g)
		if err != nil {
			return nil, err
		}
		if err := checkBudgetVersion(req, b); err != nil {
			return nil, err
		}
		b.Category, b.FromDate, b.ToDate, b.Amount = input.Category, input.From, input.To, input.Amount
		b.Version++
		if err := tx.Save(&b).Error; err != nil {
			return nil, err
		}
		return readBudgetProgress(tx, g, b)
	})
}

func (api *API) deleteBudgetHandler(res http.ResponseWriter, req *http.Request) {
	api.groupAction(res, req, http.StatusNoContent, true, func(tx *gorm.DB, g *group.Group) (any, error) {
		b, err := loadBudget(tx, req, g)
		if err != nil {
			return nil, err
		}
		if err := checkBudgetVersion(req, b); err != nil {
			return nil, err
		}
		return nil, tx.Delete(&b).Error
	})
}
