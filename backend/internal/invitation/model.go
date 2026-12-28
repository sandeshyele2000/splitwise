package invitation

import "time"

type Invitation struct {
	ID        uint       `json:"-"`
	OwnerID   uint       `json:"-"`
	GroupID   *uint      `json:"groupId,omitempty"`
	Kind      string     `json:"kind"`
	TokenHash string     `json:"-"`
	ExpiresAt time.Time  `json:"expiresAt"`
	RevokedAt *time.Time `json:"-"`
	CreatedAt time.Time  `json:"-"`
}

type Friendship struct {
	UserLow   uint `gorm:"primaryKey"`
	UserHigh  uint `gorm:"primaryKey"`
	CreatedAt time.Time
}
