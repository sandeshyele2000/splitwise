package database

import (
	"context"
	"embed"
	"fmt"

	"gorm.io/gorm"
)

//go:embed migrations/*.sql
var migrations embed.FS

// Migrate applies forward-only migrations atomically, serialized across processes.
func Migrate(ctx context.Context, db *gorm.DB) error {
	return db.WithContext(ctx).Transaction(func(tx *gorm.DB) error {
		if err := tx.Exec("SELECT pg_advisory_xact_lock(832947102)").Error; err != nil {
			return err
		}
		if err := tx.Exec(("CREATE TABLE IF NOT EXISTS schema_migrations (version TEXT " +
			"PRIMARY KEY, applied_at TIMESTAMPTZ NOT NULL DEFAULT " +
			"CURRENT_TIMESTAMP)")).Error; err != nil {
			return err
		}
		entries, err := migrations.ReadDir("migrations")
		if err != nil {
			return err
		}
		for _, entry := range entries {
			var count int64
			if err := tx.Table("schema_migrations").Where("version = ?", entry.Name()).Count(&count).Error; err != nil {
				return err
			}
			if count > 0 {
				continue
			}
			sql, err := migrations.ReadFile("migrations/" + entry.Name())
			if err != nil {
				return err
			}
			if err := tx.Exec(string(sql)).Error; err != nil {
				return fmt.Errorf("migration %s: %w", entry.Name(), err)
			}
			if err := tx.Exec("INSERT INTO schema_migrations(version) VALUES (?)", entry.Name()).Error; err != nil {
				return err
			}
		}
		return nil
	})
}
