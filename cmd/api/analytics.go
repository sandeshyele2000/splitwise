package main

import (
	"errors"
	"net/http"
	"net/url"
	"time"

	"split-wise/internal/expense"
	"split-wise/internal/group"

	"gorm.io/gorm"
)

type analyticsQuery struct {
	from, to time.Time
	interval string
}

type spendingPeriod struct {
	PeriodStart string `json:"periodStart"`
	PeriodEnd   string `json:"periodEnd"`
	Amount      string `json:"amount"`
}

type categorySpending struct {
	Category expense.Category `json:"category"`
	Amount   string           `json:"amount"`
}

type memberSpending struct {
	UserID uint   `json:"userId"`
	Paid   string `json:"paid"`
	Share  string `json:"share"`
}

type groupAnalytics struct {
	GroupID            uint               `json:"groupId"`
	Currency           string             `json:"currency"`
	From               string             `json:"from"`
	To                 string             `json:"to"`
	Interval           string             `json:"interval"`
	ExpenseCount       int64              `json:"expenseCount"`
	TotalSpent         string             `json:"totalSpent"`
	SpendingOverTime   []spendingPeriod   `json:"spendingOverTime"`
	SpendingByCategory []categorySpending `json:"spendingByCategory"`
	SpendingByMember   []memberSpending   `json:"spendingByMember"`
}

func parseAnalyticsQuery(req *http.Request) (analyticsQuery, error) {
	var query analyticsQuery
	values, err := url.ParseQuery(req.URL.RawQuery)
	if err != nil {
		return query, err
	}
	for key, entries := range values {
		if (key != "from" && key != "to" && key != "interval") || len(entries) != 1 {
			return query, errors.New("provide only from, to, and interval, once each")
		}
	}
	for _, key := range []string{"from", "to"} {
		if _, err := expense.ParseDate(values.Get(key)); err != nil {
			return query, errors.New("from and to must be valid YYYY-MM-DD dates")
		}
	}
	query.from, _ = time.Parse(time.DateOnly, values.Get("from"))
	query.to, _ = time.Parse(time.DateOnly, values.Get("to"))
	if !query.to.After(query.from) || query.to.After(query.from.AddDate(0, 0, 366)) {
		return query, errors.New("to must be after from and at most 366 days later")
	}
	query.interval = "month"
	if values.Has("interval") {
		query.interval = values.Get("interval")
	}
	if query.interval != "day" && query.interval != "month" {
		return query, errors.New("interval must be day or month")
	}
	return query, nil
}

func (q analyticsQuery) periods() []spendingPeriod {
	periods := make([]spendingPeriod, 0)
	for start := q.from; start.Before(q.to); {
		end := start.AddDate(0, 0, 1)
		if q.interval == "month" {
			end = time.Date(start.Year(), start.Month()+1, 1, 0, 0, 0, 0, time.UTC)
		}
		if end.After(q.to) {
			end = q.to
		}
		periods = append(periods, spendingPeriod{
			PeriodStart: start.Format(time.DateOnly),
			PeriodEnd:   end.Format(time.DateOnly),
			Amount:      "0",
		})
		start = end
	}
	return periods
}

func (api *API) groupAnalyticsHandler(res http.ResponseWriter, req *http.Request) {
	query, err := parseAnalyticsQuery(req)
	if _, idErr := parseID(req.PathValue("id")); idErr != nil {
		err = idErr
	}
	if err != nil {
		writeAPIError(res, &apiError{status: http.StatusBadRequest, message: err.Error(), code: "invalid_analytics_query"})
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		return readGroupAnalytics(tx, g, query)
	})
}

func readGroupAnalytics(tx *gorm.DB, g *group.Group, query analyticsQuery) (groupAnalytics, error) {
	result := groupAnalytics{
		GroupID: g.ID, Currency: g.Currency,
		From: query.from.Format(time.DateOnly), To: query.to.Format(time.DateOnly), Interval: query.interval,
		SpendingOverTime: query.periods(), SpendingByCategory: make([]categorySpending, 0), SpendingByMember: make([]memberSpending, 0),
	}
	// groupAction holds the group lock throughout all reads, serializing them
	// with financial writes and membership changes for a consistent report.
	filtered := func() *gorm.DB {
		return tx.Model(&expense.Expense{}).Where("group_id = ? AND expense_date >= ? AND expense_date < ?", g.ID, result.From, result.To)
	}
	var totals struct {
		ExpenseCount int64
		TotalSpent   string
	}
	if err := filtered().Select("count(*) AS expense_count, COALESCE(sum(amount), 0)::text AS total_spent").Scan(&totals).Error; err != nil {
		return result, err
	}
	result.ExpenseCount, result.TotalSpent = totals.ExpenseCount, totals.TotalSpent

	var periods []struct{ Period, Amount string }
	if err := filtered().Select("to_char(date_trunc(?, expense_date::timestamp), 'YYYY-MM-DD') AS period, sum(amount)::text AS amount", query.interval).
		Group("period").Scan(&periods).Error; err != nil {
		return result, err
	}
	amounts := make(map[string]string, len(periods))
	for _, period := range periods {
		amounts[period.Period] = period.Amount
	}
	for i := range result.SpendingOverTime {
		key := result.SpendingOverTime[i].PeriodStart
		if query.interval == "month" {
			key = key[:7] + "-01"
		}
		if amount, ok := amounts[key]; ok {
			result.SpendingOverTime[i].Amount = amount
		}
	}
	if err := filtered().Select("category, sum(amount)::text AS amount").Group("category").
		Order("sum(amount) DESC, category ASC").Scan(&result.SpendingByCategory).Error; err != nil {
		return result, err
	}
	// Aggregate expenses and shares independently to avoid multiplying an
	// expense's amount by its number of participants. SUM(bigint) stays numeric;
	// cast to text only at the boundary to preserve arbitrarily large totals.
	err := tx.Raw(`WITH filtered AS (
        SELECT id, paid_by, amount FROM expenses
        WHERE group_id = ? AND expense_date >= ? AND expense_date < ?
    ), paid AS (
        SELECT paid_by AS user_id, sum(amount) AS amount FROM filtered GROUP BY paid_by
    ), shares AS (
        SELECT s.user_id, sum(s.amount) AS amount
        FROM expense_shares s JOIN filtered e ON e.id = s.expense_id GROUP BY s.user_id
    )
    SELECT m.user_id, COALESCE(p.amount, 0)::text AS paid, COALESCE(s.amount, 0)::text AS share
    FROM group_members m
    LEFT JOIN paid p ON p.user_id = m.user_id
    LEFT JOIN shares s ON s.user_id = m.user_id
    WHERE m.group_id = ? ORDER BY m.user_id ASC`, g.ID, result.From, result.To, g.ID).
		Scan(&result.SpendingByMember).Error
	return result, err
}
