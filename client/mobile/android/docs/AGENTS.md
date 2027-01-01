# SplitEasy agent instructions

Read PLAN.md before working on SplitEasy. It contains the agreed architecture, ordered implementation checklist, current progress and verification requirements. Keep it updated as work proceeds. Preserve unrelated user changes and work on backend readiness before Android implementation.

Keep the code simple and easy to understand. Prefer direct data flow, clear names and the smallest change that solves the problem. Split larger components and composables into small, focused functions or composables for readability and maintainability.

## Required final review

Before declaring work complete and before every commit, apply the repository's
[final review checklist](../../../../AGENTS.md). For Android, explicitly check
idiomatic Kotlin/Compose, MVVM boundaries, imports, lifecycle and cancellation,
saved state, theme tokens, accessibility and minimum-SDK compatibility. Fix
relevant findings and verify the affected code; compilation alone does not
establish that the implementation follows standard practices.

## Kotlin imports

- Import types, functions and annotations at the top of the file. Never use fully
  qualified package names inline in declarations, type arguments, expressions,
  annotations or tests (for example, use `List<PublicProfileDTO>` with its import).
- When names collide, use a clear import alias such as `AndroidColor` or
  `DesignSystemR` rather than spelling out the package at the call site.
- Prefer explicit imports for new symbols. Package declarations, import lines,
  documentation URLs and literal package-name strings are unaffected.

## Architecture

Use MVVM only: Compose screen -> ViewModel -> concrete repository -> API/local storage. Keep Hilt for constructor injection and network providers. Do not introduce a domain layer, repository interfaces/binding modules, use-case wrappers or duplicate DTO/domain models without a concrete need and user agreement. Current authentication uses one `data/repository/AuthRepository` returning the existing `LoginResponse`.

## Prefer stable libraries over custom infrastructure

- Before implementing infrastructure, check whether an Android platform API or a maintained library already solves the problem. Prefer official AndroidX/platform solutions, then established maintained libraries, over writing a replacement.
- Use current stable releases compatible with the project's Kotlin, AGP, Gradle and minimum SDK. Verify versions, maintenance status, deprecations and setup against official documentation before recommending dependencies or pasteable code. Do not introduce alpha, beta, RC or deprecated APIs unless the user explicitly agrees.
- Do not handwrite cryptography, encrypted file formats, persistence locking/atomic writes, HTTP clients, scheduling or other infrastructure already provided by suitable libraries. Write application-specific behavior and the minimum configuration/glue needed to use those libraries.
- Keep adapters such as SessionStore small and focused on the app's needs. Do not add wrapper hierarchies, interfaces or generic frameworks around libraries without a demonstrated need.
- Session-storage exception explicitly chosen by the user: retain the existing Keystore-backed Cipher/AtomicFile SessionStore, including its save/read/clear methods and no-backup location. Remove DataStore/Tink dependencies and do not restart that migration unless requested. Keep the general library-first policy for new infrastructure; do not substitute plaintext token storage.
- If no suitable stable solution exists, explain the concrete gap and tradeoff before introducing custom infrastructure. Learning lessons should teach how to use supported APIs rather than rebuild their internals.

## Android design and implementation rules

- Build the design system before feature screens: tokens, light/dark themes, typography, and reusable UI primitives in the independent PopKit Android library (`../popkit`).
- Use the custom Figtree font throughout the app. Bundle licensed font assets locally, retain their license, and define weights through shared typography tokens. Do not substitute Roboto as the app font.
- Never hardcode styling in screens or components. Define colors, typography, spacing, dimensions, shapes, elevation, and motion centrally as named tokens; consume them through the theme/design system. Literal token values belong only in their definitions.
- Always use tokenized colors, including semantic roles for money owed, money receivable, pending sync, success, warning, and errors. Define light and dark variants; do not use raw hex colors or ad hoc Color values in feature code. Pair semantic colors with text/icons rather than relying on color alone.
- Keep UI text in Android string/plural resources, dependencies in the version catalog, and environment-specific values in configuration. Never hardcode credentials or real user/financial data; use clearly isolated preview/test fixtures.
- Simplify long components by extracting cohesive, named composables and moving state/business logic to the appropriate ViewModel or repository. Prefer focused components with explicit parameters; avoid arbitrary line-count splits and unnecessary abstraction.
- Verify the design system in light/dark previews with large text, accessible contrast, and component states before composing feature screens.

## User-facing errors

- Use plain-language messages and useful next steps. Keep actionable product
  reasons such as an expired invitation, invalid input or a full group specific.
  Do not expose server URLs, transport protocols, configuration requirements,
  cache internals or raw exception messages in product copy.
- Add a stable `SE###` support reference only when a non-actionable failure needs
  diagnostic identification. Keep codes non-translatable and document their
  meanings in `docs/ERROR_CODES.md`; do not add codes to every validation error.
