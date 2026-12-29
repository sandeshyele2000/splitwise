package expense

import (
	"slices"
	"testing"
)

func TestSplit(t *testing.T) {
	for _, test := range []struct {
		name, kind string
		amount     int64
		people     []Participant
		want       []int64
	}{
		{"equal remainder", "equal", 100, []Participant{{UserID: 3}, {UserID: 1}, {UserID: 2}}, []int64{34, 33, 33}},
		{"small amount", "equal", 1, []Participant{{UserID: 1}, {UserID: 2}}, []int64{1, 0}},
		{"exact", "exact", 100, []Participant{{UserID: 1, Amount: 20}, {UserID: 2, Amount: 80}}, []int64{20, 80}},
		{"percentage rounding", "percentage", 101, []Participant{{UserID: 1, BasisPoints: 5000},
			{UserID: 2, BasisPoints: 5000}}, []int64{51, 50}},
		{"largest remainder", "percentage", 2, []Participant{{UserID: 1, BasisPoints: 1000}, {UserID: 2,
			BasisPoints: 9000}}, []int64{0, 2}},
		{"maximum", "percentage", MaxAmount, []Participant{{UserID: 1, BasisPoints: 10000}}, []int64{MaxAmount}},
	} {
		t.Run(test.name, func(t *testing.T) {
			before := slices.Clone(test.people)
			shares, err := Split(test.amount, test.kind, test.people)
			if err != nil {
				t.Fatal(err)
			}
			var sum int64
			for i, s := range shares {
				sum += s.Amount
				if s.Amount != test.want[i] {
					t.Fatalf("shares = %+v", shares)
				}
			}
			if sum != test.amount {
				t.Fatal("split lost money")
			}
			if !slices.Equal(before, test.people) {
				t.Fatal("input was mutated")
			}
		})
	}
}

func TestInvalidSplits(t *testing.T) {
	for _, test := range []struct {
		kind   string
		amount int64
		people []Participant
	}{
		{"equal", 0, []Participant{{UserID: 1}}},
		{"equal", MaxAmount + 1, []Participant{{UserID: 1}}},
		{"equal", 10, nil},
		{"equal", 10, []Participant{{UserID: 0}}},
		{"equal", 10, []Participant{{UserID: 1}, {UserID: 1}}},
		{"unknown", 10, []Participant{{UserID: 1}}},
		{"exact", 10, []Participant{{UserID: 1, Amount: 9}}},
		{"exact", 10, []Participant{{UserID: 1, Amount: -1}}},
		{"percentage", 10, []Participant{{UserID: 1, BasisPoints: 9999}}},
		{"equal", 10, []Participant{{UserID: 1, Amount: 10}}},
		{"exact", 10, []Participant{{UserID: 1, Amount: 10, BasisPoints: 10000}}},
		{"percentage", 10, []Participant{{UserID: 1, Amount: 10, BasisPoints: 10000}}},
	} {
		if _, err := Split(test.amount, test.kind, test.people); err == nil {
			t.Errorf("expected invalid split: %+v", test)
		}
	}
}

func FuzzEqualSplit(f *testing.F) {
	f.Add(int64(100), uint8(3))
	f.Add(int64(1), uint8(100))
	f.Fuzz(func(t *testing.T, amount int64, n uint8) {
		if amount <= 0 || amount > MaxAmount || n == 0 || n > 100 {
			return
		}
		participants := make([]Participant, int(n))
		for i := range participants {
			participants[i].UserID = uint(i + 1)
		}
		shares, err := Split(amount, "equal", participants)
		if err != nil {
			t.Fatal(err)
		}
		var total int64
		for _, s := range shares {
			if s.Amount < 0 {
				t.Fatal("negative share")
			}
			total += s.Amount
		}
		if total != amount {
			t.Fatal("total mismatch")
		}
	})
}

func TestSuggestions(t *testing.T) {
	balances := []Balance{{UserID: 1, Net: 100}, {UserID: 2, Net: -60}, {UserID: 3, Net: -40}}
	payments := Suggestions(balances)
	if len(payments) != 2 || payments[0] != (Payment{FromUserID: 2, ToUserID: 1, Amount: 60}) ||
		payments[1].Amount != 40 {
		t.Fatalf("unexpected suggestions: %+v", payments)
	}
	if len(Suggestions([]Balance{{UserID: 1}})) != 0 {
		t.Fatal("settled balances should have no suggestions")
	}
}
