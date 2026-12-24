package main

import (
	"context"
	"encoding/json"
	"fmt"
	"net/http"
	"net/http/httptest"
	"os"
	"strings"
	"testing"
	"time"

	"split-wise/internal/auth"
	"split-wise/internal/database"
	"split-wise/internal/expense"
	"split-wise/internal/group"
	"split-wise/internal/user"

	"gorm.io/driver/postgres"
	"gorm.io/gorm"
	"gorm.io/gorm/logger"
)

func request(t *testing.T, api *API, token, method, path, body string, status int, versions ...int64) *httptest.ResponseRecorder {
	t.Helper()
	req := httptest.NewRequest(method, path, strings.NewReader(body))
	req.Header.Set("Content-Type", "application/json")
	for _, version := range versions {
		req.Header.Add("Expense-Version", fmt.Sprint(version))
	}
	if token != "" {
		req.Header.Set("Authorization", "Bearer "+token)
	}
	res := httptest.NewRecorder()
	api.routes().ServeHTTP(res, req)
	assertResponse(t, res, status)
	return res
}

func assertResponse(t *testing.T, res *httptest.ResponseRecorder, status int) {
	t.Helper()
	if res.Code != status {
		t.Fatalf("status = %d, want %d; body = %s", res.Code, status, res.Body)
	}
	if status == 204 {
		if res.Body.Len() != 0 {
			t.Fatal("204 response must be empty")
		}
		return
	}
	if res.Header().Get("Content-Type") != "application/json" {
		t.Fatalf("expected JSON, got %q", res.Header().Get("Content-Type"))
	}
	if !json.Valid(res.Body.Bytes()) {
		t.Fatalf("expected one JSON response, got %s", res.Body)
	}
	if status >= 400 {
		var response struct{ Error string }
		if err := json.Unmarshal(res.Body.Bytes(), &response); err != nil || response.Error == "" {
			t.Fatalf("expected JSON error, got %s", res.Body)
		}
	}
}

func decode[T any](t *testing.T, res *httptest.ResponseRecorder) T {
	t.Helper()
	var value T
	if err := json.Unmarshal(res.Body.Bytes(), &value); err != nil {
		t.Fatal(err)
	}
	return value
}

func TestRequestValidation(t *testing.T) {
	api := &API{}
	for _, test := range []struct {
		name, body string
		handler    http.HandlerFunc
		status     int
	}{
		{"blank user", `{"name":" ","email":"a@example.com"}`, api.createUserHandler, 400},
		{"invalid email", `{"name":"Alice","email":"bad"}`, api.createUserHandler, 400},
		{"display email", `{"name":"Alice","email":"Alice <a@example.com>"}`, api.createUserHandler, 400},
		{"short password", `{"name":"Alice","email":"a@example.com","password":"short"}`, api.createUserHandler, 400},
		{"client ID", `{"id":1,"name":"Alice","email":"a@example.com"}`, api.createUserHandler, 400},
		{"client timestamp", `{"createdAt":"2026-01-01T00:00:00Z"}`, api.createUserHandler, 400},
		{"null", `null`, api.createUserHandler, 400},
		{"multiple values", `{} {}`, api.createUserHandler, 400},
		{"large body", fmt.Sprintf(`{"name":%q}`, strings.Repeat("a", 1<<20)), api.createUserHandler, 413},
		{"long name", fmt.Sprintf(`{"name":%q,"email":"a@example.com"}`, strings.Repeat("界", 101)), api.createUserHandler, 400},
		{"long email", fmt.Sprintf(`{"name":"A","email":%q}`, strings.Repeat("a", 250)+"@example.com"), api.createUserHandler, 400},
		{"blank group", `{"name":" "}`, api.createGroupHandler, 400},
		{"long group", fmt.Sprintf(`{"name":%q}`, strings.Repeat("a", 101)), api.createGroupHandler, 400},
		{"unsupported currency", `{"name":"Trip","currency":"XYZ"}`, api.createGroupHandler, 400},
		{"missing member", `{}`, api.addGroupMemberHandler, 400},
		{"overflow member", `{"userId":9223372036854775808}`, api.addGroupMemberHandler, 400},
		{"zero expense", `{"paidBy":1,"description":"Meal","amount":0,"splitType":"equal","participants":[{"userId":1}]}`, api.createExpenseHandler, 400},
		{"invalid settlement", `{"fromUserId":1,"toUserId":1,"amount":10}`, api.createSettlementHandler, 400},
	} {
		t.Run(test.name, func(t *testing.T) {
			req := httptest.NewRequest("POST", "/", strings.NewReader(test.body))
			req.Header.Set("Content-Type", "application/json")
			res := httptest.NewRecorder()
			test.handler(res, req)
			assertResponse(t, res, test.status)
		})
	}
	t.Run("unsupported media type", func(t *testing.T) {
		req := httptest.NewRequest("POST", "/", strings.NewReader(`{}`))
		req.Header.Set("Content-Type", "text/plain")
		res := httptest.NewRecorder()
		api.createUserHandler(res, req)
		assertResponse(t, res, 415)
	})
}

