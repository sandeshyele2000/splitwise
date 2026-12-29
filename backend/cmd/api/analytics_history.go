package main

import (
	"math/big"
	"net/http"
	"time"

	"split-wise/internal/group"

	"gorm.io/gorm"
)

type historicalBalance struct {
	UserID uint   `json:"userId"`
	Net    string `json:"net"`
}

type balanceHistoryPeriod struct {
	PeriodStart string              `json:"periodStart"`
	PeriodEnd   string              `json:"periodEnd"`
	Available   bool                `json:"available"`
	Partial     bool                `json:"partial"`
	Balances    []historicalBalance `json:"balances"`
}

type balanceHistory struct {
	Currency         string                 `json:"currency"`
	From             string                 `json:"from"`
	To               string                 `json:"to"`
	Interval         string                 `json:"interval"`
	HistoryStartedAt time.Time              `json:"historyStartedAt"`
	OpeningAvailable bool                   `json:"openingAvailable"`
	OpeningBalances  []historicalBalance    `json:"openingBalances"`
	Periods          []balanceHistoryPeriod `json:"periods"`
}

func (api *API) balanceHistoryHandler(res http.ResponseWriter, req *http.Request) {
	query, ok := decodeAnalyticsQuery(res, req)
	if !ok {
		return
	}
	now := time.Now().UTC()
	tomorrow := time.Date(now.Year(), now.Month(), now.Day()+1, 0, 0, 0, 0, time.UTC)
	if query.to.After(tomorrow) {
		writeAPIError(
			res,
			&apiError{
				status:  http.StatusBadRequest,
				message: "Balance history cannot extend beyond today's UTC date",
				code:    "invalid_analytics_query",
			},
		)
		return
	}
	api.groupAction(
		res,
		req,
		http.StatusOK,
		false,
		func(tx *gorm.DB, g *group.Group) (any, error) { return readBalanceHistory(tx, g, query) },
	)
}

func readBalanceHistory(tx *gorm.DB, g *group.Group, query analyticsQuery) (balanceHistory, error) {
	result := balanceHistory{
		Currency:        g.Currency,
		From:            query.from.Format(time.DateOnly),
		To:              query.to.Format(time.DateOnly),
		Interval:        query.interval,
		OpeningBalances: make([]historicalBalance, 0),
		Periods:         make([]balanceHistoryPeriod, 0),
	}
	if err := tx.Table("groups").Select("history_started_at").Where("id=?", g.ID).Row().
		Scan(&result.HistoryStartedAt); err != nil {
		return result, err
	}
	result.OpeningAvailable = !query.from.Before(result.HistoryStartedAt)
	var ids []uint
	if err := tx.Raw(`
SELECT user_id FROM group_members WHERE group_id=?
        UNION SELECT b.user_id FROM ledger_event_balances b JOIN ledger_events e ON e.id=b.event_id
        WHERE e.group_id=? ORDER BY user_id
`, g.ID, g.ID).Scan(&ids).Error; err != nil {
		return result, err
	}
	balances := make(map[uint]*big.Int, len(ids))
	for _, id := range ids {
		balances[id] = new(big.Int)
	}
	var opening []historicalBalance
	if err := tx.Raw(`
SELECT b.user_id,sum(b.delta)::text AS net FROM ledger_events e
        JOIN ledger_event_balances b ON b.event_id=e.id WHERE e.group_id=? AND e.recorded_at < ?
        GROUP BY b.user_id
`, g.ID, query.from).Scan(&opening).Error; err != nil {
		return result, err
	}
	for _, entry := range opening {
		balances[entry.UserID] = integer(entry.Net)
	}
	snapshot := func() []historicalBalance {
		values := make([]historicalBalance, 0, len(ids))
		for _, id := range ids {
			values = append(values, historicalBalance{UserID: id, Net: balances[id].String()})
		}
		return values
	}
	if result.OpeningAvailable {
		result.OpeningBalances = snapshot()
	}
	var changes []struct {
		Day    string
		UserID uint
		Delta  string
	}
	if err := tx.Raw(`
SELECT to_char(e.recorded_at AT TIME ZONE 'UTC','YYYY-MM-DD') AS day,b.user_id,sum(b.delta)::text
        AS delta
        FROM ledger_events e JOIN ledger_event_balances b ON b.event_id=e.id
        WHERE e.group_id=? AND e.recorded_at >= ? AND e.recorded_at < ?
        GROUP BY day,b.user_id ORDER BY day,b.user_id
`, g.ID, query.from, query.to).Scan(&changes).Error; err != nil {
		return result, err
	}
	next := 0
	for _, period := range query.periods() {
		end, _ := time.Parse(time.DateOnly, period.PeriodEnd)
		for next < len(changes) && changes[next].Day < period.PeriodEnd {
			change := changes[next]
			balances[change.UserID].Add(balances[change.UserID], integer(change.Delta))
			next++
		}
		point := balanceHistoryPeriod{
			PeriodStart: period.PeriodStart,
			PeriodEnd:   period.PeriodEnd,
			Available:   end.After(result.HistoryStartedAt),
			Balances:    make([]historicalBalance, 0),
		}
		if point.Available {
			start, _ := time.Parse(time.DateOnly, period.PeriodStart)
			point.Partial = start.Before(result.HistoryStartedAt)
			point.Balances = snapshot()
		}
		result.Periods = append(result.Periods, point)
	}
	return result, nil
}
