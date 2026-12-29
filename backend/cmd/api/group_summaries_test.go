package main

import (
	"fmt"
	"strings"
	"testing"
)

func TestGroupSummariesAreScopedAndMatchBalances(t *testing.T) {
	f := newReportFixture(t)
	for _, name := range []string{"Third", "Fourth", "Fifth"} {
		person, _ := fixtureUser(t, f.api, name)
		addMember(t, f.api, f.ownerToken, f.groupID, person.ID, 201)
	}
	f.create(t, 1000, "2026-12-01", "food")
	settlement := fmt.Sprintf(
		`{"fromUserId":%d,"toUserId":%d,"amount":200}`,
		f.memberID, f.ownerID,
	)
	request(t, f.api, f.memberToken, "POST", f.path+"/settlements", settlement, 201)
	for _, test := range []struct {
		token, owed, receivable string
	}{
		{f.ownerToken, "0", "300"},
		{f.memberToken, "300", "0"},
	} {
		response := request(t, f.api, test.token, "GET", "/api/groups", "", 200)
		groups := decode[[]groupSummary](t, response)
		if len(groups) != 1 {
			t.Fatalf("expected one authorized group, got %d", len(groups))
		}
		g := groups[0]
		if g.MemberCount != 5 || len(g.Members) != 3 || g.Owed != test.owed || g.Receivable != test.receivable {
			t.Fatalf("incorrect summary: %+v", g)
		}
		if g.Members[0].UserID != f.ownerID || g.Members[1].UserID != f.memberID {
			t.Fatal("member previews are not in stable user order")
		}
		if strings.Contains(response.Body.String(), "email") || strings.Contains(response.Body.String(), "password") {
			t.Fatal("group preview leaked private profile fields")
		}
		single := decode[groupSummary](t, request(t, f.api, test.token, "GET", f.path, "", 200))
		if single.Owed != g.Owed || single.Receivable != g.Receivable || single.MemberCount != 5 {
			t.Fatal("single-group and paginated summaries disagree")
		}
	}
	outsider := decode[[]groupSummary](t, request(t, f.api, f.outsiderToken, "GET", "/api/groups", "", 200))
	if len(outsider) != 0 {
		t.Fatal("outsider received group summaries")
	}
	request(t, f.api, f.outsiderToken, "GET", f.path, "", 403)
	remaining := fmt.Sprintf(
		`{"fromUserId":%d,"toUserId":%d,"amount":300}`,
		f.memberID, f.ownerID,
	)
	request(t, f.api, f.memberToken, "POST", f.path+"/settlements", remaining, 201)
	settled := decode[groupSummary](t, request(t, f.api, f.ownerToken, "GET", f.path, "", 200))
	if settled.Owed != "0" || settled.Receivable != "0" {
		t.Fatal("fully settled group still has an outstanding balance")
	}
}

func TestGroupSummariesKeepCurrenciesAndPaginationSeparate(t *testing.T) {
	f := newReportFixture(t)
	f.create(t, 999, "2026-12-01", "food")
	request(t, f.api, f.ownerToken, "POST", "/api/groups", `{"name":"Yen","currency":"JPY"}`, 201)
	page := decode[[]groupSummary](t, request(t, f.api, f.ownerToken, "GET", "/api/groups?limit=1&offset=1", "", 200))
	if len(page) != 1 || page[0].Currency != "JPY" || page[0].MemberCount != 1 || page[0].Receivable != "0" ||
		page[0].Owed != "0" {
		t.Fatal("pagination mixed group currencies or balances")
	}
	empty := request(t, f.api, f.ownerToken, "GET", "/api/groups?offset=20", "", 200)
	if strings.TrimSpace(empty.Body.String()) != "[]" {
		t.Fatal("empty group page must be an array")
	}
}
