package main

import (
	"crypto/sha256"
	"encoding/hex"
	"net/http"
)

// Receipt lookup and insertion run under withGroup's row lock and in the same
// transaction as the expense, shares and ledger. No in-memory lock is needed.
type expenseCreationReceipt struct {
	GroupID     uint   `gorm:"primaryKey"`
	UserID      uint   `gorm:"primaryKey"`
	Key         string `gorm:"primaryKey"`
	RequestHash string
	Response    string
}

func (expenseCreationReceipt) TableName() string { return "expense_creation_receipts" }

func expenseIdempotencyKey(req *http.Request) (string, error) {
	values := req.Header.Values("Idempotency-Key")
	if len(values) == 0 {
		return "", nil
	}
	if len(values) != 1 || len(values[0]) == 0 || len(values[0]) > 128 {
		return "", problem(http.StatusBadRequest, ("Provide one Idempotency-Key containing 1 to 128 letters, digits, " +
			"hyphens or underscores"))
	}
	for _, c := range values[0] {
		if !(c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '-' || c == '_') {
			return "", problem(http.StatusBadRequest, ("Idempotency-Key may contain only letters, digits, hyphens or " +
				"underscores"))
		}
	}
	return values[0], nil
}

func expenseRequestHash(body []byte) string {
	sum := sha256.Sum256(body)
	return hex.EncodeToString(sum[:])
}
