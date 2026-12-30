package main

import (
	"slices"

	"split-wise/internal/expense"

	"gorm.io/gorm"
)

type ledgerEvent struct {
	ID       uint
	GroupID  uint
	ActorID  uint
	Kind     string
	RecordID uint
}

type ledgerDelta struct {
	EventID uint
	UserID  uint
	Delta   int64
}

// Events and their balance deltas commit in the same transaction as the ledger
// mutation. Edits reverse the old allocation and apply the replacement.
func appendLedgerEvent(tx *gorm.DB, groupID, actorID, recordID uint, kind string, deltas map[uint]int64) error {
	event := ledgerEvent{GroupID: groupID, ActorID: actorID, RecordID: recordID, Kind: kind}
	if err := tx.Table("ledger_events").Create(&event).Error; err != nil {
		return err
	}
	ids := make([]uint, 0, len(deltas))
	for id := range deltas {
		ids = append(ids, id)
	}
	slices.Sort(ids)
	entries := make([]ledgerDelta, 0, len(ids))
	for _, id := range ids {
		if deltas[id] != 0 {
			entries = append(entries, ledgerDelta{EventID: event.ID, UserID: id, Delta: deltas[id]})
		}
	}
	if len(entries) > 0 {
		if err := tx.Table("ledger_event_balances").Create(&entries).Error; err != nil {
			return err
		}
	}
	if err := trackSettlementAchievements(tx, event); err != nil {
		return err
	}
	return updateSettlementCheckpoint(tx, event)
}

func expenseDeltas(deltas map[uint]int64, record expense.Expense, sign int64) {
	deltas[record.PaidBy] += sign * record.Amount
	for _, share := range record.Shares {
		deltas[share.UserID] -= sign * share.Amount
	}
}
