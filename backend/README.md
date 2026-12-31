# Shared Expense API

All commands in this document run from the `backend/` directory. From the repository root, run `cd backend` first.

A REST API built with Go and PostgreSQL for tracking shared expenses, splitting costs, and recording settlements between group members.

## Features

- User registration, login, and bearer-token authentication.
- Groups with ownership and membership management.
- Equal, exact, and percentage-based expense splits.
- Member balances and suggested payments.
- Settlement history and settlement reversal.
- Version checks to prevent conflicting expense updates.
- Group and personal analytics, period comparisons, category trends, and cumulative spending.
- Group/category budgets, settlement summaries, historical balances, and CSV export.
- Database migrations and a Docker Compose development setup.

## Getting started

### Docker Compose

Requires Docker with the Compose plugin.

```sh
docker compose up --build
```

This starts PostgreSQL, applies migrations, and serves the API at `http://localhost:8080`. Database data is stored in a named volume.

To use another port:

```sh
API_PORT=8081 docker compose up --build
```

Stop the services with `docker compose down`. Adding `-v` also deletes the local database volume. The included database credentials are for local development.

### Local Go setup

Requires the Go version specified in [go.mod](go.mod), PostgreSQL, and Make.

1. Create a PostgreSQL database.
2. Copy the example configuration and set `DATABASE_URL` for that database:

   ```sh
   cp .env.example .env
   ```

3. Apply migrations and start the API:

   ```sh
   make migrate
   make run
   ```

Migrations must run before the API starts. Use a database/schema owner for migrations; the API can use a separate runtime role with table and sequence permissions.

## Configuration

Configuration can be supplied through environment variables or a local `.env` file.

| Variable | Purpose | Default |
| --- | --- | --- |
| `DATABASE_URL` | PostgreSQL connection string | Required |
| `PORT` | API listening port | `8080` |
| `API_PORT` | Host port for Docker Compose | `8080` |
| `POSTGRES_PASSWORD` | Database password for Docker Compose | Local development value |
| `TEST_DATABASE_URL` | Database used by integration tests | Unset; database tests are skipped |
| `TEST_MIGRATION_DATABASE_URL` | Optional database for migration-runner tests; requires CREATE SCHEMA rights | Unset |

Keep credentials out of version control. The Compose setup is intended for local development. Hosted deployments should provide HTTPS, managed secrets, database backups, and authentication rate limiting at the ingress.

## Interactive API documentation

