# SplitEasy implementation plan

## Continuity and working rules

Read this file before implementing SplitEasy features. Update the checklist, verification evidence, and next step after each milestone. Check the working tree first and preserve unrelated user changes. Make the smallest effective change and preserve existing API compatibility.

## Current project

- Android: `client/mobile/android`, package `com.sandesh.spliteasy`; Kotlin, Compose, Material 3 starter exists. Functional screens are not yet verified.
- Backend: existing Go/PostgreSQL API in `backend/`, including authentication, groups, splits, balances, settlements, analytics, and budgets. Reuse it.
- API source of truth: `backend/internal/apidocs/openapi.json` and `backend/README.md`.
- Work in backend first, then Android. Do not mark functionality complete based only on scaffolding.

## Agreed architecture

- Native Kotlin, single activity, Compose + Material 3.
- MVVM only with unidirectional data flow: UI actions -> ViewModel -> concrete repository -> API/local storage; immutable StateFlow UI state flows back to the screen.
- Keep the architecture simple: no domain layer, repository interfaces, binding-only modules or use-case wrappers. Add abstractions only for a demonstrated need and with user agreement.
- Concrete repositories coordinate API/local storage. Reuse existing DTOs where sufficient; do not duplicate models or add mappers solely to enforce layer boundaries.
- Coroutines + Flow; lifecycle-aware collection. Preserve cancellation; do not swallow CancellationException. Use IO for blocking work and Default for expensive calculations.
- Hilt for dependency injection; Room for local data; existing Keystore-backed SessionStore for session persistence; Retrofit/OkHttp + Kotlin Serialization for HTTP; WorkManager for durable sync; Coil for images. Select preference storage only when a feature requires it.
- Navigation 3, subject to compatibility with the existing toolchain. Use stable compatible dependencies, Compose BOM, and the existing version catalog.
- Modules: :app (features), :designsystem (standalone Compose UI library), and :storybook (independent component explorer). Keep other feature code in the app until extraction has a demonstrated benefit.
- Room is the source observed by the UI; server remains authoritative for shared records and permissions.

## Library selection and implementation policy

- Prefer official platform/AndroidX APIs and maintained stable libraries over custom infrastructure. Verify current releases, deprecations and Kotlin/AGP/Gradle/minimum-SDK compatibility using official documentation before providing code.
- Avoid prerelease or deprecated dependencies unless the user explicitly agrees. Centralize versions in libs.versions.toml.
- Let libraries handle encryption, storage transactions/locking, networking, scheduling and other established infrastructure. Keep our code focused on app behavior and minimal integration.
- Retain simple MVVM and small concrete adapters. Do not replace handwritten infrastructure with another unnecessary abstraction hierarchy.
- User-selected exception: keep the existing Keystore-backed SessionStore and cancel the DataStore/Tink migration. The general library-first policy still applies to new infrastructure. Do not reintroduce these storage dependencies or rewrite the existing session encryption unless requested.

## Required UI implementation rules

Follow the Android design and implementation rules in `AGENTS.md` for every UI change:

- Build the design system before feature screens; define shared tokens and primitives in `core/designsystem`.
- Use locally bundled, licensed Figtree font assets and shared typography tokens throughout the app.
- Never hardcode styling in feature code. Centralize color, type, spacing, dimension, shape, elevation, and motion values in named token definitions; consume them through the theme/design system.
- Use tokenized light/dark semantic colors for balances, sync and feedback states, paired with meaningful labels/icons.
- Put user-facing strings/plurals in resources and environment values in configuration; keep dependency versions in the catalog and secrets out of code.
- Simplify long components into cohesive composables with explicit inputs; keep business logic outside UI and avoid mechanical line-count splits.
- The previously suggested palette is a proposal, not an approved token specification. Figtree replaces the earlier Roboto recommendation.

## Component visual direction and learning workflow

