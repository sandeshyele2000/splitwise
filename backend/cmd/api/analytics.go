package main

import (
	"errors"
	"math/big"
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
	PeriodStart      string `json:"periodStart"`
	PeriodEnd        string `json:"periodEnd"`
	Amount           string `json:"amount"`
	CumulativeAmount string `json:"cumulativeAmount"`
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

type spendingSummary struct {
	AverageExpense string `json:"averageExpense"`
	LargestExpense string `json:"largestExpense"`
}

type periodComparison struct {
	From          string  `json:"from"`
	To            string  `json:"to"`
	PreviousTotal string  `json:"previousTotal"`
	ChangeAmount  string  `json:"changeAmount"`
	ChangePercent *string `json:"changePercent"`
}

type categoryTrend struct {
	PeriodStart string             `json:"periodStart"`
	PeriodEnd   string             `json:"periodEnd"`
	Categories  []categorySpending `json:"categories"`
}

type spendingMetrics struct {
	ExpenseCount       int64              `json:"expenseCount"`
	TotalSpent         string             `json:"totalSpent"`
	SpendingOverTime   []spendingPeriod   `json:"spendingOverTime"`
	SpendingByCategory []categorySpending `json:"spendingByCategory"`
	Summary            spendingSummary    `json:"summary"`
	Comparison         *periodComparison  `json:"comparison"`
	CategoryTrends     []categoryTrend    `json:"categoryTrends"`
}

type personalSpending struct {
	UserID uint `json:"userId"`
	spendingMetrics
}

type groupAnalytics struct {
	GroupID  uint   `json:"groupId"`
	Currency string `json:"currency"`
	From     string `json:"from"`
	To       string `json:"to"`
	Interval string `json:"interval"`
	spendingMetrics
	SpendingByMember []memberSpending `json:"spendingByMember"`
	PersonalSpending personalSpending `json:"personalSpending"`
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
			PeriodStart:      start.Format(time.DateOnly),
			PeriodEnd:        end.Format(time.DateOnly),
			Amount:           "0",
			CumulativeAmount: "0",
		})
		start = end
	}
	return periods
}

func decodeAnalyticsQuery(res http.ResponseWriter, req *http.Request) (analyticsQuery, bool) {
	query, err := parseAnalyticsQuery(req)
	if _, idErr := parseID(req.PathValue("id")); idErr != nil {
		err = idErr
	}
	if err != nil {
		writeAPIError(
			res,
			&apiError{status: http.StatusBadRequest, message: err.Error(), code: "invalid_analytics_query"},
		)
		return query, false
	}
	return query, true
}

func (api *API) groupAnalyticsHandler(res http.ResponseWriter, req *http.Request) {
	query, ok := decodeAnalyticsQuery(res, req)
	if !ok {
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		return readGroupAnalytics(tx, g, query, currentUser(req))
	})
}

