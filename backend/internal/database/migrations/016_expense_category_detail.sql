ALTER TABLE expenses ADD COLUMN category_detail TEXT NOT NULL DEFAULT ''
    CHECK (char_length(category_detail) <= 80 AND (category = 'other' OR category_detail = ''));