- Use Duolingo-inspired components: rounded outlines, solid fills, bold Figtree typography, generous spacing and tactile depth. Raised buttons use a darker lower edge and depress on press; cards and inputs use consistent borders.
- Keep SplitEasy's tokenized palette and define component styling centrally. This direction does not replace the palette with Duolingo's brand colors.
- Build accessible interaction states in shared components named with the `SE` prefix (for example `SEButton`, `SETextField`).
- Teach through small steps with complete code blocks for the user to paste, exact file paths, explanations and verification. Do not directly implement application code unless requested.
- Standalone semantics, shapes and catalog lessons are deferred. Add tokens as needed for the component currently being taught.
- The user explicitly requested a standalone design-system module and tactile components. Build these in :designsystem and verify them through :storybook; keep feature/business logic separate.

## Android target packages

Under `client/mobile/android/app/src/main/java/com/sandesh/spliteasy/`:

```text
navigation/
core/designsystem/{components,theme}/
core/money/
core/dispatchers/
di/
data/local/{dao,entity,database}/
data/remote/{api,dto}/
data/{repository,sync}/
feature/{auth,groups,friends,expenses,settlements,activity,account}/
```

Each feature keeps Screen, ViewModel, UiState, and feature-specific components together. A Route composable is optional: use it when state collection/effects make the navigation entry harder to read, rather than requiring a wrapper for every screen. Keep destination definitions and back-stack changes in navigation/. Migrate the starter theme only when implementing the foundation.

## Product scope and contract constraints

- Bottom navigation: Groups, Friends, Activity, Account; Add expense action.
- Core journey: sign in -> create group -> add members -> add expense -> view balances -> record settlement.
- MVP: equal/exact splits, one supported currency per group, manual settlement recording, offline reads and drafts, explicit sync status.
- Store money as integer minor units (`Long`) plus currency; never floating point. Match backend rounding and supported amount bounds, including JPY precision.
- Backend currently supports percentage splits too; expose them after core flows work.
- Match Expense-Version conflict handling, membership checks, and restrictions on editing expenses after settlements.
- Verify endpoint support before implementing Friends, invitations, or Activity: dedicated endpoints are not assumed to exist.
- Later: percentage splits, receipts, recurring expenses, conversion, payment integrations, analytics and budgets UI.

## Build checklist (ordered)

### 1. Backend expense retry readiness — completed

- [x] Add optional Idempotency-Key to expense creation without changing requests lacking the header.
- [x] Persist request fingerprint and original response atomically with expense/shares/ledger writes; scope keys to user and group.
- [x] Replay successful requests without duplicate financial writes; reject changed payloads for the same key; validate headers.
- [x] Preserve authorization, prevent concurrent duplicates, and retain keys after expense deletion.
- [x] Add migration, regression tests, OpenAPI contract and client usage documentation.
- [x] Run backend checks and PostgreSQL integration/migration tests where available; record exact results below.
- [x] Audit remaining mobile API gaps: group creation, settlements and other queued creates need their own retry guarantees; pagination, session expiry, activity/friend views, and reconciliation need explicit contracts before dependent mobile features.

### 2. Android foundation — design system first

- [x] Verify the existing Gradle wrapper/toolchain builds; preserve existing SDK choices unless a demonstrated incompatibility requires change.
- [x] Add compatible design-system dependencies through libs.versions.toml.
- [x] Bundle Figtree font files with their license and define shared typography roles/weights.
- [ ] Define named color, typography, spacing, dimension, shape, elevation and motion tokens; implement light/dark themes and semantic balance/sync/feedback colors.
- [ ] Build reusable buttons, fields, cards, rows, balance labels and loading/error/empty-state primitives using tokens and string resources.
- [ ] Review design-system previews for light/dark mode, large text, contrast and component states before feature screens.
- [ ] Add DI and navigation; use the established design system for all subsequent screens and simplify long components into focused composables.
- [ ] Establish UiState, error mapping, dispatcher injection, and test fixtures.
- [ ] Build sample-data previews for navigation and core screens.

### 3. Expense logic and local persistence

- [ ] Implement/test money parsing, equal/exact splitting and deterministic rounding against backend examples.
- [ ] Define group, member, expense/share and settlement models and concrete repositories.
- [ ] Add Room schema, DAOs and repositories; save related rows atomically and plan migrations.
- [ ] Implement local drafts and core group -> expense -> balances -> settlement flow.

### 4. Authentication and API integration

