-- Retain creation receipts after expense deletion so a delayed retry cannot
-- recreate a deleted expense. Group deletion removes its receipts.
CREATE TABLE expense_creation_receipts (
    group_id BIGINT NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id),
    key VARCHAR(128) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    response TEXT NOT NULL,
    PRIMARY KEY (group_id, user_id, key)
);
