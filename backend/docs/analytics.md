# Group analytics API

Run the commands in this document from `backend/`.

Analytics is free for every authenticated group member. There are no subscription checks or premium feature flags. All endpoints follow the existing bearer authentication and group membership rules.

## Routes

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/groups/{id}/analytics` | Group and personal spending, summaries, comparisons, trends, and cumulative spending |
| POST, GET | `/api/groups/{id}/budgets` | Create budgets or list live budget progress |
| GET, PUT, DELETE | `/api/groups/{id}/budgets/{budgetID}` | Read, replace, or delete a budget |
| GET | `/api/groups/{id}/analytics/settlements` | Repayments within a date range and current outstanding balances |
| GET | `/api/groups/{id}/analytics/balances` | Historical balances from recorded ledger events |
| GET | `/api/groups/{id}/analytics/export.csv` | Download filtered expenses |

## Expense metadata

Expense POST and PUT requests accept:

| Field | Format | POST when omitted | PUT when omitted |
| --- | --- | --- | --- |
| `expenseDate` | Calendar date, `YYYY-MM-DD`, years 0001–9999 | Current UTC date | Preserve existing date |
| `category` | Category identifier below | `other` | Preserve existing category |

Categories: `food`, `transport`, `accommodation`, `groceries`, `utilities`, `entertainment`, `shopping`, `other`.

Explicit nulls, empty strings, timestamps instead of dates, and unknown categories return `400`. Future expense dates are allowed. Both fields appear in expense responses. Numeric expense amounts are unchanged.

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

Edits use existing expense permissions, settlement restrictions, and `Expense-Version` checks. Changing an expense date moves it between spending periods.

## Shared report parameters

```http
GET /api/groups/10/analytics?from=2026-12-01&to=2027-01-01&interval=month
Authorization: Bearer <token>
```

| Parameter | Required | Meaning |
| --- | --- | --- |
| `from` | Yes | Inclusive date, `YYYY-MM-DD` |
| `to` | Yes | Exclusive date, `YYYY-MM-DD` |
| `interval` | No | `day` or `month`; default `month` |

`to` must follow `from`; the maximum range is 366 calendar days. Unknown, malformed, and duplicate query parameters are rejected. These parameters apply to all `/analytics` endpoints. `interval` does not change settlement summary totals or CSV rows. Reports have no pagination; CSV has an explicit row limit.

Responses use the group's currency without conversion. Monetary totals are decimal **strings containing integer minor units**, preserving values above JavaScript's safe integer range. Average expenses are the exception: they are strings rounded to two decimal places **in minor units**, since averages can contain fractions of a minor unit. Percentages are decimal strings rounded to two decimal places.

## Spending report

`GET /api/groups/{id}/analytics` returns `200` with JSON and `Cache-Control: no-store`.

```json
{
  "groupId": 10,
  "currency": "INR",
  "from": "2026-12-01",
  "to": "2027-01-01",
  "interval": "month",
  "expenseCount": 2,
  "totalSpent": "150000",
  "summary": {"averageExpense": "75000.00", "largestExpense": "120000"},
  "comparison": {
    "from": "2026-10-31",
    "to": "2026-12-01",
    "previousTotal": "100000",
    "changeAmount": "50000",
    "changePercent": "50.00"
  },
  "spendingOverTime": [
    {"periodStart": "2026-12-01", "periodEnd": "2027-01-01", "amount": "150000", "cumulativeAmount": "150000"}
  ],
  "spendingByCategory": [
    {"category": "food", "amount": "120000"},
    {"category": "transport", "amount": "30000"}
  ],
  "categoryTrends": [
    {
      "periodStart": "2026-12-01",
      "periodEnd": "2027-01-01",
      "categories": [{"category": "food", "amount": "120000"}, {"category": "transport", "amount": "30000"}]
    }
  ],
  "spendingByMember": [
    {"userId": 1, "paid": "120000", "share": "75000"},
    {"userId": 2, "paid": "30000", "share": "75000"}
  ],
  "personalSpending": {
    "userId": 2,
    "expenseCount": 2,
    "totalSpent": "75000",
    "summary": {"averageExpense": "37500.00", "largestExpense": "60000"},
    "comparison": {
      "from": "2026-10-31", "to": "2026-12-01",
      "previousTotal": "50000", "changeAmount": "25000", "changePercent": "50.00"
    },
    "spendingOverTime": [
      {"periodStart": "2026-12-01", "periodEnd": "2027-01-01", "amount": "75000", "cumulativeAmount": "75000"}
    ],
    "spendingByCategory": [{"category": "food", "amount": "60000"}, {"category": "transport", "amount": "15000"}],
    "categoryTrends": [
      {
        "periodStart": "2026-12-01", "periodEnd": "2027-01-01",
        "categories": [{"category": "food", "amount": "60000"}, {"category": "transport", "amount": "15000"}]
      }
    ]
  }
}
```

### Calculation rules

- Group spending sums each expense once, filtered by `expenseDate`.
- `personalSpending` always describes the authenticated user and sums their allocated shares, regardless of who paid. Its count and average include matching allocated shares of zero; expenses without a share for the user are excluded.
- Member `paid` measures amounts paid upfront; `share` measures allocated cost. Resolve names through the existing members/profile endpoints.
- Settlements never contribute to spending.
- `summary` uses the same filtered amounts as its enclosing group or personal report. Empty summaries have average `"0.00"` and largest expense `"0"`.
- `comparison` uses the immediately preceding range with the **same number of calendar days**, independently of `interval`. It is not necessarily the previous calendar month.
- `changeAmount = currentTotal - previousTotal`; `changePercent = changeAmount * 100 / previousTotal`.
- When both totals are zero, the percentage is `"0.00"`. When the previous total is zero and the current total is positive, it is `null`. If a preceding range would fall before year 0001, the whole `comparison` is `null`.
- `cumulativeAmount` starts at zero at `from` and increases through each bucket; it is not a lifetime total.
- Expense edits/deletions change subsequent spending reports. Historical balances below use a separate audit timeline.

### Ordering and empty results

- Periods are chronological, include zero spending, and have inclusive starts and exclusive ends. Monthly buckets follow calendar months and are clipped at range boundaries.
- Categories with positive spending are ordered by total descending, then category ascending. Each trend bucket uses that same category list and order, filling absent category amounts with zero.
- Members include all current members, including zero values, sorted by user ID.
- Arrays are never null. An empty report has zero totals, zero-filled time buckets, empty category arrays, and zero-valued member rows.
- Each of the sums of time amounts, category amounts, member paid amounts, and member shares equals the group total. Personal time/category totals equal the personal total.

## Budget tracking

Only the group owner can create, replace, or delete budgets; any member can read them. Amounts and date ranges follow expense limits and the 366-day report range limit.

```http
POST /api/groups/10/budgets
Content-Type: application/json
```

```json
{"category":"food","from":"2026-12-01","to":"2027-01-01","amount":200000}
```

`category` defaults to `all`, which represents a whole-group budget. Otherwise it must be one of the expense categories. Budgets with different ranges can coexist, including overlapping ranges. An exact duplicate of group/category/from/to returns `409`.

POST returns `201`; GET and PUT return `200`:

```json
{
  "id": 1,
  "groupId": 10,
  "category": "food",
  "from": "2026-12-01",
  "to": "2027-01-01",
  "amount": "200000",
  "version": 1,
  "currency": "INR",
  "spent": "120000",
  "remaining": "80000",
  "utilizationPercent": "60.00"
}
```

`spent` always uses the budget's own range/category and the current expense ledger. `remaining = amount - spent` can be negative; utilization can exceed 100%. Budget currency is inherited from the group. Budgets do not reserve money or alter the ledger.

PUT uses the complete POST payload; omitted category means `all`. PUT and DELETE require one positive `Budget-Version` header matching the current version. PUT increments the version; stale requests return `409` with `code: "budget_version_conflict"`. Missing/invalid headers return `400`. DELETE succeeds with `204`.

GET on the collection returns an array ordered by ID descending and accepts the existing `limit` and `offset` pagination parameters. GET on a resource returns `404` if it belongs to another group. Deleting a group also deletes its budgets.

## Settlement summary

`GET /api/groups/{id}/analytics/settlements` returns:

```json
{
  "currency": "INR",
  "from": "2026-12-01",
  "to": "2027-01-01",
  "settlementCount": 1,
  "totalRepaid": "4000",
  "outstanding": "6000",
  "byMember": [
    {"userId": 1, "settledPaid": "0", "settledReceived": "4000", "outstandingNet": "6000"},
    {"userId": 2, "settledPaid": "4000", "settledReceived": "0", "outstandingNet": "-6000"}
  ]
}
```

Repayment counts, totals, and member sent/received amounts use settlement creation timestamps in UTC, filtered by the requested range. Undo removes the settlement from those figures. `outstanding` and `outstandingNet` are **current, all-time** ledger balances; they are not historical or limited to the requested range. `outstanding` sums positive net balances once, avoiding double-counting both sides of a debt. Member rows are ordered by user ID.

## Historical balance chart

`GET /api/groups/{id}/analytics/balances` uses the same range and interval. `to` cannot extend beyond tomorrow's UTC date, so today's incomplete period can be included.

```json
{
  "currency": "INR",
  "from": "2026-12-01",
  "to": "2026-12-03",
  "interval": "day",
  "historyStartedAt": "2026-12-01T10:00:00Z",
  "openingAvailable": false,
  "openingBalances": [],
  "periods": [
    {
      "periodStart": "2026-12-01", "periodEnd": "2026-12-02", "available": true, "partial": true,
      "balances": [{"userId": 1, "net": "10000"}, {"userId": 2, "net": "-10000"}]
    },
    {
      "periodStart": "2026-12-02", "periodEnd": "2026-12-03", "available": true, "partial": false,
      "balances": [{"userId": 1, "net": "6000"}, {"userId": 2, "net": "-6000"}]
    }
  ]
}
```

- History follows server-recorded **mutation timestamps**, not expense dates. Backdated expenses affect balances when entered; subsequent edits/deletions do not rewrite earlier points.
- Expense creation adds payer credits and allocated debits. Updates reverse the old allocation and apply the new one. Deletion reverses the allocation. Settlements and settlement reversals apply corresponding balance deltas.
- Events and balance deltas commit atomically with each financial mutation. Failed requests do not leave events or partial financial changes.
- Period balances include events before `periodEnd`, carrying previous balances across periods without activity. Today's endpoint reflects events recorded so far.
- Opening balances reflect events strictly before `from`. They are unavailable if `from` predates `historyStartedAt`.
- A period ending at or before history coverage begins has `available: false` and `balances: []`. The first covered period has `partial: true` if it starts before coverage. Unknown earlier states are never presented as zero.
- Member rows are ordered by user ID and include former members with audit history.
- Existing groups receive one migration-time baseline of current balances. Earlier states cannot be reconstructed. New groups start coverage when created. Records are retained for the lifetime of the group.

Apply migration 006 and deploy the updated API together with financial writes paused: older API binaries do not emit the new audit events. Writes made directly through SQL also bypass application audit recording.

## CSV export

`GET /api/groups/{id}/analytics/export.csv` returns `text/csv; charset=utf-8`, an attachment filename, and these columns:

```text
id,expense_date,category,description,paid_by,amount,currency,your_share,version
```

Rows use the same expense-date filters, sorted by expense date then ID ascending. Amounts are integer minor units; `your_share` is zero if the requester is not a participant. There are no settlement rows. CSV quoting preserves commas, quotes, and newlines. Formula-like descriptions are prefixed with an apostrophe for spreadsheet safety.

An empty export contains the header row. More than 10,000 matching expenses returns JSON `422` with `code: "export_too_large"`; exports are never silently truncated. Use smaller date ranges for larger datasets. Authorization and all queries finish before sending CSV headers or body.

## Errors and consistency

| Status | Condition |
| --- | --- |
| `400` | Invalid input, IDs, dates, ranges, intervals, or version headers |
| `401` | Missing/invalid/expired bearer session |
| `403` | Nonmember access, or nonowner budget mutation |
| `404` | Missing group/resource, or resource outside the specified group |
| `409` | Stale versions or a duplicate budget |
| `422` | CSV row limit exceeded |
| `500` | Unexpected reporting or persistence failure |

Errors contain an `error` message. Analytics query failures also include `code: "invalid_analytics_query"`; other codes are described above.

All report sections and budget progress reads run under the existing group transaction lock, consistently with financial and membership writes. No report caching or background jobs are required. Large totals retain PostgreSQL numeric arithmetic and arbitrary-precision application arithmetic.

## Verification

Run formatting, vet, and unit checks with `make check`. Run database tests with a disposable PostgreSQL database:

```sh
TEST_DATABASE_URL='postgres://user:password@localhost:5432/analytics_test?sslmode=disable' \
TEST_MIGRATION_DATABASE_URL='postgres://user:password@localhost:5432/analytics_test?sslmode=disable' \
  make test-integration
```

The test role needs TEMP privileges and CREATE SCHEMA for migration tests. Fixtures use rolled-back temporary tables or isolated schemas. Coverage includes exact split rounding, personal totals, comparisons including zero baselines, category trends, cumulative amounts, precision, budget CRUD/conflicts, CSV quoting/limits, access, audit atomicity, migration baselines, and historical states after edits and settlement reversal.

For an actual HTTP run, migrate and start the API against a **disposable local database**, then run:

```sh
python3 scripts/test-analytics-api.py --base-url http://127.0.0.1:8080 --expenses 240
```

The script registers uniquely named accounts, creates a group, pumps expenses through the APIs, and checks results against independent calculations. It exercises concurrent updates, budgets, settlements, balance history, export, and error responses. Data is intentionally retained for inspection; `--report /tmp/analytics-report.json` writes a summary without credentials or session tokens.