func TestIDsAndPagination(t *testing.T) {
	for _, id := range []string{"abc", "0", "-1", "1 OR 1=1", "9223372036854775808"} {
		t.Run(id, func(t *testing.T) {
			req := httptest.NewRequest("GET", "/", nil)
			req.SetPathValue("id", id)
			res := httptest.NewRecorder()
			(&API{}).getGroupMembersHandler(res, req)
			assertResponse(t, res, 400)
		})
	}
	for _, test := range []struct {
		query         string
		limit, offset int
		valid         bool
	}{
		{"", 20, 0, true}, {"?limit=100&offset=5", 100, 5, true},
		{"?limit=", 0, 0, false}, {"?limit=0", 0, 0, false}, {"?limit=101", 0, 0, false},
		{"?offset=-1", 0, 0, false}, {"?offset=abc", 0, 0, false},
	} {
		limit, offset, err := pagination(httptest.NewRequest("GET", "/"+test.query, nil))
		if (err == nil) != test.valid || (test.valid && (limit != test.limit || offset != test.offset)) {
			t.Errorf("pagination(%q) = %d,%d,%v", test.query, limit, offset, err)
		}
	}
}

func TestAuthenticationRequired(t *testing.T) {
	for _, path := range []string{"/api/transactions", "/api/me", "/api/users", "/api/groups", "/api/groups/1/members", "/api/groups/1/expenses", "/api/groups/1/balances", "/api/groups/1/settlements"} {
		request(t, &API{}, "", "GET", path, "", 401)
	}
	request(t, &API{}, "", "GET", "/api/missing", "", 404)
}

func TestRegistrationRoute(t *testing.T) {
	// Registration has one public endpoint. The former users alias must not
	// accept writes, while malformed input still reaches the canonical handler.
	request(t, &API{}, "", "POST", "/api/users", `{}`, http.StatusNotFound)
	request(t, &API{}, "", "POST", "/api/auth/register", `{}`, http.StatusBadRequest)
}

// Each scenario uses transaction-local temporary tables built from the real
// migrations. Rollback removes fixtures without requiring schema-creation rights.
func testAPI(t *testing.T) *API {
	t.Helper()
	dsn := os.Getenv("TEST_DATABASE_URL")
	if dsn == "" {
		t.Skip("set TEST_DATABASE_URL to run PostgreSQL integration tests")
	}
	db, err := gorm.Open(postgres.Open(dsn), &gorm.Config{TranslateError: true, Logger: logger.Default.LogMode(logger.Silent)})
	if err != nil {
		t.Fatal("could not connect to test database")
	}
	pool, err := db.DB()
	if err != nil {
		t.Fatal(err)
	}
	t.Cleanup(func() { pool.Close() })
	tx := db.Begin()
	if tx.Error != nil {
		t.Fatal(tx.Error)
	}
	t.Cleanup(func() { tx.Rollback() })
	if err := tx.Exec("CREATE TEMP TABLE schema_migrations (version TEXT PRIMARY KEY, applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP)").Error; err != nil {
		t.Fatal(err)
	}
	entries, err := os.ReadDir("../../internal/database/migrations")
	if err != nil {
		t.Fatal(err)
	}
	for _, entry := range entries {
		contents, err := os.ReadFile("../../internal/database/migrations/" + entry.Name())
		if err != nil {
			t.Fatal(err)
		}
		statement := strings.ReplaceAll(string(contents), "CREATE TABLE", "CREATE TEMP TABLE")
		statement = strings.ReplaceAll(strings.ReplaceAll(statement, "BEGIN;", ""), "COMMIT;", "")
		if err := tx.Exec(statement).Error; err != nil {
			t.Fatalf("migration %s: %v", entry.Name(), err)
		}
		if err := tx.Exec("INSERT INTO schema_migrations(version) VALUES (?)", entry.Name()).Error; err != nil {
			t.Fatal(err)
		}
	}
	if err := database.Migrate(context.Background(), tx); err != nil {
		t.Fatalf("migrations are not idempotent: %v", err)
	}
	return &API{db: tx}
}

