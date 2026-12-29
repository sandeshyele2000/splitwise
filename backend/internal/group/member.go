package group

import (
	"split-wise/internal/user"
	"time"
)

type GroupMember struct {
	User     user.User `json:"-"`
	GroupID  uint      `json:"groupId"  gorm:"primaryKey"`
	UserID   uint      `json:"userId"   gorm:"primaryKey"`
	JoinedAt time.Time `json:"joinedAt"`
}

func (GroupMember) TableName() string {
	return "group_members"
}
