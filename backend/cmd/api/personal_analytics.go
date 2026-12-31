package main

import (
	"database/sql"
	"math/big"
	"net/http"
	"sort"

	"split-wise/internal/group"
	"split-wise/internal/httputil"

	"gorm.io/gorm"
)

type personalCategory struct {
	Category string `json:"category"`
	Amount   string `json:"amount"`
}
type personalDay struct {
	Day          string `json:"day"`
	Amount       string `json:"amount"`
	ExpenseCount int64  `json:"expenseCount"`
}
type personalCategoryDay struct {
	Day            string `json:"day"`
	Category       string `json:"category"`
	CategoryDetail string `json:"categoryDetail"`
	Amount         string `json:"amount"`
}
type currencyAnalytics struct {
	CategorySpendingByDay []personalCategoryDay `json:"categorySpendingByDay"`
	Currency              string                `json:"currency"`
	Groups                int                   `json:"groups"`
	TotalSpent            string                `json:"totalSpent"`
	PeriodSpent           string                `json:"periodSpent"`
	Receivable            string                `json:"receivable"`
	Owed                  string                `json:"owed"`
	SpendingByCategory    []personalCategory    `json:"spendingByCategory"`
	SpendingByDay         []personalDay         `json:"spendingByDay"`
}
type personalAnalytics struct {
	UserID     uint                `json:"userId"`
	From       string              `json:"from"`
	To         string              `json:"to"`
	Currencies []currencyAnalytics `json:"currencies"`
}

func addExact(a, b string) string {
	left, _ := new(big.Int).SetString(a, 10)
	right, _ := new(big.Int).SetString(b, 10)
	return left.Add(left, right).String()
}

