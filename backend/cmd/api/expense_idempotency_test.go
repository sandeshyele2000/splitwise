package main

import (
	"context"
	"crypto/rand"
	"fmt"
	"net/http/httptest"
	"os"
	"strings"
	"sync"
	"testing"

	"split-wise/internal/database"
	"split-wise/internal/expense"

	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/stdlib"
	"gorm.io/driver/postgres"
	"gorm.io/gorm"
	"gorm.io/gorm/logger"
)

func keyedExpenseRequest(api *API, token, path, body, key string) *httptest.ResponseRecorder {
	req := httptest.NewRequest("POST", path, strings.NewReader(body))
	req.Header.Set("Content-Type", "application/json")
	req.Header.Set("Authorization", "Bearer "+token)
	if key != "" {
		req.Header.Set("Idempotency-Key", key)
	}
	res := httptest.NewRecorder()
	api.routes().ServeHTTP(res, req)
	return res
}

func TestExpenseIdempotencyKeyValidation(t *testing.T) {
	for _, values := range [][]string{{""}, {"a", "b"}, {"a,b"}, {" key"}, {"key "}, {"é"},
		{strings.Repeat("a", 129)}} {
		req := httptest.NewRequest("POST", "/", nil)
		for _, value := range values {
			req.Header.Add("Idempotency-Key", value)
		}
		res := httptest.NewRecorder()
		(&API{}).createExpenseHandler(res, req)
		assertResponse(t, res, 400)
	}
	for _, key := range []string{"", "expense-UUID_123", strings.Repeat("a", 128)} {
		req := httptest.NewRequest("POST", "/", nil)
		if key != "" {
			req.Header.Set("Idempotency-Key", key)
		}
		if got, err := expenseIdempotencyKey(req); err != nil || got != key {
			t.Fatalf("key = %q, error = %v", got, err)
		}
	}
}

func TestExpenseCreationIdempotency(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "Owner")
	member, memberToken := fixtureUser(t, api, "Member")
	_, outsiderToken := fixtureUser(t, api, "Outsider")
	g := fixtureGroup(t, api, token)
	addMember(t, api, token, g.ID, member.ID, 201)
	path := fmt.Sprintf("/api/groups/%d/expenses", g.ID)
	body := fmt.Sprintf((`{"description":"Dinner","paidBy":%d,"amount":101,` +
		`"splitType":"equal","participants":[{"userId":%d},{"userId":%d}]}`), owner.ID, owner.ID, member.ID)
	first := keyedExpenseRequest(api, token, path, body, "mobile-1")
	assertResponse(t, first, 201)
	created := decode[expense.Expense](t, first)
	replay := keyedExpenseRequest(api, token, path, " \n"+body, "mobile-1")
	assertResponse(t, replay, 201)
	if first.Body.String() != replay.Body.String() {
		t.Fatal("retry did not return the original response")
	}
	conflict := keyedExpenseRequest(api, token, path, strings.Replace(body, "101", "102", 1), "mobile-1")
	assertResponse(t, conflict, 409)
	if decode[struct{ Code string }](t, conflict).Code != "idempotency_key_conflict" {
		t.Fatal("missing stable conflict code")
	}
	assertResponse(t, keyedExpenseRequest(api, outsiderToken, path, body, "mobile-1"), 403)
	// Replays are original creation receipts, even after a later update/deletion.
	detail := fmt.Sprintf("%s/%d", path, created.ID)
	updated := decode[expense.Expense](
		t,
		request(t, api, token, "PUT", detail, strings.Replace(body, "101", "102", 1), 200, created.Version),
	)
	assertResponse(t, keyedExpenseRequest(api, token, path, body, "mobile-1"), 201)
	request(t, api, token, "DELETE", detail, "", 204, updated.Version)
	replay = keyedExpenseRequest(api, token, path, body, "mobile-1")
	assertResponse(t, replay, 201)
	if replay.Body.String() != first.Body.String() {
		t.Fatal("deleted expense retry did not preserve original response")
	}
	var count int64
	if err := api.db.Model(&expense.Expense{}).Count(&count).Error; err != nil || count != 0 {
		t.Fatalf("retry recreated deleted expense: count=%d error=%v", count, err)
	}
	// Scope includes both group and authenticated user.
	assertResponse(t, keyedExpenseRequest(api, memberToken, path, body, "mobile-1"), 201)
	other := fixtureGroup(t, api, token)
	otherPath := fmt.Sprintf("/api/groups/%d/expenses", other.ID)
	addMember(t, api, token, other.ID, member.ID, 201)
	assertResponse(t, keyedExpenseRequest(api, token, otherPath, body, "mobile-1"), 201)
	// Requests without keys retain the previous create-on-every-request behavior.
	for range 2 {
		assertResponse(t, keyedExpenseRequest(api, token, path, body, ""), 201)
	}
	if err := api.db.Model(&expense.Expense{}).Count(&count).Error; err != nil || count != 4 {
		t.Fatalf("unexpected expense count=%d error=%v", count, err)
	}
}