func fixtureUser(t *testing.T, api *API, name string) (user.User, string) {
	t.Helper()
	person := user.User{Name: name, Email: strings.ToLower(name) + "@example.com"}
	if err := api.db.Create(&person).Error; err != nil {
		t.Fatal(err)
	}
	token, err := auth.Token()
	if err != nil {
		t.Fatal(err)
	}
	if err := api.db.Create(&auth.Session{TokenHash: auth.TokenHash(token), UserID: person.ID, ExpiresAt: time.Now().Add(time.Hour)}).Error; err != nil {
		t.Fatal(err)
	}
	return person, token
}

func fixtureGroup(t *testing.T, api *API, token string) group.Group {
	t.Helper()
	return decode[group.Group](t, request(t, api, token, "POST", "/api/groups", `{"name":"Trip","currency":"INR"}`, 201))
}

func addMember(t *testing.T, api *API, token string, gid, uid uint, status int) {
	t.Helper()
	request(t, api, token, "POST", fmt.Sprintf("/api/groups/%d/members", gid), fmt.Sprintf(`{"userId":%d}`, uid), status)
}

func TestAuthLifecycle(t *testing.T) {
	api := testAPI(t)
	body := `{"name":" Alice ","email":" Alice@Example.com ","password":"correct horse battery staple"}`
	res := request(t, api, "", "POST", "/api/auth/register", body, 201)
	person := decode[user.User](t, res)
	if person.Name != "Alice" || person.Email != "alice@example.com" || person.ID == 0 || person.CreatedAt.IsZero() {
		t.Fatalf("unexpected profile: %s", res.Body)
	}
	if strings.Contains(res.Body.String(), "password") {
		t.Fatal("password hash leaked")
	}
	var stored user.User
	if err := api.db.First(&stored, person.ID).Error; err != nil || stored.PasswordHash == "" || strings.Contains(stored.PasswordHash, "correct horse") {
		t.Fatal("password was not securely stored")
	}
	request(t, api, "", "POST", "/api/auth/register", body, 409)
	request(t, api, "", "POST", "/api/auth/login", `{"email":"alice@example.com","password":"incorrect password"}`, 401)
	request(t, api, "", "POST", "/api/auth/login", `{"email":"nobody@example.com","password":"incorrect password"}`, 401)
	login := decode[struct {
		Token     string
		ExpiresAt time.Time
	}](t, request(t, api, "", "POST", "/api/auth/login", `{"email":"ALICE@example.com","password":"correct horse battery staple"}`, 200))
	if len(login.Token) != 43 || !login.ExpiresAt.After(time.Now()) {
		t.Fatal("invalid session")
	}
	var session auth.Session
	if err := api.db.First(&session, "token_hash = ?", auth.TokenHash(login.Token)).Error; err != nil || session.TokenHash == login.Token {
		t.Fatal("session token not hashed")
	}
	request(t, api, login.Token, "GET", "/api/me", "", 200)
	request(t, api, login.Token, "POST", "/api/auth/logout", "", 204)
	request(t, api, login.Token, "GET", "/api/me", "", 401)
	_, expired := fixtureUser(t, api, "Expired")
	api.db.Model(&auth.Session{}).Where("token_hash = ?", auth.TokenHash(expired)).Update("expires_at", time.Now().Add(-time.Hour))
	request(t, api, expired, "GET", "/api/me", "", 401)
}

