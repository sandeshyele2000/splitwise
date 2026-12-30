package main

import (
	"fmt"
	"os"
	"strings"
	"testing"
)

func historyPage(t *testing.T, f reportFixture, query string, status int) expenseHistoryPage {
	t.Helper()
	return decode[expenseHistoryPage](t, request(
		t, f.api, f.ownerToken, "GET", f.path+"/expense-history"+query, "", status,
	))
}

func recordCheckpointPayment(t *testing.T, f reportFixture, amount int, status int) {
	t.Helper()
	body := fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":%d}`,
		f.memberID, f.ownerID, amount)
	request(t, f.api, f.memberToken, "POST", f.path+"/settlements", body, status)
}

func TestSettlementCheckpointCoverageAndBackdatedExpenses(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 1000, "2026-12-01", "food")
	f.create(t, 200, "2026-12-02", "transport")
	recordCheckpointPayment(t, f, 400, 201)
	page := historyPage(t, f, "", 200)
	if page.Checkpoint != nil || len(page.Expenses) != 2 {
		t.Fatal("partial settlement created a checkpoint")
	}
	recordCheckpointPayment(t, f, 200, 201)
	page = historyPage(t, f, "", 200)
	if page.Checkpoint == nil || page.Checkpoint.ExpenseCount != 2 || len(page.Expenses) != 0 {
		t.Fatal("zero group balance did not create coverage")
	}
	id := page.Checkpoint.EventID
	query := fmt.Sprintf("?section=settled&checkpointId=%d&limit=1", id)
	covered := historyPage(t, f, query, 200)
	if len(covered.Expenses) != 1 || covered.NextOffset == nil || *covered.NextOffset != 1 {
		t.Fatal("covered expense pagination is incorrect")
	}
	last := historyPage(t, f, query+"&offset=1", 200)
	if len(last.Expenses) != 1 || last.NextOffset != nil || last.Expenses[0].ID == covered.Expenses[0].ID {
		t.Fatal("covered expenses were skipped or duplicated")
	}
	late := f.create(t, 100, "2020-01-01", "food")
	page = historyPage(t, f, "", 200)
	if page.Checkpoint == nil || page.Checkpoint.EventID != id || len(page.Expenses) != 1 ||
		page.Expenses[0].ID != late.ID {
		t.Fatal("backdated expense inherited coverage or reopened unrelated coverage")
	}
	request(t, f.api, f.outsiderToken, "GET", f.path+"/expense-history", "", 403)
	request(t, f.api, f.ownerToken, "GET", f.path+"/expense-history?section=settled", "", 400)
	request(t, f.api, f.ownerToken, "GET", f.path+"/expense-history?section=unknown", "", 400)
}

func TestCoveredExpenseEditInvalidatesAndRechecksCheckpoint(t *testing.T) {
	f := newReportFixture(t)
	record := f.create(t, 1000, "2026-12-01", "food")
	offsetting := strings.Replace(f.body(1000, "2026-12-01", "food"),
		fmt.Sprintf(`"paidBy":%d`, f.ownerID), fmt.Sprintf(`"paidBy":%d`, f.memberID), 1)
	request(t, f.api, f.memberToken, "POST", f.path+"/expenses", offsetting, 201)
	old := historyPage(t, f, "", 200).Checkpoint.EventID
	request(t, f.api, f.ownerToken, "PUT", fmt.Sprintf("%s/expenses/%d", f.path, record.ID),
		f.body(1200, "2026-12-01", "food"), 200, record.Version)
	page := historyPage(t, f, "", 200)
	if page.Checkpoint != nil || len(page.Expenses) != 2 {
		t.Fatal("edited financial history retained stale coverage")
	}
	stale := fmt.Sprintf("%s/expense-history?section=settled&checkpointId=%d", f.path, old)
	request(t, f.api, f.ownerToken, "GET", stale, "", 409)
	recordCheckpointPayment(t, f, 100, 201)
	updated := historyPage(t, f, "", 200).Checkpoint
	if updated == nil || updated.EventID <= old || updated.ExpenseCount != 2 {
		t.Fatal("settling the corrected expense did not create a new checkpoint")
	}
}

