package main

import (
	"encoding/json"
	"errors"
	"net/http"
	"strconv"
	"strings"
	"time"
	"unicode/utf8"

	"split-wise/internal/expense"
	"split-wise/internal/group"
	"split-wise/internal/httputil"

	"gorm.io/gorm"
)

type expenseRequest struct {
	CategoryDetail *string               `json:"categoryDetail,omitempty"`
	Notes          *string               `json:"notes,omitempty"`
	Photos         []string              `json:"photos,omitempty"`
	PaidBy         uint                  `json:"paidBy"`
	Description    string                `json:"description"`
	Amount         int64                 `json:"amount"`
	SplitType      string                `json:"splitType"`
	ExpenseDate    expense.Date          `json:"expenseDate"`
	Category       expense.Category      `json:"category"`
	Participants   []expense.Participant `json:"participants"`
}

func decodeExpense(res http.ResponseWriter, req *http.Request) (expenseRequest, []expense.Share, bool) {
	input, err := httputil.DecodeJSON[expenseRequest](res, req)
	if err != nil {
		writeDecodeError(res, err)
		return input, nil, false
	}
	if input.CategoryDetail != nil {
		detail := expense.NormalizeCategoryDetail(*input.CategoryDetail)
		if utf8.RuneCountInString(detail) > 80 {
			httputil.WriteError(res, http.StatusBadRequest, "Use up to 80 characters for category detail")
			return input, nil, false
		}
		input.CategoryDetail = &detail
	}
	input.Description = strings.TrimSpace(input.Description)
	if (input.Notes != nil && utf8.RuneCountInString(*input.Notes) > 5000) || len(input.Photos) > 3 {
		httputil.WriteError(res, 400, "Use up to 5000 characters of notes and 3 photos")
		return input, nil, false
	}
	if input.Description == "" || utf8.RuneCountInString(input.Description) > 500 || input.PaidBy == 0 ||
		uint64(input.PaidBy) > 1<<63-1 {
		httputil.WriteError(res, http.StatusBadRequest, "Provide paidBy and a description of 1 to 500 characters")
		return input, nil, false
	}
	shares, err := expense.Split(input.Amount, input.SplitType, input.Participants)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return input, nil, false
	}
	return input, shares, true
}

func checkParticipants(tx *gorm.DB, groupID uint, paidBy uint, shares []expense.Share) error {
	ids := make(map[uint]bool)
	ids[paidBy] = true
	for _, s := range shares {
		ids[s.UserID] = true
	}
	values := make([]uint, 0, len(ids))
	for id := range ids {
		values = append(values, id)
	}
	var count int64
	if err := tx.Model(&group.GroupMember{}).Where("group_id = ? AND user_id IN ?", groupID, values).
		Count(&count).Error; err != nil {
		return err
	}
	if count != int64(len(ids)) {
		return problem(http.StatusBadRequest, "Payer and all participants must belong to the group")
	}
	return nil
}

func saveShares(tx *gorm.DB, record *expense.Expense, shares []expense.Share) error {
	for i := range shares {
		shares[i].ExpenseID = record.ID
	}
	if err := tx.Create(&shares).Error; err != nil {
		return err
	}
	record.Shares = shares
	return nil
}

