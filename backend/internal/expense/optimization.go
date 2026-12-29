package expense

import (
	"context"
	"errors"
	"fmt"
	"math"
	"math/big"
	"math/bits"
	"slices"
)

// ExactMemberLimit bounds the O(n*2^n) time and O(2^n) memory of subset DP.
// Zero balances and safely matched opposite pairs do not consume this limit.
const ExactMemberLimit = 20

type OptimizationMode string

const (
	OptimizationAuto   OptimizationMode = "auto"
	OptimizationExact  OptimizationMode = "exact"
	OptimizationGreedy OptimizationMode = "greedy"
)

var ErrOptimizationLimit = errors.New("exact payment optimization exceeds the unmatched-member limit")

type PaymentOptimization struct {
	Algorithm     string `json:"algorithm"`
	Optimal       bool   `json:"optimal"`
	ActiveMembers int    `json:"activeMembers"`
	Reason        string `json:"reason,omitempty"`
}

type SuggestionPlan struct {
	Payments     []Payment
	Optimization PaymentOptimization
}

// OptimizeSuggestions minimizes logical debtor-to-creditor transfers. Exact
// results are certified; auto falls back explicitly when subset DP is too large.
// Amounts are not split by the separate per-settlement recording limit.
func OptimizeSuggestions(ctx context.Context, balances []Balance, mode OptimizationMode) (SuggestionPlan, error) {
	plan := SuggestionPlan{Payments: make([]Payment, 0)}
	if err := ctx.Err(); err != nil {
		return plan, err
	}
	if mode != "" && mode != OptimizationAuto && mode != OptimizationExact && mode != OptimizationGreedy {
		return plan, errors.New("optimization must be auto, exact, or greedy")
	}
	active := make([]Balance, 0, len(balances))
	seen := make(map[uint]bool, len(balances))
	var sum, value big.Int
	debtors, creditors := 0, 0
	for _, b := range balances {
		if b.UserID == 0 || seen[b.UserID] || b.Net == math.MinInt64 {
			return plan, errors.New("balances require unique positive user IDs and representable payment amounts")
		}
		seen[b.UserID] = true
		sum.Add(&sum, value.SetInt64(b.Net))
		if b.Net == 0 {
			continue
		}
		active = append(active, b)
		if b.Net < 0 {
			debtors++
		} else {
			creditors++
		}
	}
	if sum.Sign() != 0 {
		return plan, errors.New("net balances must sum to zero")
	}
	slices.SortFunc(active, func(a, b Balance) int {
		if a.UserID < b.UserID {
			return -1
		}
		if a.UserID > b.UserID {
			return 1
		}
		return 0
	})
	plan.Optimization = PaymentOptimization{Algorithm: "greedy", ActiveMembers: len(active)}
	plan.Payments = Suggestions(active)
	lowerBound := max(debtors, creditors) // Every active member must participate in a transfer.
	if len(plan.Payments) == lowerBound {
		plan.Optimization.Optimal = true
		return plan, nil
	}
	if mode == OptimizationGreedy {
		plan.Optimization.Reason = "not_requested"
		return plan, nil
	}

	// Pairing +x with -x preserves the optimal group count: if they belonged
	// to different zero-sum groups, regroup them as the pair plus the remainder
	// of those two groups. The number of independent groups does not decrease.
	pairs, remaining := cancelOppositePairs(active)
	candidate := append(slices.Clone(pairs), Suggestions(remaining)...)
	if len(candidate) < len(plan.Payments) {
		plan.Payments = candidate
	}
	if len(plan.Payments) == lowerBound {
		plan.Optimization.Optimal = true
		sortPayments(plan.Payments)
		return plan, nil
	}
	if len(remaining) > ExactMemberLimit {
		if mode == OptimizationExact {
			return plan, fmt.Errorf(
				"%w: %d remaining, maximum %d",
				ErrOptimizationLimit,
				len(remaining),
				ExactMemberLimit,
			)
		}
		plan.Optimization.Reason = "member_limit"
		sortPayments(plan.Payments)
		return plan, nil
	}
	payments, err := minimumTransfers(ctx, remaining)
	if err != nil {
		return plan, err
	}
	plan.Payments = append(pairs, payments...)
	sortPayments(plan.Payments)
	plan.Optimization.Algorithm = "exact"
	plan.Optimization.Optimal = true
	return plan, nil
}

