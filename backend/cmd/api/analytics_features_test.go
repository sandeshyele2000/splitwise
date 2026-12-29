package main

import (
	"encoding/csv"
	"encoding/json"
	"fmt"
	"net/http/httptest"
	"reflect"
	"strings"
	"testing"
	"time"

	"split-wise/internal/expense"
)

type reportFixture struct {
	api                                          *API
	ownerID, memberID, groupID                   uint
	ownerToken, memberToken, outsiderToken, path string
}

func newReportFixture(t *testing.T) reportFixture {
	t.Helper()
	api := testAPI(t)
	owner, ownerToken := fixtureUser(t, api, "Owner")
	member, memberToken := fixtureUser(t, api, "Member")
	_, outsiderToken := fixtureUser(t, api, "Outsider")
	g := fixtureGroup(t, api, ownerToken)
	addMember(t, api, ownerToken, g.ID, member.ID, 201)
	return reportFixture{
		api:           api,
		ownerID:       owner.ID,
		memberID:      member.ID,
		groupID:       g.ID,
		ownerToken:    ownerToken,
		memberToken:   memberToken,
		outsiderToken: outsiderToken,
		path:          fmt.Sprintf("/api/groups/%d", g.ID),
	}
}

func (f reportFixture) body(amount int64, date, category string) string {
	return fmt.Sprintf((`{"description":"Meal","paidBy":%d,"amount":%d,` +
		`"splitType":"equal","participants":[{"userId":%d},{"userId":%d}],` +
		`"expenseDate":%q,"category":%q}`), f.ownerID, amount, f.ownerID, f.memberID, date, category)
}

func (f reportFixture) create(t *testing.T, amount int64, date, category string) expense.Expense {
	t.Helper()
	return decode[expense.Expense](
		t,
		request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", f.body(amount, date, category), 201),
	)
}

func rawAPIRequest(
	t *testing.T,
	api *API,
	token, method, path, body string,
	status int,
	headers map[string]string,
) *httptest.ResponseRecorder {
	t.Helper()
	req := httptest.NewRequest(method, path, strings.NewReader(body))
	req.Header.Set("Content-Type", "application/json")
	if token != "" {
		req.Header.Set("Authorization", "Bearer "+token)
	}
	for k, v := range headers {
		req.Header.Set(k, v)
	}
	res := httptest.NewRecorder()
	api.routes().ServeHTTP(res, req)
	if res.Code != status {
		t.Fatalf("%s %s returned %d, want %d: %s", method, path, res.Code, status, res.Body)
	}
	return res
}

