package group

import "time"

type Group struct {
	OwnerID   uint      `json:"ownerId"`
	Currency  string    `json:"currency"`
	ID        uint      `gorm:"primaryKey" json:"id"`
	Name      string    `gorm:"size:100; not null" json:"name"`
	CreatedAt time.Time `json:"createdAt"`
}
