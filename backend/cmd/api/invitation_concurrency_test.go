package main

import (
	"context"
	"crypto/rand"
	"fmt"
	"github.com/jackc/pgx/v5"
	"github.com/jackc/pgx/v5/stdlib"
	"gorm.io/driver/postgres"
	"gorm.io/gorm"
	"gorm.io/gorm/logger"
	"net/http/httptest"
	"os"
	"split-wise/internal/database"
	"split-wise/internal/group"
	"split-wise/internal/invitation"
	"strings"
	"sync"
	"testing"
)

func TestConcurrentInvitationAcceptance(t *testing.T) {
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
	schema := "invitation_test_" + strings.ToLower(rand.Text())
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

	_, ownerSession := fixtureUser(t, api, "Owner")
	g := fixtureGroup(t, api, ownerSession)
	for i := 0; i < 98; i++ {
		person, _ := fixtureUser(t, api, fmt.Sprintf("Existing%d", i))
		addMember(t, api, ownerSession, g.ID, person.ID, 201)
	}
	_, first := fixtureUser(t, api, "First")
	_, second := fixtureUser(t, api, "Second")
	token := issueInvite(t, api, ownerSession, fmt.Sprintf("/api/groups/%d/invite", g.ID))
	sessions := []string{first, second}
	responses := make([]*httptest.ResponseRecorder, 2)
	var wg sync.WaitGroup
	start := make(chan struct{})
	for i, session := range sessions {
		wg.Go(func() {
			<-start
			responses[i] = keyedExpenseRequest(api, session, "/api/invites/accept", tokenBody(token), "")
		})
	}
	close(start)
	wg.Wait()
	var success, full int
	for _, response := range responses {
		switch response.Code {
		case 200:
			success++
		case 409:
			full++
		default:
			t.Fatalf("unexpected acceptance response %d", response.Code)
		}
	}
	if success != 1 || full != 1 {
		t.Fatal("concurrent joins exceeded the member cap")
	}
	var count int64
	api.db.Model(&group.GroupMember{}).Where("group_id = ?", g.ID).Count(&count)
	if count != 100 {
		t.Fatal("incorrect member count", count)
	}
	friendToken := issueInvite(t, api, ownerSession, "/api/me/friend-invite")
	const attempts = 6
	results := make([]*httptest.ResponseRecorder, attempts)
	for i := range attempts {
		wg.Go(func() {
			results[i] = keyedExpenseRequest(api, first, "/api/invites/accept", tokenBody(friendToken), "")
		})
	}
	wg.Wait()
	for _, response := range results {
		if response.Code != 200 {
			t.Fatal("friend retry failed", response.Code)
		}
	}
	api.db.Model(&invitation.Friendship{}).Count(&count)
	if count != 1 {
		t.Fatal("duplicate friendships", count)
	}
}
