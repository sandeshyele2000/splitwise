# Group analytics API

Analytics is available to every authenticated group member. There are no subscription checks or premium feature flags.

## Expense metadata

Expense POST and PUT requests accept these additional fields:

| Field | Format | POST when omitted | PUT when omitted |
| --- | --- | --- | --- |
| `expenseDate` | Valid calendar date, `YYYY-MM-DD`, years 0001–9999 | Current UTC date | Preserve existing date |
| `category` | Category identifier below | `other` | Preserve existing category |

Categories: `food`, `transport`, `accommodation`, `groceries`, `utilities`, `entertainment`, `shopping`, `other`.

Explicit nulls, empty strings, timestamps instead of dates, and unknown categories return `400 Bad Request`. Future expense dates are allowed. These fields appear in expense creation, detail, list, and update responses. Existing numeric expense amounts are unchanged.

```json
{
  "description": "Dinner",
  "paidBy": 1,
  "amount": 120000,
  "splitType": "equal",
  "expenseDate": "2026-12-08",
  "category": "food",
  "participants": [{"userId": 1}, {"userId": 2}]
}
```

Metadata changes use the same permissions, `Expense-Version` requirement, and settlement restrictions as other expense edits. A date change moves the expense between reporting periods.

Migration 004 backfills existing expenses using the UTC date of `createdAt`, sets their category to `other`, and adds an index on group and expense date. Run `make migrate` before starting the updated API.

## Reporting endpoint

```http
GET /api/groups/{id}/analytics?from=2026-12-01&to=2027-01-01&interval=month
Authorization: Bearer <token>
```

| Parameter | Required | Meaning |
| --- | --- | --- |
| `from` | Yes | Inclusive calendar date, `YYYY-MM-DD` |
| `to` | Yes | Exclusive calendar date, `YYYY-MM-DD` |
| `interval` | No | `day` or `month`; defaults to `month` |

Dates must be valid, `to` must be after `from`, and the range must not exceed 366 calendar days. Repeated, malformed, or unknown query parameters are rejected. Results are complete without pagination.

### Success

`200 OK`, JSON. The server's request middleware sets `Cache-Control: no-store`.

```json
{
  "groupId": 10,
  "currency": "INR",
  "from": "2026-12-01",
  "to": "2027-01-01",
  "interval": "month",
  "expenseCount": 2,
  "totalSpent": "150000",
  "spendingOverTime": [
    {"periodStart": "2026-12-01", "periodEnd": "2027-01-01", "amount": "150000"}
  ],
  "spendingByCategory": [
    {"category": "food", "amount": "120000"},
    {"category": "transport", "amount": "30000"}
  ],
  "spendingByMember": [
    {"userId": 1, "paid": "120000", "share": "75000"},
    {"userId": 2, "paid": "30000", "share": "75000"}
  ]
}
```

All monetary values in this endpoint are **decimal strings of integer minor units**, preserving totals larger than JavaScript's safe integer range. They are not decimal currency values. IDs and `expenseCount` are JSON numbers. Currency comes from the group; conversion is not performed. Resolve member names using the existing members endpoint, following pagination when needed.

### Calculation rules

- Filter expenses by group and `expenseDate`, using the same range for all sections.
- `expenseCount` counts matching expenses; `totalSpent` sums their amounts once each.
- Time and category amounts sum matching expense amounts.
- Member `paid` sums expenses paid upfront; `share` sums the member's allocated expense shares. These are different measures.
- Settlements do not count as spending. Outstanding debt is available from the balances endpoint.
- Expense edits and deletions affect the next report. Historical reports reflect the current ledger, not an audit snapshot.
- All queries execute under the existing group transaction lock, consistently with expense and membership mutations.

Ordering and empty results:

- Time buckets are chronological, include zero amounts, and use inclusive starts and exclusive ends.
- Monthly buckets follow calendar months. The first and last buckets are clipped to the requested range.
- Categories include only those with spending, sorted by amount descending, then category ascending.
- Members include all current group members, including zero values, sorted by user ID ascending.
- Empty reports return `expenseCount: 0`, `totalSpent: "0"`, zero-filled periods, `spendingByCategory: []`, and zero-valued members. Arrays are never null.

The sum of time amounts, category amounts, member paid amounts, and member shares must each equal `totalSpent`.

### Errors and access

This endpoint preserves the API's existing group membership and error behavior:

| Status | Condition |
| --- | --- |
| `400` | Invalid group ID or analytics query; includes `code: "invalid_analytics_query"` |
| `401` | Missing, expired, or invalid bearer session |
| `403` | Authenticated user is not a group member |
| `404` | Group does not exist |
| `500` | Unexpected reporting failure |

Errors contain an `error` message. The `code` field is optional except for analytics query validation:

```json
{"error":"interval must be day or month","code":"invalid_analytics_query"}
```

## Client behavior

Keep monetary values exact when parsing and summing them; use a decimal or arbitrary-precision integer representation as appropriate. Format with the group's currency, including its minor-unit scale. Refresh analytics after expense creation, edits, or deletion. Select the requesting member's row for personal spending, and use separate labels for paid amounts and shares.

V1 supports group reports only. Account-wide reports, conversion, category management, and historical outstanding-balance charts are outside this contract.