func (api *API) createExpenseHandler(res http.ResponseWriter, req *http.Request) {
	key, err := expenseIdempotencyKey(req)
	if err != nil {
		writeAPIError(res, err)
		return
	}
	input, shares, ok := decodeExpense(res, req)
	if !ok {
		return
	}
	// Fingerprint decoded input before applying time-dependent defaults. JSON
	// whitespace and object key order do not affect retries across UTC midnight.
	hashInput := input
	if hashInput.Notes != nil && *hashInput.Notes == "" {
		hashInput.Notes = nil
	}
	if hashInput.CategoryDetail != nil && *hashInput.CategoryDetail == "" {
		hashInput.CategoryDetail = nil
	}
	body, err := json.Marshal(hashInput)
	if err != nil {
		writeAPIError(res, err)
		return
	}
	requestHash := expenseRequestHash(body)
	api.groupAction(res, req, http.StatusCreated, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		if key != "" {
			var receipt expenseCreationReceipt
			err := tx.First(&receipt, "group_id = ? AND user_id = ? AND key = ?", g.ID, currentUser(req), key).Error
			if err == nil {
				if receipt.RequestHash != requestHash {
					return nil, &apiError{
						status: http.StatusConflict,
						code:   "idempotency_key_conflict",
						message: ("This Idempotency-Key was already used with a different expense " +
							"request"),
					}
				}
				return json.RawMessage(receipt.Response), nil
			}
			if !errors.Is(err, gorm.ErrRecordNotFound) {
				return nil, err
			}
		}
		if err := checkExpensePhotos(tx, g.ID, input.Photos); err != nil {
			return nil, err
		}
		if err := checkParticipants(tx, g.ID, input.PaidBy, shares); err != nil {
			return nil, err
		}
		if input.ExpenseDate == "" {
			input.ExpenseDate = expense.Date(time.Now().UTC().Format(time.DateOnly))
		}
		if input.Category == "" {
			input.Category = expense.CategoryOther
		}
		record := expense.Expense{
			Notes: expenseNotes(input.Notes), Photos: append([]string{}, input.Photos...),
			ExpenseDate: input.ExpenseDate,
			Category:    input.Category,
			GroupID:     g.ID,
			PaidBy:      input.PaidBy,
			CreatedBy:   currentUser(req),
			Description: input.Description,
			Amount:      input.Amount,
			SplitType:   input.SplitType,
		}
		if record.Category == expense.CategoryOther && input.CategoryDetail != nil {
			record.CategoryDetail = *input.CategoryDetail
		}
		if err := tx.Omit("Shares").Create(&record).Error; err != nil {
			return nil, err
		}
		if err := saveShares(tx, &record, shares); err != nil {
			return nil, err
		}
		deltas := make(map[uint]int64)
		expenseDeltas(deltas, record, 1)
		if err := appendLedgerEvent(tx, g.ID, currentUser(req), record.ID, "expense_created", deltas); err != nil {
			return nil, err
		}
		if key != "" {
			response, err := json.Marshal(record)
			if err != nil {
				return nil, err
			}
			receipt := expenseCreationReceipt{
				GroupID:     g.ID,
				UserID:      currentUser(req),
				Key:         key,
				RequestHash: requestHash,
				Response:    string(response),
			}
			if err := tx.Create(&receipt).Error; err != nil {
				return nil, err
			}
		}
		return record, nil
	})
}

func (api *API) listExpensesHandler(res http.ResponseWriter, req *http.Request) {
	limit, offset, err := pagination(req)
	if err != nil {
		httputil.WriteError(res, http.StatusBadRequest, err.Error())
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		records := make([]expense.Expense, 0)
		err := tx.Preload("Shares", func(db *gorm.DB) *gorm.DB { return db.Order("user_id ASC") }).
			Where("group_id = ?", g.ID).
			Order("id DESC").
			Limit(limit).
			Offset(offset).
			Find(&records).
			Error
		return records, err
	})
}

func loadExpense(tx *gorm.DB, req *http.Request, g *group.Group) (*expense.Expense, error) {
	id, err := parseID(req.PathValue("expenseID"))
	if err != nil {
		return nil, problem(http.StatusBadRequest, "Invalid expense ID")
	}
	var record expense.Expense
	err = tx.Preload("Shares", func(db *gorm.DB) *gorm.DB { return db.Order("user_id ASC") }).
		First(&record, "id = ? AND group_id = ?", id, g.ID).
		Error
	return &record, err
}

func (api *API) getExpenseHandler(res http.ResponseWriter, req *http.Request) {
	api.groupAction(
		res,
		req,
		http.StatusOK,
		false,
		func(tx *gorm.DB, g *group.Group) (any, error) { return loadExpense(tx, req, g) },
	)
}

