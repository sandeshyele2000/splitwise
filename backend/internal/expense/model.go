package expense

import "time"

const MaxAmount int64 = 1_000_000_000_000

type Expense struct {
	CategoryDetail string    `json:"categoryDetail"`
	Notes          string    `json:"notes"`
	Photos         []string  `json:"photos,omitempty" gorm:"serializer:json;type:jsonb"`
	ID             uint      `json:"id"`
	GroupID        uint      `json:"groupId"`
	PaidBy         uint      `json:"paidBy"`
	CreatedBy      uint      `json:"createdBy"`
	Description    string    `json:"description"`
	Amount         int64     `json:"amount"`
	SplitType      string    `json:"splitType"`
	ExpenseDate    Date      `json:"expenseDate" gorm:"type:date"`
	Category       Category  `json:"category"`
	Version        int64     `json:"version"     gorm:"default:1"`
	CreatedAt      time.Time `json:"createdAt"`
	Shares         []Share   `json:"shares"      gorm:"foreignKey:ExpenseID"`
}

type Share struct {
	ExpenseID uint  `gorm:"primaryKey" json:"expenseId"`
	UserID    uint  `gorm:"primaryKey" json:"userId"`
	Amount    int64 `                  json:"amount"`
}

func (Share) TableName() string { return "expense_shares" }

type Settlement struct {
	ID         uint      `json:"id"`
	GroupID    uint      `json:"groupId"`
	FromUserID uint      `json:"fromUserId"`
	ToUserID   uint      `json:"toUserId"`
	Amount     int64     `json:"amount"`
	CreatedBy  uint      `json:"createdBy"`
	CreatedAt  time.Time `json:"createdAt"`
}

type Participant struct {
	UserID      uint  `json:"userId"`
	Amount      int64 `json:"amount,omitempty"`
	BasisPoints int64 `json:"basisPoints,omitempty"`
}