func cancelOppositePairs(balances []Balance) ([]Payment, []Balance) {
	credits := make(map[int64][]uint)
	for _, b := range balances {
		if b.Net > 0 {
			credits[b.Net] = append(credits[b.Net], b.UserID)
		}
	}
	paired := make(map[uint]bool)
	payments := make([]Payment, 0)
	for _, b := range balances {
		if b.Net >= 0 {
			continue
		}
		matches := credits[-b.Net]
		if len(matches) == 0 {
			continue
		}
		creditor := matches[0]
		credits[-b.Net] = matches[1:]
		paired[b.UserID], paired[creditor] = true, true
		payments = append(payments, Payment{FromUserID: b.UserID, ToUserID: creditor, Amount: -b.Net})
	}
	remaining := make([]Balance, 0, len(balances))
	for _, b := range balances {
		if !paired[b.UserID] {
			remaining = append(remaining, b)
		}
	}
	return payments, remaining
}

// minimumTransfers partitions members into the maximum number of disjoint
// zero-sum groups. A group of k members needs at most k-1 transfers. Conversely,
// each connected component of any settlement graph must sum to zero and needs
// at least k-1 edges. Thus n - maximumGroups is the global minimum.
func minimumTransfers(ctx context.Context, balances []Balance) ([]Payment, error) {
	n := len(balances)
	states := 1 << n
	zero := make([]bool, states)
	zero[0] = true
	values := make([]big.Int, n)
	for i, b := range balances {
		values[i].SetInt64(b.Net)
	}
	// Gray-code enumeration changes one member at a time. Arbitrary-precision
	// sums avoid overflow even when total credit exceeds int64, without storing
	// a big.Int for every subset.
	var sum big.Int
	previous := 0
	for step := 1; step < states; step++ {
		if step&1023 == 0 {
			if err := ctx.Err(); err != nil {
				return nil, err
			}
		}
		mask := step ^ (step >> 1)
		changed := mask ^ previous
		index := bits.TrailingZeros(uint(changed))
		if mask&changed != 0 {
			sum.Add(&sum, &values[index])
		} else {
			sum.Sub(&sum, &values[index])
		}
		zero[mask] = sum.Sign() == 0
		previous = mask
	}
	// dp[mask] counts the most zero-sum prefixes of an ordering of mask.
	// Such prefixes partition that ordering into independent zero-sum groups.
	dp := make([]uint8, states)
	for mask := 1; mask < states; mask++ {
		if mask&1023 == 0 {
			if err := ctx.Err(); err != nil {
				return nil, err
			}
		}
		for rest := mask; rest != 0; rest &= rest - 1 {
			bit := rest & -rest
			dp[mask] = max(dp[mask], dp[mask^bit])
		}
		if zero[mask] {
			dp[mask]++
		}
	}
	if err := ctx.Err(); err != nil {
		return nil, err
	}
	// Deterministic predecessor selection reconstructs an optimal ordering.
	order := make([]int, 0, n)
	for mask := states - 1; mask != 0; {
		bonus := uint8(0)
		if zero[mask] {
			bonus = 1
		}
		for rest := mask; rest != 0; rest &= rest - 1 {
			bit := rest & -rest
			if dp[mask^bit]+bonus == dp[mask] {
				order = append(order, bits.TrailingZeros(uint(bit)))
				mask ^= bit
				break
			}
		}
	}
	slices.Reverse(order)
	payments := make([]Payment, 0, n-int(dp[states-1]))
	group := make([]Balance, 0, n)
	sum.SetInt64(0)
	for _, index := range order {
		group = append(group, balances[index])
		sum.Add(&sum, &values[index])
		if sum.Sign() == 0 {
			slices.SortFunc(group, func(a, b Balance) int {
				if a.UserID < b.UserID {
					return -1
				}
				if a.UserID > b.UserID {
					return 1
				}
				return 0
			})
			payments = append(payments, Suggestions(group)...)
			group = group[:0]
		}
	}
	return payments, nil
}

func sortPayments(payments []Payment) {
	slices.SortFunc(payments, func(a, b Payment) int {
		if a.FromUserID < b.FromUserID {
			return -1
		}
		if a.FromUserID > b.FromUserID {
			return 1
		}
		if a.ToUserID < b.ToUserID {
			return -1
		}
		if a.ToUserID > b.ToUserID {
			return 1
		}
		return 0
	})
}