func TestGroupsAndAuthorization(t *testing.T) {
	api := testAPI(t)
	owner, token := fixtureUser(t, api, "Owner")
	member, memberToken := fixtureUser(t, api, "Member")
	outsider, outsiderToken := fixtureUser(t, api, "Outsider")
	g := fixtureGroup(t, api, token)
	path := fmt.Sprintf("/api/groups/%d", g.ID)
	if g.OwnerID != owner.ID || g.Currency != "INR" {
		t.Fatal("owner or currency missing")
	}
	ownMembers := decode[[]group.GroupMember](t, request(t, api, token, "GET", path+"/members", "", 200))
	if len(ownMembers) != 1 || ownMembers[0].UserID != owner.ID {
		t.Fatal("owner must join atomically")
	}
	request(t, api, outsiderToken, "GET", path, "", 403)
	request(t, api, outsiderToken, "GET", path+"/members", "", 403)
	request(t, api, token, "GET", "/api/groups/9223372036854775807/members", "", 404)
	for _, id := range []string{"abc", "0", "-1", "9223372036854775808"} {
		request(t, api, token, "GET", "/api/groups/"+id+"/members", "", 400)
	}
	addMember(t, api, token, g.ID, member.ID, 201)
	addMember(t, api, token, g.ID, member.ID, 409)
	addMember(t, api, memberToken, g.ID, outsider.ID, 403)
	addMember(t, api, token, g.ID, 999999, 404)
	addMember(t, api, token, 999999, member.ID, 404)
	request(t, api, memberToken, "GET", path, "", 200)
	members := decode[[]group.GroupMember](t, request(t, api, token, "GET", path+"/members?limit=1&offset=1", "", 200))
	if len(members) != 1 || members[0].UserID != member.ID {
		t.Fatal("membership ordering/pagination incorrect")
	}
	other := fixtureGroup(t, api, outsiderToken)
	addMember(t, api, outsiderToken, other.ID, member.ID, 201)
	listed := decode[[]group.Group](t, request(t, api, memberToken, "GET", "/api/groups", "", 200))
	if len(listed) != 2 {
		t.Fatal("member should see only their groups")
	}
	request(t, api, memberToken, "PATCH", path, `{"name":"Renamed"}`, 403)
	request(t, api, token, "PATCH", path, `{"name":"Renamed"}`, 200)
	request(t, api, token, "DELETE", fmt.Sprintf("%s/members/%d", path, owner.ID), "", 409)
	request(t, api, memberToken, "DELETE", fmt.Sprintf("%s/members/%d", path, member.ID), "", 204)
	request(t, api, memberToken, "GET", path, "", 403)
	request(t, api, token, "DELETE", path, "", 204)
	request(t, api, token, "GET", path, "", 404)
}

