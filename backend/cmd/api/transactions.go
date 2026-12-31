package main

import (
	"database/sql"
	"encoding/base64"
	"encoding/json"
	"fmt"
	"net/http"
	"time"

	"split-wise/internal/avatar"
	"split-wise/internal/httputil"
)

type transactionPerson struct {
	ID     uint           `json:"id"`
	Name   string         `json:"name"`
	Avatar *avatar.Config `json:"avatar,omitempty"`
}

type transaction struct {
	Actor       *transactionPerson `json:"actor,omitempty"`
	ID          uint               `json:"id"`
	Type        string             `json:"type"`
	GroupID     uint               `json:"groupId"`
	GroupName   string             `json:"groupName"`
	Currency    string             `json:"currency"`
	Description string             `json:"description,omitempty"`
	Amount      int64              `json:"amount"`
	YourShare   *int64             `json:"yourShare,omitempty"`
	Payer       transactionPerson  `json:"payer"`
	Payee       *transactionPerson `json:"payee,omitempty"`
	CreatedAt   time.Time          `json:"createdAt"`
}

type transactionPage struct {
	UserID     uint          `json:"userId"`
	Items      []transaction `json:"items"`
	NextCursor *string       `json:"nextCursor"`
}

// Cursors are navigation boundaries, never authorization: every page rechecks
// the authenticated user and current group membership, even for a forged cursor.
type transactionCursor struct {
	CreatedAt time.Time `json:"at"`
	Type      string    `json:"type"`
	ID        uint64    `json:"id"`
	Filter    string    `json:"filter"`
	From      string    `json:"from,omitempty"`
	To        string    `json:"to,omitempty"`
}

// Date boundaries are instants so clients can represent local days, including DST.
// Existing callers can omit both to retain unbounded transaction history.
func transactionRange(req *http.Request) (string, string, error) {
	q := req.URL.Query()
	if !q.Has("from") && !q.Has("to") {
		return "", "", nil
	}
	if len(q["from"]) != 1 || len(q["to"]) != 1 {
		return "", "", fmt.Errorf("provide from and to exactly once")
	}
	from, e1 := time.Parse(time.RFC3339Nano, q.Get("from"))
	to, e2 := time.Parse(time.RFC3339Nano, q.Get("to"))
	if e1 != nil || e2 != nil || from.UTC().Year() < 1 || to.UTC().Year() > 9999 || !to.After(from) {
		return "", "", fmt.Errorf("from and to must be RFC3339 timestamps with to after from")
	}
	return from.UTC().Format(time.RFC3339Nano), to.UTC().Format(time.RFC3339Nano), nil
}

func transactionQuery(req *http.Request) (int, string, *transactionCursor, error) {
	limit, _, err := pagination(req)
	if err != nil {
		return 0, "", nil, err
	}
	from, to, rangeErr := transactionRange(req)
	if rangeErr != nil {
		return 0, "", nil, rangeErr
	}
	query := req.URL.Query()
	filter := query.Get("type")
	if filter != "" && filter != "expense" && filter != "settlement" {
		return 0, "", nil, fmt.Errorf("type must be expense or settlement, or omitted for all")
	}
	if query.Has("offset") {
		return 0, "", nil, fmt.Errorf("use cursor rather than offset for transaction history")
	}
	if !query.Has("cursor") {
		return limit, filter, nil, nil
	}
	encoded := query.Get("cursor")
	if len(encoded) == 0 || len(encoded) > 512 {
		return 0, "", nil, fmt.Errorf("invalid transaction cursor")
	}
	data, err := base64.RawURLEncoding.DecodeString(encoded)
	var cursor transactionCursor
	if err != nil || json.Unmarshal(data, &cursor) != nil || cursor.CreatedAt.IsZero() || cursor.CreatedAt.Year() < 1 ||
		cursor.ID == 0 || cursor.ID > 1<<63-1 || cursor.Filter != filter || cursor.From != from || cursor.To != to ||
		(cursor.Type != "expense" && cursor.Type != "settlement") ||
		(filter != "" && cursor.Type != filter) {
		return 0, "", nil, fmt.Errorf("invalid transaction cursor")
	}
	return limit, filter, &cursor, nil
}