func TestAnalyticsPersonalSummaryComparisonAndTrends(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 100, "2024-02-27", "food")
	f.create(t, 100, "2024-03-01", "food")
	f.create(t, 201, "2024-03-03", "transport")
	url := f.path + "/analytics?from=2024-03-01&to=2024-03-04&interval=day"
	r := decode[groupAnalytics](t, request(t, f.api, f.memberToken, "GET", url, "", 200))
	if r.TotalSpent != "301" || r.Summary.AverageExpense != "150.50" || r.Summary.LargestExpense != "201" {
		t.Fatalf("incorrect summary: %+v", r)
	}
	if r.Comparison.From != "2024-02-27" || r.Comparison.To != "2024-03-01" || r.Comparison.PreviousTotal != "100" ||
		r.Comparison.ChangeAmount != "201" ||
		*r.Comparison.ChangePercent != "201.00" {
		t.Fatalf("incorrect comparison: %+v", r.Comparison)
	}
	p := r.PersonalSpending
	if p.UserID != f.memberID || p.TotalSpent != "150" || p.Summary.AverageExpense != "75.00" ||
		p.Summary.LargestExpense != "100" ||
		p.Comparison.PreviousTotal != "50" ||
		*p.Comparison.ChangePercent != "200.00" {
		t.Fatalf("incorrect personal spending: %+v", p)
	}
	if !reflect.DeepEqual(p.SpendingByCategory, []categorySpending{{"transport", "100"}, {"food", "50"}}) {
		t.Fatalf("personal categories use expense totals: %+v", p.SpendingByCategory)
	}
	if !reflect.DeepEqual(
		r.SpendingOverTime,
		[]spendingPeriod{
			{"2024-03-01", "2024-03-02", "100", "100"},
			{"2024-03-02", "2024-03-03", "0", "100"},
			{"2024-03-03", "2024-03-04", "201", "301"},
		},
	) {
		t.Fatalf("incorrect cumulative series: %+v", r.SpendingOverTime)
	}
	if len(r.CategoryTrends) != 3 ||
		!reflect.DeepEqual(r.CategoryTrends[1].Categories, []categorySpending{{"transport", "0"}, {"food", "0"}}) ||
		r.CategoryTrends[2].Categories[0].Amount != "201" {
		t.Fatalf("incorrect category trends: %+v", r.CategoryTrends)
	}
	// An expense with zero previous spending has no meaningful growth percentage.
	zero := decode[groupAnalytics](
		t,
		request(t, f.api, f.ownerToken, "GET", f.path+"/analytics?from=2024-02-27&to=2024-02-28", "", 200),
	)
	if zero.Comparison.ChangePercent != nil || zero.Comparison.ChangeAmount != "100" {
		t.Fatalf("incorrect zero baseline: %+v", zero.Comparison)
	}
	empty := decode[groupAnalytics](
		t,
		request(t, f.api, f.ownerToken, "GET", f.path+"/analytics?from=2023-01-01&to=2023-01-02", "", 200),
	)
	if empty.Summary.AverageExpense != "0.00" || empty.Summary.LargestExpense != "0" ||
		*empty.Comparison.ChangePercent != "0.00" {
		t.Fatalf("incorrect empty summary: %+v", empty)
	}
	decrease := decode[groupAnalytics](
		t,
		request(t, f.api, f.ownerToken, "GET", f.path+"/analytics?from=2024-03-04&to=2024-03-07", "", 200),
	)
	if decrease.Comparison.ChangeAmount != "-301" || *decrease.Comparison.ChangePercent != "-100.00" {
		t.Fatalf("incorrect decrease: %+v", decrease.Comparison)
	}
	ancient := decode[groupAnalytics](
		t,
		request(t, f.api, f.ownerToken, "GET", f.path+"/analytics?from=0001-01-01&to=0001-01-02", "", 200),
	)
	if ancient.Comparison != nil {
		t.Fatal("out-of-range preceding dates must not be queried")
	}
}

func TestBudgetsLifecycleAndProgress(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 301, "2024-03-01", "food")
	f.create(t, 100, "2024-03-02", "transport")
	f.create(t, 900, "2024-04-01", "food")
	path := f.path + "/budgets"
	body := `{"from":"2024-03-01","to":"2024-04-01","amount":300}`
	request(t, f.api, f.memberToken, "POST", path, body, 403)
	request(t, f.api, f.outsiderToken, "GET", path, "", 403)
	request(t, f.api, "", "GET", path, "", 401)
	b := decode[budgetProgress](t, request(t, f.api, f.ownerToken, "POST", path, body, 201))
	if b.Category != "all" || b.Amount != 300 || b.Version != 1 || b.Spent != "401" || b.Remaining != "-101" ||
		b.UtilizationPercent != "133.67" {
		t.Fatalf("incorrect budget progress: %+v", b)
	}
	request(t, f.api, f.ownerToken, "POST", path, body, 409)
	category := decode[budgetProgress](
		t,
		request(t, f.api, f.ownerToken, "POST", path, (`{"from":"2024-03-01","to":"2024-04-01","category":"food",`+
			`"amount":1000}`), 201),
	)
	if category.Spent != "301" || category.Remaining != "699" || category.UtilizationPercent != "30.10" {
		t.Fatalf("category filtering failed: %+v", category)
	}
	listed := decode[[]budgetProgress](t, request(t, f.api, f.memberToken, "GET", path+"?limit=1&offset=0", "", 200))
	if len(listed) != 1 || listed[0].ID != category.ID {
		t.Fatalf("budget pagination: %+v", listed)
	}
	detail := fmt.Sprintf("%s/%d", path, b.ID)
	request(t, f.api, f.memberToken, "GET", detail, "", 200)
	request(t, f.api, f.ownerToken, "PUT", detail, body, 400)
	request(t, f.api, f.memberToken, "DELETE", detail, "", 403)
	version := map[string]string{"Budget-Version": "1"}
	updatedBody := `{"from":"2024-03-01","to":"2024-04-01","amount":1000}`
	updated := decode[budgetProgress](
		t,
		rawAPIRequest(t, f.api, f.ownerToken, "PUT", detail, updatedBody, 200, version),
	)
	if updated.Version != 2 || updated.Remaining != "599" {
		t.Fatalf("incorrect update: %+v", updated)
	}
	conflict := rawAPIRequest(t, f.api, f.ownerToken, "PUT", detail, updatedBody, 409, version)
	if decode[struct{ Code string }](t, conflict).Code != "budget_version_conflict" {
		t.Fatal("missing budget conflict code")
	}
	rawAPIRequest(t, f.api, f.ownerToken, "DELETE", detail, "", 409, version)
	rawAPIRequest(t, f.api, f.ownerToken, "DELETE", detail, "", 400, map[string]string{"Budget-Version": "0"})
	rawAPIRequest(t, f.api, f.ownerToken, "DELETE", detail, "", 204, map[string]string{"Budget-Version": "2"})
	request(t, f.api, f.ownerToken, "GET", detail, "", 404)
	request(t, f.api, f.ownerToken, "GET", path+"/bad", "", 400)
	other := fixtureGroup(t, f.api, f.ownerToken)
	request(t, f.api, f.ownerToken, "GET", fmt.Sprintf("/api/groups/%d/budgets/%d", other.ID, category.ID), "", 404)
	// The remaining category budget updates immediately after a new expense.
	f.create(t, 99, "2024-03-03", "food")
	progress := decode[budgetProgress](
		t,
		request(t, f.api, f.memberToken, "GET", fmt.Sprintf("%s/%d", path, category.ID), "", 200),
	)
	if progress.Spent != "400" || progress.UtilizationPercent != "40.00" {
		t.Fatalf("stale budget progress: %+v", progress)
	}
}