func TestExpenseToSettlement(t *testing.T) {
	api := testAPI(t)
	alice, aliceToken := fixtureUser(t, api, "Alice")
	bob, bobToken := fixtureUser(t, api, "Bob")
	outsider, outsiderToken := fixtureUser(t, api, "Outsider")
	g := fixtureGroup(t, api, aliceToken)
	addMember(t, api, aliceToken, g.ID, bob.ID, 201)
	path := fmt.Sprintf("/api/groups/%d", g.ID)
	makeBody := func(amount int64, uid uint) string {
		return fmt.Sprintf(`{"description":"Dinner","paidBy":%d,"amount":%d,"splitType":"equal","participants":[{"userId":%d},{"userId":%d}]}`, alice.ID, amount, alice.ID, uid)
	}
	request(t, api, outsiderToken, "GET", path+"/balances", "", 403)
	request(t, api, outsiderToken, "GET", path+"/expenses", "", 403)
	request(t, api, aliceToken, "POST", path+"/expenses", makeBody(100, outsider.ID), 400)
	list := decode[[]expense.Expense](t, request(t, api, aliceToken, "GET", path+"/expenses", "", 200))
	if len(list) != 0 {
		t.Fatal("invalid expense was partially committed")
	}
	created := decode[expense.Expense](t, request(t, api, aliceToken, "POST", path+"/expenses", makeBody(101, bob.ID), 201))
	if len(created.Shares) != 2 || created.Shares[0].Amount != 51 || created.Shares[1].Amount != 50 {
		t.Fatalf("incorrect rounding: %+v", created)
	}
	detail := fmt.Sprintf("%s/expenses/%d", path, created.ID)
	request(t, api, bobToken, "PUT", detail, makeBody(200, bob.ID), 403)
	updated := decode[expense.Expense](t, request(t, api, aliceToken, "PUT", detail, makeBody(200, bob.ID), 200, created.Version))
	getBalances := func() []expense.Balance {
		t.Helper()
		response := decode[struct {
			Currency          string
			Balances          []expense.Balance
			SuggestedPayments []expense.Payment
		}](t, request(t, api, aliceToken, "GET", path+"/balances", "", 200))
		if response.Currency != "INR" {
			t.Fatal("currency missing")
		}
		return response.Balances
	}
	balances := getBalances()
	if len(balances) != 2 || balances[0].Net != 100 || balances[1].Net != -100 {
		t.Fatalf("incorrect balances: %+v", balances)
	}
	payment := func(amount int64) string {
		return fmt.Sprintf(`{"fromUserId":%d,"toUserId":%d,"amount":%d}`, bob.ID, alice.ID, amount)
	}
	request(t, api, bobToken, "POST", path+"/settlements", payment(101), 409)
	settled := decode[expense.Settlement](t, request(t, api, bobToken, "POST", path+"/settlements", payment(40), 201))
	balances = getBalances()
	if balances[0].Net != 60 || balances[1].Net != -60 {
		t.Fatal("partial settlement did not update balances")
	}
	request(t, api, aliceToken, "DELETE", detail, "", 409, updated.Version)
	request(t, api, aliceToken, "PUT", detail, makeBody(300, bob.ID), 409, updated.Version)
	request(t, api, bobToken, "POST", path+"/settlements", payment(60), 201)
	request(t, api, bobToken, "POST", path+"/settlements", payment(1), 409)
	request(t, api, bobToken, "DELETE", fmt.Sprintf("%s/settlements/%d", path, settled.ID), "", 409)
	balances = getBalances()
	if balances[0].Net != 0 || balances[1].Net != 0 {
		t.Fatal("fully settled balances must be zero")
	}
	request(t, api, aliceToken, "DELETE", fmt.Sprintf("%s/members/%d", path, bob.ID), "", 409)
	request(t, api, aliceToken, "DELETE", path, "", 409)
	request(t, api, bobToken, "GET", detail, "", 200)
	history := decode[[]expense.Settlement](t, request(t, api, bobToken, "GET", path+"/settlements", "", 200))
	if len(history) != 2 {
		t.Fatal("settlement history missing")
	}
	request(t, api, aliceToken, "DELETE", fmt.Sprintf("%s/settlements/%d", path, history[0].ID), "", 204)
	balances = getBalances()
	if balances[0].Net != 60 || balances[1].Net != -60 {
		t.Fatal("undo did not restore balances")
	}
}

func TestExpenseDeletionAndIsolation(t *testing.T) {
	api := testAPI(t)
	alice, token := fixtureUser(t, api, "Alice")
	_, otherToken := fixtureUser(t, api, "Other")
	g := fixtureGroup(t, api, token)
	other := fixtureGroup(t, api, otherToken)
	path := fmt.Sprintf("/api/groups/%d", g.ID)
	body := fmt.Sprintf(`{"description":"Solo","paidBy":%d,"amount":123,"splitType":"exact","participants":[{"userId":%d,"amount":123}]}`, alice.ID, alice.ID)
	created := decode[expense.Expense](t, request(t, api, token, "POST", path+"/expenses", body, 201))
	request(t, api, otherToken, "GET", fmt.Sprintf("/api/groups/%d/expenses/%d", other.ID, created.ID), "", 404)
	request(t, api, token, "DELETE", fmt.Sprintf("%s/expenses/%d", path, created.ID), "", 204, created.Version)
	var count int64
	if err := api.db.Model(&expense.Share{}).Where("expense_id = ?", created.ID).Count(&count).Error; err != nil || count != 0 {
		t.Fatal("expense shares were not deleted")
	}
	empty := decode[[]expense.Expense](t, request(t, api, token, "GET", path+"/expenses", "", 200))
	if len(empty) != 0 {
		t.Fatal("deleted expense still listed")
	}
}

