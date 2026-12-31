CREATE TABLE first_use_progress (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    guide TEXT NOT NULL CHECK (guide IN ('home-v1', 'groups-v1', 'ledger-v1')),
    completed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, guide)
);