func (api *API) listTransactionsHandler(res http.ResponseWriter, req *http.Request) {
	limit, filter, cursor, err := transactionQuery(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}
	userID := currentUser(req)
	query := `WITH involved_expenses AS (
    SELECT id FROM expenses WHERE paid_by = @user_id
    UNION SELECT expense_id FROM expense_shares WHERE user_id = @user_id
), transactions AS (
    SELECT e.id, 'expense'::text AS type, e.group_id, g.name AS group_name, g.currency,
           e.description, e.amount, COALESCE(s.amount, 0) AS your_share,
           e.paid_by AS payer_id, payer.name AS payer_name,
           NULL::bigint AS payee_id, NULL::text AS payee_name, e.created_at, payer.avatar AS payer_avatar,
           e.created_by AS actor_id, actor.name AS actor_name, actor.avatar AS actor_avatar
    FROM involved_expenses i JOIN expenses e ON e.id = i.id
    JOIN groups g ON g.id = e.group_id
    JOIN group_members m ON m.group_id = g.id AND m.user_id = @user_id
    JOIN users payer ON payer.id = e.paid_by
    JOIN users actor ON actor.id = e.created_by
    LEFT JOIN expense_shares s ON s.expense_id = e.id AND s.user_id = @user_id
    UNION ALL
    SELECT s.id, 'settlement'::text, s.group_id, g.name, g.currency,
           '', s.amount, NULL::bigint, s.from_user_id, payer.name,
           s.to_user_id, payee.name, s.created_at, payer.avatar, s.created_by, actor.name, actor.avatar
    FROM settlements s JOIN groups g ON g.id = s.group_id
    JOIN group_members m ON m.group_id = g.id AND m.user_id = @user_id
    JOIN users payer ON payer.id = s.from_user_id
    JOIN users actor ON actor.id = s.created_by
    JOIN users payee ON payee.id = s.to_user_id
    WHERE s.from_user_id = @user_id OR s.to_user_id = @user_id
)
SELECT * FROM transactions WHERE (@filter = '' OR type = @filter)`
	args := []any{sql.Named("user_id", userID), sql.Named("filter", filter), sql.Named("limit", limit+1)}
	from, to, _ := transactionRange(req)
	if from != "" {
		query += ` AND created_at >= @from AND created_at < @to`
		args = append(args, sql.Named("from", from), sql.Named("to", to))
	}
	if cursor != nil {
		query += ` AND (created_at, type, id) < (@at, @kind, @id)`
		args = append(
			args,
			sql.Named("at", cursor.CreatedAt),
			sql.Named("kind", cursor.Type),
			sql.Named("id", cursor.ID),
		)
	}
	query += ` ORDER BY created_at DESC, type DESC, id DESC LIMIT @limit`
	var rows []struct {
		ActorID                                           uint
		ActorName                                         string
		ActorAvatar                                       []byte
		ID, GroupID, PayerID                              uint
		Type, GroupName, Currency, Description, PayerName string
		Amount                                            int64
		YourShare                                         *int64
		PayeeID                                           *uint
		PayeeName                                         *string
		CreatedAt                                         time.Time
		PayerAvatar                                       []byte
	}
	if err := api.db.WithContext(req.Context()).Raw(query, args...).Scan(&rows).Error; err != nil {
		writeAPIError(res, err)
		return
	}
	result := transactionPage{UserID: userID, Items: make([]transaction, 0, min(limit, len(rows)))}
	if len(rows) > limit {
		last := rows[limit-1]
		data, err := json.Marshal(
			transactionCursor{
				CreatedAt: last.CreatedAt,
				Type:      last.Type,
				ID:        uint64(last.ID),
				Filter:    filter,
				From:      from,
				To:        to,
			},
		)
		if err != nil {
			writeAPIError(res, err)
			return
		}
		next := base64.RawURLEncoding.EncodeToString(data)
		result.NextCursor = &next
		rows = rows[:limit]
	}
	for _, row := range rows {
		actor := &transactionPerson{ID: row.ActorID, Name: row.ActorName}
		if len(row.ActorAvatar) > 0 {
			if err := json.Unmarshal(row.ActorAvatar, &actor.Avatar); err != nil {
				writeAPIError(res, err)
				return
			}
		}
		item := transaction{
			Actor: actor,
			ID:    row.ID, Type: row.Type, GroupID: row.GroupID, GroupName: row.GroupName,
			Currency: row.Currency, Description: row.Description, Amount: row.Amount,
			YourShare: row.YourShare, Payer: transactionPerson{ID: row.PayerID, Name: row.PayerName},
			CreatedAt: row.CreatedAt,
		}
		if len(row.PayerAvatar) > 0 {
			if err := json.Unmarshal(row.PayerAvatar, &item.Payer.Avatar); err != nil {
				writeAPIError(res, err)
				return
			}
		}
		if row.PayeeID != nil && row.PayeeName != nil {
			item.Payee = &transactionPerson{ID: *row.PayeeID, Name: *row.PayeeName}
		}
		result.Items = append(result.Items, item)
	}
	httputil.WriteJSON(res, http.StatusOK, result)
}
