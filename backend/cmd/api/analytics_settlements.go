package main

import (
	"math/big"
	"net/http"
	"time"

	"split-wise/internal/group"

	"gorm.io/gorm"
)

type settlementMemberSummary struct {
	UserID          uint   `json:"userId"`
	SettledPaid     string `json:"settledPaid"`
	SettledReceived string `json:"settledReceived"`
	OutstandingNet  string `json:"outstandingNet"`
}

type settlementSummary struct {
	Currency        string                    `json:"currency"`
	From            string                    `json:"from"`
	To              string                    `json:"to"`
	SettlementCount int64                     `json:"settlementCount"`
	TotalRepaid     string                    `json:"totalRepaid"`
	Outstanding     string                    `json:"outstanding"`
	ByMember        []settlementMemberSummary `json:"byMember"`
}

func (api *API) settlementSummaryHandler(res http.ResponseWriter, req *http.Request) {
	query, ok := decodeAnalyticsQuery(res, req)
	if !ok {
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		result := settlementSummary{
			Currency: g.Currency,
			From:     query.from.Format(time.DateOnly),
			To:       query.to.Format(time.DateOnly),
			ByMember: make([]settlementMemberSummary, 0),
		}
		var totals struct {
			SettlementCount int64
			TotalRepaid     string
		}
		if err := tx.Table("settlements").Where("group_id = ? AND created_at >= ? AND created_at < ?",
			g.ID, query.from, query.to).
			Select("count(*) AS settlement_count, COALESCE(sum(amount),0)::text AS total_repaid").
			Scan(&totals).Error; err != nil {
			return nil, err
		}
		result.SettlementCount, result.TotalRepaid = totals.SettlementCount, totals.TotalRepaid
		err := tx.Raw(`
SELECT b.user_id,
            COALESCE((SELECT sum(amount) FROM settlements WHERE group_id=? AND
        from_user_id=b.user_id AND created_at >= ? AND created_at < ?),0)::text AS settled_paid,
            COALESCE((SELECT sum(amount) FROM settlements WHERE group_id=? AND to_user_id=b.user_id
        AND created_at >= ? AND created_at < ?),0)::text AS settled_received,
            b.net::text AS outstanding_net
            FROM (?) AS b ORDER BY b.user_id
`, g.ID, query.from, query.to, g.ID, query.from, query.to, groupBalanceRows(tx, g.ID)).Scan(&result.ByMember).Error
		if err != nil {
			return nil, err
		}
		outstanding := new(big.Int)
		for _, member := range result.ByMember {
			net := integer(member.OutstandingNet)
			if net.Sign() > 0 {
				outstanding.Add(outstanding, net)
			}
		}
		result.Outstanding = outstanding.String()
		return result, err
	})
}