- [x] Retain the current Keystore-backed SessionStore and remove unused DataStore/Tink dependencies, as requested by the user.
- [ ] Verify encrypted session round trips, restart restoration, clearing, and corrupt/missing storage handling on a device/emulator. Startup restoration is wired; runtime verification remains pending.
- [ ] Configure environment-specific base URLs; local emulator access and release HTTPS.
- [ ] Implement DTOs, API error mapping, pagination and repositories against the existing OpenAPI contract.
- [ ] Implement register/login/logout, expiry handling, safe token storage and authorization headers; redact credentials from logs.
- [ ] Clear/isolate cached data and pending work between users; do not assume refresh tokens exist.
- [ ] Integrate groups, membership, expenses, server balances and settlements with conflict UI.

### 5. Durable synchronization

- [ ] Add a Room outbox atomically with local mutations; persist stable keys and exact payloads across process restarts.
- [ ] Add WorkManager reconciliation with network constraints, bounded backoff and dependency ordering.
- [ ] Automatically retry creates only where the backend supports idempotency; keep unsupported operations online-only or require reconciliation.
- [ ] Handle temporary IDs, server ID mapping, pagination/deletions, version conflicts, failed authorization and account changes.
- [ ] Distinguish pending local balances from confirmed server balances and show pending/failed sync status.

### 6. UI completion

- [ ] Complete Groups/group details, add/detail/edit expense, balances and settle-up screens.
- [ ] Implement Friends and Activity only after confirming/adding their API contracts.
- [ ] Complete Account, empty/loading/error states, dark mode, large text, TalkBack and process-restoration behavior.
- [ ] Add later-scope features incrementally after the core journey passes verification.

### 7. Verification and release

- [ ] Unit tests for money, splits, repositories and ViewModel transitions.
- [ ] Repository/API tests for mapping, atomic writes, duplicate retries, rollback, expiry and conflicts.
- [ ] Compose UI test for the core expense-to-settlement journey.
- [ ] Verify offline/reconnect, process death, concurrent edits, logout/account switching and release configuration.
- [ ] Run Android unit tests, lint and debug build; connected tests with an emulator when available.
- [ ] Configure Android CI and release signing through external secrets; produce a reviewable build.

## Progress and verification

