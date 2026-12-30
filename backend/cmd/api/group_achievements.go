package main

import (
	"math/big"
	"net/http"
	"time"

	"split-wise/internal/expense"
	"split-wise/internal/group"

	"gorm.io/gorm"
	"gorm.io/gorm/clause"
)

type groupAchievement struct {
	ID        string `json:"id"`
	Unlocked  bool   `json:"unlocked"`
	Available bool   `json:"available"`
}
type groupAchievementSummary struct {
	ClearSlate   bool               `json:"clearSlate"`
	StreakDays   int                `json:"streakDays"`
	Achievements []groupAchievement `json:"achievements"`
}
type settlementAchievement struct {
	SettlementID uint `gorm:"primaryKey"`
	UserID       uint
	GroupID      uint
	Kind         string `gorm:"primaryKey"`
	EarnedAt     time.Time
}

type achievementTimeline struct {
	balances  map[uint]*big.Int
	debtSince map[uint]time.Time
	zeroSince time.Time
}
type achievementDelta struct {
	ID         uint
	Kind       string
	RecordedAt time.Time
	UserID     uint
	Delta      string
}

// The baseline gives a known balance, never a guessed historical debt start time.
func readAchievementTimeline(tx *gorm.DB, groupID, before uint) (achievementTimeline, error) {
	state := achievementTimeline{balances: map[uint]*big.Int{}, debtSince: map[uint]time.Time{}}
	var rows []achievementDelta
	query := tx.Table("ledger_events AS e").
		Select("e.id, e.kind, e.recorded_at, COALESCE(b.user_id, 0) AS user_id, COALESCE(b.delta, 0)::text AS delta").
		Joins("LEFT JOIN ledger_event_balances b ON b.event_id = e.id").Where("e.group_id = ?", groupID)
	if before != 0 {
		query = query.Where("e.id < ?", before)
	}
	if err := query.Order("e.id, b.user_id").Scan(&rows).Error; err != nil {
		return state, err
	}
	for i := 0; i < len(rows); {
		end := i + 1
		for end < len(rows) && rows[end].ID == rows[i].ID {
			end++
		}
		state.apply(rows[i:end])
		i = end
	}
	return state, nil
}

func (s *achievementTimeline) apply(rows []achievementDelta) {
	for _, row := range rows {
		if row.UserID == 0 {
			continue
		}
		net := s.balances[row.UserID]
		if net == nil {
			net = new(big.Int)
			s.balances[row.UserID] = net
		}
		previous := net.Sign()
		delta, ok := new(big.Int).SetString(row.Delta, 10)
		if !ok {
			continue
		} // Database deltas are constrained to integral NUMERIC values.
		net.Add(net, delta)
		if net.Sign() >= 0 || row.Kind == "baseline" || row.Kind == "settlement_undone" {
			delete(s.debtSince, row.UserID)
		} else if previous >= 0 {
			s.debtSince[row.UserID] = row.RecordedAt
		}
	}
	zero := true
	for _, net := range s.balances {
		if net.Sign() != 0 {
			zero = false
			break
		}
	}
	if !zero {
		s.zeroSince = time.Time{}
	} else if s.zeroSince.IsZero() {
		s.zeroSince = rows[0].RecordedAt
	}
}

