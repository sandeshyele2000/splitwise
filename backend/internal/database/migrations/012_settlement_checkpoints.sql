-- Serialize the baseline with API financial writes, which lock their group row.
LOCK TABLE groups IN EXCLUSIVE MODE;

CREATE TABLE settlement_checkpoints (
    group_id BIGINT PRIMARY KEY REFERENCES groups(id) ON DELETE CASCADE,
    event_id BIGINT NOT NULL REFERENCES ledger_events(id) ON DELETE CASCADE,
    through_expense_id BIGINT NOT NULL CHECK (through_expense_id > 0),
    through_settlement_id BIGINT NOT NULL DEFAULT 0 CHECK (through_settlement_id >= 0),
    expense_count BIGINT NOT NULL CHECK (expense_count > 0),
    settled_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp()
);

-- Existing groups get a checkpoint only if every member is currently balanced.
-- This is a migration-time baseline, not a reconstructed historical payment date.
WITH member_nets AS (
    SELECT m.group_id,
        COALESCE((SELECT sum(e.amount) FROM expenses e
            WHERE e.group_id=m.group_id AND e.paid_by=m.user_id), 0)
        - COALESCE((SELECT sum(s.amount) FROM expense_shares s
            JOIN expenses e ON e.id=s.expense_id
            WHERE e.group_id=m.group_id AND s.user_id=m.user_id), 0)
        + COALESCE((SELECT sum(s.amount) FROM settlements s
            WHERE s.group_id=m.group_id AND s.from_user_id=m.user_id), 0)
        - COALESCE((SELECT sum(s.amount) FROM settlements s
            WHERE s.group_id=m.group_id AND s.to_user_id=m.user_id), 0) AS net
    FROM group_members m
), balanced AS (
    SELECT group_id FROM member_nets GROUP BY group_id HAVING bool_and(net=0)
)
INSERT INTO settlement_checkpoints (
    group_id, event_id, through_expense_id, through_settlement_id, expense_count
)
SELECT b.group_id, ev.event_id, e.through_expense_id,
    COALESCE((SELECT max(id) FROM settlements WHERE group_id=b.group_id), 0), e.expense_count
FROM balanced b
JOIN (
    SELECT group_id, max(id) AS through_expense_id, count(*) AS expense_count
    FROM expenses GROUP BY group_id
) e ON e.group_id=b.group_id
JOIN (
    SELECT group_id, max(id) AS event_id FROM ledger_events GROUP BY group_id
) ev ON ev.group_id=b.group_id;
