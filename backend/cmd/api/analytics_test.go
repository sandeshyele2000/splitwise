package main

import (
	"fmt"
	"net/http/httptest"
	"reflect"
	"strings"
	"testing"
	"time"

	"split-wise/internal/expense"
)

func TestAnalyticsQueryValidation(t *testing.T) {
	for _, query := range []string{
		"", "from=2024-01-01", "from=2024-02-30&to=2024-03-01",
		"from=0000-01-01&to=0001-01-01", "from=2024-1-01&to=2024-03-01",
		"from=2024-01-01&to=2024-01-01", "from=2024-02-01&to=2024-01-01",
		"from=2024-01-01&to=2025-01-02", "from=2024-01-01&to=2024-02-01&interval=week",
		"from=2024-01-01&to=2024-02-01&interval=", "from=2024-01-01&to=2024-02-01&limit=20",
		"from=2024-01-01&from=2024-01-02&to=2024-02-01", "from=2024-01-01&to=2024-02-01&interval=day&interval=month",
		"from=2024-01-01&to=2024-02-01&bad=%zz",
	} {
		t.Run(query, func(t *testing.T) {
			req := httptest.NewRequest("GET", "/?"+query, nil)
			req.SetPathValue("id", "1")
			res := httptest.NewRecorder()
			(&API{}).groupAnalyticsHandler(res, req)
			assertResponse(t, res, 400)
			if code := decode[struct{ Code string }](t, res).Code; code != "invalid_analytics_query" {
				t.Fatalf("unexpected code: %q", code)
			}
		})
	}
	for _, interval := range []string{"day", "month"} {
		query, err := parseAnalyticsQuery(
			httptest.NewRequest("GET", "/?from=2024-01-01&to=2025-01-01&interval="+interval, nil),
		)
		if err != nil || len(query.periods()) == 0 {
			t.Fatalf("366-day range should be accepted: %v", err)
		}
	}
	query, err := parseAnalyticsQuery(httptest.NewRequest("GET", "/?from=2024-02-28&to=2024-03-02&interval=day", nil))
	if err != nil || !reflect.DeepEqual(query.periods(), []spendingPeriod{
		{
			"2024-02-28",
			"2024-02-29",
			"0",
			"0",
		}, {"2024-02-29", "2024-03-01", "0", "0"}, {"2024-03-01", "2024-03-02", "0", "0"},
	}) {
		t.Fatalf("unexpected leap-day periods: %+v, %v", query.periods(), err)
	}
}

func TestExpenseMetadataValidation(t *testing.T) {
	for _, field := range []string{
		`"expenseDate":null`, `"expenseDate":""`, `"expenseDate":"2025-02-29"`,
		`"expenseDate":"0000-01-01"`, `"expenseDate":"2024-01-01T00:00:00Z"`,
		`"expenseDate":123`, `"category":null`, `"category":""`, `"category":"Food"`, `"category":[]`,
	} {
		body := `{"paidBy":1,"description":"Meal","amount":101,"splitType":"equal",` +
			`"participants":[{"userId":1}],` + field + `}`
		for _, handler := range []string{"create", "update"} {
			t.Run(handler+field, func(t *testing.T) {
				req := httptest.NewRequest("POST", "/", strings.NewReader(body))
				res := httptest.NewRecorder()
				api := &API{}
				if handler == "create" {
					api.createExpenseHandler(res, req)
				} else {
					api.updateExpenseHandler(res, req)
				}
				assertResponse(t, res, 400)
			})
		}
	}
}

