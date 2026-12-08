ALTER TABLE expenses ADD COLUMN expense_date DATE;
UPDATE expenses SET expense_date = (created_at AT TIME ZONE 'UTC')::date;
ALTER TABLE expenses ALTER COLUMN expense_date SET NOT NULL;
ALTER TABLE expenses ALTER COLUMN expense_date SET DEFAULT ((CURRENT_TIMESTAMP AT TIME ZONE 'UTC')::date);
ALTER TABLE expenses ADD CONSTRAINT expenses_date_range
    CHECK (expense_date BETWEEN DATE '0001-01-01' AND DATE '9999-12-31');
ALTER TABLE expenses ADD COLUMN category TEXT NOT NULL DEFAULT 'other'
    CHECK (category IN ('food','transport','accommodation','groceries','utilities','entertainment','shopping','other'));
CREATE INDEX idx_expenses_group_date ON expenses(group_id, expense_date);
