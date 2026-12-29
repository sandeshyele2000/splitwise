package progression

import (
	"gorm.io/gorm"
	"gorm.io/gorm/clause"
)

type Event struct {
	UserID   uint
	Kind     string `gorm:"primaryKey"`
	SourceID uint   `gorm:"primaryKey"`
	Revoked  bool
}

func (Event) TableName() string { return "progression_events" }

// Grant runs in the ledger transaction; source uniqueness makes retries harmless.
func Grant(tx *gorm.DB, userID, sourceID uint, kind string) error {
	return tx.Clauses(clause.OnConflict{DoNothing: true}).
		Create(&Event{UserID: userID, SourceID: sourceID, Kind: kind}).
		Error
}
func Revoke(tx *gorm.DB, sourceID uint, kind string) error {
	return tx.Model(&Event{}).Where("kind = ? AND source_id = ?", kind, sourceID).Update("revoked", true).Error
}

type Achievement struct {
	ID       string `json:"id"`
	XP       int    `json:"xp"`
	Unlocked bool   `json:"unlocked"`
}
type Summary struct {
	XP           int           `json:"xp"`
	Level        int           `json:"level"`
	NextLevelXP  *int          `json:"nextLevelXp"`
	Achievements []Achievement `json:"achievements"`
}

func Read(tx *gorm.DB, userID uint) (Summary, error) {
	var kinds []string
	err := tx.Model(&Event{}).Where("user_id = ? AND revoked = FALSE", userID).Distinct().Pluck("kind", &kinds).Error
	result := Summary{
		Level:        1,
		Achievements: []Achievement{{ID: "first_expense", XP: 20}, {ID: "first_settlement", XP: 30}},
	}
	for i := range result.Achievements {
		kind := []string{"expense", "settlement"}[i]
		for _, found := range kinds {
			if found == kind {
				result.Achievements[i].Unlocked = true
				result.XP += result.Achievements[i].XP
			}
		}
	}
	next := 20
	if result.XP >= 20 {
		result.Level = 2
		next = 50
	}
	if result.XP >= 50 {
		result.Level = 3
	} else {
		result.NextLevelXP = &next
	}
	return result, err
}