func TestBudgetValidation(t *testing.T) {
	api := &API{}
	for _, body := range []string{`{}`, `{"from":null,"to":"2024-04-01","amount":1}`,
		`{"from":"2024-03-01","to":"2024-03-01","amount":1}`,
		`{"from":"2024-03-01","to":"2024-04-01","amount":0}`,
		`{"from":"2024-03-01","to":"2024-04-01","amount":1000000000001}`,
		(`{"from":"2024-03-01","to":"2024-04-01","amount":1,` +
			`"category":"bad"}`), `{"from":"2024-01-01","to":"2025-01-02","amount":1}`,
		`{"from":"2024-01-01","to":"2024-02-01","amount":1,"id":1}`} {
		req := httptest.NewRequest("POST", "/", strings.NewReader(body))
		res := httptest.NewRecorder()
		api.createBudgetHandler(res, req)
		assertResponse(t, res, 400)
	}
}

func TestSettlementAnalytics(t *testing.T) {
	f := newReportFixture(t)
	idle, _ := fixtureUser(t, f.api, "Idle")
	addMember(t, f.api, f.ownerToken, f.groupID, idle.ID, 201)
	f.create(t, 200, "2024-01-01", "food")
	other := fixtureGroup(t, f.api, f.ownerToken)
	addMember(t, f.api, f.ownerToken, other.ID, f.memberID, 201)
	request(
		t,
		f.api,
		f.ownerToken,
		"POST",
		fmt.Sprintf("/api/groups/%d/expenses", other.ID),
		f.body(1000, "2024-01-01", "food"),
		201,
	)
	now := time.Now().UTC()
	from := now.Format(time.DateOnly)
	to := now.AddDate(0, 0, 1).Format(time.DateOnly)
	path := f.path + "/analytics/settlements?from=" + from + "&to=" + to
	empty := decode[settlementSummary](t, request(t, f.api, f.memberToken, "GET", path, "", 200))
	if empty.TotalRepaid != "0" || empty.Outstanding != "100" {
		t.Fatalf("incorrect outstanding balance: %+v", empty)
	}
	payment := fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":40}`, f.memberID, f.ownerID)
	created := decode[expense.Settlement](
		t,
		request(t, f.api, f.memberToken, "POST", f.path+"/settlements", payment, 201),
	)
	r := decode[settlementSummary](t, request(t, f.api, f.ownerToken, "GET", path, "", 200))
	if r.TotalRepaid != "40" || r.SettlementCount != 1 || r.Outstanding != "60" ||
		r.ByMember[0].SettledReceived != "40" ||
		r.ByMember[1].SettledPaid != "40" ||
		r.ByMember[0].OutstandingNet != "60" ||
		r.ByMember[1].OutstandingNet != "-60" {
		t.Fatalf("incorrect settlement summary: %+v", r)
	}
	balances := decode[struct{ Balances []expense.Balance }](
		t,
		request(t, f.api, f.ownerToken, "GET", f.path+"/balances", "", 200),
	).Balances
	if len(r.ByMember) != len(balances) || len(balances) != 3 {
		t.Fatalf("expected all members, including idle member: %+v", r.ByMember)
	}
	for i, balance := range balances {
		if r.ByMember[i].UserID != balance.UserID || r.ByMember[i].OutstandingNet != fmt.Sprint(balance.Net) {
			t.Fatalf("settlement analytics disagrees with balances: member=%+v balance=%+v", r.ByMember[i], balance)
		}
	}
	past := decode[settlementSummary](
		t,
		request(t, f.api, f.ownerToken, "GET", f.path+"/analytics/settlements?from=2023-01-01&to=2023-01-02", "", 200),
	)
	if past.TotalRepaid != "0" || past.Outstanding != "60" {
		t.Fatalf("repayments are range-filtered; outstanding is current: %+v", past)
	}
	request(t, f.api, f.memberToken, "DELETE", fmt.Sprintf("%s/settlements/%d", f.path, created.ID), "", 204)
	after := decode[settlementSummary](t, request(t, f.api, f.ownerToken, "GET", path, "", 200))
	if !reflect.DeepEqual(empty, after) {
		t.Fatalf("undo must restore settlement summary: %+v", after)
	}
}

