package main

import (
	"fmt"
	"math/big"
	"strings"
	"testing"
	"time"

	"split-wise/internal/expense"
)

func groupRewards(t *testing.T, f reportFixture, token string) groupAchievementSummary {
	t.Helper()
	return decode[groupAchievementSummary](t, request(t, f.api, token, "GET", f.path+"/achievements", "", 200))
}
func hasReward(summary groupAchievementSummary, id string) bool {
	for _, a := range summary.Achievements {
		if a.ID == id {
			return a.Unlocked
		}
	}
	return false
}
func TestGroupAchievementsPayerUndoAndPrivacy(t *testing.T) {
	f := newReportFixture(t)
	if r := groupRewards(t, f, f.memberToken); r.ClearSlate || r.StreakDays != 0 {
		t.Fatal("empty group must not earn a streak")
	}
	request(t, f.api, f.outsiderToken, "GET", f.path+"/achievements", "", 403)
	request(t, f.api, "", "GET", f.path+"/achievements", "", 401)
	f.create(t, 1000, "2026-12-01", "food")
	if !hasReward(groupRewards(t, f, f.ownerToken), "the_banker") {
		t.Fatal("payer must lead Banker")
	}
	body := fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":500}`, f.memberID, f.ownerID)
	payment := decode[expense.Settlement](t, request(t, f.api, f.ownerToken, "POST", f.path+"/settlements", body, 201))
	summary := groupRewards(t, f, f.memberToken)
	if !summary.ClearSlate || summary.StreakDays != 1 || !hasReward(summary, "instant_settler") {
		t.Fatalf("missing earned state: %+v", summary)
	}
	if hasReward(groupRewards(t, f, f.ownerToken), "instant_settler") {
		t.Fatal("award belongs to payer, not recorder")
	}
	for _, a := range summary.Achievements {
		if a.ID == "receipt_hawk" && (a.Unlocked || a.Available) {
			t.Fatal("receipt support is deferred")
		}
	}
	request(t, f.api, f.ownerToken, "DELETE", fmt.Sprintf("%s/settlements/%d", f.path, payment.ID), "", 204)
	summary = groupRewards(t, f, f.memberToken)
	if summary.ClearSlate || summary.StreakDays != 0 || hasReward(summary, "instant_settler") {
		t.Fatal("undo retained an unsupported award/streak")
	}
	request(t, f.api, f.ownerToken, "POST", f.path+"/settlements", body, 201)
	if hasReward(groupRewards(t, f, f.memberToken), "instant_settler") {
		t.Fatal("undo restarted the eligibility clock")
	}
}
func TestGroupBankerRecalculatesAndTies(t *testing.T) {
	f := newReportFixture(t)
	first := f.create(t, 1000, "2026-12-01", "food")
	body := strings.Replace(f.body(1000, "2026-12-01", "food"), fmt.Sprintf(`"paidBy":%d`, f.ownerID),
		fmt.Sprintf(`"paidBy":%d`, f.memberID), 1)
	request(t, f.api, f.memberToken, "POST", f.path+"/expenses", body, 201)
	if !hasReward(groupRewards(t, f, f.ownerToken), "the_banker") ||
		!hasReward(groupRewards(t, f, f.memberToken), "the_banker") {
		t.Fatal("positive tied leaders must qualify")
	}
	request(t, f.api, f.ownerToken, "DELETE", fmt.Sprintf("%s/expenses/%d", f.path, first.ID), "", 204, first.Version)
	if hasReward(groupRewards(t, f, f.ownerToken), "the_banker") {
		t.Fatal("deleted bills retained Banker")
	}
}
func TestGroupInstantSettlerDoesNotResetOnPartialPayment(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 1000, "2026-12-01", "food")
	if err := f.api.db.Exec(`UPDATE ledger_events SET recorded_at = clock_timestamp() - INTERVAL '11 minutes'
        WHERE group_id = ? AND kind = 'expense_created'`, f.groupID).Error; err != nil {
		t.Fatal(err)
	}
	recordCheckpointPayment(t, f, 100, 201)
	recordCheckpointPayment(t, f, 400, 201)
	if hasReward(groupRewards(t, f, f.memberToken), "instant_settler") {
		t.Fatal("partial payment reset the timer")
	}
}
func TestAchievementTimelineAndUtcCalendar(t *testing.T) {
	start := time.Date(2026, 12, 29, 23, 59, 0, 0, time.UTC)
	state := achievementTimeline{balances: map[uint]*big.Int{}, debtSince: map[uint]time.Time{}}
	state.apply([]achievementDelta{{Kind: "baseline", UserID: 1, Delta: "-100", RecordedAt: start},
		{Kind: "baseline", UserID: 2, Delta: "100", RecordedAt: start}})
	if !state.debtSince[1].IsZero() {
		t.Fatal("baseline debt age is unknown")
	}
	state.apply([]achievementDelta{{Kind: "settlement_created", UserID: 1, Delta: "100", RecordedAt: start},
		{Kind: "settlement_created", UserID: 2, Delta: "-100", RecordedAt: start}})
	if state.zeroSince.IsZero() || streakDays(state.zeroSince, start.Add(2*time.Minute)) != 2 {
		t.Fatal("streak must use UTC calendar boundaries")
	}
	state.apply([]achievementDelta{{Kind: "expense_created", UserID: 1, Delta: "-1", RecordedAt: start.Add(time.Hour)},
		{Kind: "expense_created", UserID: 2, Delta: "1", RecordedAt: start.Add(time.Hour)}})
	if !state.zeroSince.IsZero() || state.debtSince[1].IsZero() {
		t.Fatal("new debt must break streak and start timer")
	}
}

func TestGroupDebtNinjaUsesBilateralObligations(t *testing.T) {
	f := newReportFixture(t)
	third, _ := fixtureUser(t, f.api, "Third")
	addMember(t, f.api, f.ownerToken, f.groupID, third.ID, 201)
	create := func(payer, debtor uint, amount int) {
		body := fmt.Sprintf(`{"description":"Fixture","amount":%d,"paidBy":%d,
            "splitType":"exact","expenseDate":"2026-12-01","category":"food",
            "participants":[{"userId":%d,"amount":%d}]}`, amount, payer, debtor, amount)
		request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", body, 201)
	}
	create(f.ownerID, f.memberID, 500)
	create(third.ID, f.memberID, 200)
	create(f.ownerID, third.ID, 400)
	recordCheckpointPayment(t, f, 700, 201)
	if !hasReward(groupRewards(t, f, f.memberToken), "debt_ninja") {
		t.Fatal("single simplified payment did not clear two bilateral obligations")
	}
	if hasReward(groupRewards(t, f, f.ownerToken), "debt_ninja") {
		t.Fatal("creditor must not receive payer's badge")
	}
}
