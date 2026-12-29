# Repository coding rules

For Android work, also follow `client/mobile/android/docs/AGENTS.md` and keep
`client/mobile/android/docs/PLAN.md` updated.

## Required final review before completion and commits

Always review code against standard practices before declaring work complete
and before every commit. Inspect the final diff, including the staged diff when
committing; a successful build alone is not sufficient.

- Check idiomatic language and framework usage, supported APIs, appropriate
  library methods, and consistency with the repository's architecture. Consult
  current official documentation for new or uncertain APIs and dependencies.
- Check correctness, error handling, cancellation and concurrency, authorization,
  sensitive-data handling, and transaction boundaries where relevant.
- Check compatibility with existing callers, API contracts, database migrations,
  supported platform versions, and persisted data.
- Check readability, imports, naming, duplication, unnecessary abstractions,
  configuration, and separation of UI, state and data responsibilities. Use
  imports or clear aliases instead of inline fully qualified Kotlin symbols.
- Run formatting, compilation, lint/static analysis and tests appropriate to the
  change. Reuse valid verification evidence when code has not changed; rerun
  affected checks after fixes. Documentation-only changes need no runtime tests.
- Fix relevant findings within the authorized scope. Clearly report unresolved
  findings, unrelated failures and verification limits; never present failed or
  unrun checks as passed.
- Before committing, confirm that the staged files match the requested scope and
  exclude secrets, temporary artifacts and unrelated user changes.

This review does not itself authorize a commit or push.

Follow `.editorconfig` and `docs/CODE_STYLE.md` for source formatting. Run
`python3 scripts/check-line-length.py` before completion and commits that change
code. Keep repository-wide formatting separate from feature changes when possible.
