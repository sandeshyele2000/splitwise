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
	for range 2 {
		if err := Migrate(context.Background(), tx); err != nil {
			t.Fatal(err)
		}
	}
	var count int64
	if err := tx.Table("schema_migrations").Count(&count).Error; err != nil || count != 3 {
		t.Fatalf("expected three recorded migrations, got %d: %v", count, err)
	}
	for _, table := range []string{"users", "groups", "group_members", "sessions", "expenses", "expense_shares", "settlements"} {
		if !tx.Migrator().HasTable(table) {
			t.Errorf("missing migrated table %s", table)
		}
	}
}
