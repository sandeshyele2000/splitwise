package group

import "time"

type GroupMember struct {
	GroupID  uint      `gorm:"primaryKey" json:"groupId"`
	UserID   uint      `gorm:"primaryKey" json:"userId"`
	JoinedAt time.Time `json:"joinedAt"`
}

func (GroupMember) TableName() string {
	return "group_members"
}
