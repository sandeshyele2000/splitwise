package main

import (
	"bytes"
	"encoding/csv"
	"fmt"
	"net/http"
	"strings"
	"time"
	"unicode"

	"split-wise/internal/group"

	"gorm.io/gorm"
)

const maxExportExpenses = 10000

func csvText(value string) string {
	trimmed := strings.TrimLeftFunc(value, unicode.IsSpace)
	if (len(value) > 0 && strings.ContainsAny(value[:1], "\t\r\n")) ||
		(len(trimmed) > 0 && strings.ContainsAny(trimmed[:1], "=+-@")) {
		return "'" + value
	}
	return value
}

func (api *API) analyticsExportHandler(res http.ResponseWriter, req *http.Request) {
	query, ok := decodeAnalyticsQuery(res, req)
	if !ok {
		return
	}
	result, err := api.withGroup(req, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		var rows []struct{ ID, ExpenseDate, Category, Description, PaidBy, Amount, YourShare, Version string }
		err := tx.Raw(
			`SELECT e.id::text, to_char(e.expense_date,'YYYY-MM-DD') AS expense_date,e.category,e.description,
            e.paid_by::text,e.amount::text,COALESCE(s.amount,0)::text AS your_share,e.version::text
            FROM expenses e LEFT JOIN expense_shares s ON s.expense_id=e.id AND s.user_id=?
            WHERE e.group_id=? AND e.expense_date>=? AND e.expense_date<? ORDER BY e.expense_date,e.id LIMIT ?`,
			currentUser(
				req,
			),
			g.ID,
			query.from.Format(time.DateOnly),
			query.to.Format(time.DateOnly),
			maxExportExpenses+1,
		).Scan(&rows).Error
		if err != nil {
			return nil, err
		}
		if len(rows) > maxExportExpenses {
			return nil, &apiError{
				status:  http.StatusUnprocessableEntity,
				message: "Export exceeds 10000 expenses; choose a smaller date range",
				code:    "export_too_large",
			}
		}
		var data bytes.Buffer
		writer := csv.NewWriter(&data)
		if err := writer.Write([]string{"id", "expense_date", "category", "description", "paid_by",
			"amount", "currency", "your_share", "version"}); err != nil {
			return nil, err
		}
		for _, row := range rows {
			if err := writer.Write([]string{row.ID, row.ExpenseDate, row.Category, csvText(row.Description),
				row.PaidBy, row.Amount, g.Currency, row.YourShare, row.Version}); err != nil {
				return nil, err
			}
		}
		writer.Flush()
		return data.Bytes(), writer.Error()
	})
	if err != nil {
		writeAPIError(res, err)
		return
	}
	res.Header().Set("Content-Type", "text/csv; charset=utf-8")
	res.Header().
		Set("Content-Disposition", fmt.Sprintf(`attachment; filename="group-%s-expenses.csv"`, req.PathValue("id")))
	res.WriteHeader(http.StatusOK)
	_, _ = res.Write(result.([]byte))
}
