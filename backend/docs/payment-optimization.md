# Minimum-transfer payment suggestions

Run the commands in this document from `backend/`.

`GET /api/groups/{id}/balances` returns balances and suggested payments. Authentication and group membership are required. The endpoint keeps its existing fields and adds `paymentOptimization` to describe whether the plan is proven minimal.

```http
GET /api/groups/1/balances?optimization=exact
Authorization: Bearer <token>
```

## Modes

| `optimization` | Behavior |
| --- | --- |
| `auto` (default) | Prove the optimum when possible, using exact subset DP for up to 20 unmatched nonzero balances. Otherwise return a valid greedy plan with `optimal: false` and `reason: "member_limit"`. |
| `exact` | Require a proof of the global minimum. If the unmatched problem is too large and cannot be certified by a lower bound, return `422` with `code: "optimization_limit"`. No heuristic is returned as a successful exact result. |
| `greedy` | Use the deterministic greedy plan. Mark it optimal only if its count meets the universal debtor/creditor lower bound; otherwise use `reason: "not_requested"`. |

Invalid, empty, or repeated optimization values return `400`. Other query parameters retain the endpoint's existing ignored behavior.

Example response metadata:

```json
{
  "algorithm": "exact",
  "optimal": true,
  "activeMembers": 6
}
```

This object appears as `paymentOptimization` beside `currency`, `balances`, and `suggestedPayments`. `algorithm` is `exact` for subset DP or `greedy` for a greedy construction; even a greedy construction can be certified optimal if it meets a proven lower bound. `activeMembers` counts members with nonzero balances before pair reduction. `reason` is omitted for certified plans.

Settled groups return an empty payment array with `optimal: true` and `activeMembers: 0`. Optimality applies to this balance snapshot; new financial writes can change the best plan. No payments are recorded or money transferred by this GET request.

## Why greedy can need more payments

Suppose members 1 and 2 should receive 8 and 7 minor units, while members 3–6 owe 5, 4, 3, and 3.

The original user-ID-ordered greedy method takes five transfers. A globally optimal plan takes four:

```text
Member 3 → Member 1: 5
Member 5 → Member 1: 3
Member 4 → Member 2: 4
Member 6 → Member 2: 3
```

The optimizer may choose a different, equally optimal assignment when several exist. Results remain deterministic across input orderings, with outgoing payments ordered by payer ID then recipient ID. Suggestions involve original debtors paying original creditors; intermediary forwarding is not required.

## Exact algorithm and limits

1. Remove zero balances and sort members by user ID.
2. A valid plan needs at least `max(debtorCount, creditorCount)` transfers. If a greedy plan meets this bound, it is globally optimal without a search.
3. Cancel exact opposite pairs. This preserves an optimum: if a pair was in different zero-sum groups, combine their remaining members into one zero-sum group and make the pair another group. The independent group count does not decrease.
4. For at most 20 remaining members, use bitmask dynamic programming to find an ordering with the maximum number of zero-sum prefixes. These prefixes partition members into the maximum number of independent zero-sum groups.
5. Reconstruct those groups and settle each internally. For `n` nonzero balances and `g` groups, the global minimum is `n - g` transfers: every connected settlement component must sum to zero and needs at least one fewer edge than its number of members.

The exact search uses `O(n * 2^n)` time and `O(2^n)` memory. A straightforward member loop calculates each subset sum using an arbitrary-precision accumulator. The DP remembers the last member chosen for each subset, so reconstruction follows saved choices directly without a separate ordering pass. Only the group count and chosen member are stored per subset; large integers are not stored for every subset. The search checks request cancellation during computation. Financial writes remain serialized with this read through the existing group lock.

The limit applies **after** zero balances and exact opposite pairs are removed. Some 100-member groups can therefore still be certified and solved exactly. The server does not run an unbounded exponential search over 100 unmatched members.

If auto mode falls back, its transfer count is no worse than the original greedy plan; it also considers a greedy plan after exact-pair cancellation. An uncertified fallback might happen to be minimal, but the response does not claim a proof.

Background on the zero-sum partition formulation: [Settling Debts Efficiently: Zero-Sum Set Packing](https://dash.harvard.edu/bitstream/handle/1/38811480/YAO-SENIORTHESIS-2017.pdf).

## Monetary scope

All amounts stay in integer minor units. The objective minimizes **logical suggested transfers**, without bank limits, fees, or currency conversion. A suggestion can exceed the separate per-settlement recording limit of `1000000000000` minor units when accumulated balances are large; record it as partial settlements within that existing limit. Splitting records or imposing transfer caps is a different optimization objective and is not included in the minimum-count guarantee.

Balances must have unique positive user IDs, sum to zero, and exclude the unrepresentable `MinInt64` debt magnitude. Aggregate credit/debt may exceed `int64`; arbitrary-precision subset sums preserve correctness. Caller balances are never modified.

## Verification

Tests cover a greedy counterexample, 250 small cases checked against an independent recursive exhaustive oracle, deterministic results under permutation, zero balances, invalid inputs, monetary overflow, cancellation, explicit limits, 100-member reducible groups, and the full 20-member search. PostgreSQL handler tests create expenses, request exact/greedy plans, record all optimal settlements, and confirm every balance reaches zero. They also verify `422` for an oversized exact request and honest auto fallback metadata.

Run the solver tests and bounded benchmark:

```sh
go test ./internal/expense -count=1
go test ./internal/expense -run '^$' -bench BenchmarkOptimizeSuggestions20 -benchtime=3x
```

Run the PostgreSQL tests using the repository's documented `TEST_DATABASE_URL` and `make test-integration` workflow.
