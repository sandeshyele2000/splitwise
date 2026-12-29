package user

import (
	"time"

	"split-wise/internal/avatar"
)

type User struct {
	Avatar        *avatar.Config `gorm:"serializer:json;type:jsonb"    json:"avatar,omitempty"`
	AvatarVersion int64          `                                     json:"avatarVersion"`
	PasswordHash  string         `                                     json:"-"`
	ID            uint           `gorm:"primaryKey"                    json:"id"`
	Name          string         `gorm:"size:100;not null"             json:"name"`
	Email         string         `gorm:"size:255;not null;uniqueIndex" json:"email"`
	CreatedAt     time.Time      `                                     json:"createdAt"`
}