func TestGroupAnalytics(t *testing.T) {
	api := testAPI(t)
	alice, token := fixtureUser(t, api, "Alice")
	bob, bobToken := fixtureUser(t, api, "Bob")
	idle, _ := fixtureUser(t, api, "Idle")
	_, outsiderToken := fixtureUser(t, api, "Outsider")
	g := fixtureGroup(t, api, token)
	addMember(t, api, token, g.ID, bob.ID, 201)
	addMember(t, api, token, g.ID, idle.ID, 201)
	path := fmt.Sprintf("/api/groups/%d", g.ID)
	body := func(amount int64, date, category string) string {
		return fmt.Sprintf((`{"description":"Meal","paidBy":%d,"amount":%d,` +
			`"splitType":"equal","participants":[{"userId":%d},{"userId":%d}],` +
			`"expenseDate":%q,"category":%q}`), alice.ID, amount, alice.ID, bob.ID, date, category)
	}
	create := func(amount int64, date, category string) expense.Expense {
		return decode[expense.Expense](
			t,
			request(t, api, token, "POST", path+"/expenses", body(amount, date, category), 201),
		)
	}
	url := path + "/analytics?from=2024-02-15&to=2024-04-02"
	request(t, api, "", "GET", url, "", 401)
	request(t, api, outsiderToken, "GET", url, "", 403)
	request(t, api, token, "GET", "/api/groups/999999/analytics?from=2024-02-15&to=2024-04-02", "", 404)
	request(t, api, token, "GET", "/api/groups/invalid/analytics?from=2024-02-15&to=2024-04-02", "", 400)
	emptyResponse := request(t, api, bobToken, "GET", url, "", 200)
	if strings.Contains(emptyResponse.Body.String(), `"spendingByCategory":null`) {
		t.Fatalf("empty arrays must not be null: %s", emptyResponse.Body)
	}
	empty := decode[groupAnalytics](t, emptyResponse)
	if empty.TotalSpent != "0" || empty.ExpenseCount != 0 || len(empty.SpendingByCategory) != 0 ||
		len(empty.SpendingByMember) != 3 ||
		empty.SpendingByMember[2].Share != "0" {
		t.Fatalf("unexpected empty report: %+v", empty)
	}
	first := create(101, "2024-02-15", "food")
	create(100, "2024-02-29", "transport")
	create(1, "2024-04-01", "transport")
	create(999, "2024-02-14", "other")
	create(999, "2024-04-02", "other")
	// An expense in another group, even with the same payer, is excluded.
	other := fixtureGroup(t, api, token)
	addMember(t, api, token, other.ID, bob.ID, 201)
	request(
		t,
		api,
		token,
		"POST",
		fmt.Sprintf("/api/groups/%d/expenses", other.ID),
		body(999, "2024-02-15", "other"),
		201,
	)

	report := decode[groupAnalytics](t, request(t, api, bobToken, "GET", url, "", 200))
	if report.GroupID != g.ID || report.Currency != "INR" || report.Interval != "month" || report.TotalSpent != "202" ||
		report.ExpenseCount != 3 {
		t.Fatalf("unexpected report: %+v", report)
	}
	if !reflect.DeepEqual(report.SpendingOverTime, []spendingPeriod{
		{
			"2024-02-15",
			"2024-03-01",
			"201",
			"201",
		}, {"2024-03-01", "2024-04-01", "0", "201"}, {"2024-04-01", "2024-04-02", "1", "202"},
	}) || !reflect.DeepEqual(report.SpendingByCategory, []categorySpending{{"food", "101"}, {"transport", "101"}}) ||
		!reflect.DeepEqual(
			report.SpendingByMember,
			[]memberSpending{{alice.ID, "202", "102"}, {bob.ID, "0", "100"}, {idle.ID, "0", "0"}},
		) {
		t.Fatalf("incorrect aggregates: %+v", report)
	}
	daily := decode[groupAnalytics](
		t,
		request(t, api, token, "GET", path+"/analytics?from=2024-02-28&to=2024-03-02&interval=day", "", 200),
	)
	if !reflect.DeepEqual(daily.SpendingOverTime, []spendingPeriod{
		{
			"2024-02-28",
			"2024-02-29",
			"0",
			"0",
		}, {"2024-02-29", "2024-03-01", "100", "100"}, {"2024-03-01", "2024-03-02", "0", "100"},
	}) {
		t.Fatalf("incorrect daily report: %+v", daily)
	}
	// Metadata changes must move the expense between reporting buckets.
	updated := decode[expense.Expense](
		t,
		request(
			t,
			api,
			token,
			"PUT",
			fmt.Sprintf("%s/expenses/%d", path, first.ID),
			body(101, "2024-03-02", "shopping"),
			200,
			first.Version,
		),
	)
	moved := decode[groupAnalytics](t, request(t, api, token, "GET", url, "", 200))
	if moved.SpendingOverTime[0].Amount != "100" || moved.SpendingOverTime[1].Amount != "101" ||
		moved.SpendingByCategory[0].Category != "shopping" {
		t.Fatalf("metadata update not reflected: %+v", moved)
	}
	request(t, api, token, "DELETE", fmt.Sprintf("%s/expenses/%d", path, first.ID), "", 204, updated.Version)
	afterDelete := decode[groupAnalytics](t, request(t, api, token, "GET", url, "", 200))
	if afterDelete.TotalSpent != "101" || afterDelete.ExpenseCount != 2 {
		t.Fatalf("deleted expense still counted: %+v", afterDelete)
	}
	request(
		t,
		api,
		bobToken,
		"POST",
		path+"/settlements",
		fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":1}`, bob.ID, alice.ID),
		201,
	)
	afterSettlement := decode[groupAnalytics](t, request(t, api, token, "GET", url, "", 200))
	if !reflect.DeepEqual(afterDelete, afterSettlement) {
		t.Fatal("settlement changed spending")
	}
}

