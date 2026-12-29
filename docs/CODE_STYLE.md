# Source formatting

Use the shared `.editorconfig`: Kotlin and Gradle Kotlin scripts use 100 columns;
Go, Python, shell, SQL, Swift, YAML and TOML use 120. Tabs count as four columns.

Run `python3 scripts/check-line-length.py` from any directory before committing.
It checks tracked and unignored source files, including tests and avatar-generator
scripts. It does not read local scratch files or environment configuration.
Bundled libraries, generated OpenAPI data, vector path data, font assets and
localized string resources are data rather than source-code wrapping targets.

Use ktfmt's Kotlin language style for Kotlin, gofmt for Go, and Black with a
120-column target for Python. Break remaining long expressions into named local
values or multiple lines. The check is stricter than a formatter's best-effort
wrapping, including long test fixtures. Keep fixture string values exact when
splitting constants; raw SQL and HTML may be laid out with equivalent whitespace.
Do not split identifiers, template expressions or configuration values arbitrarily.

Keep formatting commits separate from feature changes. Verify builds, lint and
tests after a broad pass. Whitespace changes to historical SQL migrations must
preserve schema behavior; they do not introduce a new migration or deployment step.
