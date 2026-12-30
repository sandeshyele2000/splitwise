-- Award evidence is captured only for new settlements after deployment.
-- Existing progression_events remains untouched for migration/data compatibility.
CREATE TABLE settlement_achievements (
    settlement_id BIGINT NOT NULL REFERENCES settlements(id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(id),
    group_id BIGINT NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
    kind TEXT NOT NULL CHECK (kind IN ('instant_settler', 'debt_ninja')),
    earned_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    PRIMARY KEY (settlement_id, kind)
);
CREATE INDEX idx_settlement_achievements_member ON settlement_achievements(group_id, user_id);