Open **[http://localhost:8080/docs/](http://localhost:8080/docs/)** for Swagger UI. The raw OpenAPI contract is available at `/docs/openapi.json`. Documentation is public; protected API requests still require authentication.

1. Use `POST /api/auth/register` to create an account.
2. Use `POST /api/auth/login` and copy the returned `token`.
3. Click **Authorize**, paste the token without the `Bearer` prefix, then use **Try it out** to call protected endpoints.

Swagger UI and its assets are embedded in the API binary and Docker image, so no extra service, frontend build, CDN, or internet connection is needed. Tokens are not persisted across page reloads.

When a reverse proxy strips a prefix such as `/splitwise/`, open `/splitwise/docs/`. The UI automatically uses that visible prefix for API requests, including `/splitwise/api/health`; no proxy-specific configuration is required in the API. Rebuild and redeploy the image to add documentation to an existing deployment.

The contract covers all API routes, payloads, response schemas, bearer authentication, and expense/budget version headers. Update `internal/apidocs/openapi.json` when changing the API; tests check that every registered API operation is documented.

## API usage

Requests use JSON with `Content-Type: application/json`. Most errors return `{"error":"message"}`. Group-scoped list endpoints support `limit` (1–100, default 20) and `offset` (default 0). Personal transaction history uses `limit` and `cursor` instead, as described below.

### Authentication

Register an account, then log in:

```sh
curl http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Example User","email":"user@example.com","password":"example-password-123"}'

curl http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"user@example.com","password":"example-password-123"}'
```

Passwords must be 12–128 bytes. Login returns a `token`, `expiresAt`, and `user`. Sessions expire after seven days; logout revokes the current session.

Send the token on protected requests:

```sh
curl http://localhost:8080/api/me \
  -H 'Authorization: Bearer <token>'
```

### Routes

Health checks, registration, and login are public. All other routes require authentication and enforce the relevant membership or ownership permissions.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/health` | Process liveness |
| GET | `/api/ready` | Database readiness |
| POST | `/api/auth/register` | Register a user |
| POST | `/api/auth/login` | Create a session |
| POST | `/api/auth/logout` | Revoke the current session |
| GET | `/api/transactions` | Personal expense/settlement history with type filter and cursor pagination |
| GET | `/api/me` | Current user profile |
| POST, GET | `/api/groups` | Create or list groups |
| GET, PATCH, DELETE | `/api/groups/{id}` | Read, rename, or delete a group |
| POST, GET | `/api/groups/{id}/members` | Add or list members |
| DELETE | `/api/groups/{id}/members/{userID}` | Remove a member or leave a group |
| POST, GET | `/api/groups/{id}/expenses` | Create or list expenses |
| GET, PUT, DELETE | `/api/groups/{id}/expenses/{expenseID}` | Read, replace, or delete an expense |
| GET | `/api/groups/{id}/analytics` | Group/personal spending, summaries, comparisons, and trends |
| GET | `/api/groups/{id}/analytics/settlements` | Repayments and current outstanding balances |
| GET | `/api/groups/{id}/analytics/balances` | Historical balances from ledger events |
| GET | `/api/groups/{id}/analytics/export.csv` | Download filtered expenses |
| POST, GET | `/api/groups/{id}/budgets` | Create or list budget progress |
| GET, PUT, DELETE | `/api/groups/{id}/budgets/{budgetID}` | Read, replace, or delete a budget |
| GET | `/api/groups/{id}/balances` | Member balances and suggested payments |
| POST, GET | `/api/groups/{id}/settlements` | Record or list settlements |
| DELETE | `/api/groups/{id}/settlements/{settlementID}` | Undo the latest settlement |

### Groups and expenses

Create a group with a name and currency:

```json
{"name":"Shared expenses","currency":"USD"}
```

Supported currencies are INR, USD, EUR, GBP, CAD, AUD, and JPY. Currency defaults to INR and cannot be changed after group creation. The creator becomes the owner and joins automatically. Owners can add registered users with `{"userId":2}`.

Amounts are **integer minor units**: `10000` means USD 100.00 or JPY 10,000. Groups use a single currency without conversion. Expense and settlement amounts must be positive and no greater than `1000000000000` minor units.

Example expense body, using IDs of existing group members:

```json
{
  "description": "Dinner",
  "paidBy": 1,
  "amount": 10000,
  "splitType": "equal",
  "participants": [{"userId": 1}, {"userId": 2}]
}
```

| Split type | Participant fields | Rule |
| --- | --- | --- |
| `equal` | `userId` | Split evenly; distribute remainder by ascending user ID |
| `exact` | `userId`, `amount` | Shares must sum to the expense total |
| `percentage` | `userId`, `basisPoints` | Basis points must sum to 10000 (100%) |

Percentage splits use largest-remainder rounding, with user ID breaking ties. Every split preserves the expense total. The payer and all participants must be group members.

Expense updates use the complete creation payload. Updates and deletions require an `Expense-Version` header matching the expense's current `version`. A stale version returns `409 Conflict`; fetch the latest expense and review changes before retrying.

### Charts and analytics

Expenses accept an `expenseDate` (`YYYY-MM-DD`) and a `category`. Both are optional: new expenses default to today's UTC date and `other`; updates preserve omitted metadata.

```sh
curl 'http://localhost:8080/api/groups/1/analytics?from=2026-12-01&to=2027-01-01&interval=month' \
  -H 'Authorization: Bearer <token>'
```

Every group member can retrieve group and personal spending, category trends, cumulative totals, and comparisons against an equally long preceding period. Owners can manage group/category budgets; members can view their live progress, settlement summaries, historical balances, and CSV exports. `from` is inclusive and `to` exclusive, with a maximum range of 366 days. Analytics totals are strings containing integer minor units; average amounts retain two decimal places in minor units. Settlements do not count as spending.

See the [analytics contract](docs/analytics.md) for categories, response examples, defaults, and validation rules. Apply migrations before starting the updated API. Migration 006 introduces an audit baseline; earlier balance history is unavailable. Pause financial writes while migrating and deploying the updated API so every subsequent mutation is recorded.

### Balances and settlements

A positive net balance means a member should receive money; a negative balance means they owe money. Suggested payments match debtors and creditors. The balances endpoint defaults to `optimization=auto`: it certifies minimum-transfer plans with exact subset DP for up to 20 unmatched members, or returns an explicitly labeled greedy fallback for larger unmatched problems. Exact opposite pairs and zero balances do not consume that limit.

Use `GET /api/groups/{id}/balances?optimization=exact` to require a globally minimum plan (`422 optimization_limit` if it cannot be certified within the limit), or `optimization=greedy` to request the original strategy. The additional `paymentOptimization` response field reports `algorithm`, `optimal`, `activeMembers`, and an optional fallback `reason`. See the [payment optimization contract](docs/payment-optimization.md) for guarantees, examples, and the distinction between logical transfers and per-settlement recording limits.

Record a settlement with:

```json
{"fromUserId":2,"toUserId":1,"amount":5000}
```

Only the payer or group owner can record a settlement. The amount must fit both members' outstanding balances. Settlements record external payments; the API does not transfer funds.

Expenses cannot be edited or deleted while a group has settlements. Settlements can be undone in reverse creation order by the recorder or owner. Members with financial history cannot leave, and groups with financial history cannot be deleted.

### Retry-safe expense creation

Send an optional `Idempotency-Key` on `POST /api/groups/{id}/expenses`. Use one unique key per logical creation (for example a UUID), persist it with the payload, and reuse both for retries. Keys contain 1–128 ASCII letters, digits, hyphens or underscores; exactly one header is allowed.

Keys are scoped to the authenticated user and group. A matching retry returns the original `201` JSON response without creating another expense, shares or ledger event. Receipts are committed atomically with financial writes; failed transactions do not consume a key. Concurrent retries serialize under the existing group lock. Replays still require current authentication and group membership.

Reusing a key with a changed decoded payload returns `409` with code `idempotency_key_conflict`. JSON whitespace and object key order are ignored, and description whitespace is trimmed. Participant array order and omitted versus explicit default fields remain significant. Defaults such as the UTC expense date are resolved only on the first successful creation, so retry the persisted payload unchanged.

Receipts remain until group deletion, including after expense edits or deletion. A replay is a creation receipt, not the latest expense state: fetch the expense separately when current state is needed. Requests without a key retain their existing behavior and can create duplicates if retried.

This guarantee applies only to expense creation. Group creation and settlement creation do not yet support idempotency keys; clients must reconcile ambiguous outcomes before retrying those operations. Apply migration `007_expense_idempotency.sql` before deploying the updated API.

## Container images

Build a local image:

```sh
docker build -t shared-expense-api:local .
```

The image contains separate API and migration binaries. Supply connection strings at runtime, run migrations, then start the API:

```sh
docker run --rm -e DATABASE_URL="$MIGRATION_DATABASE_URL" \
  --entrypoint /app/migrate shared-expense-api:local

docker run --rm -e DATABASE_URL -p 127.0.0.1:8080:8080 shared-expense-api:local
```

Set `MIGRATION_DATABASE_URL` to the migration role's connection string and `DATABASE_URL` to the runtime role's connection string. The database must be reachable from the container.

To publish an image, authenticate Docker to your registry and set your repository explicitly:

```sh
IMAGE_REPOSITORY=ghcr.io/example/shared-expense-api \
  bash scripts/publish-image.sh 1.0.0
```

The script publishes for `linux/amd64` and `linux/arm64` by default. Override `PLATFORMS` as needed; set `SOURCE_URL` to include an OCI source label.

## Development

```sh
make build  # Build API and migration binaries in bin/
make check  # Run vet, unit tests, and formatting checks
```

Run database integration tests against a dedicated test database with TEMP privileges:

```sh
TEST_DATABASE_URL='postgres://user:password@localhost:5432/shared_expenses_test?sslmode=disable' \
  make test-integration
```

Database tests are skipped when `TEST_DATABASE_URL` is unset. SQL migrations are embedded from `internal/database/migrations` and applied with `make migrate`.

## Project structure

```text
cmd/api/                     HTTP server, routes, and handlers
cmd/migrate/                 Migration command
internal/auth/               Password hashing and session tokens
internal/database/           Database connection and migrations
internal/expense/            Expense models, splits, and balances
internal/group/              Group and membership models
internal/httputil/           JSON request and response helpers
internal/user/               User models
scripts/                     Container publishing utilities
```

### Personal transaction history

`GET /api/transactions?limit=20&type=expense` lists expenses the signed-in user paid or shares, and `type=settlement` lists settlements they sent/received. Omit `type` for both. Every row also requires current group membership; no user ID parameter can change the viewer. The response is `{ "userId": 1, "items": [...], "nextCursor": "..." }`; send `cursor=nextCursor` with the same filter for the next page. A null cursor marks the end. `limit` is 1–100 (default 20); offset is not supported.

Rows are ordered by creation timestamp descending, then type descending and ID descending. Use `(type, id)` as the UI identity. Newer inserts do not shift an existing cursor. Refresh to see new records. This is a list of current transactions: edits update the row, deleted expenses/undone settlements disappear, and it is not an immutable audit log. Amounts are integer minor units in each group's currency. Expense `amount` is the full expense total and `yourShare` is the viewer's share (zero for a payer outside the split); settlement `amount` is the payment amount, with `payer` and `payee` identifying direction. Never sum different currencies.

Transaction `payer` objects also include the saved `avatar` when available.
Older profiles omit it; clients can render their default avatar. Access remains
limited to the viewer's own transactions in groups they currently belong to.

## Personal dashboard and group achievements

- `GET /api/me/analytics` retains personal financial analytics.
- `GET /api/groups/{id}/achievements` returns membership-scoped achievement state.
  See [achievement rules](docs/GROUP_ACHIEVEMENTS.md). Apply migration 013 before
  deploying the updated API. The old XP/first-action endpoint has been removed;
  migration 009 and its historical data remain untouched.

## Activity date windows

`GET /api/transactions` accepts optional paired `from` and `to` RFC3339 timestamps. The lower boundary is inclusive and the upper boundary exclusive. Filtering uses the activity's `createdAt` timestamp before pagination. Clients convert the selected local calendar day into two UTC instants; do not assume every day is 24 hours.

Transaction type and normalized date window are bound into the opaque cursor. Changing either requires a fresh first page. Omitting both boundaries retains the existing unbounded transaction-history contract used by Home's recent activity. Authorization and current group-membership checks apply on every page.

The Android Activity screen displays one selected day. Its filter-sheet range is
inclusive at both calendar ends and limits selection; choosing another day within
the range fetches that day's records only. Home uses `/api/me/analytics` for the
last 30 days of the logged-in user's allocated expense shares across current
groups. Home keeps a compact weekly bar summary above recent activity and links to Analytics,
which applies preset/custom date ranges (up to 366 days, inclusive in the UI) and
shows category pies and weekly trends. Both screens keep currencies separate; the
response's all-time share total appears alongside the period total. Settlements
do not count as additional spending.

### Profile avatars

Migration `010_user_avatar.sql` adds optional JSONB avatar configuration and an
independent `avatarVersion` revision to users. Existing profiles need no backfill.
Authenticated `PUT /api/me/avatar` takes `{ "avatar": { "version": 1, ... }, "version": 0 }`;
the outer version is the last read `avatarVersion`, and the inner version is the
artwork schema. The complete enum catalog is in OpenAPI's `Avatar` schema.
Only the current profile can be updated. Unsupported/missing choices return 400;
conflicting changes return 409. Identical retries succeed without a revision bump.
`GET /api/me` and login return the saved config. Clients persist stable choice IDs,
never resource paths or image bytes. Apply migrations before deploying this API.

Expressive avatars use schema `version: 2`, adding required `nose`, more face/eye/
hair/outfit choices, and optional `hairColorHex` (`#RRGGBB`, opaque sRGB). The legacy
`hairColor` ID remains a required fallback. Responses normalize custom hex letters
to uppercase. V1 remains valid with its original catalog and no new fields; the
Android client reads these formats. This additive JSONB change requires
no database migration. Older clients treat the newer schema as display-only.

Avatar schema V3 replaces `face` with required `body` (`slim`, `regular`, `broad`),
extends eye/mouth choices and preserves other V2 fields. V3 rejects face selection.
V1/V2 validation and reads remain available. Older saved
faces map to the standard head and Regular body in the current renderer. This
change uses the existing JSONB column and does not need a database migration.

V3 also supports optional `eyeColor` (`ink`, `brown`, `amber`, `green`, `teal`, `blue`);
missing eye color resolves to ink. Only pupil masks receive this color.

Avatar schema **V4** saves required `expression` instead of `eyes`, `mouth` and
`nose`; those legacy facial fields and `face` must be absent/empty. It retains
body, skin, hair, custom hair color, eye color, outfit, accessories and background.
The twelve expression IDs are documented in OpenAPI. Android reads V1–V3 by
mapping the independent facial choices to their closest coordinated expression,
and saves V4. Fixed skin/nose color pairs are renderer tokens, not stored colors.
This uses the existing JSONB column; no new migration is needed.

V4's accessory catalog also includes `sunglasses`. V1–V3 retain their original
accessory IDs. Sunglasses use the existing avatar revision/idempotency contract
and JSONB storage; no migration or new field is required. Older Android clients
that do not know the accessory ID treat that configuration as display-only.

### Group member identities

`GET /api/groups/{id}/members` returns `name`, optional `avatar`, and
`avatarVersion` alongside membership IDs/join date, after checking membership.
Profiles are preloaded through GORM in a batch; emails and password data are not
included. The global user directory and arbitrary user-profile lookup routes
(`GET /api/users`, `GET /api/users/{id}`) have been removed. Registration and
member-add/remove endpoints retain their contracts; invitations remain future work.

### Friend and group invitations

The API now supports separate friend invitations and owner-managed group
invitations, selected friends during group creation, adding friends to existing
groups, and read-only profiles scoped to friends/shared groups. Migration 011 is
required. HTTPS invite URLs and Android domain verification use the same public
API origin; configure `ANDROID_APP_SHA256` with the installed app's signing
certificate fingerprint(s). See [the invitation and Atlas deployment guide](docs/INVITATIONS.md)
for endpoints, privacy/capacity rules, reverse-proxy routes and verification.

### Group card summaries

For grouped settled-expense history and migration 012, see
[settlement checkpoints](docs/SETTLEMENT_CHECKPOINTS.md).

`GET /api/groups` and `GET /api/groups/{id}` additionally return `memberCount`,
`members` (the first three members ordered by user ID, with name and saved avatar),
and the viewer’s `owed` / `receivable`. Amounts are exact nonnegative decimal
strings in that group’s currency minor units. They represent all-time outstanding
net balances after settlements, not spending totals. Currencies are never combined.
The paginated list uses a consistent database snapshot and a fixed number of bulk
queries; it does not fetch a balance endpoint per card. Only authorized groups and
public member identity fields are included. Existing group fields are unchanged,
and create/rename responses may omit the summary fields. No migration is required.

### First-use guide progress

`GET /api/me/first-use` returns `{ "completed": ["home-v1"] }` for the authenticated
user. `PUT /api/me/first-use/{guide}` records `home-v1`, `groups-v1` or `ledger-v1`
and returns 204. Repeating a completion is safe. Progress belongs to the user,
not their login session; clients cannot select another owner. Migration 015 is
required. Android restores server progress after local-data clearing/reinstall,
merges old local completions and retries locally queued progress on a later load.
An offline dismissal must reach the server before its only local copy is erased.

Transaction items include an optional `actor` identity (the user who recorded the
expense or settlement), independently of `payer`. Android uses the actor avatar
when available and falls back to the payer for older responses. This does not
expand the personal transaction scope into a group-wide audit feed.

`DELETE /api/friends/{id}` removes the authenticated user's mutual friendship.
It is idempotent and does not remove either user from shared groups, modify
expenses, or revoke access granted by group membership. Android confirms the
operation from account friend cards and updates the shared list after success.

Expense category details and trends require migration 016_expense_category_detail.sql.
categoryDetail is optional (up to 80 characters), applies to other, and is
trimmed, whitespace-collapsed and lowercased before storage. Categories decode
case-insensitively. Older PUT callers omitting detail preserve it while the
category remains Other; sending an empty detail clears it. Changing category
clears detail. Deploy the migration/API before the updated Android client.
Personal analytics adds categorySpendingByDay, sparse allocated-share daily
totals grouped by currency, category and normalized detail in the selected date
range; no settlement amounts or other users' shares enter these trends.