func canEditExpense(tx *gorm.DB, req *http.Request, g *group.Group, record *expense.Expense) error {
	if record.CreatedBy != currentUser(req) && g.OwnerID != currentUser(req) {
		return problem(http.StatusForbidden, "Only the expense creator or group owner can change it")
	}
	versions := req.Header.Values("Expense-Version")
	if len(versions) != 1 {
		return problem(http.StatusBadRequest, "Provide one Expense-Version header with the version you loaded")
	}
	version, err := strconv.ParseInt(versions[0], 10, 64)
	if err != nil || version <= 0 {
		return problem(http.StatusBadRequest, "Expense-Version must be a positive integer")
	}
	// The group lock is held until commit, so another mutation cannot pass this check on the same version.
	if record.Version != version {
		return &apiError{
			status:  http.StatusConflict,
			message: "This expense has changed since you opened it. Reload it and try again.",
			code:    "expense_version_conflict",
		}
	}
	var count int64
	if err := tx.Model(&expense.Settlement{}).Where("group_id = ?", g.ID).Count(&count).Error; err != nil {
		return err
	}
	if count > 0 {
		return problem(http.StatusConflict, "Expenses cannot be changed after settlements have been recorded")
	}
	return nil
}

func (api *API) updateExpenseHandler(res http.ResponseWriter, req *http.Request) {
	input, shares, ok := decodeExpense(res, req)
	if !ok {
		return
	}
	api.groupAction(res, req, http.StatusOK, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		record, err := loadExpense(tx, req, g)
		if err != nil {
			return nil, err
		}
		if err := canEditExpense(tx, req, g, record); err != nil {
			return nil, err
		}
		if err := checkExpensePhotos(tx, g.ID, input.Photos); err != nil {
			return nil, err
		}
		if err := checkParticipants(tx, g.ID, input.PaidBy, shares); err != nil {
			return nil, err
		}
		previous := *record
		record.PaidBy = input.PaidBy
		record.Description = input.Description
		if input.Notes != nil {
			record.Notes = *input.Notes
		}
		if input.Photos != nil {
			record.Photos = input.Photos
		}
		record.Amount = input.Amount
		record.SplitType = input.SplitType
		if input.ExpenseDate != "" {
			record.ExpenseDate = input.ExpenseDate
		}
		if input.Category != "" {
			record.Category = input.Category
		}
		if record.Category != expense.CategoryOther {
			record.CategoryDetail = ""
		} else if input.CategoryDetail != nil {
			record.CategoryDetail = *input.CategoryDetail
		}
		record.Version++
		if err := tx.Omit("Shares").Save(record).Error; err != nil {
			return nil, err
		}
		if err := tx.Where("expense_id = ?", record.ID).Delete(&expense.Share{}).Error; err != nil {
			return nil, err
		}
		if err := saveShares(tx, record, shares); err != nil {
			return nil, err
		}
		deltas := make(map[uint]int64)
		expenseDeltas(deltas, previous, -1)
		expenseDeltas(deltas, *record, 1)
		return record, appendLedgerEvent(tx, g.ID, currentUser(req), record.ID, "expense_updated", deltas)
	})
}

func (api *API) deleteExpenseHandler(res http.ResponseWriter, req *http.Request) {
	api.groupAction(res, req, http.StatusNoContent, false, func(tx *gorm.DB, g *group.Group) (any, error) {
		record, err := loadExpense(tx, req, g)
		if err != nil {
			return nil, err
		}
		if err := canEditExpense(tx, req, g, record); err != nil {
			return nil, err
		}
		if err := tx.Delete(record).Error; err != nil {
			return nil, err
		}
		deltas := make(map[uint]int64)
		expenseDeltas(deltas, *record, -1)
		return nil, appendLedgerEvent(tx, g.ID, currentUser(req), record.ID, "expense_deleted", deltas)
	})
}

func checkExpensePhotos(tx *gorm.DB, groupID uint, ids []string) error {
	if len(ids) == 0 {
		return nil
	}
	seen := make(map[string]bool)
	for _, id := range ids {
		if !photoID.MatchString(id) || seen[id] {
			return problem(400, "Invalid or duplicate photo")
		}
		seen[id] = true
	}
	var count int64
	if err := tx.Model(&expensePhoto{}).Where("group_id = ? AND id IN ?", groupID, ids).
		Count(&count).Error; err != nil {
		return err
	}
	if count != int64(len(ids)) {
		return problem(400, "Upload photos to this group first")
	}
	return nil
}

func expenseNotes(notes *string) string {
	if notes == nil {
		return ""
	}
	return *notes
}
