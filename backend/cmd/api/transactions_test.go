package main

import (
	"encoding/base64"
	"encoding/json"
	"fmt"
	"net/http/httptest"
	"net/url"
	"reflect"
	"strings"
	"testing"
	"time"

	"split-wise/internal/avatar"
	"split-wise/internal/expense"
	"split-wise/internal/group"
)

func TestTransactionQueryValidation(t *testing.T) {
	valid := transactionCursor{CreatedAt: time.Now().UTC(), Type: "expense", ID: 1}
	encode := func(value transactionCursor) string {
		data, err := json.Marshal(value)
		if err != nil {
			t.Fatal(err)
		}
		return base64.RawURLEncoding.EncodeToString(data)
	}
	for _, query := range []string{
		"limit=0", "limit=101", "limit=abc", "offset=0", "type=other",
		"cursor=", "cursor=bad!", "cursor=" + strings.Repeat("a", 513),
		"cursor=" + encode(transactionCursor{}),
		"type=settlement&cursor=" + encode(valid),
	} {
		if _, _, _, err := transactionQuery(httptest.NewRequest("GET", "/api/transactions?"+query, nil)); err == nil {
			t.Errorf("accepted invalid query %q", query)
		}
	}
	limit, filter, cursor, err := transactionQuery(
		httptest.NewRequest("GET", "/api/transactions?limit=100&cursor="+encode(valid), nil),
	)
	if err != nil || limit != 100 || filter != "" || cursor.ID != 1 {
		t.Fatalf("valid cursor rejected: %d %s %+v %v", limit, filter, cursor, err)
	}
	for _, id := range []uint64{0, 1 << 63} {
		invalid := valid
		invalid.ID = id
		if _, _, _, err := transactionQuery(httptest.NewRequest("GET", "/api/transactions?cursor="+
			encode(invalid), nil)); err == nil {
			t.Fatalf("accepted invalid cursor ID %d", id)
		}
	}
}

