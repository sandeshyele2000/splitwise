package main

import (
	"fmt"
	"reflect"
	"testing"
	"time"

	"split-wise/internal/expense"
)

func TestBalanceHistoryPreservesEditsAndSettlements(t *testing.T) {
	f := newReportFixture(t)
	if err := f.api.db.Exec("UPDATE groups SET history_started_at = '2024-02-01T00:00:00Z' WHERE id=?",
		f.groupID).Error; err != nil {
		t.Fatal(err)
	}
	stamp := func(date string) {
		t.Helper()
		if err := f.api.db.Exec(("UPDATE ledger_events SET recorded_at=? WHERE id=(SELECT max(id) " +
			"FROM ledger_events WHERE group_id=?)"), date, f.groupID).Error; err != nil {
			t.Fatal(err)
		}
	}
	created := f.create(t, 200, "2023-01-01", "food")
	stamp("2024-02-01T10:00:00Z")
	detail := fmt.Sprintf("%s/expenses/%d", f.path, created.ID)
	updated := decode[expense.Expense](
		t,
		request(t, f.api, f.ownerToken, "PUT", detail, f.body(400, "2023-01-01", "transport"), 200, created.Version),
	)
	stamp("2024-02-02T10:00:00Z")
	payment := fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":50}`, f.memberID, f.ownerID)
	settled := decode[expense.Settlement](
		t,
		request(t, f.api, f.memberToken, "POST", f.path+"/settlements", payment, 201),
	)
	stamp("2024-02-03T10:00:00Z")
	request(t, f.api, f.memberToken, "DELETE", fmt.Sprintf("%s/settlements/%d", f.path, settled.ID), "", 204)
	stamp("2024-02-04T10:00:00Z")
	path := f.path + "/analytics/balances?from=2024-02-01&to=2024-02-06&interval=day"
	history := decode[balanceHistory](t, request(t, f.api, f.memberToken, "GET", path, "", 200))
	if !history.OpeningAvailable || len(history.OpeningBalances) != 2 || history.OpeningBalances[0].Net != "0" ||
		len(history.Periods) != 5 {
		t.Fatalf("incorrect history metadata: %+v", history)
	}
	for i, want := range []string{"100", "200", "150", "200", "200"} {
		if !history.Periods[i].Available || history.Periods[i].Balances[0].Net != want ||
			history.Periods[i].Balances[1].Net != "-"+want {
			t.Fatalf("period %d incorrect: %+v", i, history.Periods[i])
		}
	}
	partial := decode[balanceHistory](
		t,
		request(
			t,
			f.api,
			f.ownerToken,
			"GET",
			f.path+"/analytics/balances?from=2024-01-31&to=2024-02-02&interval=day",
			"",
			200,
		),
	)
	if partial.OpeningAvailable || len(partial.OpeningBalances) != 0 || partial.Periods[0].Available ||
		len(partial.Periods[0].Balances) != 0 ||
		!partial.Periods[1].Available {
		t.Fatalf("pre-baseline history must be unavailable: %+v", partial)
	}
	opening := decode[balanceHistory](
		t,
		request(
			t,
			f.api,
			f.ownerToken,
			"GET",
			f.path+"/analytics/balances?from=2024-02-03&to=2024-02-04&interval=day",
			"",
			200,
		),
	)
	if !opening.OpeningAvailable || opening.OpeningBalances[0].Net != "200" ||
		opening.Periods[0].Balances[0].Net != "150" {
		t.Fatalf("incorrect opening balances: %+v", opening)
	}
	request(t, f.api, f.ownerToken, "DELETE", detail, "", 204, updated.Version)
	stamp("2024-02-05T10:00:00Z")
	after := decode[balanceHistory](t, request(t, f.api, f.ownerToken, "GET", path, "", 200))
	if !reflect.DeepEqual(history.Periods[:4], after.Periods[:4]) || after.Periods[4].Balances[0].Net != "0" ||
		after.Periods[4].Balances[1].Net != "0" {
		t.Fatalf("deletion rewrote prior states: %+v", after)
	}
	// A former member's historical states remain visible after membership removal.
	request(t, f.api, f.memberToken, "DELETE", fmt.Sprintf("%s/members/%d", f.path, f.memberID), "", 204)
	former := decode[balanceHistory](t, request(t, f.api, f.ownerToken, "GET", path, "", 200))
	if !reflect.DeepEqual(former, after) {
		t.Fatal("departing member erased historical balances")
	}
	if err := f.api.db.Exec("UPDATE groups SET history_started_at='2024-02-01T10:00:00Z' WHERE id=?",
		f.groupID).Error; err != nil {
		t.Fatal(err)
	}
	midday := decode[balanceHistory](
		t,
		request(
			t,
			f.api,
			f.ownerToken,
			"GET",
			f.path+"/analytics/balances?from=2024-02-01&to=2024-02-02&interval=day",
			"",
			200,
		),
	)
	if midday.OpeningAvailable || !midday.Periods[0].Partial || !midday.Periods[0].Available {
		t.Fatalf("partial coverage is not marked: %+v", midday)
	}
	future := time.Now().UTC().AddDate(0, 0, 2).Format(time.DateOnly)
	request(
		t,
		f.api,
		f.ownerToken,
		"GET",
		f.path+"/analytics/balances?from="+time.Now().UTC().Format(time.DateOnly)+"&to="+future,
		"",
		400,
	)
}

