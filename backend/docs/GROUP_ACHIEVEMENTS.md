# Group achievements

The backend returns stable IDs and state; SVGs and localized labels are bundled
by the Android client. No asset URLs or client-controlled award endpoint exists.

- **Clear Slate**: the group has at least one current expense and every balance
  is zero. Empty groups do not qualify.
- **Debt-free streak**: consecutive UTC calendar days since the last observed
  transition to all-zero balances, including the current day. Any outstanding
  balance resets it immediately. The migration-006 baseline is the earliest
  observable history; earlier states are never inferred.
- **Instant Settler**: the actual payer clears their net group debt with a
  recorded settlement within ten minutes, inclusive, of a known transition from
  nonnegative to negative. Partial payments do not reset the timer. Baseline debt
  has unknown age and does not qualify. Undoing a payment does not give restored
  debt a fresh ten-minute eligibility window.
- **The Banker**: the current member has the highest positive total paid for
  current group expenses. All tied leaders qualify. Edits/deletions recalculate
  the result. Currency totals are never compared across groups.
- **Debt Ninja**: one settlement clears the payer's entire group debt while they
  have positive net bilateral obligations to at least two members before that
  payment. Bilateral obligations include expense shares and earlier repayments.
- **Receipt Hawk**: the asset is retained but the award is unavailable until
  validated itemized receipt support exists.

Instant Settler and Debt Ninja evidence is written transactionally under the
existing group lock, attributed to the payer even if the owner records it.
Uniqueness makes duplicate award writes harmless. Undo deletes the supporting
settlement and cascades its awards; another qualifying settlement can maintain
an unlocked badge. They record actions that occurred, so later expense edits
leave earned evidence intact. New tracking begins with migration 013/deployment;
no historical settlement awards are guessed or backfilled.

The endpoint is membership-authorized and reads under the group lock. Streak
calculation currently replays the group's balance-event history with exact
integer arithmetic. Materialized state is a future optimization for very large
ledgers. No XP, levels, first-expense or first-settlement badges remain active.