func (api *API) personalAnalyticsHandler(res http.ResponseWriter, req *http.Request) {
	query, err := parseAnalyticsQuery(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}
	result := personalAnalytics{
		UserID:     currentUser(req),
		From:       query.from.Format("2006-01-02"),
		To:         query.to.Format("2006-01-02"),
		Currencies: []currencyAnalytics{},
	}
	// A single read snapshot keeps totals, category bars, calendar and balances consistent.
	err = api.db.WithContext(req.Context()).Transaction(func(tx *gorm.DB) error {
		var groups []struct {
			ID       uint
			Currency string
		}
		memberGroups := func() *gorm.DB {
			return tx.Model(&group.GroupMember{}).Select("group_id").Where("user_id = ?", result.UserID)
		}
		if err := tx.Table("groups").Select("id,currency").Where("id IN (?)", memberGroups()).Order("id").
			Scan(&groups).Error; err != nil {
			return err
		}
		summaries := map[string]*currencyAnalytics{}
		net := map[uint]string{}
		for _, g := range groups {
			if summaries[g.Currency] == nil {
				summaries[g.Currency] = &currencyAnalytics{
					Currency:              g.Currency,
					TotalSpent:            "0",
					PeriodSpent:           "0",
					Receivable:            "0",
					Owed:                  "0",
					SpendingByCategory:    []personalCategory{},
					SpendingByDay:         []personalDay{},
					CategorySpendingByDay: []personalCategoryDay{},
				}
			}
			summaries[g.Currency].Groups++
			net[g.ID] = "0"
		}
		// PostgreSQL numeric sums are scanned as decimal strings, never floats or int64 totals.
		aggregates := []struct {
			table, amount, actor string
			sign                 int
		}{
			{"expenses", "amount", "paid_by", 1},
			{"settlements", "amount", "from_user_id", 1},
			{"settlements", "amount", "to_user_id", -1},
		}
		for _, source := range aggregates {
			var rows []struct {
				GroupID uint
				Amount  string
			}
			if err := tx.Table(source.table).Select("group_id,SUM("+source.amount+")::text AS amount").
				Where(source.actor+" = ?", result.UserID).Where("group_id IN (?)", memberGroups()).
				Group("group_id").Scan(&rows).Error; err != nil {
				return err
			}
			for _, row := range rows {
				value := row.Amount
				if source.sign < 0 {
					value = "-" + value
				}
				net[row.GroupID] = addExact(net[row.GroupID], value)
			}
		}
		shares := func() *gorm.DB {
			return tx.Table("expense_shares AS s").
				Joins("JOIN expenses AS e ON e.id=s.expense_id").
				Joins("JOIN groups AS g ON g.id=e.group_id").
				Where("s.user_id = ?", result.UserID).
				Where("g.id IN (?)", memberGroups())
		}
		var allocated []struct {
			GroupID          uint
			Currency, Amount string
		}
		if err := shares().Select("g.id AS group_id,g.currency,SUM(s.amount)::text AS amount").
			Group("g.id,g.currency").Scan(&allocated).Error; err != nil {
			return err
		}
		for _, row := range allocated {
			summaries[row.Currency].TotalSpent = addExact(summaries[row.Currency].TotalSpent, row.Amount)
			net[row.GroupID] = addExact(net[row.GroupID], "-"+row.Amount)
		}
		for _, g := range groups {
			total, _ := new(big.Int).SetString(net[g.ID], 10)
			if total.Sign() > 0 {
				summaries[g.Currency].Receivable = addExact(summaries[g.Currency].Receivable, total.String())
			}
			if total.Sign() < 0 {
				summaries[g.Currency].Owed = addExact(summaries[g.Currency].Owed, total.Abs(total).String())
			}
		}
		var categories []struct{ Currency, Category, Amount string }
		period := func() *gorm.DB {
			return shares().Where("e.expense_date >= ? AND e.expense_date < ?", result.From, result.To)
		}
		if err := period().Select("g.currency,e.category,SUM(s.amount)::text AS amount").
			Group("g.currency,e.category").Order("g.currency,e.category").Scan(&categories).Error; err != nil {
			return err
		}
		for _, row := range categories {
			summary := summaries[row.Currency]
			summary.PeriodSpent = addExact(summary.PeriodSpent, row.Amount)
			summary.SpendingByCategory = append(summary.SpendingByCategory, personalCategory{row.Category, row.Amount})
		}
		var days []struct {
			Currency, Day, Amount string
			ExpenseCount          int64
		}
		if err := period().Select(("g.currency,to_char(e.expense_date,'YYYY-MM-DD') AS day," +
			"SUM(s.amount)::text AS amount,COUNT(*) AS expense_count")).Group("g.currency,e.expense_date").
			Order("g.currency,e.expense_date").Scan(&days).Error; err != nil {
			return err
		}
		for _, row := range days {
			summary := summaries[row.Currency]
			summary.SpendingByDay = append(summary.SpendingByDay, personalDay{row.Day, row.Amount, row.ExpenseCount})
		}
		var categoryDays []struct{ Currency, Day, Category, CategoryDetail, Amount string }
		if err := period().Select("g.currency,to_char(e.expense_date,'YYYY-MM-DD') AS day," +
			"e.category,e.category_detail,SUM(s.amount)::text AS amount").
			Group("g.currency,e.expense_date,e.category,e.category_detail").
			Order("g.currency,e.expense_date,e.category,e.category_detail").Scan(&categoryDays).Error; err != nil {
			return err
		}
		for _, row := range categoryDays {
			summary := summaries[row.Currency]
			summary.CategorySpendingByDay = append(summary.CategorySpendingByDay,
				personalCategoryDay{row.Day, row.Category, row.CategoryDetail, row.Amount})
		}
		for _, summary := range summaries {
			result.Currencies = append(result.Currencies, *summary)
		}
		sort.Slice(
			result.Currencies,
			func(i, j int) bool { return result.Currencies[i].Currency < result.Currencies[j].Currency },
		)
		return nil
	}, &sql.TxOptions{Isolation: sql.LevelRepeatableRead, ReadOnly: true})
	if err != nil {
		writeAPIError(res, err)
		return
	}
	httputil.WriteJSON(res, http.StatusOK, result)
}
