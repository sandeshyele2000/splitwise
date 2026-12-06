package expense

import (
	"errors"
	"slices"
	"sort"
)

// Split assigns rounding remainders deterministically, preserving the exact total.
func Split(amount int64, kind string, participants []Participant) ([]Share, error) {
	if amount <= 0 || amount > MaxAmount {
		return nil, errors.New("amount must be between 1 and 1000000000000 minor units")
	}
	if len(participants) == 0 || len(participants) > 100 {
		return nil, errors.New("provide between 1 and 100 participants")
	}
	participants = slices.Clone(participants)
	sort.Slice(participants, func(i, j int) bool { return participants[i].UserID < participants[j].UserID })
	shares := make([]Share, len(participants))
	var total int64
	for i, p := range participants {
		if p.UserID == 0 || uint64(p.UserID) > 1<<63-1 || (i > 0 && participants[i-1].UserID == p.UserID) {
			return nil, errors.New("participants must have unique positive user IDs")
		}
		if p.Amount < 0 || p.Amount > MaxAmount || p.BasisPoints < 0 || p.BasisPoints > 10000 {
			return nil, errors.New("invalid participant amount or basis points")
		}
		shares[i].UserID = p.UserID
		switch kind {
		case "equal":
			if p.Amount != 0 || p.BasisPoints != 0 {
				return nil, errors.New("equal splits accept only userId")
			}
			shares[i].Amount = amount / int64(len(participants))
			if int64(i) < amount%int64(len(participants)) {
				shares[i].Amount++
			}
		case "exact":
			if p.BasisPoints != 0 {
				return nil, errors.New("exact splits do not accept basisPoints")
			}
			shares[i].Amount = p.Amount
			total += p.Amount
		case "percentage":
			if p.Amount != 0 {
				return nil, errors.New("percentage splits do not accept amount")
			}
			shares[i].Amount = amount * p.BasisPoints / 10000
			total += p.BasisPoints
		default:
			return nil, errors.New("splitType must be equal, exact, or percentage")
		}
	}
	if kind == "exact" && total != amount {
		return nil, errors.New("shares must sum to amount")
	}
	if kind == "percentage" {
		if total != 10000 {
			return nil, errors.New("basisPoints must sum to 10000")
		}
		var allocated int64
		order := make([]int, len(shares))
		for i, s := range shares {
			allocated += s.Amount
			order[i] = i
		}
		sort.SliceStable(order, func(i, j int) bool {
			return amount*participants[order[i]].BasisPoints%10000 > amount*participants[order[j]].BasisPoints%10000
		})
		for i := int64(0); i < amount-allocated; i++ {
			shares[order[i]].Amount++
		}
	}
	return shares, nil
}
