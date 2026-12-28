package group

import (
	"split-wise/internal/user"
	"time"
)

type GroupMember struct {
	User     user.User `json:"-"`
	GroupID  uint      `gorm:"primaryKey" json:"groupId"`
	UserID   uint      `gorm:"primaryKey" json:"userId"`
	JoinedAt time.Time `json:"joinedAt"`
}

func (GroupMember) TableName() string {
	return "group_members"
}