- Preserve important recovery advice, especially checking for an already recorded
  financial action before retrying it.

## Post-login button colors

- Reserve `PopKitButtonColor.Primary` for authentication. SplitEasy maps this role
  to purple; PopKit requires a host-provided palette. Do not introduce green
  action buttons after login.
- SplitEasy uses purple for identity, invitations and brand selections through its
  app theme. Keep the reusable library palette independent.
- Filled financial create/save/confirm/continue/apply actions use blue (`PopKitButtonColor.Secondary`). Preserve the existing raised/flat hierarchy and uppercase primary-style labels.
- Routine, cancel, dismiss and supporting picker actions use neutral text or neutral outlines (`PopKitButtonColor.Neutral`). Prominent navigation may use blue fills or outlines; destructive actions use red. Use purple tertiary accents for identity/invitations and neutral supporting actions; avoid random color rotation.
- Shared button defaults and form helpers must preserve this rule so post-login sheets, date pickers and new screens do not inherit green fills. Keep the theme's semantic feedback colors configurable.

## Component style and teaching workflow

- Use Duolingo-inspired UI components: friendly bold typography, generous spacing, rounded outlines, solid fills, and a tactile raised appearance. Buttons should have a darker lower edge and visibly depress when pressed; cards and inputs should use clear borders and consistent corner treatment.
- Preserve SplitEasy's Figtree typography and tokenized palette. This style direction does not select a new brand color; express it through shared component tokens for fills, borders, corners, depth and motion.
- Define readable default, pressed, focused, disabled, loading and error states where applicable. Preserve Material/Compose accessibility semantics, keyboard interaction, large-text support and touch-target sizing when customizing components.
- Use shared-component names with the `PopKit` prefix, such as `PopKitButton` and `PopKitTextField`. Implement the shared design system before composing feature screens.
- The user is learning Android and pastes code manually. Give small, ordered lessons with exact file paths, complete pasteable code, brief explanations and verification steps. Change application code directly only when the user asks for direct implementation.
- Standalone semantic-color, custom-shape and catalog lessons are deferred at the user's request. Introduce necessary component tokens when implementing a component; do not require these deferred lessons before continuing.

## Standalone design system and Storybook

- Shared UI primitives live in PopKit (`io.github.sandeshyele2000.popkit`). Use its PopKit components, theme and tokens in app screens; do not import Material components or recreate PopKit primitives in consumers. Foundation layout primitives remain available.
- Keep the library independent of consuming apps, feature DTOs, Hilt, Retrofit, and navigation. It owns Figtree/font licensing and configurable, system-respecting haptics.
- PopKit includes an embeddable `PopKitStorybook` catalog with search, interactive previews and controls. Its sample app is only a host. Add a story and controls when adding a reusable component.
- Preserve cancellation, keyboard/assistive activation, disabled/loading behavior, touch targets and the fast-tap visual press guarantee. Verify interaction changes with the design-system emulator tests.
- Handle HTTP 401 for the current bearer session in the shared network interceptor. Keep login failures in the sign-in flow and ignore late responses from an older session.

- PopKitTheme requires the complete app color palette. Structural tokens retain overridable defaults. Future /api/ui fetching/DTO mapping belongs in the app, never in PopKit. Keep touch-target validation and use the active theme inside drawing/animation callbacks.

- PopKitBottomSheet uses square corners (RectangleShape); do not apply rounded card/modal shapes to the sheet container.

- Use PopKitScreen for feature screen chrome, insets and optional pull-to-refresh. Keep refresh out of the top bar and use flat styling for routine actions and selected bottom tabs. It never owns fetching or triggers refresh on entry/resume. Keep loaded Groups state in its navigation-entry ViewModel across tab visits. Returning from Create Group refreshes only if a valid create request was actually sent (including uncertain failures), never for opening/canceling or local validation alone. Explicit user refresh remains available.

## Navigation and refresh

- Navigation entry/re-entry must use an idempotent initial-load guard owned by
  the retained ViewModel. Returning to loaded screens must preserve cached data,
  pagination and drafts. Treat successful empty results as loaded; failed initial
  attempts should offer explicit retry rather than restarting on every visit.
- Refetch for explicit user refresh/retry or a relevant confirmed change. Do not
  refresh unrelated screens. Coalesce invalidations received during an in-flight
  request so actual changes are not lost or fetched repeatedly.
- Keep change-notification bookkeeping with the ViewModel/cache lifetime, so a
  child-screen return cannot replay old invalidations and process recreation does
  not suppress new ones.
- Pull-to-refresh indicators represent user refreshes, not every busy operation.
  Use ordinary loading/progress feedback for initial fetches, pagination, saves
  and lazy section data. Keep required authorization/invitation revalidation.
