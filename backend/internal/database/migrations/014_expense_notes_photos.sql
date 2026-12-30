ALTER TABLE expenses ADD COLUMN notes TEXT NOT NULL DEFAULT '';
ALTER TABLE expenses ADD COLUMN photos JSONB DEFAULT '[]';
CREATE TABLE expense_photos (
    id TEXT PRIMARY KEY,
    group_id BIGINT NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    created_by BIGINT NOT NULL REFERENCES users(id),
    content_type TEXT NOT NULL,
    data BYTEA NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX expense_photos_group ON expense_photos(group_id);
