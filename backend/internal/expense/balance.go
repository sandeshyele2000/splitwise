package expense

type Balance struct {
	UserID          uint  `json:"userId"`
	Paid            int64 `json:"paid"`
	Owed            int64 `json:"owed"`
	SettledPaid     int64 `json:"settledPaid"`
	SettledReceived int64 `json:"settledReceived"`
	Net             int64 `json:"net"`
}

type Payment struct {
	FromUserID uint  `json:"fromUserId"`
	ToUserID   uint  `json:"toUserId"`
	Amount     int64 `json:"amount"`
}

// Suggestions constructs a valid greedy payment plan. Use OptimizeSuggestions
// for certified minimum-transfer plans and explicit fallback metadata.
func Suggestions(balances []Balance) []Payment {
	debts, credits := make([]Payment, 0), make([]Payment, 0)
	for _, b := range balances {
		if b.Net < 0 {
			debts = append(debts, Payment{FromUserID: b.UserID, Amount: -b.Net})
		}
		if b.Net > 0 {
			credits = append(credits, Payment{ToUserID: b.UserID, Amount: b.Net})
		}
	}
	result := make([]Payment, 0)
	for i, j := 0, 0; i < len(debts) && j < len(credits); {
		amount := min(debts[i].Amount, credits[j].Amount)
		result = append(result, Payment{FromUserID: debts[i].FromUserID, ToUserID: credits[j].ToUserID, Amount: amount})
		debts[i].Amount -= amount
		credits[j].Amount -= amount
		if debts[i].Amount == 0 {
			i++
		}
		if credits[j].Amount == 0 {
			j++
		}
	}
	return result
}
