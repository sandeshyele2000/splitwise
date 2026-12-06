# Splitwise in Go

A PostgreSQL-backed REST API for shared expenses. Includes registration/login, group ownership and membership, expenses with equal/exact/percentage splits, balances, suggested payments, and settlement history.

## Run locally

Requirements: Go matching `go.mod`, PostgreSQL, and a database owned by a migration role.

```sh
cp .env.example .env
# Edit DATABASE_URL for your local database.
make migrate
make run
```

The API listens on port 8080 by default. HTTP request work has a 15-second context deadline; startup database checks and graceful shutdown are bounded. `.env` is optional when environment variables are supplied directly. Migrations run explicitly, not at API startup. Use `GET /api/health` for process liveness and `GET /api/ready` for database connectivity.

A local container setup is also provided:

```sh
docker compose up --build
```

This runs PostgreSQL, applies migrations, and starts the API. The API port is bound to localhost; the database is reachable only inside the Compose network. Use `docker compose exec db psql -U splitwise -d splitwise` for database access. If port 8080 is occupied, run `API_PORT=8081 docker compose up --build`. The Compose password is for local development. Stop with `docker compose down`; add `-v` only when you intentionally want to delete local database data.

## Authentication

Register, then log in:

```sh
curl -s localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Alice","email":"alice@example.com","password":"correct horse battery staple"}'

curl -s localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"alice@example.com","password":"correct horse battery staple"}'
```

Login returns `{ "token": "...", "expiresAt": "...", "user": {...} }`. Send `Authorization: Bearer <token>` on protected routes. Tokens expire after seven days; logout revokes the current token. Passwords use salted PBKDF2-HMAC-SHA256 with 600,000 iterations. Passwords must contain 12–128 bytes. Email addresses are normalized to lowercase and are unique regardless of case. Neither password hashes nor session-token hashes appear in API responses.

Public authentication endpoints allow ten attempts per socket peer per minute per API instance, with bounded concurrent password derivations. The limiter does not trust forwarding headers. Use HTTPS and configure shared rate limiting at your trusted reverse proxy when deploying multiple instances. No password-reset email or email verification service is integrated.

`POST /api/users` remains an alias for registration and now requires `password`. All user reads and all group/financial operations require authentication. Authenticated users can access the profile directory (`GET /api/users`) to discover IDs for adding group members.

## Endpoints

All request/response bodies are JSON except the plain-text health response and empty `204` responses. Errors use `{"error":"message"}`. Explicit content types other than `application/json` are rejected; omitted Content-Type remains accepted for compatibility. Bodies are capped at 1 MiB. Server-managed fields such as IDs and timestamps cannot be supplied in create requests.

List endpoints accept `limit` (1–100, default 20) and `offset` (nonnegative, default 0), and return arrays. Groups and members are ordered by ID ascending; expense and settlement history by ID descending. Unknown routes and methods use the JSON `404` fallback.

| Method | Path | Purpose |
| --- | --- | --- |
| GET | `/api/health` | Public liveness |
| GET | `/api/ready` | Public database readiness |
| POST | `/api/auth/register` | Create a user |
| POST | `/api/auth/login` | Create a session |
| POST | `/api/auth/logout` | Revoke current session |
| GET | `/api/me` | Current profile |
| GET | `/api/users` | Paginated profile directory |
| GET | `/api/users/{id}` | Read a profile |
| POST | `/api/groups` | Create a group and owner membership |
| GET | `/api/groups` | List groups you belong to |
| GET | `/api/groups/{id}` | Read a group |
| PATCH | `/api/groups/{id}` | Owner: rename a group |
| DELETE | `/api/groups/{id}` | Owner: delete a group without financial history |
| POST | `/api/groups/{id}/members` | Owner: add an existing user |
| GET | `/api/groups/{id}/members` | List memberships |
| DELETE | `/api/groups/{id}/members/{userID}` | Owner removes a member, or a member leaves |
| POST | `/api/groups/{id}/expenses` | Create an expense |
| GET | `/api/groups/{id}/expenses` | List expenses with shares |
| GET | `/api/groups/{id}/expenses/{expenseID}` | Read an expense |
| PUT | `/api/groups/{id}/expenses/{expenseID}` | Replace an expense and all shares |
| DELETE | `/api/groups/{id}/expenses/{expenseID}` | Delete an expense |
| GET | `/api/groups/{id}/balances` | Balances and suggested payments |
| POST | `/api/groups/{id}/settlements` | Record a payment |
| GET | `/api/groups/{id}/settlements` | Settlement history |
| DELETE | `/api/groups/{id}/settlements/{settlementID}` | Undo the latest recorded settlement |

## Group and expense examples

Create a group: `{"name":"Trip","currency":"INR"}`. Omitted currency defaults to INR. Supported currencies are INR, USD, EUR, GBP, CAD, AUD, and JPY. Currency cannot be changed after creation. The creator is the owner and joins automatically. Groups support at most 100 members.

Add an existing user: `{"userId":2}`. Only the owner can add members. Members can read the group's ledger and create expenses. Owners and expense creators can edit/delete expenses. A member cannot leave if they have expense or settlement history; owners cannot leave. Groups with financial history cannot be deleted.

