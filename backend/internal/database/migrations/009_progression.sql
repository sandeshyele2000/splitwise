-- Phase 1 rewards first milestones, independent of spending amount and frequency.
CREATE TABLE progression_events (
    user_id BIGINT NOT NULL REFERENCES users(id),
    kind TEXT NOT NULL CHECK (kind IN ('expense','settlement')),
    source_id BIGINT NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (kind, source_id)
);
CREATE INDEX idx_progression_user ON progression_events(user_id, revoked);
INSERT INTO progression_events(user_id, kind, source_id)
SELECT created_by, 'expense', id FROM expenses;
INSERT INTO progression_events(user_id, kind, source_id)
SELECT created_by, 'settlement', id FROM settlements;
