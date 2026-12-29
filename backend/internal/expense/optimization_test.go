package expense

import (
	"context"
	"errors"
	"math"
	"math/rand/v2"
	"slices"
	"testing"
)

func greedyCounterexample() []Balance {
	return []Balance{
		{UserID: 1, Net: 8},
		{UserID: 2, Net: 7},
		{UserID: 3, Net: -5},
		{UserID: 4, Net: -4},
		{UserID: 5, Net: -3},
		{UserID: 6, Net: -3},
	}
}

func assertSettles(t *testing.T, balances []Balance, payments []Payment) {
	t.Helper()
	remaining := make(map[uint]int64, len(balances))
	for _, b := range balances {
		remaining[b.UserID] = b.Net
	}
	for _, p := range payments {
		from, fromOK := remaining[p.FromUserID]
		to, toOK := remaining[p.ToUserID]
		if !fromOK || !toOK || p.FromUserID == p.ToUserID || p.Amount <= 0 || from >= 0 || to <= 0 ||
			p.Amount > -from ||
			p.Amount > to {
			t.Fatalf("invalid or excessive payment %+v against %v", p, remaining)
		}
		remaining[p.FromUserID] += p.Amount
		remaining[p.ToUserID] -= p.Amount
	}
	for id, net := range remaining {
		if net != 0 {
			t.Fatalf("user %d remains at %d after %+v", id, net, payments)
		}
	}
}

func TestMinimumTransfersBeatsGreedy(t *testing.T) {
	balances := greedyCounterexample()
	if got := len(Suggestions(balances)); got != 5 {
		t.Fatalf("counterexample must expose five greedy transfers; got %d", got)
	}
	for _, mode := range []OptimizationMode{"", OptimizationAuto, OptimizationExact} {
		plan, err := OptimizeSuggestions(context.Background(), balances, mode)
		if err != nil || len(plan.Payments) != 4 || !plan.Optimization.Optimal ||
			plan.Optimization.Algorithm != "exact" {
			t.Fatalf("mode %q: %+v, %v", mode, plan, err)
		}
		assertSettles(t, balances, plan.Payments)
	}
	greedy, err := OptimizeSuggestions(context.Background(), balances, OptimizationGreedy)
	if err != nil || len(greedy.Payments) != 5 || greedy.Optimization.Optimal ||
		greedy.Optimization.Reason != "not_requested" {
		t.Fatalf("incorrect explicit greedy result: %+v %v", greedy, err)
	}
}

// Independently solve small cases by recursively settling the first nonzero
// balance against every opposite sign. This does not use subset partition DP.
func oracleTransfers(values []int64) int {
	first := 0
	for first < len(values) && values[first] == 0 {
		first++
	}
	if first == len(values) {
		return 0
	}
	best := len(values)
	for i := first + 1; i < len(values); i++ {
		if values[i] == 0 || (values[i] < 0) == (values[first] < 0) {
			continue
		}
		original := values[i]
		values[i] += values[first]
		best = min(best, 1+oracleTransfers(values[first+1:]))
		values[i] = original
	}
	return best
}

func TestOptimizerAgainstIndependentOracle(t *testing.T) {
	rng := rand.New(rand.NewPCG(13, 37))
	for scenario := range 250 {
		n := 2 + rng.IntN(7)
		balances := make([]Balance, n)
		values := make([]int64, n)
		var sum int64
		for i := range n - 1 {
			values[i] = int64(rng.IntN(19) - 9)
			sum += values[i]
		}
		values[n-1] = -sum
		for i, net := range values {
			balances[i] = Balance{UserID: uint(i + 1), Net: net}
		}
		before := slices.Clone(balances)
		plan, err := OptimizeSuggestions(context.Background(), balances, OptimizationExact)
		want := oracleTransfers(slices.Clone(values))
		if err != nil || !plan.Optimization.Optimal || len(plan.Payments) != want {
			t.Fatalf("scenario %d balances=%v: got %+v err=%v; want %d transfers", scenario, balances, plan, err, want)
		}
		assertSettles(t, balances, plan.Payments)
		if !slices.Equal(before, balances) {
			t.Fatal("optimizer mutated input balances")
		}
		rng.Shuffle(len(balances), func(i, j int) { balances[i], balances[j] = balances[j], balances[i] })
		shuffled, err := OptimizeSuggestions(context.Background(), balances, OptimizationExact)
		if err != nil || !slices.Equal(plan.Payments, shuffled.Payments) {
			t.Fatalf("result depends on input order: %+v vs %+v", plan, shuffled)
		}
	}
}

func TestOptimizerOverflowAndEmptyInputs(t *testing.T) {
	balances := []Balance{
		{UserID: 1, Net: math.MaxInt64},
		{UserID: 2, Net: math.MaxInt64},
		{UserID: 3, Net: -(math.MaxInt64 - 1)},
		{UserID: 4, Net: -(math.MaxInt64 - 1)},
		{UserID: 5, Net: -2},
	}
	plan, err := OptimizeSuggestions(context.Background(), balances, OptimizationExact)
	if err != nil || !plan.Optimization.Optimal || len(plan.Payments) != 4 {
		t.Fatalf("overflow changed the optimum: %+v %v", plan, err)
	}
	assertSettles(t, balances, plan.Payments)
	for _, empty := range [][]Balance{nil, {}, {{UserID: 1, Net: 0}}} {
		plan, err := OptimizeSuggestions(context.Background(), empty, OptimizationExact)
		if err != nil || plan.Payments == nil || len(plan.Payments) != 0 || !plan.Optimization.Optimal {
			t.Fatalf("empty result must be certified and non-null: %+v %v", plan, err)
		}
	}
}

