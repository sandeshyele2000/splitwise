package main

import (
	"fmt"
	"split-wise/internal/group"
	"testing"
)

func TestPersonalAnalyticsUsesAllocatedSharesAndCurrentMembership(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 400, "2026-12-10", "food")
	f.create(t, 100, "2026-11-10", "transport")
	url := "/api/me/analytics?from=2026-12-01&to=2027-01-01"
	request(t, f.api, "", "GET", url, "", 401)
	result := decode[personalAnalytics](t, request(t, f.api, f.memberToken, "GET", url, "", 200))
	if len(result.Currencies) != 1 {
		t.Fatalf("unexpected currencies: %+v", result)
	}
	c := result.Currencies[0]
	if c.TotalSpent != "250" || c.PeriodSpent != "200" || c.Owed != "250" || c.Receivable != "0" ||
		len(c.SpendingByDay) != 1 ||
		c.SpendingByDay[0].Amount != "200" {
		t.Fatalf("incorrect personal metrics: %+v", c)
	}
	outsider := decode[personalAnalytics](t, request(t, f.api, f.outsiderToken, "GET", url, "", 200))
	if len(outsider.Currencies) != 0 {
		t.Fatal("leaked other members' finances")
	}
	owner := decode[personalAnalytics](t, request(t, f.api, f.ownerToken, "GET", url, "", 200))
	if owner.Currencies[0].Receivable != "250" {
		t.Fatal("owner receivable incorrect")
	}
	request(t, f.api, f.ownerToken, "GET", "/api/me/analytics?from=invalid&to=2027-01-01", "", 400)
}

func TestPersonalAnalyticsKeepsCurrenciesSeparate(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 400, "2026-12-10", "food")
	other := decode[group.Group](
		t,
		request(t, f.api, f.ownerToken, "POST", "/api/groups", `{"name":"USD trip","currency":"USD"}`, 201),
	)
	addMember(t, f.api, f.ownerToken, other.ID, f.memberID, 201)
	path := fmt.Sprintf("/api/groups/%d/expenses", other.ID)
	request(t, f.api, f.memberToken, "POST", path, fmt.Sprintf((`{"description":"Taxi","paidBy":%d,"amount":800,`+
		`"splitType":"equal","participants":[{"userId":%d},{"userId":%d}],`+
		`"expenseDate":"2026-12-11","category":"transport"}`), f.memberID, f.ownerID, f.memberID), 201)
	result := decode[personalAnalytics](
		t,
		request(t, f.api, f.memberToken, "GET", "/api/me/analytics?from=2026-12-01&to=2027-01-01", "", 200),
	)
	if len(result.Currencies) != 2 {
		t.Fatalf("missing currencies: %+v", result)
	}
	for _, c := range result.Currencies {
		if c.Currency == "USD" {
			if c.TotalSpent != "400" || c.Receivable != "400" || c.Owed != "0" {
				t.Fatalf("incorrect USD: %+v", c)
			}
		} else if c.TotalSpent != "200" || c.Owed != "200" || c.Receivable != "0" {
			t.Fatalf("incorrect original currency: %+v", c)
		}
	}
}
