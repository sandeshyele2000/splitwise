package group

import "time"

type Group struct {
	OwnerID   uint      `json:"ownerId"`
	Currency  string    `json:"currency"`
	ID        uint      `json:"id"        gorm:"primaryKey"`
	Name      string    `json:"name"      gorm:"size:100; not null"`
	CreatedAt time.Time `json:"createdAt"`
}
