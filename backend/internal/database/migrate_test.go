package database

import (
	"context"
	"crypto/rand"
	"os"
	"strings"
	"testing"

	"gorm.io/driver/postgres"
	"gorm.io/gorm"
	"gorm.io/gorm/logger"
)

func TestMigrations(t *testing.T) {
	dsn := os.Getenv("TEST_MIGRATION_DATABASE_URL")
	if dsn == "" {
		t.Skip("set TEST_MIGRATION_DATABASE_URL with CREATE SCHEMA rights")
	}
	for _, scenario := range []string{"fresh", "upgrade"} {
		t.Run(scenario, func(t *testing.T) {
			db, err := gorm.Open(postgres.Open(dsn), &gorm.Config{Logger: logger.Default.LogMode(logger.Silent)})
			if err != nil {
				t.Fatal("connect to migration test database")
			}
			pool, err := db.DB()
			if err != nil {
				t.Fatal(err)
			}
			defer pool.Close()
			tx := db.Begin()
			if tx.Error != nil {
				t.Fatal(tx.Error)
			}
			defer tx.Rollback()
			schema := "migration_test_" + strings.ToLower(rand.Text())
			if err := tx.Exec("CREATE SCHEMA " + schema).Error; err != nil {
				t.Fatal(err)
			}
			if err := tx.Exec("SET LOCAL search_path TO " + schema).Error; err != nil {
				t.Fatal(err)
			}
			if scenario == "upgrade" {
				// Upgrade a pre-analytics database containing an expense near a UTC date
				// boundary. Backfill must not depend on the connection's timezone.
				if err := tx.Exec(("CREATE TABLE schema_migrations (version TEXT PRIMARY KEY, " +
					"applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP)")).Error; err != nil {
					t.Fatal(err)
				}
				for _, name := range []string{"001_initial.sql", "002_ledger.sql", "003_expense_version.sql"} {
					contents, err := migrations.ReadFile("migrations/" + name)
					if err != nil {
						t.Fatal(err)
					}
					if err := tx.Exec(string(contents)).Error; err != nil {
						t.Fatal(err)
					}
					if err := tx.Exec("INSERT INTO schema_migrations(version) VALUES (?)", name).Error; err != nil {
						t.Fatal(err)
					}
				}
				if err := tx.Exec((`SET LOCAL TIME ZONE 'Pacific/Honolulu';
        INSERT INTO ` +
					`users(id, name, email) VALUES (1, 'Example', 'user@example.com'),` +
					` (2, 'Member', 'member@example.com');
        INSERT INTO ` +
					`groups(id, name, owner_id) VALUES (1, 'Example', 1);
        ` +
					`INSERT INTO group_members(group_id, user_id) VALUES (1, 1), (1, ` +
					`2);
        INSERT INTO expenses(group_id, paid_by, created_by, ` +
					`description, amount, split_type, created_at)
        VALUES (1, ` +
					`1, 1, 'Historical expense', 100, 'equal', '2024-03-01 ` +
					`00:30:00+05:30');
        INSERT INTO expense_shares(expense_id, ` +
					`user_id, amount) VALUES (1, 1, 50), (1, 2, 50);`)).Error; err != nil {
					t.Fatal(err)
				}
			}
			for range 2 {
				if err := Migrate(context.Background(), tx); err != nil {
					t.Fatal(err)
				}
			}
			entries, err := migrations.ReadDir("migrations")
			if err != nil {
				t.Fatal(err)
			}
			var count int64
			if err := tx.Table("schema_migrations").Count(&count).Error; err != nil || count != int64(len(entries)) {
				t.Fatalf("expected %d recorded migrations, got %d: %v", len(entries), count, err)
			}
			if scenario == "upgrade" {
				var backfill struct{ ExpenseDate, Category string }
				if err := tx.Raw("SELECT expense_date::text, category FROM expenses").Scan(&backfill).
					Error; err != nil {
					t.Fatal(err)
				}
				if backfill.ExpenseDate != "2024-02-29" || backfill.Category != "other" {
					t.Fatalf("incorrect historical backfill: %+v", backfill)
				}
				var baseline []struct {
					UserID  uint
					Net     string
					AtStart bool
				}
				if err := tx.Raw(`
SELECT b.user_id,b.delta::text AS net,e.recorded_at=g.history_started_at AS at_start
                    FROM ledger_events e JOIN ledger_event_balances b ON b.event_id=e.id JOIN
        groups g ON g.id=e.group_id
                    WHERE e.kind='baseline' ORDER BY b.user_id
`).Scan(&baseline).Error; err != nil {
					t.Fatal(err)
				}
				if len(baseline) != 2 || baseline[0].Net != "50" || baseline[1].Net != "-50" || !baseline[0].AtStart ||
					!baseline[1].AtStart {
					t.Fatalf("incorrect migration baseline: %+v", baseline)
				}
			}
			for _, table := range []string{"users", "groups", "group_members", "sessions", "expenses",
				"expense_shares", "settlements", "budgets", "ledger_events", "ledger_event_balances",
				"expense_creation_receipts"} {
				if !tx.Migrator().HasTable(table) {
					t.Errorf("missing migrated table %s", table)
				}
			}
		})
	}
}
