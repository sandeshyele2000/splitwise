package user

import "time"

type User struct {
	PasswordHash string    `json:"-"`
	ID           uint      `gorm:"primaryKey" json:"id"`
	Name         string    `gorm:"size:100;not null" json:"name"`
	Email        string    `gorm:"size:255;not null;uniqueIndex" json:"email"`
	CreatedAt    time.Time `json:"createdAt"`
}