func TestExpenseMetadataCompatibility(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "Owner")
	g := fixtureGroup(t, api, token)
	path := fmt.Sprintf("/api/groups/%d/expenses", g.ID)
	body := fmt.Sprintf((`{"description":"Solo","paidBy":%d,"amount":100,` +
		`"splitType":"equal","participants":[{"userId":%d}]}`), owner.ID, owner.ID)
	before := time.Now().UTC().Format(time.DateOnly)
	created := decode[expense.Expense](t, request(t, api, token, "POST", path, body, 201))
	if (string(created.ExpenseDate) != before && string(created.ExpenseDate) != time.Now().UTC().
		Format(time.DateOnly)) ||
		created.Category != "other" {
		t.Fatalf("incorrect defaults: %+v", created)
	}
	detail := fmt.Sprintf("%s/%d", path, created.ID)
	metadata := strings.TrimSuffix(body, "}") + `,"expenseDate":"2024-02-29","category":"food"}`
	updated := decode[expense.Expense](t, request(t, api, token, "PUT", detail, metadata, 200, created.Version))
	preserved := decode[expense.Expense](t, request(t, api, token, "PUT", detail, body, 200, updated.Version))
	if preserved.ExpenseDate != "2024-02-29" || preserved.Category != "food" {
		t.Fatalf("old client reset metadata: %+v", preserved)
	}
	list := decode[[]expense.Expense](t, request(t, api, token, "GET", path, "", 200))
	if len(list) != 1 || list[0].ExpenseDate != preserved.ExpenseDate || list[0].Category != preserved.Category {
		t.Fatalf("metadata missing from list: %+v", list)
	}
}

func TestAnalyticsLargeAmounts(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "Owner")
	g := fixtureGroup(t, api, token)
	// Exceed JavaScript's safe integer range without exceeding per-expense limits.
	if err := api.db.Exec(`
INSERT INTO expenses (group_id, paid_by, created_by, description, amount, split_type, expense_date)
        SELECT ?, ?, ?, 'Large report', 1000000000000, 'equal', DATE '2024-01-01' FROM
        generate_series(1, 10000)
`, g.ID, owner.ID, owner.ID).Error; err != nil {
		t.Fatal(err)
	}
	if err := api.db.Exec(`INSERT INTO expense_shares (expense_id, user_id, amount)
        SELECT id, paid_by, amount FROM expenses WHERE group_id = ?`, g.ID).Error; err != nil {
		t.Fatal(err)
	}
	result := decode[groupAnalytics](
		t,
		request(
			t,
			api,
			token,
			"GET",
			fmt.Sprintf("/api/groups/%d/analytics?from=2024-01-01&to=2024-02-01", g.ID),
			"",
			200,
		),
	)
	if result.TotalSpent != "10000000000000000" || result.SpendingOverTime[0].Amount != result.TotalSpent ||
		result.SpendingByCategory[0].Amount != result.TotalSpent ||
		result.SpendingByMember[0].Paid != result.TotalSpent ||
		result.SpendingByMember[0].Share != result.TotalSpent {
		t.Fatalf("lost monetary precision: %+v", result)
	}
}

func TestAnalyticsSplitRounding(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "Owner")
	member, _ := fixtureUser(t, api, "Member")
	g := fixtureGroup(t, api, token)
	addMember(t, api, token, g.ID, member.ID, 201)
	path := fmt.Sprintf("/api/groups/%d", g.ID)
	for _, split := range []struct{ kind, participants string }{
		{"equal", fmt.Sprintf(`[{"userId":%d},{"userId":%d}]`, owner.ID, member.ID)},
		{"percentage", fmt.Sprintf(`[{"userId":%d,"basisPoints":3333},{"userId":%d,"basisPoints":6667}]`,
			owner.ID, member.ID)},
		{"exact", fmt.Sprintf(`[{"userId":%d,"amount":100},{"userId":%d,"amount":1}]`, owner.ID, member.ID)},
	} {
		body := fmt.Sprintf((`{"description":"Meal","paidBy":%d,"amount":101,"splitType":%q,` +
			`"participants":%s,"expenseDate":"2024-01-01"}`), owner.ID, split.kind, split.participants)
		request(t, api, token, "POST", path+"/expenses", body, 201)
	}
	report := decode[groupAnalytics](
		t,
		request(t, api, token, "GET", path+"/analytics?from=2024-01-01&to=2024-02-01", "", 200),
	)
	if report.TotalSpent != "303" || report.ExpenseCount != 3 ||
		!reflect.DeepEqual(report.SpendingByMember, []memberSpending{
			{owner.ID, "303", "185"}, {member.ID, "0", "118"},
		}) {
		t.Fatalf("split rounding not preserved: %+v", report)
	}
}