func TestLedgerAuditDeltasAndRollback(t *testing.T) {
	f := newReportFixture(t)
	created := f.create(t, 101, "2024-01-01", "food")
	var firstID uint
	if err := f.api.db.Table("ledger_events").Where("group_id=?", f.groupID).Select("id").
		Scan(&firstID).Error; err != nil {
		t.Fatal(err)
	}
	var original []struct {
		UserID uint
		Delta  string
	}
	if err := f.api.db.Table("ledger_event_balances").Where("event_id=?", firstID).
		Select("user_id,delta::text").Order("user_id").Scan(&original).Error; err != nil {
		t.Fatal(err)
	}
	// Move the payer to another member; the old and new allocations must both be represented.
	body := fmt.Sprintf((`{"description":"Replacement","paidBy":%d,"amount":201,` +
		`"splitType":"equal","participants":[{"userId":%d},{"userId":%d}]}`), f.memberID, f.ownerID, f.memberID)
	detail := fmt.Sprintf("%s/expenses/%d", f.path, created.ID)
	request(t, f.api, f.ownerToken, "PUT", detail, body, 200, created.Version)
	request(t, f.api, f.ownerToken, "PUT", detail, body, 409, created.Version)
	var deltas []struct {
		UserID uint
		Net    string
	}
	if err := f.api.db.Raw(`SELECT b.user_id,sum(b.delta)::text AS net FROM ledger_event_balances b
        JOIN ledger_events e ON e.id=b.event_id WHERE e.group_id=? GROUP BY b.user_id ORDER BY b.user_id
`, f.groupID).Scan(&deltas).Error; err != nil {
		t.Fatal(err)
	}
	if len(deltas) != 2 || deltas[0].Net != "-101" || deltas[1].Net != "101" {
		t.Fatalf("incorrect audit deltas after payer change: %+v", deltas)
	}
	var count int64
	if err := f.api.db.Table("ledger_events").Where("group_id=?", f.groupID).Count(&count).Error; err != nil ||
		count != 2 {
		t.Fatalf("failed mutation added an event: %d, %v", count, err)
	}
	var unchanged []struct {
		UserID uint
		Delta  string
	}
	if err := f.api.db.Table("ledger_event_balances").Where("event_id=?", firstID).
		Select("user_id,delta::text").Order("user_id").Scan(&unchanged).Error; err != nil {
		t.Fatal(err)
	}
	if !reflect.DeepEqual(original, unchanged) {
		t.Fatal("an update mutated the original audit event")
	}
	// Audit writes are part of the financial transaction; force one to fail.
	if err := f.api.db.Exec(
		"ALTER TABLE ledger_event_balances ADD CONSTRAINT test_audit_failure CHECK (delta <> 102)",
	).Error; err != nil {
		t.Fatal(err)
	}
	request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", f.body(204, "2024-01-01", "food"), 500)
	var expenseCount, shareCount, eventCount int64
	f.api.db.Table("expenses").Where("group_id=?", f.groupID).Count(&expenseCount)
	f.api.db.Table("expense_shares").
		Where("expense_id IN (SELECT id FROM expenses WHERE group_id=?)", f.groupID).
		Count(&shareCount)
	f.api.db.Table("ledger_events").Where("group_id=?", f.groupID).Count(&eventCount)
	if expenseCount != 1 || shareCount != 2 || eventCount != 2 {
		t.Fatalf(
			"failed audit left partial writes: expenses=%d shares=%d events=%d",
			expenseCount,
			shareCount,
			eventCount,
		)
	}
}

func TestSettlementAuditFailureRollsBack(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 200, "2024-01-01", "food")
	payment := fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":40}`, f.memberID, f.ownerID)
	if err := f.api.db.Exec(("ALTER TABLE ledger_events ADD CONSTRAINT test_settlement_failure " +
		"CHECK (kind <> 'settlement_created')")).Error; err != nil {
		t.Fatal(err)
	}
	request(t, f.api, f.memberToken, "POST", f.path+"/settlements", payment, 500)
	var count int64
	if err := f.api.db.Table("settlements").Where("group_id=?", f.groupID).Count(&count).Error; err != nil ||
		count != 0 {
		t.Fatalf("audit failure saved settlement: %d %v", count, err)
	}
	if err := f.api.db.Exec("ALTER TABLE ledger_events DROP CONSTRAINT test_settlement_failure").Error; err != nil {
		t.Fatal(err)
	}
	created := decode[expense.Settlement](
		t,
		request(t, f.api, f.memberToken, "POST", f.path+"/settlements", payment, 201),
	)
	if err := f.api.db.Exec(("ALTER TABLE ledger_events ADD CONSTRAINT test_undo_failure CHECK " +
		"(kind <> 'settlement_undone')")).Error; err != nil {
		t.Fatal(err)
	}
	request(t, f.api, f.memberToken, "DELETE", fmt.Sprintf("%s/settlements/%d", f.path, created.ID), "", 500)
	if err := f.api.db.Table("settlements").Where("group_id=?", f.groupID).Count(&count).Error; err != nil ||
		count != 1 {
		t.Fatalf("failed undo deleted settlement: %d %v", count, err)
	}
	if err := f.api.db.Table("ledger_events").Where("group_id=?", f.groupID).Count(&count).Error; err != nil ||
		count != 2 {
		t.Fatalf("failed operation left an audit event: %d %v", count, err)
	}
}