func TestCheckpointFailureRollsBackThePayment(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 1000, "2026-12-01", "food")
	if err := f.api.db.Exec(`ALTER TABLE settlement_checkpoints
        ADD CONSTRAINT checkpoint_failure CHECK (expense_count < 0)`).Error; err != nil {
		t.Fatal(err)
	}
	recordCheckpointPayment(t, f, 500, 500)
	var count int64
	if err := f.api.db.Table("settlements").Count(&count).Error; err != nil || count != 0 {
		t.Fatal("failed checkpoint left a committed settlement")
	}
	if historyPage(t, f, "", 200).Checkpoint != nil {
		t.Fatal("failed checkpoint remained visible")
	}
}

func TestCheckpointMigrationBackfillsOnlyBalancedGroups(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 1000, "2026-12-01", "food")
	recordCheckpointPayment(t, f, 500, 201)
	if err := f.api.db.Exec("DROP TABLE settlement_checkpoints").Error; err != nil {
		t.Fatal(err)
	}
	script, err := os.ReadFile("../../internal/database/migrations/012_settlement_checkpoints.sql")
	if err != nil {
		t.Fatal(err)
	}
	scriptSQL := strings.ReplaceAll(string(script), "CREATE TABLE ", "CREATE TEMP TABLE ")
	if err := f.api.db.Exec(scriptSQL).Error; err != nil {
		t.Fatal(err)
	}
	page := historyPage(t, f, "", 200)
	if page.Checkpoint == nil || page.Checkpoint.ExpenseCount != 1 || page.Checkpoint.SettledAt.IsZero() {
		t.Fatal("balanced existing group was not backfilled")
	}
}

func TestCheckpointSurvivesNewerEditsButReopensOnCoveredDeletion(t *testing.T) {
	f := newReportFixture(t)
	covered := f.create(t, 1000, "2026-12-01", "food")
	offsetting := strings.Replace(f.body(1000, "2026-12-01", "food"),
		fmt.Sprintf(`"paidBy":%d`, f.ownerID), fmt.Sprintf(`"paidBy":%d`, f.memberID), 1)
	request(t, f.api, f.memberToken, "POST", f.path+"/expenses", offsetting, 201)
	id := historyPage(t, f, "", 200).Checkpoint.EventID
	newer := f.create(t, 400, "2020-01-01", "food")
	request(t, f.api, f.ownerToken, "PUT", fmt.Sprintf("%s/expenses/%d", f.path, newer.ID),
		f.body(600, "2020-01-01", "food"), 200, newer.Version)
	if checkpoint := historyPage(t, f, "", 200).Checkpoint; checkpoint == nil || checkpoint.EventID != id {
		t.Fatal("editing a current expense removed unrelated historical coverage")
	}
	request(t, f.api, f.ownerToken, "DELETE", fmt.Sprintf("%s/expenses/%d", f.path, covered.ID),
		"", 204, covered.Version)
	page := historyPage(t, f, "", 200)
	if page.Checkpoint != nil || len(page.Expenses) != 2 {
		t.Fatal("deleting covered history left a stale checkpoint")
	}
}

func TestCheckpointInvalidatesWhenCoveredSettlementIsReversed(t *testing.T) {
	f := newReportFixture(t)
	record := f.create(t, 1000, "2026-12-01", "food")
	recordCheckpointPayment(t, f, 500, 201)
	// The existing rule forbidding expense changes after a payment is preserved.
	request(t, f.api, f.ownerToken, "PUT", fmt.Sprintf("%s/expenses/%d", f.path, record.ID),
		f.body(1200, "2026-12-01", "food"), 409, record.Version)
	payments := decode[[]struct{ ID uint }](t,
		request(t, f.api, f.memberToken, "GET", f.path+"/settlements", "", 200))
	request(t, f.api, f.memberToken, "DELETE",
		fmt.Sprintf("%s/settlements/%d", f.path, payments[0].ID), "", 204)
	page := historyPage(t, f, "", 200)
	if page.Checkpoint != nil || len(page.Expenses) != 1 {
		t.Fatal("reversing the payment left settled coverage")
	}
}