func TestStaleExpenseMutations(t *testing.T) {
	api := testAPI(t)
	_, ownerToken := fixtureUser(t, api, "Owner")
	creator, creatorToken := fixtureUser(t, api, "Creator")
	g := fixtureGroup(t, api, ownerToken)
	addMember(t, api, ownerToken, g.ID, creator.ID, 201)
	path := fmt.Sprintf("/api/groups/%d/expenses", g.ID)
	body := func(amount int) string {
		return fmt.Sprintf(`{"description":"Dinner","paidBy":%d,"amount":%d,"splitType":"equal","participants":[{"userId":%d}]}`, creator.ID, amount, creator.ID)
	}
	created := decode[expense.Expense](t, request(t, api, creatorToken, "POST", path, body(100), 201))
	detail := fmt.Sprintf("%s/%d", path, created.ID)
	snapshot := decode[expense.Expense](t, request(t, api, ownerToken, "GET", detail, "", 200))
	if created.Version != 1 || snapshot.Version != created.Version {
		t.Fatalf("expected both editors to start at version 1: created=%d fetched=%d", created.Version, snapshot.Version)
	}
	request(t, api, ownerToken, "PUT", detail, body(200), 400)
	request(t, api, ownerToken, "DELETE", detail, "", 400, 0)
	request(t, api, ownerToken, "DELETE", detail, "", 400, 1, 1)
	updated := decode[expense.Expense](t, request(t, api, creatorToken, "PUT", detail, body(200), 200, created.Version))
	if updated.Version != snapshot.Version+1 {
		t.Fatalf("expected next version, got %d", updated.Version)
	}
	for _, method := range []string{"PUT", "DELETE"} {
		res := request(t, api, ownerToken, method, detail, body(300), 409, snapshot.Version)
		if code := decode[struct{ Code string }](t, res).Code; code != "expense_version_conflict" {
			t.Fatalf("%s conflict code = %q", method, code)
		}
	}
	latest := decode[expense.Expense](t, request(t, api, ownerToken, "GET", detail, "", 200))
	if latest.Version != updated.Version || latest.Amount != 200 || len(latest.Shares) != 1 || latest.Shares[0].Amount != 200 {
		t.Fatalf("stale request modified the expense or its shares: %+v", latest)
	}
	request(t, api, ownerToken, "DELETE", detail, "", 204, latest.Version)
	request(t, api, creatorToken, "PUT", detail, body(300), 404, latest.Version)
}

func TestExpenseRollback(t *testing.T) {
	api := testAPI(t)
	alice, token := fixtureUser(t, api, "Alice")
	bob, _ := fixtureUser(t, api, "Bob")
	g := fixtureGroup(t, api, token)
	addMember(t, api, token, g.ID, bob.ID, 201)
	// Force the second insert (shares) to fail after the expense row is inserted.
	if err := api.db.Exec("ALTER TABLE expense_shares ADD CONSTRAINT test_share_failure CHECK (amount <> 51)").Error; err != nil {
		t.Fatal(err)
	}
	body := fmt.Sprintf(`{"description":"Meal","paidBy":%d,"amount":101,"splitType":"equal","participants":[{"userId":%d},{"userId":%d}]}`, alice.ID, alice.ID, bob.ID)
	request(t, api, token, "POST", fmt.Sprintf("/api/groups/%d/expenses", g.ID), body, 500)
	var count int64
	if err := api.db.Model(&expense.Expense{}).Count(&count).Error; err != nil || count != 0 {
		t.Fatalf("expense was not rolled back: count=%d, error=%v", count, err)
	}
}

func TestProfileDirectoryPagination(t *testing.T) {
	api := testAPI(t)
	first, token := fixtureUser(t, api, "First")
	for i := range 21 {
		fixtureUser(t, api, fmt.Sprintf("User%d", i))
	}
	res := request(t, api, token, "GET", "/api/users", "", 200)
	people := decode[[]user.User](t, res)
	if len(people) != 20 || people[0].ID != first.ID || strings.Contains(res.Body.String(), "password") {
		t.Fatal("invalid default profile page")
	}
	people = decode[[]user.User](t, request(t, api, token, "GET", "/api/users?limit=2&offset=20", "", 200))
	if len(people) != 2 || people[0].ID >= people[1].ID {
		t.Fatal("invalid profile pagination")
	}
	request(t, api, token, "GET", "/api/users/999999", "", 404)
}