func aboveExactLimit() []Balance {
	balances := []Balance{{UserID: 1, Net: 901}, {UserID: 2, Net: 999}}
	for i := 0; i < 19; i++ {
		balances = append(balances, Balance{UserID: uint(i + 3), Net: -100})
	}
	return balances
}

func TestOptimizerLimitsAreExplicit(t *testing.T) {
	balances := aboveExactLimit()
	plan, err := OptimizeSuggestions(context.Background(), balances, OptimizationAuto)
	if err != nil || plan.Optimization.Optimal || plan.Optimization.Reason != "member_limit" ||
		plan.Optimization.Algorithm != "greedy" {
		t.Fatalf("uncertified plan mislabeled: %+v %v", plan, err)
	}
	assertSettles(t, balances, plan.Payments)
	if _, err := OptimizeSuggestions(context.Background(), balances, OptimizationExact); !errors.Is(
		err,
		ErrOptimizationLimit,
	) {
		t.Fatalf("exact mode must fail explicitly: %v", err)
	}
	// A large group can still be proven optimal using the lower bound or by
	// eliminating opposite pairs before solving the residual problem.
	many := greedyCounterexample()
	for i := range 47 {
		many = append(
			many,
			Balance{UserID: uint(7 + 2*i), Net: int64(1000 + i)},
			Balance{UserID: uint(8 + 2*i), Net: -int64(1000 + i)},
		)
	}
	plan, err = OptimizeSuggestions(context.Background(), many, OptimizationExact)
	if err != nil || !plan.Optimization.Optimal || len(plan.Payments) != 51 || plan.Optimization.ActiveMembers != 100 {
		t.Fatalf("reducible 100-member group rejected: %+v %v", plan, err)
	}
	assertSettles(t, many, plan.Payments)
	// One creditor with many debtors meets the universal transfer lower bound.
	large := []Balance{{UserID: 1, Net: 99}}
	for i := range 99 {
		large = append(large, Balance{UserID: uint(i + 2), Net: -1})
	}
	plan, err = OptimizeSuggestions(context.Background(), large, OptimizationExact)
	if err != nil || !plan.Optimization.Optimal || len(plan.Payments) != 99 {
		t.Fatalf("lower-bound certificate failed: %+v %v", plan, err)
	}
	assertSettles(t, large, plan.Payments)
}

func worstCase20() []Balance {
	balances := make([]Balance, 0, 20)
	for i := range 10 {
		credit := int64(97)
		if i == 9 {
			credit = 127
		}
		balances = append(balances, Balance{UserID: uint(i + 1), Net: credit})
	}
	for i := range 10 {
		balances = append(balances, Balance{UserID: uint(i + 11), Net: -100})
	}
	return balances
}

func TestOptimizerAtExactLimit(t *testing.T) {
	balances := worstCase20()
	plan, err := OptimizeSuggestions(context.Background(), balances, OptimizationExact)
	// 97*a + 127*b = 100*c has no proper solution with a<=9 and b<=1,
	// so only the complete set sums to zero: exactly 20-1 transfers.
	if err != nil || len(plan.Payments) != 19 || !plan.Optimization.Optimal {
		t.Fatalf("limit case: %+v %v", plan, err)
	}
	assertSettles(t, balances, plan.Payments)
}

func TestInvalidOptimizationInputs(t *testing.T) {
	for _, balances := range [][]Balance{
		{{UserID: 1, Net: 1}}, {{UserID: 1, Net: 1}, {UserID: 1, Net: -1}}, {{UserID: 0, Net: 0}},
		{{UserID: 1, Net: math.MinInt64}, {UserID: 2, Net: math.MaxInt64}, {UserID: 3, Net: 1}},
	} {
		if _, err := OptimizeSuggestions(context.Background(), balances, OptimizationAuto); err == nil {
			t.Errorf("invalid balances accepted: %+v", balances)
		}
	}
	if _, err := OptimizeSuggestions(context.Background(), nil, "bad"); err == nil {
		t.Fatal("invalid mode accepted")
	}
	ctx, cancel := context.WithCancel(context.Background())
	cancel()
	if _, err := OptimizeSuggestions(ctx, greedyCounterexample(), OptimizationExact); !errors.Is(
		err,
		context.Canceled,
	) {
		t.Fatalf("cancellation ignored: %v", err)
	}
}

func BenchmarkOptimizeSuggestions20(b *testing.B) {
	balances := worstCase20()
	b.ReportAllocs()
	for b.Loop() {
		if _, err := OptimizeSuggestions(context.Background(), balances, OptimizationExact); err != nil {
			b.Fatal(err)
		}
	}
}

// Cancel immediately after the initial preflight check has returned nil, so
// this verifies polling during computation rather than only before it starts.
type cancelAfterPreflight struct {
	context.Context
	cancel context.CancelFunc
	checks int
}

func (c *cancelAfterPreflight) Err() error {
	c.checks++
	err := c.Context.Err()
	if c.checks == 1 {
		c.cancel()
	}
	return err
}

func TestOptimizerCancellationDuringSearch(t *testing.T) {
	ctx, cancel := context.WithCancel(context.Background())
	defer cancel()
	controlled := &cancelAfterPreflight{Context: ctx, cancel: cancel}
	if _, err := OptimizeSuggestions(controlled, worstCase20(), OptimizationExact); !errors.Is(err, context.Canceled) {
		t.Fatalf("search ignored cancellation: %v", err)
	}
	if controlled.checks < 2 {
		t.Fatal("search never checked cancellation after preflight")
	}
}