func TestExpenseIdempotencyRollback(t *testing.T) {
	api := testAPI(t)
	person, token := fixtureUser(t, api, "Owner")
	g := fixtureGroup(t, api, token)
	path := fmt.Sprintf("/api/groups/%d/expenses", g.ID)
	body := fmt.Sprintf((`{"description":"Solo","paidBy":%d,"amount":100,` +
		`"splitType":"equal","participants":[{"userId":%d}]}`), person.ID, person.ID)
	// Failing the final receipt write must roll back expense, shares and ledger.
	if err := api.db.Exec(("ALTER TABLE expense_creation_receipts ADD CONSTRAINT " +
		"test_receipt_failure CHECK (key <> 'retry')")).Error; err != nil {
		t.Fatal(err)
	}
	assertResponse(t, keyedExpenseRequest(api, token, path, body, "retry"), 500)
	for _, table := range []string{"expenses", "expense_shares", "ledger_events", "expense_creation_receipts"} {
		var count int64
		if err := api.db.Table(table).Count(&count).Error; err != nil || count != 0 {
			t.Fatalf("%s did not roll back: count=%d error=%v", table, count, err)
		}
	}
	if err := api.db.Exec(
		"ALTER TABLE expense_creation_receipts DROP CONSTRAINT test_receipt_failure",
	).Error; err != nil {
		t.Fatal(err)
	}
	assertResponse(t, keyedExpenseRequest(api, token, path, body, "retry"), 201)
}

func TestConcurrentExpenseIdempotency(t *testing.T) {
	// Concurrency needs committed fixtures and independent connections. Isolate
	// this test in its own schema rather than the transaction-local testAPI.
	dsn := os.Getenv("TEST_MIGRATION_DATABASE_URL")
	if dsn == "" {
		t.Skip("set TEST_MIGRATION_DATABASE_URL with CREATE SCHEMA rights")
	}
	config, err := pgx.ParseConfig(dsn)
	if err != nil {
		t.Fatal("invalid test database configuration")
	}
	admin := stdlib.OpenDB(*config)
	t.Cleanup(func() { admin.Close() })
	schema := "idempotency_test_" + strings.ToLower(rand.Text())
	if _, err := admin.Exec("CREATE SCHEMA " + schema); err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() {
		if _, err := admin.Exec("DROP SCHEMA " + schema + " CASCADE"); err != nil {
			t.Error(err)
		}
	})
	config.RuntimeParams["search_path"] = schema
	pool := stdlib.OpenDB(*config)
	t.Cleanup(func() { pool.Close() })
	db, err := gorm.Open(
		postgres.New(postgres.Config{Conn: pool}),
		&gorm.Config{TranslateError: true, Logger: logger.Default.LogMode(logger.Silent)},
	)
	if err != nil {
		t.Fatal(err)
	}
	if err := database.Migrate(context.Background(), db); err != nil {
		t.Fatal(err)
	}
	api := &API{db: db}
	person, token := fixtureUser(t, api, "Owner")
	g := fixtureGroup(t, api, token)
	path := fmt.Sprintf("/api/groups/%d/expenses", g.ID)
	body := fmt.Sprintf((`{"description":"Dinner","paidBy":%d,"amount":100,` +
		`"splitType":"equal","participants":[{"userId":%d}]}`), person.ID, person.ID)
	const attempts = 8
	responses := make([]*httptest.ResponseRecorder, attempts)
	var wg sync.WaitGroup
	start := make(chan struct{})
	for i := range attempts {
		wg.Go(func() {
			<-start
			responses[i] = keyedExpenseRequest(api, token, path, body, "concurrent")
		})
	}
	close(start)
	wg.Wait()
	for _, response := range responses {
		assertResponse(t, response, 201)
		if response.Body.String() != responses[0].Body.String() {
			t.Fatal("concurrent requests returned different expenses")
		}
	}
	for _, table := range []string{"expenses", "expense_shares", "ledger_events", "expense_creation_receipts"} {
		var count int64
		if err := db.Table(table).Count(&count).Error; err != nil || count != 1 {
			t.Fatalf("%s duplicated: count=%d error=%v", table, count, err)
		}
	}
}