func TestSettlementAnalyticsBeyondInt64(t *testing.T) {
	f := newReportFixture(t)
	// Lift the per-expense cap only in this test's temporary table. Two large
	// rows simulate an aggregate that would otherwise require millions of rows.
	if err := f.api.db.Exec("ALTER TABLE expenses DROP CONSTRAINT expenses_amount_check").Error; err != nil {
		t.Fatal(err)
	}
	if err := f.api.db.Exec(`
INSERT INTO expenses(group_id,paid_by,created_by,description,amount,split_type,expense_date)
        SELECT ?,?,?,'Large balance',9223372036854775807,'exact',DATE '2024-01-01' FROM
        generate_series(1,2)
`, f.groupID, f.ownerID, f.ownerID).Error; err != nil {
		t.Fatal(err)
	}
	if err := f.api.db.Exec(`INSERT INTO expense_shares(expense_id,user_id,amount)
        SELECT id,?,amount FROM expenses WHERE group_id=?`, f.memberID, f.groupID).Error; err != nil {
		t.Fatal(err)
	}
	if err := f.api.db.Exec(`INSERT INTO settlements(group_id,from_user_id,to_user_id,amount,created_by,created_at)
        VALUES (?,?,?,2,?,TIMESTAMPTZ '2024-01-02 00:00:00+00')`, f.groupID, f.memberID, f.ownerID,
		f.memberID).Error; err != nil {
		t.Fatal(err)
	}
	path := f.path + "/analytics/settlements?from=2024-01-01&to=2024-02-01"
	r := decode[settlementSummary](t, request(t, f.api, f.ownerToken, "GET", path, "", 200))
	if r.Outstanding != "18446744073709551612" || r.TotalRepaid != "2" || r.SettlementCount != 1 ||
		!reflect.DeepEqual(r.ByMember, []settlementMemberSummary{
			{UserID: f.ownerID, SettledPaid: "0", SettledReceived: "2", OutstandingNet: "18446744073709551612"},
			{UserID: f.memberID, SettledPaid: "2", SettledReceived: "0", OutstandingNet: "-18446744073709551612"},
		}) {
		t.Fatalf("analytics lost numeric range: %+v", r)
	}
	// The balances endpoint must still reject values it cannot represent as int64.
	request(t, f.api, f.ownerToken, "GET", f.path+"/balances", "", 500)
	request(t, f.api, f.ownerToken, "GET", path, "", 200)
}