All monetary values are **integer minor units**, never floating-point values: `10000` is INR 100.00, USD 100.00, or JPY 10,000. Each expense and settlement must be positive and at most `1000000000000` minor units. A group uses one currency, without conversion.

Equal split:

```json
{
  "description": "Dinner",
  "paidBy": 1,
  "amount": 10001,
  "splitType": "equal",
  "participants": [{"userId": 1}, {"userId": 2}]
}
```

The shares are 5001 and 5000, assigned in ascending user-ID order. The payer need not be a participant but must be a member.

Exact split:

```json
{
  "description": "Groceries",
  "paidBy": 1,
  "amount": 10000,
  "splitType": "exact",
  "participants": [{"userId": 1, "amount": 3000}, {"userId": 2, "amount": 7000}]
}
```

Exact shares must sum to the total. Zero shares are allowed.

Percentage split:

```json
{
  "description": "Hotel",
  "paidBy": 1,
  "amount": 10000,
  "splitType": "percentage",
  "participants": [{"userId": 1, "basisPoints": 2500}, {"userId": 2, "basisPoints": 7500}]
}
```

100 basis points = 1%; basis points must sum to 10000. Fractions of a minor unit use the largest-remainder rule, with user ID breaking ties. Every split preserves the exact total. Participants must be unique group members; each expense supports 1–100 participants. PUT uses the same complete request body as POST.

## Balances and settlements

Balances include `paid`, `owed`, `settledPaid`, `settledReceived`, and `net` for each member:

```text
net = paid - owed + settledPaid - settledReceived
```

Positive net means the member should receive money; negative means they owe money. Suggested payments greedily match debtors and creditors in user-ID order. They reduce transfers but do not guarantee the mathematically smallest possible number.

Record a settlement: `{"fromUserId":2,"toUserId":1,"amount":5000}`. Only the payer or owner can record it. The payer must have a negative balance, the recipient a positive balance, and the amount must fit both outstanding balances. Partial settlements are supported. A settlement records an external payment; the API does not move money.

Group operations serialize on the group's database row, so concurrent financial writes and membership changes cannot invalidate settlement checks. Expenses and shares are saved in one transaction. Expenses cannot be edited/deleted once the group has settlements. Undo settlements in reverse creation order; only the recorder or owner may undo the latest one. New expenses can still be added after settling.

There is no automatic retry of POST requests. A retry after losing a successful response may create a second expense. Clients should confirm history before manually retrying ambiguous requests; idempotency keys are a possible later extension.

## Database migrations and existing data

`make migrate` applies embedded, forward-only SQL migrations under an advisory lock. Each run is atomic and records applied versions in `schema_migrations`. Run migrations as the database/schema owner; the runtime role needs only table DML and identity-sequence permissions. The runtime role also needs no schema-creation rights.

The original `internal/sql/init.sql` is retained as the original bootstrap reference. For a complete database use migrations, rather than running only that file. Migration 001 also adopts databases that already have the original tables. Migration 002 adds authentication and the ledger, defaults existing groups to INR, and assigns each existing group's lowest-ID member as its owner. Existing groups without members retain no owner and require administrative assignment. Existing user profiles have no password; provision credentials administratively or register new profiles before using protected endpoints. There is no unauthenticated account-claim endpoint.

If old emails differ only in case, resolve those duplicates before migrating; the normalized unique index deliberately rejects ambiguous accounts. Back up existing data before applying schema changes. Expired sessions can be removed periodically with `DELETE FROM sessions WHERE expires_at <= CURRENT_TIMESTAMP`.

## Tests and checks

```sh
make check
# Use a test database; DATABASE_URL is not automatically reused by tests.
TEST_DATABASE_URL='postgres://user:password@localhost/splitwise_test?sslmode=disable' make test-integration
```

Without `TEST_DATABASE_URL`, database integration tests are explicitly skipped. Handler tests derive temporary tables from the real migrations inside rolled-back transactions; existing tables are untouched. The test role needs TEMP privileges. To additionally test the migration runner creating real tables in a rolled-back isolated schema, set `TEST_MIGRATION_DATABASE_URL` to a test role with CREATE SCHEMA rights.

Coverage includes password/token behavior, authorization, group membership, deterministic split rounding, rejected/atomic writes, expense updates/deletion, balances, partial/full settlements, undo, and history isolation. CI runs vet, formatting, race detection, integration tests, migrations and builds against PostgreSQL.

## Layout

- `cmd/api`: HTTP startup, routing, authentication and request handlers.
- `cmd/migrate`: explicit schema migration command.
- `internal/auth`: password hashing and session tokens.
- `internal/expense`: models, split calculations and payment suggestions.
- `internal/group`, `internal/user`: domain models.
- `internal/database`: connection setup and embedded migrations.
- `internal/httputil`: bounded JSON decoding and response helpers.

Before exposing the API publicly, terminate HTTPS at a trusted ingress, supply managed secrets and backups, and configure shared authentication rate limiting if needed. The provided Compose setup is local development infrastructure, not a hosted production deployment.