// readSpendingMetrics shares aggregation rules between group spending and the
// requesting member's allocated shares. SQL retains exact numeric sums.
func readSpendingMetrics(tx *gorm.DB, groupID uint, query analyticsQuery, userID uint) (spendingMetrics, error) {
	result := spendingMetrics{
		SpendingOverTime: query.periods(), SpendingByCategory: make([]categorySpending, 0),
		CategoryTrends: make([]categoryTrend, 0),
	}
	filtered := func(from, to string) *gorm.DB {
		db := tx.Table("expenses AS e").
			Where("e.group_id = ? AND e.expense_date >= ? AND e.expense_date < ?", groupID, from, to)
		if userID != 0 {
			return tx.Table(
				"(?) AS e",
				db.Joins("JOIN expense_shares s ON s.expense_id = e.id AND s.user_id = ?", userID).
					Select("e.id, e.expense_date, e.category, s.amount"),
			)
		}
		return db
	}
	from, to := query.from.Format(time.DateOnly), query.to.Format(time.DateOnly)
	var totals struct {
		ExpenseCount   int64
		TotalSpent     string
		AverageExpense string
		LargestExpense string
	}
	if err := filtered(from, to).Select(`count(*) AS expense_count, COALESCE(sum(e.amount), 0)::text AS total_spent,
        COALESCE(round(avg(e.amount), 2), 0.00)::text AS average_expense,
        COALESCE(max(e.amount), 0)::text AS largest_expense`).Scan(&totals).Error; err != nil {
		return result, err
	}
	result.ExpenseCount, result.TotalSpent = totals.ExpenseCount, totals.TotalSpent
	result.Summary = spendingSummary{totals.AverageExpense, totals.LargestExpense}
	// Compare with the immediately preceding, equally long date range.
	previousFrom := query.from.AddDate(0, 0, -int(query.to.Sub(query.from).Hours()/24))
	if previousFrom.Year() >= 1 {
		var previous string
		if err := filtered(previousFrom.Format(time.DateOnly), from).
			Select("COALESCE(sum(e.amount), 0)::text").Scan(&previous).Error; err != nil {
			return result, err
		}
		change := new(big.Int).Sub(integer(result.TotalSpent), integer(previous))
		result.Comparison = &periodComparison{
			From:          previousFrom.Format(time.DateOnly),
			To:            from,
			PreviousTotal: previous,
			ChangeAmount:  change.String(),
		}
		if previous != "0" {
			percent := new(big.Rat).SetFrac(new(big.Int).Mul(change, big.NewInt(100)), integer(previous)).FloatString(2)
			result.Comparison.ChangePercent = &percent
		} else if result.TotalSpent == "0" {
			zero := "0.00"
			result.Comparison.ChangePercent = &zero
		}
	}
	var periods []struct{ Period, Category, Amount string }
	if err := filtered(from, to).Select(("to_char(date_trunc(?, e.expense_date::timestamp), 'YYYY-MM-DD') " +
		"AS period, e.category, sum(e.amount)::text AS amount"), query.interval).
		Group("period, e.category").Order("e.category ASC").Scan(&periods).Error; err != nil {
		return result, err
	}
	byPeriod := make(map[string]map[string]string)
	for _, period := range periods {
		if byPeriod[period.Period] == nil {
			byPeriod[period.Period] = make(map[string]string)
		}
		byPeriod[period.Period][period.Category] = period.Amount
	}
	if err := filtered(from, to).Select("e.category, sum(e.amount)::text AS amount").Group("e.category").
		Having("sum(e.amount) > 0").Order("sum(e.amount) DESC, e.category ASC").
		Scan(&result.SpendingByCategory).Error; err != nil {
		return result, err
	}
	cumulative := new(big.Int)
	for i := range result.SpendingOverTime {
		period := &result.SpendingOverTime[i]
		key := period.PeriodStart
		if query.interval == "month" {
			key = key[:7] + "-01"
		}
		total := new(big.Int)
		trend := categoryTrend{
			PeriodStart: period.PeriodStart,
			PeriodEnd:   period.PeriodEnd,
			Categories:  make([]categorySpending, 0),
		}
		for _, category := range result.SpendingByCategory {
			amount := byPeriod[key][string(category.Category)]
			if amount == "" {
				amount = "0"
			}
			total.Add(total, integer(amount))
			trend.Categories = append(trend.Categories, categorySpending{category.Category, amount})
		}
		period.Amount = total.String()
		period.CumulativeAmount = cumulative.Add(cumulative, total).String()
		result.CategoryTrends = append(result.CategoryTrends, trend)
	}
	return result, nil
}

func integer(value string) *big.Int {
	result, ok := new(big.Int).SetString(value, 10)
	if !ok {
		panic("invalid internal monetary integer")
	}
	return result
}

func readGroupAnalytics(tx *gorm.DB, g *group.Group, query analyticsQuery, userID uint) (groupAnalytics, error) {
	result := groupAnalytics{
		GroupID: g.ID, Currency: g.Currency,
		From: query.from.Format(time.DateOnly), To: query.to.Format(time.DateOnly), Interval: query.interval,
		SpendingByMember: make([]memberSpending, 0),
	}
	var err error
	result.spendingMetrics, err = readSpendingMetrics(tx, g.ID, query, 0)
	if err != nil {
		return result, err
	}
	personal, err := readSpendingMetrics(tx, g.ID, query, userID)
	if err != nil {
		return result, err
	}
	result.PersonalSpending = personalSpending{UserID: userID, spendingMetrics: personal}
	// Aggregate expenses and shares independently to avoid multiplying an
	// expense's amount by its number of participants. SUM(bigint) stays numeric;
	// cast to text only at the boundary to preserve arbitrarily large totals.
	err = tx.Raw(`WITH filtered AS (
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
