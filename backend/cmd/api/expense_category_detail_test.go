package main

import (
	"encoding/json"
	"fmt"
	"net/http/httptest"
	"split-wise/internal/expense"
	"strings"
	"testing"
)

func TestExpenseOtherDetailValidation(t *testing.T) {
	for _, test := range []struct {
		detail string
		valid  bool
	}{
		{"", true}, {"  MeDiCal   Care ", true}, {strings.Repeat("é", 80), true},
		{strings.Repeat("é", 81), false},
	} {
		data, _ := json.Marshal(map[string]any{
			"description": "Example", "paidBy": 1, "amount": 100, "splitType": "equal",
			"participants": []map[string]int{{"userId": 1}}, "category": "OTHER", "categoryDetail": test.detail,
		})
		res := httptest.NewRecorder()
		req := httptest.NewRequest("POST", "/", strings.NewReader(string(data)))
		req.Header.Set("Content-Type", "application/json")
		input, _, ok := decodeExpense(res, req)
		if ok != test.valid {
			t.Fatalf("detail length %d: status %d", len(test.detail), res.Code)
		}
		normalized := expense.NormalizeCategoryDetail(test.detail)
		if ok && (input.Category != expense.CategoryOther || *input.CategoryDetail != normalized) {
			t.Fatalf("detail was not normalized: %+v", input)
		}
	}
}

func TestOtherDetailPersistsAndAnalyticsUsesPersonalCategoryDays(t *testing.T) {
	f := newReportFixture(t)
	body := strings.TrimSuffix(f.body(400, "2026-12-10", "OTHER"), "}") + `,"categoryDetail":"  Medical CARE "}`
	record := decode[expense.Expense](t, request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", body, 201))
	if record.CategoryDetail != "medical care" {
		t.Fatalf("detail not saved: %+v", record)
	}
	saved := decode[expense.Expense](t, request(t, f.api, f.memberToken, "GET",
		fmt.Sprintf("%s/expenses/%d", f.path, record.ID), "", 200))
	if saved.CategoryDetail != "medical care" {
		t.Fatal("detail missing after reopening")
	}
	f.create(t, 200, "2026-12-10", "food")
	result := decode[personalAnalytics](t, request(t, f.api, f.memberToken, "GET",
		"/api/me/analytics?from=2026-12-01&to=2027-01-01", "", 200))
	rows := result.Currencies[0].CategorySpendingByDay
	if len(rows) != 2 || rows[0].Amount != "100" || rows[1].Amount != "200" ||
		rows[1].CategoryDetail != "medical care" {
		t.Fatalf("wrong allocated category trend: %+v", rows)
	}
	// A legacy update omitting the detail keeps it; switching away clears it.
	path := fmt.Sprintf("%s/expenses/%d", f.path, record.ID)
	rawAPIRequest(t, f.api, f.ownerToken, "PUT", path, f.body(400, "2026-12-10", "other"), 200,
		map[string]string{"Expense-Version": fmt.Sprint(record.Version)})
	kept := decode[expense.Expense](t, request(t, f.api, f.ownerToken, "GET", path, "", 200))
	if kept.CategoryDetail != "medical care" {
		t.Fatal("legacy update erased detail")
	}
	rawAPIRequest(t, f.api, f.ownerToken, "PUT", path, f.body(400, "2026-12-10", "food"), 200,
		map[string]string{"Expense-Version": fmt.Sprint(kept.Version)})
	cleared := decode[expense.Expense](t, request(t, f.api, f.ownerToken, "GET", path, "", 200))
	if cleared.CategoryDetail != "" {
		t.Fatal("non-Other expense retained detail")
	}
}