// Runs inside the same group-locked transaction as the settlement and ledger event.
func trackSettlementAchievements(tx *gorm.DB, event ledgerEvent) error {
	if event.Kind != "settlement_created" {
		return nil
	}
	var payment expense.Settlement
	if err := tx.First(&payment, event.RecordID).Error; err != nil {
		return err
	}
	balances, err := groupBalances(tx, event.GroupID)
	if err != nil {
		return err
	}
	cleared := false
	for _, b := range balances {
		if b.UserID == payment.FromUserID {
			cleared = b.Net == 0
		}
	}
	if !cleared {
		return nil
	}
	history, err := readAchievementTimeline(tx, event.GroupID, event.ID)
	if err != nil {
		return err
	}
	var recordedAt time.Time
	if err := tx.Table("ledger_events").Select("recorded_at").Where("id = ?", event.ID).
		Scan(&recordedAt).Error; err != nil {
		return err
	}
	kinds := []string{}
	started := history.debtSince[payment.FromUserID]
	if !started.IsZero() && !recordedAt.Before(started) && recordedAt.Sub(started) <= 10*time.Minute {
		kinds = append(kinds, "instant_settler")
	}
	// Net bilateral obligations before this payment, independent of the simplified plan.
	var creditors int64
	err = tx.Raw(`SELECT COUNT(*) FROM (
        SELECT creditor FROM (
            SELECT e.paid_by AS creditor, s.amount::numeric AS amount
            FROM expenses e JOIN expense_shares s ON s.expense_id = e.id
            WHERE e.group_id = ? AND s.user_id = ? AND e.paid_by <> ?
            UNION ALL
            SELECT s.user_id, -s.amount::numeric
            FROM expenses e JOIN expense_shares s ON s.expense_id = e.id
            WHERE e.group_id = ? AND e.paid_by = ? AND s.user_id <> ?
            UNION ALL
            SELECT to_user_id, -amount::numeric FROM settlements
            WHERE group_id = ? AND from_user_id = ? AND id <> ?
            UNION ALL
            SELECT from_user_id, amount::numeric FROM settlements
            WHERE group_id = ? AND to_user_id = ? AND id <> ?
        ) obligations GROUP BY creditor HAVING SUM(amount) > 0
    ) creditors`, event.GroupID, payment.FromUserID, payment.FromUserID,
		event.GroupID, payment.FromUserID, payment.FromUserID,
		event.GroupID, payment.FromUserID, payment.ID,
		event.GroupID, payment.FromUserID, payment.ID).Scan(&creditors).Error
	if err != nil {
		return err
	}
	if creditors >= 2 {
		kinds = append(kinds, "debt_ninja")
	}
	for _, kind := range kinds {
		award := settlementAchievement{SettlementID: payment.ID, UserID: payment.FromUserID,
			GroupID: event.GroupID, Kind: kind, EarnedAt: recordedAt}
		if err := tx.Clauses(clause.OnConflict{DoNothing: true}).Create(&award).Error; err != nil {
			return err
		}
	}
	return nil
}

func (api *API) groupAchievementsHandler(res http.ResponseWriter, req *http.Request) {
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		history, err := readAchievementTimeline(tx, g.ID, 0)
		if err != nil {
			return nil, err
		}
		var expenses int64
		if err := tx.Model(&expense.Expense{}).Where("group_id = ?", g.ID).Count(&expenses).Error; err != nil {
			return nil, err
		}
		result := groupAchievementSummary{ClearSlate: expenses > 0 && !history.zeroSince.IsZero()}
		if result.ClearSlate {
			result.StreakDays = streakDays(history.zeroSince, time.Now())
		}
		var kinds []string
		if err := tx.Model(&settlementAchievement{}).Where("group_id = ? AND user_id = ?", g.ID, currentUser(req)).
			Distinct().Pluck("kind", &kinds).Error; err != nil {
			return nil, err
		}
		unlocked := map[string]bool{}
		for _, kind := range kinds {
			unlocked[kind] = true
		}
		// Ranking stays within one group's currency; all tied positive leaders qualify.
		var banker bool
		if err := tx.Raw(`WITH paid AS (
            SELECT paid_by, SUM(amount::numeric) AS total FROM expenses WHERE group_id = ? GROUP BY paid_by
        ) SELECT EXISTS (SELECT 1 FROM paid WHERE paid_by = ? AND total > 0
            AND total = (SELECT MAX(total) FROM paid))`, g.ID, currentUser(req)).Scan(&banker).Error; err != nil {
			return nil, err
		}
		unlocked["the_banker"] = banker
		for _, id := range []string{"instant_settler", "the_banker", "receipt_hawk", "debt_ninja"} {
			result.Achievements = append(result.Achievements, groupAchievement{
				ID: id, Unlocked: unlocked[id], Available: id != "receipt_hawk",
			})
		}
		return result, nil
	})
}

// Calendar days use UTC until groups have an explicit timezone preference.
func streakDays(since, now time.Time) int {
	if since.IsZero() || now.Before(since) {
		return 0
	}
	day := func(t time.Time) time.Time {
		y, m, d := t.UTC().Date()
		return time.Date(y, m, d, 0, 0, 0, 0, time.UTC)
	}
	return int(day(now).Sub(day(since))/(24*time.Hour)) + 1
}