func TestTransactionsPersonalScopeAndRecordChanges(t *testing.T) {
	f := newReportFixture(t)
	config := avatar.Config{Version: 4, Skin: "tan", Hair: "curls", HairColor: "ink",
		Expression: "soft_smile", Body: "regular", EyeColor: "brown", Outfit: "hoodie",
		OutfitColor: "blue", Accessory: "none", Background: "mint"}
	encoded, err := json.Marshal(config)
	if err != nil {
		t.Fatal(err)
	}
	update := f.api.db.Exec("UPDATE users SET avatar = ?::jsonb WHERE id = ?", string(encoded), f.memberID)
	if err := update.Error; err != nil {
		t.Fatal(err)
	}
	first := f.create(t, 501, "2024-01-01", "food")
	third, thirdToken := fixtureUser(t, f.api, "Third")
	addMember(t, f.api, f.ownerToken, f.groupID, third.ID, 201)
	if err := f.api.db.Exec(
		"UPDATE users SET avatar = ?::jsonb WHERE id = ?", string(encoded), third.ID,
	).Error; err != nil {
		t.Fatal(err)
	}
	if err := f.api.db.Exec("UPDATE expenses SET created_by = ? WHERE id = ?", third.ID, first.ID).Error; err != nil {
		t.Fatal(err)
	}
	// This member can see the group but did not pay or share this expense.
	thirdPage := decode[transactionPage](t, request(t, f.api, thirdToken, "GET", "/api/transactions", "", 200))
	if len(thirdPage.Items) != 0 || thirdPage.Items == nil || thirdPage.NextCursor != nil {
		t.Fatalf("unrelated group activity leaked: %+v", thirdPage)
	}
	owner := decode[transactionPage](t, request(t, f.api, f.ownerToken, "GET", "/api/transactions", "", 200))
	member := decode[transactionPage](t, request(t, f.api, f.memberToken, "GET", "/api/transactions", "", 200))
	if owner.UserID != f.ownerID || len(owner.Items) != 1 || len(member.Items) != 1 {
		t.Fatalf("missing personal expense: owner=%+v member=%+v", owner, member)
	}
	item := member.Items[0]
	if item.Actor == nil || item.Actor.ID != third.ID || item.Actor.Name != "Third" ||
		item.Actor.Avatar == nil || *item.Actor.Avatar != config {
		t.Fatalf("recorder must differ from payer: %+v", item)
	}
	if item.Type != "expense" || item.ID != first.ID || item.GroupID != f.groupID || item.GroupName != "Trip" ||
		item.Currency != "INR" || item.Amount != 501 || item.YourShare == nil || *item.YourShare != 250 ||
		item.Payer.ID != f.ownerID || item.Payer.Name != "Owner" || item.Payee != nil || item.Description != "Meal" {
		t.Fatalf("incorrect expense contract: %+v", item)
	}
	if *owner.Items[0].YourShare != 251 {
		t.Fatal("payer share used a rounded total")
	}
	// A payer omitted from the split still sees the expense with a zero share.
	body := fmt.Sprintf((`{"description":"Gift","paidBy":%d,"amount":200,` +
		`"splitType":"equal","participants":[{"userId":%d}]}`), f.ownerID, f.memberID)
	gift := decode[expense.Expense](t, request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", body, 201))
	owner = decode[transactionPage](t, request(t, f.api, f.ownerToken, "GET", "/api/transactions", "", 200))
	if len(owner.Items) != 2 || owner.Items[0].ID != gift.ID || *owner.Items[0].YourShare != 0 {
		t.Fatalf("payer-only expense missing: %+v", owner)
	}
	payment := fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":100}`, f.memberID, f.ownerID)
	settled := decode[expense.Settlement](
		t,
		request(t, f.api, f.memberToken, "POST", f.path+"/settlements", payment, 201),
	)
	settlements := decode[transactionPage](
		t,
		request(t, f.api, f.ownerToken, "GET", "/api/transactions?type=settlement", "", 200),
	)
	if len(settlements.Items) != 1 || settlements.Items[0].ID != settled.ID || settlements.Items[0].YourShare != nil ||
		settlements.Items[0].Payer.ID != f.memberID || settlements.Items[0].Payee == nil ||
		settlements.Items[0].Payee.ID != f.ownerID {
		t.Fatalf("incorrect settlement contract: %+v", settlements)
	}
	if settlements.Items[0].Payer.Avatar == nil || *settlements.Items[0].Payer.Avatar != config {
		t.Fatal("settlement omitted the paying member's saved avatar")
	}
	outside := decode[transactionPage](
		t,
		request(t, f.api, f.outsiderToken, "GET", "/api/transactions?userId="+fmt.Sprint(f.ownerID), "", 200),
	)
	if len(outside.Items) != 0 {
		t.Fatal("another user's transactions leaked")
	}
	request(t, f.api, f.memberToken, "DELETE", fmt.Sprintf("%s/settlements/%d", f.path, settled.ID), "", 204)
	// An edit updates the existing row; a delete removes it. This is not an audit feed.
	updated := decode[expense.Expense](
		t,
		request(
			t,
			f.api,
			f.ownerToken,
			"PUT",
			fmt.Sprintf("%s/expenses/%d", f.path, first.ID),
			f.body(600, "2024-01-01", "food"),
			200,
			first.Version,
		),
	)
	request(t, f.api, f.ownerToken, "DELETE", fmt.Sprintf("%s/expenses/%d", f.path, gift.ID), "", 204, gift.Version)
	page := decode[transactionPage](t, request(t, f.api, f.ownerToken, "GET", "/api/transactions", "", 200))
	if len(page.Items) != 1 || page.Items[0].ID != updated.ID || page.Items[0].Amount != 600 {
		t.Fatalf("history did not reflect edits/deletions: %+v", page)
	}
	// A stale share alone must never bypass current membership authorization.
	// The schema prevents removing participants with financial history, so exercise
	// membership scoping by moving the record to a group the viewer does not belong to.
	other := fixtureGroup(t, f.api, f.ownerToken)
	if err := f.api.db.Exec("UPDATE expenses SET group_id=? WHERE id=?", other.ID, first.ID).Error; err != nil {
		t.Fatal(err)
	}
	revoked := decode[transactionPage](t, request(t, f.api, f.memberToken, "GET", "/api/transactions", "", 200))
	if len(revoked.Items) != 0 {
		t.Fatal("stale shares bypassed current membership")
	}
}

func TestTransactionsCursorPagingAcrossTypesAndGroups(t *testing.T) {
	f := newReportFixture(t)
	first := f.create(t, 600, "2024-01-01", "food")
	second := f.create(t, 600, "2024-01-02", "food")
	other := decode[group.Group](
		t,
		request(t, f.api, f.ownerToken, "POST", "/api/groups", `{"name":"Japan","currency":"JPY"}`, 201),
	)
	body := fmt.Sprintf((`{"description":"Train","paidBy":%d,"amount":999,` +
		`"splitType":"equal","participants":[{"userId":%d}]}`), f.ownerID, f.ownerID)
	third := decode[expense.Expense](
		t,
		request(t, f.api, f.ownerToken, "POST", fmt.Sprintf("/api/groups/%d/expenses", other.ID), body, 201),
	)
	payment := fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":100}`, f.memberID, f.ownerID)
	settled := decode[expense.Settlement](
		t,
		request(t, f.api, f.memberToken, "POST", f.path+"/settlements", payment, 201),
	)
	// Same timestamp and overlapping table IDs must still page deterministically.
	stamp := time.Date(2024, 1, 3, 12, 0, 0, 123456000, time.UTC)
	if err := f.api.db.Exec("UPDATE expenses SET created_at=?", stamp).Error; err != nil {
		t.Fatal(err)
	}
	if err := f.api.db.Exec("UPDATE settlements SET created_at=?", stamp).Error; err != nil {
		t.Fatal(err)
	}
	page := decode[transactionPage](t, request(t, f.api, f.ownerToken, "GET", "/api/transactions?limit=2", "", 200))
	if len(page.Items) != 2 || page.NextCursor == nil || page.Items[0].Type != "settlement" ||
		page.Items[0].ID != settled.ID ||
		page.Items[1].ID != third.ID ||
		page.Items[1].Currency != "JPY" {
		t.Fatalf("incorrect merged ordering: %+v", page)
	}
	// A new first-page insertion must not shift the cursor's next page.
	f.create(t, 100, "2024-01-04", "food")
	next := decode[transactionPage](
		t,
		request(
			t,
			f.api,
			f.ownerToken,
			"GET",
			"/api/transactions?limit=2&cursor="+url.QueryEscape(*page.NextCursor),
			"",
			200,
		),
	)
	if len(next.Items) != 2 || next.Items[0].ID != second.ID || next.Items[1].ID != first.ID || next.NextCursor != nil {
		t.Fatalf("cursor skipped or duplicated a transaction: %+v", next)
	}
	filtered := decode[transactionPage](
		t,
		request(t, f.api, f.ownerToken, "GET", "/api/transactions?type=expense&limit=2", "", 200),
	)
	if len(filtered.Items) != 2 || filtered.NextCursor == nil {
		t.Fatalf("incorrect filtered page: %+v", filtered)
	}
	for _, item := range filtered.Items {
		if item.Type != "expense" {
			t.Fatal("filter returned a settlement")
		}
	}
	request(
		t,
		f.api,
		f.ownerToken,
		"GET",
		"/api/transactions?type=settlement&cursor="+url.QueryEscape(*filtered.NextCursor),
		"",
		400,
	)
	// Even a copied valid cursor from another account cannot reveal its records.
	empty := decode[transactionPage](
		t,
		request(
			t,
			f.api,
			f.outsiderToken,
			"GET",
			"/api/transactions?cursor="+url.QueryEscape(*page.NextCursor),
			"",
			200,
		),
	)
	if !reflect.DeepEqual(empty.Items, []transaction{}) || empty.NextCursor != nil {
		t.Fatal("cursor crossed account boundaries")
	}
}