func TestAnalyticsCSV(t *testing.T) {
	f := newReportFixture(t)
	body := map[string]any{
		"description":  "=HYPERLINK(\"example\")",
		"paidBy":       f.ownerID,
		"amount":       101,
		"splitType":    "equal",
		"participants": []map[string]uint{{"userId": f.ownerID}, {"userId": f.memberID}},
		"expenseDate":  "2024-03-01",
		"category":     "food",
	}
	encoded, _ := json.Marshal(body)
	request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", string(encoded), 201)
	body["description"] = "A meal, with \"quotes\"\nand a newline"
	encoded, _ = json.Marshal(body)
	request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", string(encoded), 201)
	f.create(t, 999, "2024-04-01", "other")
	path := f.path + "/analytics/export.csv?from=2024-03-01&to=2024-04-01"
	res := rawAPIRequest(t, f.api, f.memberToken, "GET", path, "", 200, nil)
	if res.Header().Get("Content-Type") != "text/csv; charset=utf-8" ||
		!strings.Contains(res.Header().Get("Content-Disposition"), "attachment;") {
		t.Fatalf("incorrect CSV headers: %+v", res.Header())
	}
	rows, err := csv.NewReader(res.Body).ReadAll()
	if err != nil {
		t.Fatal(err)
	}
	if len(rows) != 3 || len(rows[0]) != 9 || rows[1][3] != "'=HYPERLINK(\"example\")" || rows[1][5] != "101" ||
		rows[1][7] != "50" ||
		rows[2][3] != body["description"] {
		t.Fatalf("incorrect CSV: %+v", rows)
	}
	empty := rawAPIRequest(
		t,
		f.api,
		f.ownerToken,
		"GET",
		f.path+"/analytics/export.csv?from=2023-01-01&to=2023-02-01",
		"",
		200,
		nil,
	)
	emptyRows, err := csv.NewReader(empty.Body).ReadAll()
	if err != nil || len(emptyRows) != 1 {
		t.Fatalf("empty CSV must contain its header: %v, %v", emptyRows, err)
	}
	for _, value := range []string{"+SUM(1)", "-1+2", "@SUM(1)", "\ttext", "\ntext", "  =SUM(1)"} {
		if !strings.HasPrefix(csvText(value), "'") {
			t.Errorf("unescaped formula: %q", value)
		}
	}
	if err := f.api.db.Exec(`
INSERT INTO expenses(group_id,paid_by,created_by,description,amount,split_type,expense_date)
        SELECT ?,?,?,'Bulk',1,'equal',DATE '2024-03-02' FROM generate_series(1,10001)
`, f.groupID, f.ownerID, f.ownerID).Error; err != nil {
		t.Fatal(err)
	}
	tooLarge := rawAPIRequest(t, f.api, f.ownerToken, "GET", path, "", 422, nil)
	if decode[struct{ Code string }](t, tooLarge).Code != "export_too_large" {
		t.Fatal("large exports must fail explicitly")
	}
}

func TestAnalyticsEndpointsAccess(t *testing.T) {
	f := newReportFixture(t)
	for _, suffix := range []string{"/analytics", "/analytics/settlements", "/analytics/balances",
		"/analytics/export.csv"} {
		path := f.path + suffix + "?from=2024-01-01&to=2024-02-01"
		request(t, f.api, "", "GET", path, "", 401)
		request(t, f.api, f.outsiderToken, "GET", path, "", 403)
		request(t, f.api, f.memberToken, "GET", f.path+suffix+"?from=bad&to=2024-02-01", "", 400)
		request(t, f.api, f.memberToken, "GET", "/api/groups/999999"+suffix+"?from=2024-01-01&to=2024-02-01", "", 404)
	}
}

func TestPersonalSpendingExcludesPayerOnlyExpenses(t *testing.T) {
	f := newReportFixture(t)
	body := fmt.Sprintf((`{"description":"Paid for someone else","paidBy":%d,"amount":200,` +
		`"splitType":"equal","participants":[{"userId":%d}],` +
		`"expenseDate":"2024-01-01"}`), f.ownerID, f.memberID)
	request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", body, 201)
	url := f.path + "/analytics?from=2024-01-01&to=2024-02-01"
	r := decode[groupAnalytics](t, request(t, f.api, f.ownerToken, "GET", url, "", 200))
	if r.PersonalSpending.TotalSpent != "0" || r.PersonalSpending.ExpenseCount != 0 ||
		r.SpendingByMember[0].Paid != "200" ||
		r.SpendingByMember[0].Share != "0" {
		t.Fatalf("paid upfront incorrectly counted as personal spending: %+v", r)
	}
	zero := fmt.Sprintf((`{"description":"Zero allocation","paidBy":%d,"amount":200,` +
		`"splitType":"exact","participants":[{"userId":%d,"amount":0},` +
		`{"userId":%d,"amount":200}],"expenseDate":"2024-01-01"}`), f.ownerID, f.ownerID, f.memberID)
	request(t, f.api, f.ownerToken, "POST", f.path+"/expenses", zero, 201)
	r = decode[groupAnalytics](t, request(t, f.api, f.ownerToken, "GET", url, "", 200))
	if r.PersonalSpending.ExpenseCount != 1 || r.PersonalSpending.TotalSpent != "0" ||
		r.PersonalSpending.Summary.AverageExpense != "0.00" ||
		len(r.PersonalSpending.SpendingByCategory) != 0 {
		t.Fatalf("zero share handling: %+v", r.PersonalSpending)
	}
}
