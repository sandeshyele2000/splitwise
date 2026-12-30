# Settlement checkpoints

A checkpoint means every member's all-time net balance was zero at a recorded
ledger event. It does not allocate particular payments to particular expenses or
prove that funds moved through a bank. One current checkpoint per group covers
the existing expense prefix through its saved expense ID. A later checkpoint
replaces the previous prefix with the newly balanced one.

## Correctness

- Checkpoint updates share the group lock and transaction with expenses,
  settlements, ledger events and progression. Failure rolls back the whole write.
- Partial payments do not create a new checkpoint. New outstanding expenses leave
  earlier coverage intact. Backdated expense dates never inherit old coverage:
  insertion IDs determine which expenses were present at the checkpoint.
- Editing/deleting a covered expense or reversing a covered settlement invalidates
  coverage. Balances are rechecked; a new checkpoint is saved only if everyone
  remains balanced. Corrections to newer expenses preserve unrelated coverage.
- Existing restrictions on changing expenses after settlements remain unchanged.
  The backend reversal endpoint remains compatible with existing clients, even
  though the Android UI no longer offers Undo settlement.
- Reads require current group membership and run under the group lock. GET never
  creates a checkpoint. Empty groups have no checkpoint.

## Read API

`GET /api/groups/{id}/expense-history?section=current&limit=20&offset=0`

The response contains `checkpoint` (nullable), `expenses` and `nextOffset`
(nullable). Checkpoint fields are `id`, `expenseCount` and `settledAt`.

Use `section=settled&checkpointId={id}` to read the covered section. Bind subsequent
current pages to `checkpointId={id}` too; `checkpointId=0` represents no checkpoint.
If coverage changes, a bound request returns 409. The app clears stale covered
rows and reloads current history before allowing another covered-page request.
Both sections are ordered by descending expense ID and paginate separately.
The original expenses endpoint and its array response remain compatible.

## Android presentation

The Expenses tab shows current expenses and a collapsed Previously settled
section with a check icon, covered count, checkpoint date and animated chevron.
Covered rows load on expansion, retain normal expense details, and are cached
across section re-entry. Failed reads offer explicit retry. A different checkpoint
resets the expanded state and covered-page cache. No extra balances or history tab
is introduced. An older server without this endpoint falls back to the ordinary
expense list and does not display settlement coverage.

## Deployment

Run migration `012_settlement_checkpoints.sql` before restarting the updated API.
Ensure the runtime role has SELECT, INSERT, UPDATE and DELETE access to the new
table, following the existing migration/default-privilege setup.

The migration briefly locks group writes while it records a baseline for existing
groups whose members are all currently balanced. Baseline dates reflect migration
time; they are not reconstructed dates of historical payments. Existing financial
records and balances are unchanged. Future checkpoints are maintained atomically
by the API. Deploying Android alone does not enable checkpoint grouping.
