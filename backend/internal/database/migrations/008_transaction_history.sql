-- Personal history finds the authenticated user's records before merging pages.
CREATE INDEX idx_expenses_payer_time ON expenses(paid_by, created_at DESC, id DESC);
CREATE INDEX idx_expense_shares_user ON expense_shares(user_id, expense_id);
CREATE INDEX idx_settlements_from_time ON settlements(from_user_id, created_at DESC, id DESC);
CREATE INDEX idx_settlements_to_time ON settlements(to_user_id, created_at DESC, id DESC);
