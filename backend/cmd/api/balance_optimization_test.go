package main

import (
	"encoding/json"
	"fmt"
	"net/http/httptest"
	"strings"
	"testing"

	"split-wise/internal/expense"
)

type optimizedBalancesResponse struct {
	Currency            string
	Balances            []expense.Balance
	SuggestedPayments   []expense.Payment
	PaymentOptimization expense.PaymentOptimization
}

// Build the ledger through HTTP handlers, rather than inserting synthetic net
// balances. This checks that expense writes, optimization, and settlement
// validation agree on the same monetary representation and permissions.
func fixtureNetBalances(t *testing.T, nets []int64) (*API, string, string) {
	t.Helper()
	api := testAPI(t)
	ids := make([]uint, len(nets))
	owner, token := fixtureUser(t, api, "Owner")
	ids[0] = owner.ID
	g := fixtureGroup(t, api, token)
	for i := 1; i < len(nets); i++ {
		person, _ := fixtureUser(t, api, fmt.Sprintf("Member%d", i))
		ids[i] = person.ID
		addMember(t, api, token, g.ID, person.ID, 201)
	}
	path := fmt.Sprintf("/api/groups/%d", g.ID)
	remaining := make([]int64, len(nets))
	for i, net := range nets {
		if net < 0 {
			remaining[i] = -net
		}
	}
	for creditor, amount := range nets {
		if amount <= 0 {
			continue
		}
		left := amount
		participants := make([]expense.Participant, 0)
		for debtor, debt := range remaining {
			if debt == 0 || left == 0 {
				continue
			}
			share := min(debt, left)
			participants = append(participants, expense.Participant{UserID: ids[debtor], Amount: share})
			remaining[debtor] -= share
			left -= share
		}
		if left != 0 {
			t.Fatal("unbalanced fixture")
		}
		body, err := json.Marshal(
			map[string]any{
				"description":  "Fixture expense",
				"paidBy":       ids[creditor],
				"amount":       amount,
				"splitType":    "exact",
				"participants": participants,
			},
		)
		if err != nil {
			t.Fatal(err)
		}
		request(t, api, token, "POST", path+"/expenses", string(body), 201)
	}
	return api, token, path
}

func TestOptimalPaymentAPIAndSettlementFlow(t *testing.T) {
	api, token, path := fixtureNetBalances(t, []int64{8, 7, -5, -4, -3, -3})
	for _, suffix := range []string{"", "?optimization=auto", "?optimization=exact"} {
		r := decode[optimizedBalancesResponse](t, request(t, api, token, "GET", path+"/balances"+suffix, "", 200))
		if len(r.SuggestedPayments) != 4 || !r.PaymentOptimization.Optimal ||
			r.PaymentOptimization.Algorithm != "exact" ||
			r.PaymentOptimization.ActiveMembers != 6 ||
			r.Currency != "INR" {
			t.Fatalf("incorrect exact response: %+v", r)
		}
	}
	greedy := decode[optimizedBalancesResponse](
		t,
		request(t, api, token, "GET", path+"/balances?optimization=greedy", "", 200),
	)
	if len(greedy.SuggestedPayments) != 5 || greedy.PaymentOptimization.Optimal ||
		greedy.PaymentOptimization.Reason != "not_requested" {
		t.Fatalf("incorrect greedy response: %+v", greedy)
	}
	optimal := decode[optimizedBalancesResponse](
		t,
		request(t, api, token, "GET", path+"/balances?optimization=exact", "", 200),
	)
	for _, p := range optimal.SuggestedPayments {
		body, err := json.Marshal(p)
		if err != nil {
			t.Fatal(err)
		}
		request(t, api, token, "POST", path+"/settlements", string(body), 201)
	}
	settled := decode[optimizedBalancesResponse](
		t,
		request(t, api, token, "GET", path+"/balances?optimization=exact", "", 200),
	)
	if settled.SuggestedPayments == nil || len(settled.SuggestedPayments) != 0 ||
		!settled.PaymentOptimization.Optimal ||
		settled.PaymentOptimization.ActiveMembers != 0 {
		t.Fatalf("settled response is not certified: %+v", settled)
	}
	for _, b := range settled.Balances {
		if b.Net != 0 {
			t.Fatalf("optimal plan did not settle everyone: %+v", settled)
		}
	}
}

func TestOptimizationLimitAPI(t *testing.T) {
	nets := []int64{901, 999}
	for range 19 {
		nets = append(nets, -100)
	}
	api, token, path := fixtureNetBalances(t, nets)
	fallback := decode[optimizedBalancesResponse](t, request(t, api, token, "GET", path+"/balances", "", 200))
	if fallback.PaymentOptimization.Optimal || fallback.PaymentOptimization.Reason != "member_limit" ||
		len(fallback.SuggestedPayments) == 0 {
		t.Fatalf("fallback missing metadata: %+v", fallback)
	}
	res := request(t, api, token, "GET", path+"/balances?optimization=exact", "", 422)
	failure := decode[struct{ Error, Code string }](t, res)
	if failure.Code != "optimization_limit" || !strings.Contains(failure.Error, "maximum 20") {
		t.Fatalf("unexpected exact limit error: %+v", failure)
	}
}

func TestOptimizationQueryValidation(t *testing.T) {
	for _, query := range []string{"optimization=", "optimization=unknown",
		"optimization=exact&optimization=greedy", "optimization=%zz"} {
		req := httptest.NewRequest("GET", "/?"+query, nil)
		req.SetPathValue("id", "1")
		res := httptest.NewRecorder()
		(&API{}).balancesHandler(res, req)
		assertResponse(t, res, 400)
	}
}