- Planning: repository structure and backend contract inspected; Android starter present. UI instructions updated to require Figtree, centralized tokens, focused components, and design-system-first Android implementation.
- Completed: optional expense-create Idempotency-Key, persistent per-user/group receipts, original-response replay, payload conflict detection, authorization before replay, and atomic rollback with expense/shares/ledger.
- Added migration 007 and updated README/OpenAPI. Keys remain after expense deletion and are removed on group deletion.
- Verified on 2026-12-10: full `go test -race -count=1 ./...` with TEST_DATABASE_URL and TEST_MIGRATION_DATABASE_URL pointing to a dedicated local PostgreSQL database. API integration, eight concurrent retries, fresh/upgrade migration tests all passed. `go vet ./...`, `make build`, gofmt and `git diff --check` passed. The dedicated test database was removed after verification.
- Remaining backend gaps found from README/OpenAPI: group and settlement creation lack idempotency; no dedicated friends, invitations, or activity endpoints; list endpoints use limit/offset rather than incremental sync cursors; login sessions expire with no refresh-token contract. Do not assume these capabilities exist. The current group endpoints support an online-first core journey with cached reads; durable offline writes are enabled only per operation after its retry/reconciliation contract is implemented.
- Android progress: Figtree, color/spacing tokens, SEButton, welcome/sign-in form, StateFlow ViewModel, login DTO/API and Hilt network setup exist. On 2026-12-12, simplified authentication to MVVM: one concrete AuthRepository returns LoginResponse; removed the domain interface/models, mapper and RepositoryModule. Login submission is wired and the user confirmed successful authentication against the backend. SessionStore encrypts and saves session files outside backups; restoration, server validation, logout and authenticated navigation remain pending.
- Backend verification commands from `backend/`: `make check`, `make build`; `TEST_DATABASE_URL=... make test-integration`; use a dedicated test database, and TEST_MIGRATION_DATABASE_URL for migration tests.
- Verified on 2026-12-13: debug assembly, existing template unit test, and debug lint completed successfully. Lint reported non-blocking findings, primarily dependency updates; no connected UI tests were run.
- Verified on 2026-12-14: `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug` passed for session restoration/logout and minimum SDK 26. Unit coverage remains the existing template test; no device/emulator checks were run.
- Direction updated: prefer modern, maintained stable libraries for new infrastructure. On 2026-12-14, the user chose to keep the existing Keystore-backed session storage and skip DataStore; unused DataStore/Tink dependencies were removed.
- Authentication progress on 2026-12-14: SessionStore reads/decrypts and clears saved sessions. Startup restores an unexpired session locally without calling /api/me; expired or malformed expiry values clear the saved session. Minimum SDK is now 26 for java.time support. MainActivity observes restoration/loading/error and signed-in state. Logout revokes the server token and clears local storage on success or HTTP 401; other failures retain the session for retry. The signed-in screen remains a temporary confirmation. Corrupt/unreadable storage currently shows restoration failure with retry; recovery and device/emulator verification remain pending.
- Groups progress reviewed on 2026-12-21: DTO/API, Hilt provider, bearer-token interceptor, concrete GroupsRepository, GroupsViewModel, GroupsScreen, and a state-collecting GroupsRoute exist. The route triggers loading and renders the screen. MainActivity still uses manual screen flags and temporary signed-in content; Groups is not yet connected. Repository-level HTTP 401 clearing exists, but the root UI does not yet observe shared session invalidation.
- Immediate priority: implement app navigation before adding more feature scaffolding. Use a compatible stable Navigation 3 release, define Welcome/SignIn/Groups destinations, and replace MainActivity's manual screen switching with an app navigation composable. Verify dependency compatibility before giving versioned setup instructions.
- Then connect sign-in/restoration to Groups and logout to the signed-out flow, clearing the previous authentication back stack. Scope Groups ViewModels to navigation entries and dispose authenticated entries/state when a session ends; verify rotation, Back, and account switching.
- Session ownership: expose authentication state centrally so the app root reacts to session loss instead of passing expiry callbacks through every feature. Keep startup-restoration state distinct from a signed-out session. Global protected-request HTTP 401 detection in an interceptor is deferred; retain existing repository detection until it is replaced. A login HTTP 401 must remain a credentials error.
- After navigation and session transitions work: verify the online Groups list/retry/empty flow, then create group, group details/members, expenses, balances, and settlements. Add Room/offline behavior after the online journey works. Continue with small pasteable lessons using the existing MVVM components. Backend contracts remain required before adding unsupported features or automatic offline write retries.

## Design-system extraction and Storybook (2026-12-23)

- Implemented standalone :designsystem with Figtree, light/dark color and feedback roles, typography, spacing, shape, dimension and motion tokens. Components include button/text/checkbox/field/select/card/icon/progress/divider/top bar/bottom bar/scaffold/modal sheet.
- Migrated app UI to library components and removed app-local theme/component/font copies. Root checkDesignSystemUsage rejects consumer Material/BasicText imports and new consumer SE primitives.
- The user renamed the requested launcher from :designsystem-showcase to :storybook and requested a component catalog, focused preview and live controls bottom sheet. Keep those features independent of backend and app navigation.
- Verified on 2026-12-23: library/app/Storybook debug builds, release AAR, app unit tests and lint passed. All eight design-system emulator interaction tests passed after explicitly selecting keyboard input mode in the keyboard test. Both Storybook emulator tests passed: live preview/control synchronization, and option persistence through activity recreation. Haptic requests are verified with a recorder; physical motor feel still requires a phone.
- Global HTTP 401 interception remains deferred. Resume create-group navigation and refresh after completing the UI module and Storybook.

- Button/token follow-up: filled edges must darken the actual button fill in light/dark themes. Spacing, dimensions, motion and appearance now have immutable SETheme overrides; local values remain defaults. /api/ui integration is planned later in the app layer; no endpoint or fetch was added in this change. Added emulator regression tests for edge contrast with custom colors and live/nested theme overrides.

- Verified follow-up: all 10 library emulator tests and 2 Storybook tests passed, including pixel contrast for Primary/Danger in light/dark/custom palettes and live nested token overrides. App debug build, release AAR and both module lint checks passed. Public default palettes/typography/shapes allow partial future backend overrides while retaining local fallback values.
