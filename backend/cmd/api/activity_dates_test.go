package main

import (
	"fmt"
	"net/url"
	"split-wise/internal/expense"
	"testing"
)

func TestActivityDatesFilterBeforePagingAndBindCursor(t *testing.T) {
	f := newReportFixture(t)
	stamps := []string{"2026-12-23T18:29:59Z", "2026-12-23T18:30:00Z", "2026-12-24T12:00:00Z", "2026-12-24T18:30:00Z"}
	var expected []uint
	for i, stamp := range stamps {
		record := f.create(t, 100, "2026-12-01", "food")
		if err := f.api.db.Model(&expense.Expense{}).Where("id = ?", record.ID).Update("created_at",
			stamp).Error; err != nil {
			t.Fatal(err)
		}
		if i == 1 || i == 2 {
			expected = append(expected, record.ID)
		}
	}
	dates := url.Values{"from": {"2026-12-24T00:00:00+05:30"}, "to": {"2026-12-25T00:00:00+05:30"}, "limit": {"1"}}
	path := "/api/transactions?" + dates.Encode()
	first := decode[transactionPage](t, request(t, f.api, f.ownerToken, "GET", path, "", 200))
	if len(first.Items) != 1 || first.Items[0].ID != expected[1] || first.NextCursor == nil {
		t.Fatalf("incorrect dated first page: %+v", first)
	}
	dates.Set("cursor", *first.NextCursor)
	second := decode[transactionPage](
		t,
		request(t, f.api, f.ownerToken, "GET", "/api/transactions?"+dates.Encode(), "", 200),
	)
	if len(second.Items) != 1 || second.Items[0].ID != expected[0] || second.NextCursor != nil {
		t.Fatalf("incorrect dated second page: %+v", second)
	}
	dates.Set("from", "2026-12-23T00:00:00+05:30")
	request(t, f.api, f.ownerToken, "GET", "/api/transactions?"+dates.Encode(), "", 400)
	request(t, f.api, f.ownerToken, "GET", "/api/transactions?cursor="+url.QueryEscape(*first.NextCursor), "", 400)
	empty := decode[transactionPage](t, request(t, f.api, f.outsiderToken, "GET", path, "", 200))
	if len(empty.Items) != 0 {
		t.Fatal("dated activity exposed another user's records")
	}
}

func TestActivityRejectsInvalidRanges(t *testing.T) {
	f := newReportFixture(t)
	for _, query := range []string{
		"from=2026-12-01", "to=2026-12-01T00:00:00Z", "from=bad&to=bad",
		"from=0001-01-01T00:00:00%2B14:00&to=0001-01-02T00:00:00Z",
		"from=9999-12-30T00:00:00Z&to=9999-12-31T23:59:00-14:00",
		"from=2026-12-02T00:00:00Z&to=2026-12-01T00:00:00Z",
		"from=2026-12-01T00:00:00Z&from=2026-12-02T00:00:00Z&to=2026-12-03T00:00:00Z",
	} {
		t.Run(
			fmt.Sprint(query),
			func(t *testing.T) { request(t, f.api, f.ownerToken, "GET", "/api/transactions?"+query, "", 400) },
		)
	}
}
