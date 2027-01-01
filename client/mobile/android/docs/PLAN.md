# SplitEasy implementation plan

## Pre-push verification, 2027-01-02

- Review and submit the combined SplitEasy UI, shared-profile and PopKit migration.
  Keep unrelated TODO notes, scratch credentials and generated reference images local.
- Restore the tracked API endpoint to the local emulator. Keep the developer
  endpoint only in user Gradle configuration; document property precedence.
- Repair avatar/navigation exporters to target the independent PopKit checkout,
  use PopKit resource prefixes and fail clearly when that checkout is missing.
  Temporary-workspace verification exported and parsed all 101 vectors; the
  missing-checkout check passed. Reference-tracing path changes were reviewed
  and syntax-checked; the optional image-processing pipeline was not rerun.
- Backend: all 186 test cases passed with race detection against a fresh local
  PostgreSQL database, including migration/schema tests. Go vet passed.
- Android: debug/release builds, all 28 JVM tests and lint passed (46 warnings,
  zero errors). All 146 existing Android tests passed across the full run and
  configured reruns: 139 initially passed; five lifecycle cases needed an HTTPS
  fixture and two live journeys needed explicit ports. Those seven then passed
  against the fixture/disposable migrated local API. No app flow failures remain.
- Saved 132 emulator screenshots: 33 screens/states in light/dark and normal/2x
  text, including every navigation destination and key sheets/dialogs. A local
  Desktop gallery and verification manifest accompany the originals. The temporary
  capture fixture was removed before submission; screenshots stay outside Git.
- Device coverage is Android 15/API 35. Signed production builds, production
  services and a physical-device/OS matrix are outside this verification.
- Kotlin formatting, Go formatting, line lengths and scoped source review passed.

## Published PopKit consumption, 2027-01-02

- PopKit 0.1.0 is publicly available on Maven Central. SplitEasy keeps its pinned
  version-catalog dependency and now resolves the published package by default,
  even when the sibling source checkout exists.
- Local source substitution is explicit through useLocalPopKit=true or
  popkitSourceDir. Invalid opt-in paths fail clearly; useLocalPopKit=false forces
  the public artifact. Remove the PopKit source checkout from Android CI.
- Document version upgrades and local development in RELEASE.md. Preserve existing
  SplitEasy staging and unrelated backend/app changes.
- Verification passed: dependency insight selects the external release AAR by
  default and the source project for explicit local opt-in. A clean run passed
  debug build, Android-test assembly, release bundle, all 28 JVM tests, lint
  (zero errors, existing advisories) and all 11 account/auth/splash emulator tests.
  Cleaning generated app outputs resolved a KSP snapshot inconsistency during
  the transition. Formatting, line lengths and scoped diff review passed.
- The workflow change is verified locally; it has not been pushed/run as a
  SplitEasy GitHub workflow. Existing staged app/backend work remains intact.

## PopKit component extraction, 2027-01-02

- Continue in the independent sibling PopKit repository: transfer current components,
  resources, fonts/OFL notice, tests and catalog; rename SE APIs/resources to PopKit.
- Require a complete host color palette while retaining overridable structural
  tokens. SplitEasy owns its full purple/blue palettes and financial color roles.
- Embed PopKitStorybook in the AAR. A small sample app supplies an explicit theme
  and verifies catalog controls/recreation. SplitEasy consumes Maven coordinates,
  with an optional sibling composite build before the first public release.
- Public Maven Central publishing is selected, group io.github.sandeshyele2000,
  artifact popkit, MIT license. Configure metadata, local artifact verification
  and signing opt-in; Central owner setup/upload remains pending.
- Verification passed: debug/release builds, app release bundle, 28 JVM tests,
  app/library/sample lint and final published-AAR consumer build. All 11 focused
  app UI tests and four embedded-catalog tests passed. Component coverage reused
  90 passes from a 91-case run, with all four Chrome tests passing after fixing
  a modal-test readiness race; two navigation palette tests also passed after
  centralizing vector source keys. Source formatting, line lengths and scoped
  review passed. Lint advisories remain, including two skipped Lifecycle checks.
- Actual Maven Central upload/signing/namespace validation and GitHub CI execution
  remain unverified. Owner credentials are not configured. Public release 0.1.0
  and switching off the local-source substitution remain pending. No commit,
  push or remote package upload was performed; existing staging was preserved.

## PopKit extraction: repository scaffold, 2027-01-02

- Created an independent sibling repository at `../popkit` connected to
  `https://github.com/sandeshyele2000/popkit.git`. It contains a Compose-enabled
  Android library, Gradle wrapper and version catalog using the existing build
  versions. Namespace: `io.github.sandeshyele2000.popkit`; resource prefix: `popkit_`.
- Step 1 only: components, tests, assets and Storybook remain here. The next step
  extracts/renames them; PopKit will require a complete app-provided theme and
  include an embedded catalog. Private publishing follows local integration.
- PopKit debug/release assembly, lint, Kotlin-script formatting, line lengths and
  scoped review passed. Lint reports update advisories and skips two checks from
  an incompatible transitive Lifecycle lint registry. Reassess dependency versions
  before publication. The scaffold has no component sources or runtime tests.
  No commit, push or package publication was performed.

## Octopus brand and screen UX pass, 2027-01-02

- SplitEasy's app theme uses purple for identity, invitation and selected states;
  blue remains the financial-action accent, neutral supporting controls and red
  destructive actions retain their roles. Shared library palettes remain reusable.
- Label bottom navigation, shorten profile headers, expose avatar editing and
  Friends View all. Move friendship removal into management with confirmation
  and progress feedback; retain explicit recovery and cached screen state.
- Home defaults to a collapsed trend summary with shorter weekly labels and a
  single series color. Analytics exposes applied filters, compact pie legends
  and partial-week guidance. Activity uses compact cards and calendar controls;
  group expenses label totals and shares. Groups shows currency/balance summaries
  and moves Join from invite above the list, clear of the creation FAB.
- Add loaded-friend search without dropping hidden selections or pagination.
  Profile details add optional sharedGroups/sharedGroupsMore: the backend returns
  only current membership intersections, capped at 100. Existing clients ignore
  the additive fields; older backends omit the section. Deploy the API to enable
  shared groups; no database migration is needed.
- Extend Storybook with compact identity/chart controls. Backend tests including
  PostgreSQL authorization coverage passed with race detection; go vet passed.
  Android debug builds, 28 unit/contrast/compatibility tests and app/library/catalog
  lint passed (existing advisory warnings remain). Screen regression tests passed,
  including search, removal, profile navigation and invitation/FAB separation;
  shared-component interaction, calendar, chart and theme tests passed. Reviewed
  32 captures across all eight screens in light/dark modes and at 2x text; prevent
  bottom labels wrapping mid-word. Temporary screenshot fixtures were removed.
  Final diff, Kotlin formatting and repository line-length checks passed.

## Launch splash and direct sign-in, 2027-01-01

- Replace the Welcome action screen with button-free launch artwork during session
  restoration. Signed-out navigation starts at Signin; restored sessions still
  enter Home and failures retain explicit recovery. Redirect saved Welcome routes.
- Configure the AndroidX stable splash API with the existing welcome mascot and
  light/dark launch colors. No timer, extra Activity or Get started action.
- Verification passed: app debug build, lint, unit tests and both splash
  emulator tests (small screen/light and large text/dark). A cold-launch UI dump
  confirmed the sign-in heading/action and absence of Get started. XML parsing,
  formatting, line lengths and final scoped review passed. Existing signed-in
  routing and restore-failure recovery were preserved and reviewed in code.

## Fixed registration email domain, 2027-01-01

- Registration accepts an email username and renders @spliteasy.com as a fixed
  suffix through SETextField's optional Material suffix slot. Submission builds
  the full address; pasting a full address retains only its username. Sign-in
  and backend registration contracts remain unchanged.
- Updated field guidance and regression coverage for blank usernames, fixed-domain
  submission/paste behavior and retained drafts at large text sizes.
- Verification passed: app debug build, Storybook Kotlin compilation,
  app/design-system lint and all four registration emulator tests. Formatting,
  source line lengths and final scoped diff review passed.

## Create-account form UX, 2027-01-01

- Add field-specific validation, first-error focus, Next/Done keyboard flow,
  password visibility and readable guidance without changing backend limits.
  Use a constrained tokenized form width, heading, introduction, sign-in link,
  busy label and accessible server-error feedback. Preserve drafts on failure;
  clear server errors when editing and show a success snackbar after navigation.
- Added emulator coverage for validation/focus, keyboard submission, password
  visibility/UTF-8 limits and failed/busy states in dark mode with large text.
- Verification passed: app debug build, unit tests, app/design-system lint and
  all three registration emulator tests. Formatting, line lengths and scoped
  final diff review passed. Success navigation feedback was reviewed in code;
  no live account was created during verification.

## Activity loading and release checks, 2027-01-01

- Separate Activity user refresh from initial, date/filter and invalidation loads;
  show initial progress without the pull-to-refresh indicator. Extract the expense
  review footer while preserving its state and callbacks.
- Add Android CI for debug builds, unit tests, lint and an unsigned release bundle
  using a fixture URL. Support optional external release signing and document setup.
- Verification: debug builds, unit tests, all three lint tasks and release bundle
  passed; 12 Activity/refresh and 3 expense-editor emulator tests passed. A release
  APK signed with a disposable key passed signature verification; incomplete
  signing configuration failed as intended. GitHub CI and a production-key device
  smoke test remain unverified.

## Groups loading and screen cleanup, 2027-01-01

- Separate user refresh from initial/background loading, show initial progress,
  and keep cached groups visible on refresh failure. Extract filter and status UI
  and normalize the search query once per composition.
- Added a refresh-state regression covering initial load and failed user refresh.
  App compilation, lint, unit tests and the focused emulator test passed; source
  line lengths and scoped diff review passed.

## Groups invite button shine, 2026-12-31

- Join from invite uses a flat blue filled button with the shared shine-on-press
  effect. The filled style enables shine, which text buttons intentionally omit.
- Verification passed: app debug Kotlin compilation/lint, source line lengths
  and final diff review. Emulator tests were not rerun; existing shared-button
  interaction coverage exercises the shine effect.

## Commit verification, 2026-12-31

- Automatic approvals became available again. Full backend tests passed with
  race detection against an isolated PostgreSQL instance, including migrations
  and Other-detail persistence/allocated category analytics. The instance was
  stopped after verification.
- Android app/design-system/Storybook compilation, app unit tests (25), lint
  and design-system usage checks passed. Lint has advisory warnings, no errors;
  dependency updates and older unused resources remain outside this change.
- All 31 selected design-system/avatar emulator tests passed. The app screen
  run passed 83 of 84 tests; the sole stale uppercase button-label assertion was
  updated for the outlined View activity action and passed its focused rerun.
  This covers all 84 selected app tests across the run and recheck.
- Fixed an invalid Compose test import found during compilation. Formatting,
  source line lengths, staged diff review and credential-pattern checks passed.
- Restored the normal development API build after the HTTPS fixture test run.
  Earlier blocked verification notes below are superseded by this evidence.

## Other category detail, category artwork, trend filters and accordions, 2026-12-31

- Added optional 80-character Other category detail across create/edit/view and
  the API/model. Category names ignore case; detail is trimmed, whitespace-folded
  and lowercased for stable grouping. Missing legacy PUT detail is preserved;
  blank clears it and switching category clears it. Empty detail keeps existing
  creation-receipt hashing compatible. Deploy migration 016/API before Android.
- Personal analytics adds sparse daily allocated shares by category/detail in
  the selected date range, scoped to the signed-in user's current groups and
  kept separate by currency. Existing totals and category summaries are intact.
- Detailed Analytics plots weekly spending as a line chart with category, Other
  detail and date filters. Dates fetch from the API; category/detail filters use
  the matching daily breakdown. Missing days are zero-filled, exact amounts are
  retained until drawing, and no matches show a mascot empty state.
- Added original category SVGs and generated Android resources using the shared
  exporter. Expense/filter pickers and personal pie legends use the new artwork;
  theme overrides and the stable light/dark palette are preserved.
- Added shared controlled SEAccordion and SELineChart, with Storybook examples
  and controls. Home/detailed/group chart sections and previously settled records
  use the same grouped accordion outline; initial expansion is screen-owned.
- Verification: targeted Go normalization/validation tests passed and Go packages
  compile. Full API tests hit the sandbox's prohibited listener in
  TestDocumentationThroughProxy. PostgreSQL tests skipped without a test DB;
  isolated initdb was blocked by shared-memory permissions. Android build/UI
  checks remain unrun due to the earlier workspace-credit approval failure.
- Added unit/UI coverage for category matching, detail restoration, filtered
  weekly totals, accordion actions and accessible chart values. Static/resource,
  deterministic asset, formatting and final diff checks passed. The OpenAPI route
  coverage check also passed after documenting earlier first-use/friend-removal
  routes that were missing from the specification.

## Resource-based navigation artwork, 2026-12-31

- Replaced inline path strings/custom drawing with four original coordinated
  SVG assets exported as Android VectorDrawable resources. Home, Groups, Activity
  and Account have smoother curves, rounded strokes and highlights; the profile
  stays clipped to its circle. Sources/exporter/preview live in assets/navigation.
- The public icon API and bottom-tab size stay unchanged. AndroidX vector
  loading/rendering preserves palette overrides, clipping, stroke and alpha;
  default colors stay identical across themes and selection. No new dependency.
- Verification passed: rendered light/dark SVG preview inspection, deterministic
  generation, SVG/XML geometry/paint equivalence, formatting, source line lengths
  and final diff review.
  Added runtime palette regression; build/emulator checks remain unrun due to
  the previously reported workspace-credit approval failure.

## Reference progress-bar highlight, 2026-12-31

- Replaced chart fill gradients with a solid palette color and a thin rounded
  highlight inset from the top and both ends, matching the supplied reference.
  Highlight thickness, inset and strength remain theme tokens. Short fills keep
  the highlight within their bounds; zero fills draw no highlight.
- Updated pixel coverage to check the inset shine and unchanged base above/below.
  Verification: ktfmt, source line lengths and final diff/whitespace review.
  Build/emulator tests remain blocked by the workspace-credit approval failure.

## Button icon slots and Home navigation, 2026-12-31

- SEButton accepts optional leading/trailing composable icon slots with shared
  sizing, spacing and enabled/disabled tint. Loading hides icons for the spinner;
  labels can wrap without pushing icons outside their button. Existing calls
  retain their defaults. Storybook exposes both icon toggles.
- Home Explore analytics and View activities use matching flat blue outlines
  and decorative, mirrored trailing arrows; Explore stays after the charts.
- Verification: formatting, line lengths, resources and final diff review. Added
  icon layout/loading/disabled regressions and updated Home navigation coverage.
  Build/UI tests remain unrun due to the workspace-credit approval failure.

## Activity timestamp placement, 2026-12-31

- Activity expense/settlement timestamps now sit centered beneath the action
  avatar in a bounded column. Long dates wrap; actor selection, date/time-zone
  formatting and screen-reader text are preserved.
- Verification: ktfmt, source line lengths and diff review/whitespace checks.
  Runtime verification remains blocked by the workspace-credit approval failure.

## Friend details, settlement layout and mascot audit, 2026-12-31

- Account friend cards only open profiles. Remove friend now lives in the member
  profile, with confirmation, pending/failed states and existing authenticated
  removal. Successful removal invalidates shared friend lists; failed removal
  keeps the friendship. Back/refresh are blocked during removal.
- Settlement names and portraits share equal-width centered columns. A dedicated
  longer arrow keeps its stroke/head proportions. The shared payment layout is
  used in suggested/recorded cards and the record settlement popup.
- Previously settled expenses have one outlined, tinted parent with a clickable
  header, divider and inset records/loading/retry content.
- Audited mascot usage and added missing primary empty/error artwork; see
  MASCOT_AUDIT.md for coverage and intentionally compact inline states.
- Added/updated profile removal, invalidation, avatar/name alignment and grouped
  checkpoint regressions. ktfmt, line-length/resource/XML/import checks and final
  diff review passed. Build/lint/emulator checks remain unrun because automatic approval
  review is blocked by the previously reported workspace-credit failure.

## Glossy chart bars, 2026-12-31

- Chart fills now have a static light upper sheen and subtle darker lower edge,
  clipped to their existing rounded bounds. Palette and single-color overrides
  remain supported. Shine strength, shading and shine extent are theme tokens.
- Updated palette regressions to isolate base colors; added a pixel regression
  for lighter tops and darker bottoms. Runtime verification remains blocked by
  the previously reported workspace-credit automatic approval failure.
- Verification: ktfmt, source line lengths and diff whitespace checks passed;
  build and emulator tests have not run for this change.

## Analytics filter sheet, friend actions and chart palette, 2026-12-31

- Detailed Analytics moves date presets/custom dates and currency into a filter
  bottom sheet. Drafts apply together on Apply; dismissal leaves the chart alone.
  Home keeps its currency selector and places Explore after its summary/chart.
- Empty account friends render an outlined card and Add Friend navigation. The
  dedicated Add Friend screen reuses invitation/share and paste-link flows.
  Friend cards now have compact padded footers, two-line names and a named trash
  action, retaining removal confirmation and post-success list updates.
- Bar and pie charts share an overrideable six-color theme palette. Bar callers
  may still explicitly request a single color. Labels/values remain accessible.
- Added/updated UI regressions for sheet open/apply/cancel, currency selection,
  Explore ordering, empty friends/navigation, named removal and bar colors.
- Verification: Kotlin parsing/formatting, line lengths, XML/resource checks and
  code/wiring review are available. Build, lint and emulator verification for
  this revision are NOT run: automatic approval review rejected the Gradle action
  because the workspace is out of credits. The workspace owner must refill credits
  before approved runtime verification can resume. Earlier runtime evidence does
  not verify these new UI changes.

## Current-month Home summary and preview refinements, 2026-12-31

- Home fetches month-to-date shares and shows Expenditure this month without the
  explanatory scope/all-time text. Weekly Spending over time remains; dedicated
  Analytics keeps its detailed copy and all-time total.
- Settlement portraits increase from 56 to 64 dp, including suggestions. Photo
  previews use consistent 4:3 edge-to-edge crops, compact caption/trash footers
  and full-photo viewing; removal no longer covers the image.
- Per the user's correction, eye whites/pupils/notches and widths are restored to
  the approved artwork. Only the mouth smoothing is retained. Re-enabled the
  approved eye/pupil geometry regressions alongside the connected-notch checks.
- Neutral retains a very slight rounded smile rather than a straight mouth.
  Verification is in progress with the account/friend/scroll-control changes.

## Account friends, stable navigation colors and smoother faces, 2026-12-31

- Navigation uses one configurable artwork palette in both themes, with profile
  artwork clipped inside its circle. Selection/surface colors remain themed.
- Account replaces Your space and Friends/QR actions with up to ten horizontally
  scrolling friend cards. Cards open profiles and confirm removal. Shared state
  retains rows on failure; authenticated DELETE /api/friends/{id} is mutual and
  idempotent and leaves groups/expenses untouched. No migration is needed.
- Common eyes/pupils and smile endpoints use analytic ellipses and rounded cubic
  masks. Source SVGs, runtime vectors, preview and curve audit regenerate together
  through smooth_expressions.py; persisted avatar/expression IDs stay unchanged.
- App scroll-to-top is wired only on Activity and group Expenses. The library API
  remains available. Backend friend regressions passed with race detection;
  Android verification and final review are in progress.

## Typography, themed navigation and activity actors, 2026-12-31

- Apply a consistent 87.5% typography scale across roles, interpreting the user's
  examples as guidance rather than changing only three fixed sizes. Title-medium
  text uses Medium weight; payment-direction messages use that shared role.
- Navigation illustrations use theme container/foreground pairs in both themes.
- Transaction responses now include an optional actor (recorded-by user and saved
  avatar) independently of the payer. Activity/Home cards use that actor; older
  responses safely fall back to the payer without claiming they are the recorder.
- Scope remains personal: expenses paid/shared by the viewer and settlements
  sent/received within current groups. Other group activity is not added silently.
  Transaction regressions passed with race detection, including a recorder's
  saved avatar differing from the payer and unchanged personal/membership scope.
  App/Storybook builds, lint and all 24 JVM tests passed. All 18 Home/Activity
  regressions passed, along with three shared-component checks covering icon
  visibility in 16 light/dark selection combinations, large text and tab behavior.
  Formatting, line lengths, whitespace and final review passed. Actor display
  requires the updated transaction API; older responses retain the payer fallback.

## Server FTUJ progress and compact layouts, 2026-12-31

- Migration 015 stores versioned guide completion by user, independent of auth
  sessions. Authenticated GET/PUT /api/me/first-use endpoints are isolated and
  idempotent. Android fetches server progress before showing guides, merges old
  local completions and uploads unsynced dismissals on the next successful load.
  Fresh offline installations suppress guides until progress can be checked.
  Backend deployment/migration is required; offline unsynced progress cannot
  survive erasing the device before it reaches the server.
- Reduced shared Figtree sizes to 80% of the baseline, including headings, and
  reduced navigation artwork to 26 dp with distinct Home/account color layers.
  Account artwork has no large overlaid name; identity appears once below it.
- Activity and recent activity again use outlined cards with the smaller shared
  corner shape and large payer avatars. Home leads with a personal bar summary
  and text navigation action; recent activity follows. Detailed analytics keeps
  its pie chart. Settings/detail sheets use consistently full-width content and
  management actions.
- Backend authorization/idempotency integration test passed with race detection.
  PostgreSQL migration regressions and Go vet passed. App/Storybook builds, all
  three lint tasks and 24 JVM tests passed. All 32 app regressions passed, then
  all seven Home checks (33 distinct app checks) and the final server-cache
  failure regression passed. All 24 shared-component emulator checks passed.
  Coverage includes fresh local storage, local-progress upload, account isolation,
  failed upload caching, logout teardown, chart order, restored avatars, sheet
  scrolling/actions and smaller type. Formatting, whitespace, line lengths and
  final code review passed. No production deployment or commit was performed.

## Persist FTUJ dismissal across immediate logout, 2026-12-31

- Dismissal previously scheduled a Room write in the session ViewModel scope;
  immediate session disposal could cancel it after the tooltip disappeared.
  Start the short local write undispatched and protect it from cancellation,
  capturing the account ID before saving. API requests remain cancellable.
- The persistence regression now clears the ViewModel immediately after dismissing,
  before waiting for Room, then reopens storage and checks account isolation.
  App/test APK builds, app lint, all 24 JVM tests and all four FTUJ emulator
  regressions passed, including immediate teardown, reopened persistence,
  account switching and large-text guide interaction. Formatting, line lengths,
  whitespace and final diff review passed. No schema or backend change is needed.

## Reference-driven surface and layout refinement, 2026-12-30

- Added inset button rims and a soft face variant; routine flat actions remain
  flat. Cards now support visible outlines and an attached header slot. Added
  SEPlanCard with host-owned offer copy, illustration, benefits and action, plus
  a Storybook example; this does not introduce subscriptions or billing.
- Profile/editor stages use rectangular artwork on the selected background;
  identity avatars retain circular Full/Head support. Avatar groups show up to
  three identities with size-proportional overlap and configurable visible count.
  Editor choices use two columns and visible unselected outlines.
- Restored full Figtree type sizes, strengthened outline tokens and enlarged tab
  artwork. Original navigation illustrations retain theme colors, with a filled
  blue selection indicator. Account identity/actions are grouped beneath a named
  hero; QR opens the existing friend-invitation sheet. Activity metadata is grouped
  while amounts and payment direction remain explicit and avatars stay removed.
- App/Storybook and test APK builds, all three lint tasks and all 24 JVM tests
  passed. The 26 app regressions passed; all 15 affected screen checks passed
  again after rendered-profile review. All 24 design-system checks passed across
  runs (one modal window-focus failure passed on isolated retry); the final six
  avatar/plan checks also passed. Coverage includes dark large text, press/cancel,
  tab selection, card contrast, avatar framing/overlap, profile/editor actions,
  activity and Home. Reviewed the rendered profile and corrected portrait
  alignment. Formatting, line lengths, whitespace and final diff review passed.
  No dependency, migration, billing integration, commit or push was added.

## Dedicated personal analytics and simple activity rows, 2026-12-30

- Home keeps a compact personal spending summary and an Explore analytics action.
  The new Analytics destination owns its date filters and full category pie and
  weekly trend charts, reusing the same currency-separated share calculations.
- Added 30-day, 90-day, year-to-date and custom date ranges, with an inclusive
  end date and the existing API limit of 366 days. Currency selection never
  combines money across currencies. Applied dates survive saved-state recreation;
  filter changes cancel earlier requests and explicit refresh retains loaded data
  on failure. Confirmed ledger/membership changes coalesce during requests.
- Recent activity and Activity use plain rows separated by the shared divider,
  with payer faces removed. Payment-direction text and accessible amounts remain.
- Existing authenticated personal-analytics API already supports the date filters;
  no backend change or new dependency is needed. App/test APK assembly, app lint
  and all 24 JVM tests passed. The 21-test app run passed, followed by all six
  final Home checks (22 distinct app regressions), including date/currency
  filters, saved dates, retries, invalidation coalescing, guidance and payment
  direction without avatars. Kotlin formatting, line lengths, whitespace and
  final diff review passed.

## Personal Home analytics and avatar sizes, 2026-12-30

- Home now contains only Recent activity and Analytics. Removed the obsolete
  greeting/group-balance UI, group pagination and counters from its ViewModel,
  unused arguments/resources and tests tied to the removed section. Updated its
  first-use guide to anchor to recent activity and explain the new analytics.
- Existing GET /api/me/analytics supplies allocated expense shares across current
  groups, with separate currencies. Home shows the last 30 days and all-time
  share totals, a category pie chart and seven-day spending bars. Exact minor-unit
  strings remain BigDecimal until display-only chart fractions are calculated.
- Added SEPieChart with a readable value legend, theme colors/dimensions and a
  Storybook example. Missing/malformed data is unavailable rather than zero;
  explicit refresh/retry and guarded foreground polling preserve loaded data.
  Personal analytics uses the existing account-scoped offline snapshot cache.
- Added Small/Medium/Large avatar presets and group sizing. Groups default to
  Small, Activity/recent-activity payer avatars use Medium, and existing custom
  modifier sizes remain supported. Storybook exposes the presets.
- Backend personal-analytics authorization/share/currency regressions passed with
  race detection. App/Storybook and test APK builds, all three lint tasks and 23
  JVM tests passed. All 14 targeted app regressions and six design-system
  emulator tests passed, covering separate currencies, malformed amounts,
  refresh/polling, first-use guidance, avatar presets and accessible chart legends.
  Kotlin formatting, source line lengths, whitespace and final diff review passed.
  No new dependency, migration or backend deployment is required.

## Full circular avatars and overlapping groups, 2026-12-30

- SEAvatar defaults to full artwork inside a circular, square viewport. All app
  identities, profile/editor previews and group avatars use circles and full
  framing. The existing shape parameter and cropped Head framing remain usable.
- Avatar groups overlap using theme spacing and separating surface-colored
  borders. Added an optional framing argument so groups also retain cropped
  support, without changing member counts or their accessible description.
- Storybook defaults to full framing for both components and offers a Crop to
  head control. Its new preference is appended to the existing saved-state format.
- App/Storybook and test APK builds, all three lint tasks and 21 JVM tests passed.
  All 14 avatar emulator checks passed, including default/full equivalence,
  circular clipping, retained cropped framing, overlap and large overflow counts.
  Nine profile/editor/group app regressions passed. Kotlin formatting, source
  line lengths, whitespace and final diff review passed. Avatar IDs and saved
  configurations are unchanged; no backend change or migration is needed.

## Expense form controls and full profile avatars, 2026-12-30

- Added shared SETextArea with tokenized multiline height, editable/read-only/
  disabled/error states and a Unicode character counter. Expense notes show
  `0/5000 chars` and retain the existing save validation. Added a Storybook story
  with text, state and text-size controls.
- Form and detail photos use a horizontally scrolling gallery. Removal uses an
  accessible trash icon on each form thumbnail. Add photo uses a short label,
  neutral outline and no elevation; file guidance appears separately.
- Scroll-to-top now appears for any backward scroll, clears focused input and
  hides the keyboard before scrolling. Floating controls avoid the IME and the
  expense form's measured footer, including variable text/error heights.
- Restored full artwork in Account and member-profile heroes. Compact identities
  and the avatar editor retain cropped mode.
- App/Storybook builds, all three lint tasks and 21 JVM tests passed. Five
  design-system emulator checks passed for multiline/Unicode counters, disabled
  input and short/list scroll-to-top behavior. The four final form/gallery
  checks passed, including focused-input/footer positioning and horizontal trash
  removal; detail, profile and guidance regressions also passed in the broader
  run. Corrected the scroll test to scroll before expecting its control.
- Kotlin formatting, source line lengths, whitespace and final diff review
  passed. No backend change, migration, commit or push was needed.

## Cropped avatars, settlement payers and photo previews, 2026-12-30

- Avatar and avatar-stage defaults use cropped square portraits (`Head`). App
  identities, groups, pickers, profiles and builder previews use cropped mode.
  Full artwork remains available through `Full` and a Storybook control;
  persisted avatar configuration is unchanged.
- Activity and Home settlement cards show the actual payer's avatar on the right.
  The authorized transaction response includes an optional saved payer avatar,
  with compatible defaults for older servers, profiles and cached responses.
- Uploaded photos appear as tappable previews in the expense form and saved
  details. Both use the existing group-authorized download endpoint and a shared
  sampled decoder, with loading, retry and full-view behavior. No migration or
  new dependency is needed.
- Backend Activity regressions passed with race detection; Go vet passed. App,
  Storybook and test APK builds, all three lint tasks and 21 JVM tests passed.
- All 23 app regressions and 12 avatar emulator checks passed. The five final
  photo checks also passed after the last sizing/decoding adjustment, including
  large-text dark-mode retry, upload/view/removal and saved-detail thumbnails.
  Full-artwork reference geometry remains verified. Formatting, line lengths,
  whitespace and final diff review passed. No backend deployment was performed;
  saved payer avatars require the updated API.

## First-time user journey integration, 2026-12-30

- Added contextual SEFTUJ guides on Home's View groups action, the Groups add
  button and group-detail tabs. Copy covers groups/invitations, Activity,
  expenses, members and recording payments made outside SplitEasy.
- Done, Skip these tips, outside taps and Back dismiss the current screen's
  guide. Progress is versioned and stored per account in the existing local Room
  snapshot table, separate from API cache keys; no schema/backend change or new
  dependency is required. Clearing app data resets the guides.
- A session-scoped ViewModel loads progress before showing tips and retains
  dismissals during navigation. Only the current destination can show a guide;
  invitations, sharing, group confirmation and settings sheets suppress tips.
- App/test APK assembly, lint, 21 JVM tests and eight emulator checks passed.
  Device coverage includes finishing/skipping, large-text dark-mode navigation,
  persisted completion after reopening storage, account switching and existing
  Home/checkpoint regressions. Kotlin formatting, line lengths, whitespace checks
  and final diff review passed.

## Commit verification, 2026-12-30

- Reviewed the combined backend and Android changes, including authorization,
  financial transactions, idempotent offline replay, account-scoped caches,
  cancellation, Compose state, theme tokens and API/migration compatibility.
- Fresh disposable PostgreSQL tests passed with race detection and migration
  checks; Go vet passed. App/Storybook assembly, 21 JVM tests, instrumentation
  compilation, all three lint tasks and 14 focused app emulator checks passed.
- Design-system emulator checks passed for the offline banner, light/dark card
  contrast and slide-button confirmation/accessibility interactions.
- Kotlin/Go formatting, source line lengths and staged whitespace checks passed.
  Root scratch text and unused generated artwork are excluded from the commit.

## Outline media picker action, 2026-12-30

- Changed the expense editor's Add photo action to the shared neutral outline
  button style. Photo selection and the three-photo limit remain unchanged.
- Verification: app debug compilation, lint, source line lengths and scoped diff
  checks passed. Reviewed the final change; no device visual check was run.

## Expense notes and photos, 2026-12-30

- Added notes (5000 characters) and up to three JPEG/PNG photos per expense,
  each limited to 5 MB and 40 megapixels. Photos upload through group-authorized
  endpoints and are stored in PostgreSQL. Migration 014 adds notes/photo storage.
- Android supports adding/removing photos, multiline notes, editing and viewing
  saved content. Newly selected photos require an upload before saving.
- Existing queued expenses and old clients retain their expense contract.
- PostgreSQL-backed backend suite, migration checks, upload/read authorization,
  Android build/lint, 21 JVM tests, expense details/history emulator checks and
  notes/photo visibility checks passed. Formatting and final diff review passed.
- Migration 014 was tested in an isolated database. Apply it when updating the
  running backend. Newly uploaded photo bytes are currently retained in the DB
  even when removed from an expense.

## Offline banner and Activity reads, 2026-12-30

- Added SEBanner with theme tokens and accessibility announcements, a Storybook
  preview, and an app-provided banner below shared screen top bars. The app
  observes validated default-network connectivity while its UI is active.
- Activity pages now persist per account, cursor, filter and date range through
  the existing Room cache, with cached reads on transport failure.
- App/Storybook builds, app/design-system lint, 21 JVM tests, Activity cache
  restoration/account-isolation and banner placement emulator checks passed.
  Formatting, source line lengths and final diff review passed.

## Offline expenses in existing groups, 2026-12-30

- Room persists account-scoped group pages, member lists, expense history,
  balances and settlements under the app’s no-backup directory.
- Expense creation and removal queue on transport failures. WorkManager retries
  using the original create key or delete version. The group screen shows pending
  changes and rejected operations. Removing a pending creation resolves the
  original create before deleting its server record.
- Offline access requires previously loaded group data. Standalone friend
  expenses have no server endpoint. Editing and settlement submission stay online.

## Avatar package imports, 2026-12-30

- Completed the `components.avatar` package move for `SEAvatarStage`, restored
  shared component imports in the builder and label, and removed stale imports
  from the avatar group.
- Updated avatar imports in the theme, app, Storybook and existing tests. Avatar
  theme/tests now use explicit component imports. Rendering and persisted avatar
  IDs are unchanged.
- App/Storybook builds, design-system test APK assembly, app instrumentation-test
  compilation, 21 JVM tests, app/design-system lint, ktfmt, line lengths and final
  diff review passed. Emulator tests were not run for this import-only change.
  Existing avatar annotation-target compiler warnings remain.

## Remove Android gamification, 2026-12-30

- Removed badge/streak UI, achievement state and fetches, DTOs, API/repository
  methods, localized copy, SVG assets and the feature-specific UI tests/fixtures.
  Removed the now-unused Coil Compose/SVG dependencies and catalog entries.
- This supersedes the earlier Android badge/streak implementation entries below.
  Backend award logic, migrations and demo data remain intact; financial
  settlement history, its settled-up mascot and ordinary avatar groups remain.
- App/test APK assembly, lint, 21 JVM tests, 30 Home/navigation/polling/checkpoint
  emulator checks, formatting, line lengths and diff checks passed. APK inspection
  confirmed no SVG assets, achievement classes or Coil classes are packaged.
  Installed the updated debug build on the emulator.

## Circular avatar-group backgrounds, 2026-12-30

- Grouped avatars now sit on a simple themed circle with an outline separating
  overlapping members. The overflow count uses the same treatment. Group size,
  member previews, overflow sizing and the single accessible description remain.
- The shared component updates Groups, Home and the existing Storybook example.
  App/Storybook builds, design-system lint, ktfmt, line lengths and diff checks
  passed. No emulator/device was connected for installation or visual checking.

## Local badge and streak demo data, 2026-12-29

- Applied migration 013 to the local development database and restarted only this
  workspace API on port 8090 with the updated build.
- Created group 7, Badge & streak demo, for the requested existing account, with
  two clearly named dummy members, four INR expenses and two settlements. All
  balances are zero. Only newly created demo records were backdated together to
  show seven observed UTC debt-free days; existing ledger records were unchanged.
- Normal ledger/award helpers generated Instant Settler and Debt Ninja evidence;
  current expense totals qualify the owner for Banker. Receipt Hawk remains
  unavailable. The actual authorized achievement handler verified all states
  before the seed transaction committed. No verification session was retained.
- Removed the temporary opt-in seed helper from the repository. The restarted API
  passed health and authenticated-route availability checks.

## Single settled-history loader, 2026-12-29

- Suppressed the shared busy indicator while settled history owns its inline
  loading indicator. Existing request locking, retry and pagination remain intact.
- Added a screen-level regression check for one indeterminate loader while the
  Previously settled section is expanded. All three checkpoint emulator checks,
  app/test APK builds, lint, formatting, line lengths and diff checks passed.

## Centered status feedback and balanced expense rows, 2026-12-29

- Centered screen/section error and empty-state messages across the app; centered
  standalone loaders within their available width and the initial group loader
  within the full content area. Existing inline form supporting text and embedded
  icons retain their contextual alignment. Group retry art/text share a centered
  column. Confirmed empty expense lists use centered mascot artwork.
- Expense cards now pair description with an end-aligned amount, then payer
  identity with a localized expense date. Existing card actions, payer profile
  navigation, currency formatting and RTL alignment remain available.
- The standalone-card visual review exposed inherited black text on dark cards.
  SECard now supplies its matching surface foreground while preserving explicit
  child colors. Light/dark rendered-pixel checks cover both card variants.
- App/Storybook/test APK builds, lint, formatting/line checks and 21 JVM tests
  passed. All 69 app regression checks and nine design-system rendering/button/
  slide checks passed. Three final SVG/card checks passed; the regenerated
  expense-row screenshot was visually inspected after fixing dark-card text.

## Group achievement replacement, 2026-12-29

- Replaced XP/levels and first-action badges with the supplied seven SVGs bundled
  unchanged. Backend owns eligibility; Android owns artwork/localized labels.
- Added membership-scoped group achievements, UTC debt-free streaks, Clear Slate,
  Instant Settler, Banker and Debt Ninja. Receipt Hawk remains unavailable until
  itemized receipts exist. Award evidence commits with settlements and undo
  cascades it; Banker recalculates after edits/deletions. See backend rules.
- Migration 013 is required. Existing migrations/data are preserved. Settlement
  awards begin with deployment; streaks use observable ledger-event history.
- Uses Coil SVG decoding without raster assets or VectorDrawable conversion.
  Coil is pinned for compatibility with the existing Kotlin toolchain.
- Backend tests passed against disposable PostgreSQL with race detection, plus
  vet and final authorization/rules/OpenAPI checks. Android app/test builds,
  lint, 21 JVM tests and 31 initial SVG/achievement/navigation emulator checks
  passed. All seven bundled SVGs match the supplied files byte-for-byte.
- Receipt Hawk remains deferred by user choice. UTC is the documented streak
  timezone. Full group-history replay is a known optimization opportunity.

## Slide to record settlement, 2026-12-29

- Added SESlideButton to the design system and Storybook with enabled, label,
  theme/text-scale controls and reset. Physical LTR dragging confirms on release
  near the end; incomplete/cancelled drags reset, and completion latches once.
  Keyboard and accessibility activation remain available.
- Settlement confirmation uses the slide control, keyed by validated amount to
  reset a changed draft. Existing payment validation and permissions are retained.
- App, design-system test APK and Storybook assembly, app/design-system lint,
  ktfmt, line lengths and diff checks passed. All five emulator interaction tests
  passed: partial/full drags and one-shot confirmation, physical LTR in RTL,
  disabled input, keyboard Enter and accessibility activation. No live payment
  was recorded and no separate light/dark visual review was performed.

## Settlement payment alignment, 2026-12-29

- Aligned sender avatar, arrow and recipient avatar in one row, with the amount
  directly above the arrow. Kept member names, profile actions and RTL mirroring.
- App debug assembly, lint, ktfmt, line lengths and diff checks passed.
  No device visual check was run for this alignment adjustment.

## Four UI quick wins, 2026-12-29

- Centered settlement confirmation, removed duplicate explanatory text, and brought
  payment avatars together. Empty balances and settlement history reuse mascot art
  without celebrating an unpaid group. Existing confirmation validation is retained.
- Added scalable first-expense and first-settlement badge assets on Home. Locked
  and unlocked status remains readable and the backend remains authoritative.
- The invitation page now has responsive light/dark styling, Figtree and mascot
  assets embedded in the API binary, escaped invitation text and a same-origin CSP.
  Asset serving uses an explicit allowlist; invitation acceptance remains explicit.
- Removed the four completed items from TODO. App/test APK assembly, 21 JVM tests,
  four Home/badge/ledger emulator tests, lint, ktfmt, line lengths and diff checks
  passed. Invitation asset/escaping tests and Go vet passed. Browser preview was
  unavailable, so the web page still needs a visual check in a real browser.

## Foreground expense polling, 2026-12-29

- Home, Groups, Activity and group details poll their existing authorized read APIs
  every 30 seconds while the destination is current and resumed. The first tick
  waits 30 seconds, avoiding duplicate initial loads. An overdue tick runs when
  the still-composed screen resumes. Navigation/pause cancels in-flight poll reads;
  no background worker, push setup, backend change or new dependency is required.
- Automatic refreshes preserve visible pages, filters, dates, cached content and
  loading indicators. Normal requests take precedence over older poll responses.
  Failed polls keep cached data and back off to 60, then at most 120 seconds;
  successful polls restore the normal interval. Failed initial loads still need
  explicit retry. This is an authorized exception to change-only refetching.
- Reused Home overview loading, group-page fetching and recent-group validation;
  consolidated ledger reloads after reads/mutations and removed duplicate DTO
  imports. Optional analytics/budget errors retain their previous data while core
  ledger changes can update. Local save events remain for immediate feedback.
- Polling fetches all currently loaded pages, so requests grow with pagination;
  a server revision/conditional-read endpoint remains a future optimization.
- Verification: app/test APK assembly, all 21 JVM tests, all 26 navigation/polling
  emulator checks, lint, ktfmt, source line lengths and the scoped diff check pass.
  Coverage includes lifecycle cancellation, retry backoff, remote edits/deletions,
  checkpoint changes, pagination, filters, initial failure guards and stale polls.
  The backoff test uses Compose's clock, which drives LaunchedEffect delays.
  Lint retains existing dependency/resource/Compose warnings outside this change;
  the repository-wide diff check still reports existing trailing spaces in TODO.
  Transport tests use in-memory API fixtures; no live two-device check was run.

## Settlement checkpoints in Expenses, 2026-12-29

- Added an atomic backend checkpoint when every group member is balanced. Partial
  payments preserve earlier coverage; insertion IDs keep new/backdated expenses
  current. Covered edits/deletions and payment reversals invalidate and recheck
  coverage. Existing post-settlement expense-edit restrictions are preserved.
- Migration 012 backfills currently balanced groups under a write lock; baseline
  dates reflect migration time. The new authorized expense-history read returns
  checkpoint metadata and separate current/covered pages. Bound pages reject
  changed checkpoints; existing expense APIs remain compatible.
- Extracted GroupExpenses and added a collapsed Previously settled section with
  check icon, localized count/date, accessible expanded/collapsed state and an
  animated chevron. Covered expenses load on demand and retain normal details.
  ViewModel-owned guards preserve covered pages and prevent retry loops; stale
  coverage is cleared before reloading. Older APIs use the ordinary expense list.
- Verification: full Go/PostgreSQL tests passed with race detection, plus vet and
  API-contract checks. Android assembly, JVM tests, native-test compilation and
  lint passed. All 24 native tests passed, including checkpoint collapse/reset,
  lazy pagination/cache, failure/retry and invalidation, plus existing group and
  expense-detail regressions. Reviewed native screenshots of both section states.
  Source formatting and line-length checks passed. Atlas needs the updated
  backend and migration 012; no remote deployment was performed.

## Settlement payment card composition, 2026-12-29

- Replaced the inline payment row with a focused `SettlementPayment` composable:
  names at opposite top edges, amount and directional arrow centered below, then
  transparent avatars at opposite bottom edges. Avatar profile navigation and
  current-account You labels remain available. Names can wrap at larger text sizes.
- Record settlement spans the suggested-payment card width and retains the
  existing payer/owner permission check and confirmation flow.
- Removed Undo settlement UI, confirmation copy and the unused ViewModel/repository
  action. Existing backend API compatibility is preserved.
- App assembly, JVM tests, native-test source compilation, lint, formatting/line
  checks and `git diff --check` passed. No device visual check was run.

## Group footer, descriptions and search icon, 2026-12-29

- Moved Join from invite after the group cards and pagination as the list footer.
- Removed currency-code subtitles from group cards, Home activity, group details,
  expense group selection/header and invitation previews. Member-count subtitles
  share localized singular/plural copy. Currency selection and money handling
  continue to use the group's stored currency.
- Added a search icon through the existing `SETextField.leadingIcon` slot.
- App assembly, JVM tests, native-test source compilation, lint, formatting/line
  checks and `git diff --check` passed. No device visual check was run.

## Horizontal settlement identities, 2026-12-29

- Removed the extra avatar group from payment identities. Suggested settlements,
  recorded settlement cards and the confirmation now show sender and recipient
  side by side with a directional arrow. Equal-width identity slots retain
  transparent individual avatars, You labels and member-profile navigation.
- The arrow mirrors for RTL. App debug assembly, lint, Kotlin formatting,
  source line-length checks and `git diff --check` passed. No device visual check
  was run for this layout adjustment.

## Repository formatting and final verification, 2026-12-29

- Wrapped handwritten Kotlin/Gradle scripts to 100 columns and other source to
  120, including Go, Python generators/tests, SQL, YAML and TOML. Added root
  `.editorconfig`, `docs/CODE_STYLE.md` and a standard-library line-length checker;
  all 250 checked source files pass. Bundled/generated assets and resource data
  remain outside the source-wrapping scope.
- Kept Python ASTs and parsed Compose/version-catalog values unchanged. SQL
  formatting changes whitespace only; existing migrations retain their behavior.
  Kotlin formatter, Black, gofmt, Python syntax and checker boundary checks pass.
- Final review localized the avatar overflow count, added singular member copy
  and allowed the count badge to grow with large text. Added tests for a 100-member
  count at 200% font scale and the single-member description. Fixed a test wait
  that could observe completion before a queued refresh finished.
- After the broad 58-test device regression pass, the final 22 targeted device
  checks passed. Final app/Storybook builds, app JVM tests and lint across app,
  design system and Storybook passed. The formatted backend passed all tests with
  PostgreSQL/race detection and vet. No new migration or image publication is
  part of this change; Atlas needs the updated backend for group summaries.

## Member groups, identity labels and Home balances, 2026-12-29

- Added `SEAvatarGroup`: three transparent head previews and an overflow count,
  with one accessible description. Used on group cards, Home balance cards and
  payment suggestions; Storybook includes an overflow toggle.
- Group list/get responses now include member previews/count and exact all-time
  viewer owed/receivable amounts in minor units. Bulk queries use a consistent
  paginated snapshot, exclude private fields and preserve currency boundaries.
  Home loads pages without per-card requests, keeps cached pages on errors and
  re-entry, and coalesces confirmed-change invalidations during requests.
- Shared member labels substitute You for the signed-in identity, including
  expense choices and settlement labels. Activity defaults to week view and no
  longer calls settlements between other people payments to the viewer.
- Removed these four completed items from TODO. Included the preceding approved
  bottom-tab outline, ripple and avatar-background changes and existing thinner
  border tokens in the Android commit.
- Verification: 58 native Android tests passed, including new Home/identity/count
  checks and existing Activity, navigation, group, expense and social regressions.
  App/Storybook builds, app JVM tests and app/design-system lint passed. Full Go
  tests passed against disposable PostgreSQL with race detection, plus vet and
  final group-summary checks. No database migration is needed for the summaries.

## TODO audit, 2026-12-29

- Removed the completed invitation-link/QR integration item from the root TODO.
  Short join codes remain separate pending work. Confirmed the activity calendar
  still starts in month view, Home has no per-group owed/receivable summary, and
  member labels do not consistently substitute You. Other pending notes remain.
- Documentation-only audit; checked current source and `git diff --check`.

## Transparent member avatars, 2026-12-29

- Added a background-visibility option to `SEAvatar` and disabled it for compact
  member identities, friend rows and group friend pickers. Profile stages and
  avatar-editor previews retain the configured background; saved avatar data is
  unchanged.
- App and Storybook Kotlin compilation, design-system lint and
  `git diff --check` passed. No device visual check was run.

## Press feedback, 2026-12-29

- Disabled the platform indication in `SEPressable` for flat and raised controls.
  Custom depth/shine animation, focus/hover outlines, interaction events and
  Foundation click/accessibility behavior are retained.
- Design-system Kotlin compilation, lint and `git diff --check` passed.

## Bottom-tab highlight alignment, 2026-12-29

- Centered the square outlined selection indicator in each equally weighted tab
  slot, retaining the sliding animation and RTL positioning. The stroke is inset
  to avoid clipping; the selected background remains transparent.
- Verified design-system and app Kotlin compilation, design-system lint and
  `git diff --check`. No device visual check was run for this adjustment.

## Continuity and working rules

Read this file before implementing SplitEasy features. Update the checklist, verification evidence, and next step after each milestone. Check the working tree first and preserve unrelated user changes. Make the smallest effective change and preserve existing API compatibility.

## Product objective

Build a native expense-sharing app that makes organizing shared finances feel rewarding. The core journey is group creation, expense entry, accurate splits and balances, settlement, and a readable history. An original mascot and optional progression should celebrate organization and collaboration. Financial information stays clear and authoritative, and expense entry stays fast.

## Current project

- Android: `client/mobile/android`, package `com.sandesh.spliteasy`; Kotlin, Compose, Material 3 starter exists. Authentication/navigation and the online Groups/Create Group flow are implemented; see dated verification below.
- Backend: existing Go/PostgreSQL API in `backend/`, including authentication, groups, splits, balances, settlements, analytics, and budgets. Reuse it.
- API source of truth: `backend/internal/apidocs/openapi.json` and `backend/README.md`.
- Work in backend first, then Android. Do not mark functionality complete based only on scaffolding.

## Agreed architecture

- Native Kotlin, single activity, Compose + Material 3.
- MVVM only with unidirectional data flow: UI actions -> ViewModel -> concrete repository -> API/local storage; immutable StateFlow UI state flows back to the screen.
- Keep the architecture simple: no domain layer, repository interfaces, binding-only modules or use-case wrappers. Add abstractions only for a demonstrated need and with user agreement.
- Concrete repositories coordinate API/local storage. Reuse existing DTOs where sufficient; do not duplicate models or add mappers solely to enforce layer boundaries.
- Coroutines + Flow; lifecycle-aware collection. Preserve cancellation; do not swallow CancellationException. Use IO for blocking work and Default for expensive calculations.
- Hilt for dependency injection; Room for local data; existing Keystore-backed SessionStore for session persistence; Retrofit/OkHttp + Kotlin Serialization for HTTP; WorkManager for durable sync. Select preference storage only when a feature requires it.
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

- Current bottom navigation: Home, Groups, History, Account. The target is Home, Groups, a prominent central Add Expense action, Rewards, and Profile. Add the destinations as their flows become usable, and preserve tab state and Back behavior. Keep personal History reachable from Home when it moves out of the bottom bar. Friends and any broader activity feed still depend on backend contracts.
- Core journey: sign in -> create group -> add members -> add expense -> view balances -> record settlement.
- MVP: equal/exact splits, one supported currency per group, manual settlement recording, offline reads and drafts, explicit sync status.
- Store money as integer minor units (`Long`) plus currency; never floating point. Match backend rounding and supported amount bounds, including JPY precision.
- Backend currently supports percentage splits too; expose them after core flows work.
- Match Expense-Version conflict handling, membership checks, and restrictions on editing expenses after settlements.
- Verify endpoint support before implementing Friends, invitations, or Activity: dedicated endpoints are not assumed to exist.
- Later financial scope: percentage and shares, receipts, recurring expenses, conversion, payment integrations, expanded analytics and budgets UI. Verify shares, notes and receipt storage contracts before exposing those controls.

## Current screen and API audit

“Integrated” means a reachable Android screen calls the existing repository/API for its current scope. Backend-only features still need Android navigation, screens and data wiring.

| Area | Current Android coverage | Backend coverage and gap |
| --- | --- | --- |
| Welcome, Sign In, session restore and logout | Integrated. Welcome and startup are local surfaces. Sign In, session expiry and logout are wired. | Login, logout, and registration are integrated. Registration returns to Sign In with the email prefilled. |
| Home | Integrated for recent expense and settlement counts and Groups/History shortcuts. The counts cover up to 20 transactions. | Uses personal transaction history. Active-group summaries, a personal outstanding-balance overview, and notifications are not part of the current Home integration. |
| Groups and Create Group | Integrated for listing, refresh, pagination, and creation with name and currency. | Cards open Group Details. Settings and member management use the existing backend routes, including a registered-user directory. |
| Expense entry, list and details | Home and Groups expose Add Expense through a FAB and open a group picker. Group Details opens the editor with the group preselected. Groups include expense listing, detail and permitted edit/delete actions. | Group expense CRUD supports equal, exact and percentage splits, plus date and category. Create supports idempotency. Edits and deletes require `Expense-Version`. Shares, separate notes and receipt upload need a contract. |
| Balances and Settle Up | Group Details shows balances, suggested payments and settlement history. Eligible users can confirm an external payment and undo the latest settlement. | Per-group balances, suggested payments and settlement create/list/undo exist. Home does not aggregate a user's outstanding balances across groups. Keep future totals separate by currency. |
| Personal History and group activity | Personal History is integrated with filters, refresh and cursor pagination. There is no group Activity tab. | Personal transaction history is available. A dedicated group activity feed is not part of the current API. |
| Account/Profile | Integrated for name, email, member-since, refresh, logout and a custom layered avatar editor. | Uses `GET /api/me` and versioned `PUT /api/me/avatar`; the session cache retains saved avatars. Other profile editing remains outside this integration. |
| Analytics and budgets | Group Details shows a 30-day spending summary and group budgets. Owners can create, edit and delete budgets. Advanced charts and CSV export have no Android UI. | Group analytics, balance history, settlement summaries, budgets and CSV export are supported by the backend. |
| Friends, invitations, notifications and offline sync | No integrated Android flows. | The user directory and direct group member addition exist. Friends/invitations and notifications have no dedicated routes. Durable offline writes require app persistence and operation-specific retry guarantees. |
| XP, streaks, achievements, quests, Rewards and challenges | Deferred. No Android flows. | No gamification routes or persistence. Keep the future server-backed design below. |
| Remote UI configuration | Local theme defaults and overrides are in use. | Neither a `/api/ui` route nor Android fetching/mapping exists. |

The online ledger is the delivery focus. Follow with Home’s cross-group financial summaries and expanded analytics. Keep durable offline writes and gamification outside this slice.

Audit verification: Android debug build, unit tests and lint passed. Five targeted emulator tests passed for group creation, history filtering/refresh, profile, and session expiry. Backend integration and migration tests passed against disposable PostgreSQL.

## Product roadmap

Keep the existing Kotlin/Compose, Navigation 3, Hilt/MVVM, Retrofit, Go REST API, PostgreSQL and bearer-session architecture. The roadmap builds on the current theme and Figtree typography. Keep visual rewards to accessories, outfits, badges and celebration animations in this scope.

### Phase 1. Complete the online ledger and Home

- [ ] Extend Home's real recent-transaction counts into a dashboard with a greeting, the approved purple octopus mascot, active groups, and the viewer's outstanding balances. Show group imagery, member avatars/count, spending, the viewer's balance and an activity indicator when supported by authoritative data. Keep currencies separate and clearly label amounts owed and receivable. Add a notification entry point once notification behavior and contracts exist.
- [ ] Build Group Details with member management, imagery, settings, total spending and settlements, individual balances, settlement suggestions and Settle Up. Add Expenses and Activity views using the available contracts and add Progress when group challenges ship. Expense rows show the title, amount, payer, participants, date and the viewer's share.
- [ ] Build fast Add Expense from a group and the central action. Cover title, amount, group/currency, payer, participants, supported split method and date. Validate as the user types, preview each share, confirm before submission and use the existing idempotency contract. Ship equal/exact first, then expose percentage and add shares when supported. Add optional notes and receipt images once their contracts are ready.
- [ ] Complete expense detail, edits, deletion and settlement against the existing group-scoped endpoints. Reconcile group totals, balances and history after successful mutations. Keep ambiguous failures and version conflicts actionable. Use the same flow online before adding durable offline writes.

### Deferred. Server-backed progression and Rewards

Revisit after the online ledger journey, balance reconciliation and settlement flow pass end-to-end verification. Keep these as planning items until that milestone.

- [ ] Add a Go progression module backed by PostgreSQL, separate from ledger calculations. Start with persisted user progression and an XP event log keyed by user and validated source event. Make event recording and awards idempotent, including concurrent delivery and retries. Define how corrections and deletion affect eligibility before shipping.
- [ ] Configure XP awards and level thresholds on the server. Start with candidate XP values of 20 for adding a legitimate expense, 10 for a review or confirmation, 30 for settlement, 50 for a weekly quest and 100 for a group challenge. Reward only verified events and enable each award after its source flow exists. Plan ten levels with names, badges, thresholds and optional cosmetic unlocks.
- [ ] Add streaks based on qualifying organization activity. Define the server's timezone rules and how timezone changes affect day boundaries. Show current and longest streaks, active days, a weekly calendar and milestones at 3, 7, 14, 30 and 100 days. Evaluate optional protection separately. Keep participation optional and avoid pressure to spend or penalties for taking a break.
- [ ] Add achievement definitions and per-user progress/unlocks for expense tracking, group organization, settlement, streaks, collaboration and special events. Start with milestones such as First Expense, First Settlement and completed ledger reviews. Build Rewards with current level, XP, a collection of locked and unlocked achievements, and owned or available cosmetics with unlock requirements.
- [ ] Extend Profile with level/title, XP, streak, achievement count and group activity. Add cosmetic avatar customization such as hats, glasses and outfits. Keep reward eligibility independent of spending amounts, paid upgrades and access to financial features.
- [ ] Surface streak, level progress and an optional quest on Home when their data is available. Add one daily or weekly quest at a time, with an explicit progress target, time window and reward. Favor organization and review.

### Deferred. Cooperative challenges and mascot motion

- [ ] Add optional group challenges for activities such as reviewing a trip ledger, verifying shared bills or finishing a monthly ledger. Persist opt-in membership, progress and awards. Show individual eligibility and shared progress in Group Details. Avoid spending-based leaderboards.
- [x] Prepare static illustrations from the approved purple octopus reference. Welcome, empty groups, settled-up, expense-saved, empty-history and retry PNGs are available in app resources. The [asset catalog](../../../../assets/mascot/README.md) records previews, intended placements and exact generation prompts.
- [x] Integrate static illustrations on Welcome, Home, empty Groups/History, loading errors and confirmed settled group balances. Use theme sizes and existing semantic surfaces. Keep the expense-saved pose ready for future non-blocking feedback.
- [ ] Evaluate Rive separately when layered/vector artwork and animation states are ready. Future motion can cover idle and greeting states, confirmed expense and settlement celebrations, streak milestones, level-ups, empty states, inactive-group encouragement and error feedback paired with clear text.
- [ ] Use Compose for native navigation, card entrance, counters and progress animations. Keep confirmed expense/settlement and achievement celebrations brief and non-blocking. Respect reduced motion, keep gestures and expense entry responsive, and verify on a mid-range Android device. Adopt an additional animation dependency only if the existing tools cannot meet the need.

### Progression API and component boundaries

- Existing financial routes include `POST /api/groups/{id}/expenses`, `POST /api/groups/{id}/settlements`, group balances/analytics, and `GET /api/transactions`. Keep the published contracts and server-authoritative amounts.
- Proposed reads under `/api/gamification`: `/me`, `/progression`, `/achievements`, `/quests` and `/rewards`. Proposed actions: `POST /api/gamification/quests/{questId}/claim`, `GET /api/groups/{id}/challenges` and `POST /api/groups/{id}/challenges/{challengeId}/join`. Confirm membership, eligibility, idempotency and response shapes in OpenAPI before Android integration. Clients submit actions, and the server derives XP and unlocks from validated events.
- Extend the standalone design system and Storybook with focused reusable progress indicators, streak calendars, achievement and quest cards, reward cards and celebration feedback when they have consumers. Keep mascot assets, feature presentation, backend logic and local state separate. Previews can use sample fixtures, and production balances and progression require connected data.

### Final phase. Separate AI service — deferred

Build this last, after the existing product, offline, progression and mascot phases. This is future scope; no AI service or integration is implemented yet.

- [ ] Define the first AI use cases: candidates include natural-language expense drafts, receipt extraction, category suggestions and spending summaries. Choose the service stack and model provider when this phase begins.
- [ ] Build an independently deployable AI service behind the existing Go API. Keep Android on its current authenticated API path; the Go backend checks user/group permissions and shares only the data needed for the requested task. Keep provider credentials on the server.
- [ ] Keep ledger calculations and financial writes authoritative in the existing backend. Present AI-generated changes as editable drafts requiring user confirmation, then submit them through the existing validated, versioned and idempotent endpoints.
- [ ] Define service contracts, privacy/data retention, request limits, timeouts and cost controls. Verify output quality and failure handling before a gradual rollout; core expense-sharing flows must remain usable when AI is unavailable.

## Engineering checklist

Use the roadmap above to sequence delivery. Complete and verify the online ledger journey before enabling durable offline writes. Apply the verification and release checklist to every phase.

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
- [x] Add DI and navigation; use the established design system for all subsequent screens and simplify long components into focused composables.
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

- [x] Complete the online Groups list and Create Group screens, including navigation, validation, refresh, pagination, and creation feedback.
- [ ] Complete group details/members, add/detail/edit expense, balances and settle-up screens.
- [ ] Implement Friends and Activity only after confirming/adding their API contracts.
- [ ] Complete Account, empty/loading/error states, dark mode, large text, TalkBack and process-restoration behavior.
- [ ] Add later-scope features incrementally after the core journey passes verification.

### 7. Verification and release

- [ ] Unit tests for money, splits, repositories and ViewModel transitions.
- [ ] Repository/API tests for mapping, atomic writes, duplicate retries, rollback, expiry and conflicts.
- [ ] Compose UI test for the core expense-to-settlement journey.
- [ ] Verify offline/reconnect, process death, concurrent edits, logout/account switching and release configuration.
- [ ] Run Android unit tests, lint and debug build; connected tests with an emulator when available.
- [ ] Configure Android CI and release signing through external secrets. Produce a reviewable build with setup instructions, documented backend integration points and isolated sample fixtures.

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
- Navigation is implemented with stable Navigation 3, entry-scoped ViewModels, and an authentication-keyed back stack. Welcome/SignIn/Groups/Account/CreateGroup destinations replace manual screen flags.
- Then connect sign-in/restoration to Groups and logout to the signed-out flow, clearing the previous authentication back stack. Scope Groups ViewModels to navigation entries and dispose authenticated entries/state when a session ends; verify rotation, Back, and account switching.
- Session ownership: expose authentication state centrally so the app root reacts to session loss instead of passing expiry callbacks through every feature. Keep startup-restoration state distinct from a signed-out session. The shared interceptor now handles protected-request HTTP 401. A login HTTP 401 remains a credentials error.
- After navigation and session transitions work: verify the online Groups list/retry/empty flow, then create group, group details/members, expenses, balances, and settlements. Add Room/offline behavior after the online journey works. Continue with small pasteable lessons using the existing MVVM components. Backend contracts remain required before adding unsupported features or automatic offline write retries.

## Design-system extraction and Storybook (2026-12-23)

- Implemented standalone :designsystem with Figtree, light/dark color and feedback roles, typography, spacing, shape, dimension and motion tokens. Components include button/text/checkbox/field/select/card/icon/progress/divider/top bar/bottom bar/scaffold/modal sheet.
- Migrated app UI to library components and removed app-local theme/component/font copies. Root checkDesignSystemUsage rejects consumer Material/BasicText imports and new consumer SE primitives.
- The user renamed the requested launcher from :designsystem-showcase to :storybook and requested a component catalog, focused preview and live controls bottom sheet. Keep those features independent of backend and app navigation.
- Verified on 2026-12-23: library/app/Storybook debug builds, release AAR, app unit tests and lint passed. All eight design-system emulator interaction tests passed after explicitly selecting keyboard input mode in the keyboard test. Both Storybook emulator tests passed: live preview/control synchronization, and option persistence through activity recreation. Haptic requests are verified with a recorder; physical motor feel still requires a phone.
- Resume create-group navigation and refresh after completing the UI module and Storybook.

- Button/token follow-up: filled edges must darken the actual button fill in light/dark themes. Spacing, dimensions, motion and appearance now have immutable SETheme overrides; local values remain defaults. /api/ui integration is planned later in the app layer; no endpoint or fetch was added in this change. Added emulator regression tests for edge contrast with custom colors and live/nested theme overrides.

- Verified follow-up: all 10 library emulator tests and 2 Storybook tests passed, including pixel contrast for Primary/Danger in light/dark/custom palettes and live nested token overrides. App debug build, release AAR and both module lint checks passed. Public default palettes/typography/shapes allow partial future backend overrides while retaining local fallback values.

- Navigation/modal follow-up: added SEModal with custom content/actions and configurable Back/outside dismissal; SETopBar gains arbitrary left/center/right slots while preserving the title convenience overload. Bottom-bar selection uses outlined raised pills, optional labels, per-item disabling and tab semantics. Storybook covers each configuration. Verified: 14 library emulator tests plus 2 Storybook tests passed, including modal policies, center alignment with unequal interactive slots, and tab selection behavior. App/Storybook debug builds, release AAR and both module lint checks passed.

- Press-behavior follow-up: SEButton and SEIconButton expose elevated (default true). False removes the raised depth and uses a clipped native ripple; callbacks, haptics and disabled/loading semantics stay independent. Storybook exposes the toggle. Verified: all 16 library emulator tests plus 2 Storybook tests passed, including regressions ensuring flat controls do not move and activate exactly once with haptics. App/Storybook debug builds and both module lint checks passed.

## Online Groups and Create Group (2026-12-23)

- Connected CreateGroup to the signed-in back stack with entry-scoped Hilt ViewModels. Navigation 3 results return a confirmed group to Groups; cancel/Back refreshes only after a valid create request was sent, so ambiguous network failures can be checked; draft-only visits do not refresh. Bottom navigation is shown on top-level tabs only.
- Groups uses design-system components and theme tokens for its header, create action, group cards, empty/loading/error states, refresh and explicit load-more pagination. Existing rows remain visible on refresh or pagination failure; retries preserve the server offset.
- The backend returns groups by ID ascending. Recently created groups stay at the top with independent server pagination offsets and ID deduplication. Refresh revalidates those rows through the existing GET /api/groups/{id} endpoint and removes deleted/inaccessible rows. No backend contract changes or fabricated balances/member counts were needed.
- Creation matches the backend's supported currencies and 1–100 Unicode-code-point name limit. It trims submitted names, prevents concurrent submissions/edits/Back while saving, preserves drafts and confirmed responses with SavedStateHandle, and never automatically retries a POST. Group creation has no server idempotency guarantee; uncertain failures retain a message directing the user to check Groups before retrying.
- Added GroupsFlowTest instrumentation coverage with fake GroupsApi responses and isolated session storage: validation, currency submission, duplicate prevention, saved-state reconstruction, pagination/deduplication, failed-page retry, refresh failure/recovery, request cancellation and deletion reconciliation, plus screen interaction tests.
- Verification: :app:assembleDebug, :app:lintDebug, :app:testDebugUnitTest and :app:connectedDebugAndroidTest passed. All 12 emulator tests passed (11 new Groups regressions plus the existing context test); the existing JVM test passed. checkDesignSystemUsage and git diff --check passed. KSP had a stale incremental-snapshot failure on the initial build; verification succeeded with -Pksp.incremental=false, and a subsequent normal :app:assembleDebug also passed without the workaround. Reinstalled the final debug APK after instrumentation cleanup. The local backend is reachable on localhost:8090; authenticated live-server creation has not been exercised. Regression tests use fake APIs and isolated storage.
- Next feature: group details and members, then add expense -> balances -> settlement. Room/offline support and /api/ui remain deferred.

## Transaction history and shared screens (2026-12-23)

- Added authenticated GET /api/transactions with personal expense/settlement scope, current-membership checks, optional type filter, and stable newest-first cursor pagination. Amounts stay in integer minor units with per-group currency; expense totals and viewer shares are distinct. Edits update existing rows and deleted/undone records disappear; this is not an immutable audit feed.
- Added migration 008 with personal-history indexes and updated Swagger/OpenAPI/README. Full backend race/integration suite, fresh/upgrade migrations, targeted transaction tests, go vet and API build passed against a dedicated disposable PostgreSQL database. No existing backend process was restarted or development database migrated.
- Added History bottom tab with MVVM, Retrofit, filters, loading/empty/error/retry/pagination states, expense payer/share and settlement sender/recipient details. Uses BigDecimal plus platform currency formatting, including zero-decimal JPY; no currency aggregation.
- Before the screen-wrapper follow-up, Android build/lint, 5 JVM tests and all 21 emulator tests passed (Groups, History and existing context test).
- Added standalone SEScreen and Storybook story: top bar/custom slots, insets, optional bottom bar, accessible refresh action and native pull-to-refresh. Groups, History and Create Group use it. The wrapper never fetches on entry/resume/recomposition. Groups retains its existing entry-scoped ViewModel on tab visits. Create Group persists whether a request was sent; cancel/back without a request or after validation alone does not refresh Groups.
- Added screen gesture/no-automatic-refresh regressions and draft/request tracking tests. Verification passed: app and Storybook debug builds; app/design-system/Storybook lint; all 5 JVM tests; all 43 emulator tests (22 app, 19 design system, 2 Storybook), with no failures or skips. The final cancellation guard reads the current ViewModel state before exiting, so a fast Cancel cannot bypass an in-flight request.
- Automatic approval review blocked the optional live API-to-emulator smoke-test setup because workspace credits were exhausted; it was not executed. The disposable test database was removed after verification.

- Design-system follow-up: `SEButton` retracts its lower lip with a fixed face and label. `SESelect` uses `SEBottomSheet` for single-choice selection. Added `SESwitch` with theme tokens, switch semantics, haptics and Storybook controls.
- Verification: app and Storybook debug builds and design-system/Storybook lint passed. All three Storybook emulator tests and all changed component tests passed. Each full design-system run passed 20 of 21 tests, with a window-focus timeout in a different existing modal Back test on each run.
- Button press correction: the face and label move down together. The lower edge disappears at full press without showing above the face.

## Screen and component follow-up

- Standardized screen chrome with centered, flexible top-bar content, end-aligned slots, a divider and pull-to-refresh as the refresh interaction. Removed retry buttons and error cards. Kept form validation and plain status text.
- History retains its ViewModel for the signed-in session and saves its scroll position across tab visits. Filtering and pull-to-refresh still request data explicitly.
- Account uses the authenticated profile endpoint, displays the user's name and email, and places logout at the end of the scrollable content. The API provides no profile photo field, so the avatar uses initials and is capped at 30% of the content viewport.
- Added external field labels, deferred select callbacks until sheet dismissal finishes, unified progress styling and added an opt-in button shine. Bottom tab selection is flat and outlined.
- The backend integration suite passed against disposable PostgreSQL. A live emulator smoke test verified sign-in, group creation with the selected currency, Account profile loading, History filter retention and request counts across tab switches, pull-to-refresh and logout.
- Android verification passed for app and Storybook builds, all three lint tasks, 5 unit tests, 22 app emulator tests and 3 Storybook emulator tests. The design-system suite passed 20 of 21 tests. The existing modal Back policy test timed out waiting for emulator window focus again.
- Over five open/close cycles each on the emulator, the 95th-percentile frame time was 150 ms for the select sheet and 113 ms for the plain sheet. Both still showed slow frames after moving selection callbacks behind the dismiss animation.

## Session expiry and guidance components

- The network interceptor invalidates the current bearer session on HTTP 401. The login route keeps its credential error. Token matching prevents a late response from clearing a replacement session. An expired session returns to Welcome with a snackbar.
- Added `SESnackbar` and its queued host, `SECarousel`, anchored `SETooltip` and host-controlled `SEFTUJ`, with Storybook previews and controls.
- Verification: app and Storybook debug builds, all three lint checks and app unit tests passed. Seven session, four guidance, and three Storybook emulator tests passed. The live emulator showed the expiry snackbar, returned to Welcome, stayed signed out after restart and kept a wrong-password response on Sign in. The Storybook first-use guide was visually checked against its wrapped activity card.

## Account profile refresh

- Redesigned Account around an illustrated avatar header capped at 30% of the content viewport. The profile name, localized member-since date, and email come from the existing account data. Log out remains at the end of the scrollable screen.
- The hero owns its frame and sizing. A replaceable avatar slot renders the static silhouette now and can host Rive later.
- App build, lint, and both Account emulator tests passed. A live check with a disposable account verified the rendered profile and logout.

- Button shine now follows the press state. Each press sweeps two sharp, slanted stripes with a gap between them from left to right. Release or cancellation ends the sweep. Storybook exposes this as “Shine on press.”
- Tooltip body and pointer now share one filled, outlined shape. The pointer joins the border without a visible line across its base in either placement.
- Navigation 3 now uses horizontal slides for forward, Back, and predictive Back transitions. Forward and Back reverse direction, with mirroring in right-to-left layouts. The shared motion token defaults to 260 ms.

## Home and carousel pagination

- Home is the first signed-in tab. It counts the user's expenses and settlements in the newest transaction page (up to 20 items) and links to Groups and History. The three data tabs retain their ViewModels within the signed-in session. Future analytics can extend this screen with explicitly scoped metrics.
- Carousel pagination uses dots and an active dash, with a page announcement for accessibility. Swipe is enabled by default alongside the explicit navigation buttons.
- Reviewed `/api/ui`: there is no backend route, Android fetch, or response mapping. Local `SETheme` defaults and runtime overrides are in use.
- App and Storybook debug builds, app unit tests, and seven guidance emulator tests passed. An emulator smoke test verified Home and its Groups and History shortcuts.


## Online group ledger and FAB

- Added `SEFab` with direct and multi-action configurations and a Storybook example. Home and Groups offer Add Group and Add Expense. From Group Details, Add Expense goes straight to the form for that group.
- Added registration, group settings and member directory, expense list/detail and editing, balances and manual settlement recording, 30-day group analytics and budget management. Expense creation supports equal, exact or percentage splits, category and date. Changes use server versions where required, and retrying an unconfirmed expense reuses the original request and idempotency key.
- Android and Storybook debug builds, app unit tests, lint, and three targeted emulator tests passed. The live Retrofit test against disposable PostgreSQL verified registration, group members, idempotent expense creation, expense update/delete, group analytics, versioned budget writes, balances, settlement recording and undo.
- Still outside the connected online ledger: release-grade offline sync, receipt media, invitations/notifications, full analytics charting/CSV UI, and deferred server-backed progression.


- Button hierarchy follow-up, 2026-12-25. Main actions and final positive confirmations use raised primary fills. Peer FAB choices use raised neutral outlines. Supporting navigation and pickers use flat neutral outlines, routine actions use flat neutral text, and compact inline commits use flat primary fills. Destructive triggers use red text and final destructive confirmations use raised error fills. Home, forms, group settings, pagination and the two-column FAB sheet follow this hierarchy. Palette overrides remain available for deliberate feature-specific uses.
- Verification for the button hierarchy passed app and Storybook debug builds, app unit tests and lint, six design-system emulator checks, and ten app emulator checks. Covered semantic foreground colors in light/dark themes, disabled/loading states, raised/flat press behavior, large text, FAB selection, expense review, group navigation and sign-out.

- Blue navigation refinement, 2026-12-25. Prominent navigation and exploration use the secondary blue color. Home links use flat blue fills, Add/FAB triggers use raised blue fills, and peer FAB choices use raised blue outlines with matching lower edges. Member navigation, Add Budget and the Create Account link also use blue. Commit/continue actions use green, routine controls use neutrals, and destructive actions use red.
- Verification passed app and Storybook debug builds, app unit tests and lint, two light/dark semantic-color checks including blue outlined borders, and four app emulator checks for FAB and group navigation.

- Mascot assets, 2026-12-25. Adopted the user-supplied purple octopus turnaround and generated six transparent static illustrations using the built-in image tool. App drawable resources cover Welcome, empty groups, settled up, expense saved, empty history and retry. The asset catalog retains the reference, previews, usage guidance and exact prompts. Screen integration and Rive remain pending.
- Mascot verification passed Android `:app:processDebugResources`, all six asset/reference path checks and read-only PNG decoding for 1254 × 1254 RGBA dimensions and transparency. No application behavior changed in this asset preparation step.

- Mascot integration, 2026-12-25. Added untinted `SEIllustration` with compact, standard and hero theme dimensions and an independent Storybook preview. Welcome has a centered greeting illustration; Home pairs a compact pose with the theme's blue container and foreground. Empty Groups/History and initial loading errors use matching poses on existing borderless surfaces. The settled-up illustration requires financial history, zero loaded balances, no suggestions and a successful idle state. Expense-saved artwork remains ready for future non-blocking feedback.
- Integration verification passed app and Storybook debug builds, app unit tests and lint, including two settlement-illustration regression tests. Five emulator checks passed for small-screen Welcome, dark Welcome at 200% text, FAB creation and owner/member navigation. Visually inspected Welcome and installed the updated app. Confirmed all six mascot images are packaged in the standalone app APK.

## TODO delivery, 2026-12-26

- FAB triggers are now icon-only with accessible labels; the two-column action sheet retains its action text. The elevated, borderless Scroll to top control floats above the FAB. Shared top-bar titles use `titleMedium`. Create Group's cancel action aligns with the full-width commit action.
- Groups now offers an explicitly scoped loaded-results filter, loaded count and open indicators. Pagination remains available when a filter has no loaded matches. Search returns the list to the beginning and preserves existing fetch/refresh behavior. Existing empty/error illustrations remain in use.
- Home reads authenticated `/api/me/analytics` for monthly allocated expense shares, category charts, daily calendar values and all-time shares/balances across current memberships. Monetary totals remain exact decimal strings, with currencies separate and owed/receivable summed per group. Previous/next month navigation and a locale-aware `SEMonthCalendar` expose day totals and expense counts. Recents, analytics and progression handle failures independently.
- The user approved phase 1 XP, levels and first-expense/first-settlement achievements, and explicitly excluded streaks. `/api/gamification/me` derives milestones from persisted progression events. First recorded expense awards 20 XP, first recorded settlement 30 XP, once per milestone, with levels at 0/20/50. Migration 009 backfills existing sources; grants/revocations share ledger transactions and unique source keys. Deleted/undone sources are revoked, and another remaining source can maintain the milestone. No client-supplied awards, spending incentives, quests or streaks were added.
- Primary button labels render uppercase centrally in `SEButton` using the active locale. Other button styles preserve supplied casing. Functional test lookups accommodate the visual case change; dedicated tests assert the casing rule and Turkish uppercase behavior.
- Welcome has a short optional native Compose entrance fade using existing motion/system animation duration. Rive remains blocked on an exported rigged mascot `.riv` file; no such asset exists in the workspace. The PNGs remain the static assets and no placeholder is claimed as Rive.
- Backend verification: the full PostgreSQL-backed Go suite passed against a temporary local instance. Personal allocation/date-range/currency isolation, authenticated access, XP receipt replay, deletion, undo and OpenAPI coverage passed. Stopped the temporary instance after verification. Applied migration 009 to the existing loopback development database, restarted only this workspace's API on port 8090 and verified authenticated reads with an existing demo account, then logged out that verification session.
- Android verification: app and Storybook debug builds, app unit tests and lint passed. Six design-system emulator checks passed for calendar leap dates, dark-calendar targets at 200% text, floating scroll/FAB positioning and locale-aware primary casing. All 19 app regression checks passed for Groups ViewModel/form behavior, loaded-result filtering, FAB actions, expense entry, the Home calendar and small-screen/large-text Welcome. The final APK and updated Storybook were installed on the emulator.

## Activity calendar and Home simplification, 2026-12-26

- Removed Home's spending section, month controls, spending-calendar sheet, personal analytics state, DTOs, API method and fetch. Home retains greeting, milestones and recent activity. Removed the obsolete Home spending UI test and added a Home regression check for absence of that dashboard/calendar. Existing backend analytics contracts remain compatible with other consumers.
- Replaced the visible History screen with Activity, including the navigation label and Home shortcut. Preserved the existing saved navigation key and entry ViewModel. Removed the inline transaction-type selector and the introductory/empty-state explanatory copy.
- Added the controlled `SECalendar` component and Storybook example. It switches between month and week views with tokenized height animation, preserves selection, navigates dates across month/year boundaries and disables out-of-range dates/periods. It reuses the accessible month grid and minimum touch targets. Calendar expansion is saved presentation state and never triggers fetching.
- Activity starts with the selected local day. Calendar selection resets pagination, cancels outdated work and fetches only that day. Inclusive filter-sheet date ranges limit calendar selection; applying a range clamps the selected day into its bounds. Type and range drafts are committed together with Apply; Reset clears the drafts. The top-bar filter icon announces the number of active filters. The calendar is the first list item so small screens and large text can scroll all content.
- Added optional paired RFC3339 `from`/`to` boundaries to `/api/transactions`, inclusive/exclusive respectively, applied before paging. Cursors bind normalized boundaries as well as type. Existing unbounded callers, including Home recents, remain supported. Local-day boundaries use the device timezone and next day's start, covering 23/25-hour days. Transaction timestamps use the same zone as the selected-day query.
- Removed Account's top bar using the existing screen slot while preserving screen insets and pull-to-refresh.
- Verification passed the full PostgreSQL-backed backend suite and targeted UTC-edge/date/cursor checks. App/Storybook builds, app unit tests (including DST day boundaries) and lint passed. Four calendar emulator checks passed. Fourteen app cases passed across the regression and targeted follow-up runs, covering request cancellation, range restoration/clamping, filter-sheet application, week navigation, pagination, Home spending removal and Account without its header. Updated the local API on port 8090 and verified a bounded authenticated demo-account read, then logged out the temporary session.
- Installed the final verified app and updated Storybook calendar catalog on the emulator. Final source checks confirm Home has no spending dashboard, analytics state/fetch or month/calendar logic. Stopped the isolated test database; the local development API remains available.

- Minimum SDK alignment, 2026-12-26. Raised `:designsystem` from API 23 to API 26 to support the calendar's platform date APIs. `:app` and `:storybook` already required API 26. All three modules now share that minimum. Standalone design-system lint and both debug application builds passed.

- Calendar interaction polish, 2026-12-26. Replaced the text/unfinished duplicate toggle with one centered, borderless, flat arrow icon. It rotates up/down and exposes the next view mode as its accessible description. A single selection highlight slides between dates with animated foreground colors. Its default visible size is 36 dp with extra-small theme corners, while date targets remain at least 48 dp. Selection size and 220 ms motion have theme tokens; movement stays clipped to the date grid.
- Verification passed five calendar emulator checks, including frame-by-frame intermediate highlight movement, compact highlight versus touch-target bounds, month/week transitions, range limits, leap dates and dark large-text targets. Two Activity integration checks passed for icon toggling, week navigation, filter-sheet use and refresh behavior. App/Storybook builds and standalone design-system lint passed.

- Chevron refinement, 2026-12-26. The calendar toggle now uses an up/down chevron matching the side navigation glyphs. Removed the extra spacing between the dates and toggle while preserving the header gap and minimum touch areas. Both debug builds, design-system lint and two calendar emulator checks passed. Installed the updated app and Storybook.


## Avatar builder, 2026-12-26

- Added a reusable, original vector avatar system in `:designsystem`: typed `SEAvatarConfig` with stable IDs and a Compose Saver, `SEAvatar` layered renderer, and controlled `SEAvatarBuilder` editor. Duolingo inspired the live preview, horizontal feature selectors and immediate style/color feedback; no Duolingo artwork is bundled. The octopus remains the app mascot.
- Starter choices cover three face shapes, six skin tones, six hairstyles and colors, three eyes/smiles, three outfits in six colors, four accessory choices and six backgrounds. Thirty-seven aligned VectorDrawable masks ship in the library; editable SVG sources and the layer/catalog guide live in `assets/avatar`. `SETheme` exposes runtime-overridable avatar colors and dimensions. No dependencies were added.
- Account opens a separate editor with Save/Cancel. The draft, selected category and initial revision survive screen recreation. Save only closes after the server response and session-cache write succeed; failures preserve the draft and in-flight saves disable editing/dismissal. Existing profiles render a default until first save. Unsupported future configurations display safely and cannot be overwritten by this client.
- Backend migration 010 stores an optional JSONB config and avatar revision. Authenticated `PUT /api/me/avatar` validates all IDs, updates only the current user's avatar with GORM, serializes competing updates, returns 409 for conflicting revisions and accepts identical retries without a revision bump. Reads/login include the saved avatar. Session caching guards against stale profile responses and replies from earlier sessions. OpenAPI and backend/design-system docs describe the contract.
- Added standalone Avatar and AvatarBuilder Storybook stories, including enabled, theme, text-scale and hairstyle controls. Removed the completed avatar TODO while preserving other pending work.
- Verification passed the full PostgreSQL-backed backend suite, including current-user isolation, strict config validation, read-after-save, safe retries, conflicts and OpenAPI coverage. Fresh and upgrade migrations passed, including an idempotent rerun. Applied migration 010 to the existing loopback development database and updated the local API.
- App/Storybook debug builds, app unit tests and app/design-system lint passed. Sixteen distinct emulator checks passed: builder selection/restoration/disabled/dark large-text behavior; editor Save/Cancel/failure/success; existing Account refresh/large text; and session interception, cached avatar restoration, stale refresh and prior-session save responses. Visually inspected the original artwork/editor in dark Storybook. Confirmed all 37 vector layers are packaged in both standalone APKs and match the editable SVG sources. Installed the verified builds and stopped the isolated test database.


## Avatar visual revision, 2026-12-26

- Compared the linked Duolingo article's actual avatar grid and editor screenshots with the initial implementation. The first pass matched the general editor flow, while its glossy eyes, oval head, broad grin and detailed shoulders read as a conventional cartoon portrait.
- Regenerated every retained vector/SVG layer around flat rounded-box faces, closely paired pill eyes, solid pupils, smaller facial marks, large graphic hair masses and simple trapezoid tops. Removed four unused gloss/cheek/teeth masks. Builder tiles now use the theme's rounded square, with stronger background colors. Account retains its host circle crop.
- Kept all saved choice IDs, config version, API and persistence compatible. This artwork pass retains the current text tabs, labeled color cards and starter catalog; Duolingo's icon rail, compact swatches, coordinated expression presets, body types and additional accessory categories remain visual/feature differences. `assets/avatar/STYLE.md` records the comparison and reference limitations.
- Verification passed app and Storybook debug builds, standalone design-system lint and all three avatar emulator checks (selection/draft restoration, disabled controls and dark large text). Confirmed all 33 source SVG paths match their packaged VectorDrawable paths and renderer references. Visually inspected the new hair/face/eye artwork in Storybook, then refined tile corners to a shared percentage so thumbnails retain the preview geometry. Updated both emulator apps.


## Expressive avatars, 2026-12-26

- Expanded the independent catalog to six face shapes, eight eyes, six noses, fourteen hairstyles and twelve outfits. Added focused/sleepy brows and aligned rear-hair masks. The original geometric art style remains consistent across 85 vector/SVG pairs. The clothing catalog adds Kurta, Sari, Sherwani, Kimono, Hanbok, Agbada, Blazer, Denim Jacket and Athleisure as stylized upper-body designs.
- Added reusable `SEColorPicker` and its own Storybook story. It uses Compose sliders for HSV channels, a hue spectrum, an opaque sRGB hex field, accessible channel labels and disabled states. Partial/invalid hex text does not change the draft; hue survives zero saturation/brightness. Hair opens the picker in a scrollable sheet while the main grid stays available for hairstyles. Custom color also tints the brows.
- The preview is now a full-width rectangular background stage; its centered character scales to the adaptive stage height. Thumbnails and profile hosts retain their own rounded/circular framing. All styling remains theme-driven.
- Avatar schema V2 adds required nose and optional `hairColorHex` plus expanded enum choices. Backend validates/normalizes hex and preserves V1’s original validation, optimistic revisions and safe retries. Android reads both versions and saves V2; older clients already treat unknown schema versions as display-only. The JSONB column needs no migration. The config Saver restores legacy drafts with the default button nose and palette hair color.
- Verification passed the full PostgreSQL-backed backend suite, including legacy/V2 configs, enum validation, invalid custom colors, read-after-save, normalized idempotent retries, ownership and revision conflicts. The final app/Storybook builds, app unit tests and app/design-system lint passed. All 20 emulator checks passed: seven avatar/picker checks and thirteen Account/editor/session checks, including custom nose/color/outfit preservation on Save/Cancel and cached profile restoration.
- Visually rendered and inspected the twelve-outfit SVG catalog. Small nose/mouth marks now choose a light or dark blend target from skin luminance for darker skin tones. Verified all 85 source SVGs, VectorDrawables and renderer references match and the feature catalogs match OpenAPI. Updated the workspace API on port 8090; no additional migration was needed for V2.


## Profile, button policy and approved avatars, 2026-12-27

- Replaced face selection with Slim/Regular/Broad body widths and a fixed 100 × 102
  head. Removed eyebrows. Added six eye colors and enlarged feature thumbnails.
- Profile and editor share `SEAvatarStage`: full-width artwork, tappable profile
  avatar, settings overlay, and real Groups/Activity shortcuts. The editor has
  top-left close and top-right blue DONE; removed Save/Cancel and Edit avatar buttons.
  Save failures retain the draft and dismissal remains disabled during submission.
- Added accessible `SEIconTabs`, compact swatches and bundled category glyphs.
  Builder, Stage and icon tabs have independent Storybook coverage.
- Post-login buttons use blue for filled create/save/confirm/continue actions,
  neutrals for routine/cancel actions and red for destructive actions. Shared
  defaults and form helpers enforce this; green is explicit only in pre-login
  Welcome/SignIn/Register. The policy is also recorded in AGENTS.md.
- The user approved the expression study in `assets/avatar/reference`. It is now
  the visual target for 102 native SVG/VectorDrawable masks, with large close eyes,
  connected white iris notches, softly rounded hair/outfits, a fixed teardrop nose
  and explicit skin/nose pairs. Artwork frames the character through the waist on
  a 200 × 220 artboard. The octopus remains the separate app mascot.
- Replaced independent eyes/nose/mouth selectors with twelve coordinated presets:
  Neutral, Soft smile, Unimpressed, Side-eye, Curious, Surprised, Wink, Laugh,
  Worried, Starstruck, Happy tears and Heart eyes. The rail now has six categories.
  Hair coloring, body widths, outfits, accessories and backgrounds remain available.
- Schema V4 saves `expression` and rejects legacy facial overrides. Backend V1–V3
  remain supported; Android maps their eyes/mouth choices to the closest preset
  and preserves remaining choices. The Saver keeps its legacy positions. No new
  migration is required. OpenAPI and the local development API support V4.
- Source SVGs, Android masks and the native expression sheet regenerate together
  with `python3 assets/avatar/generate.py`. Artwork remains bundled in the library
  and both APKs, without asset downloads or an app dependency in the design system.

- Verification passed the full PostgreSQL-backed Go suite (including V4 save,
  read-after-save, strict validation and idempotent replay), Android app/Storybook
  builds, unit tests and app/design-system lint. Twenty-four distinct emulator
  checks passed across avatar/picker, editor/profile and session suites; final
  follow-up runs passed all ten design-system and five editor/profile checks.
  Inspected real screen captures and verified all 102 source paths match runtime
  masks/references and are packaged in both standalone APKs. The local V4 API is
  ready on port 8090; the isolated test database is stopped.


## Approved sheet fidelity correction, 2026-12-27

- Replaced the hand-approximated default and expression geometry with contours
  traced from the approved expression study. The default face measures 139 source
  pixels across and normalizes to 100 units; its bottom is y=129 and the waist crop
  y=182. The torso is now 53 units rather than 76. Raised eyes, shortened nose,
  measured smile and hair shape, and matched the shirt, band and belt-loop details.
- Kept fixed skin/nose pairs and sampled the painted default colors directly.
  Waist band and loops have separate palette maps. Alternative hair, glasses and
  clothing align with the new frame. Saved IDs and schema V4 are unchanged.
- The authoring tool writes checked-in contour data and an independent reference
  crop. Regular generation still uses only the standard library. Native vectors
  flatten the original raster's subtle texture; geometry is checked separately
  from editor functionality using a real Compose screenshot against that crop.

- Final verification passed app/Storybook debug builds, app unit tests and both
  lint tasks. All 11 avatar/picker/reference emulator checks and five editor/profile
  integration checks passed. Independent raster-mask overlap measured hair 97.3%,
  pupils 95.8%, eyes 92.6%, nose 93.8%, mouth 90.5%, torso 97.8% and waist 96.0%.
  These measure geometric fidelity, not pixel identity or raster texture. Inspected
  the normalized approved/native comparison and final profile/editor screenshots.
  All 94 source paths, packaged masks and runtime references match, and both APKs
  include them. Saved configuration IDs and backend contracts remain compatible.

- Final contour polish fits the broad head, ears and collar through measured
  anchors to keep raster edge noise out of the native vectors. The full eleven
  design-system checks passed again, including independent reference geometry.


## Phased accessories and smooth contours, 2026-12-27

1. Fixed round/square glasses fit, rim thickness, bridge and side arms. Independent
   lens counters prevent even-odd overlaps from cutting through the frame. Native
   phase-1 screenshots and solid-bridge/clear-lens checks passed.
2. Added Sunglasses to Extras, with opaque lenses, reflections and frame masks.
   Hide eye layers underneath to prevent white caps above the lenses. Android
   round trips and native coverage checks passed. V4 accepts the new ID while
   V1–V3 keep their catalog; full PostgreSQL-backed Go validation/save/read/replay
   tests passed. Updated OpenAPI and the local development API; no migration.
3. Converted ovals and rounded rectangles to circular cubic arcs and rounded
   sharp joins with tangent-matched fillets in every mask. Generation audited
   97 masks and rounded 305 sharp joins; maximum remaining join angle is under
   4.1 degrees. Facial radii stay small to preserve the approved reference.

- Native review rendered all 46 catalog combinations. Corrected the bun's top
  margin and added a top-edge clipping check across the full catalog. All fourteen
  distinct avatar/picker/accessory/reference/catalog emulator tests passed, with
  the final follow-up confirming all catalog styles, both frame types, sunglasses
  coverage and the approved-reference geometry. The source/Android multi-path
  parity check covers all 97 masks, including every lens counter and bridge.

- Final app/Storybook debug builds, app unit tests, and app/design-system lint
  passed. All five editor/profile integration checks passed after the changes.
  Both standalone APKs contain all 97 masks; source and packaged path parity is
  verified. Installed both builds on the emulator. Full Go integration tests
  passed, the workspace API supports sunglasses, and the isolated database is off.


## Outfit selection and avatar stage scale, 2026-12-27

- Removed Sari and Sherwani from the builder's selectable outfits. Kept their
  enum IDs and renderer assets for compatible existing profiles; the active
  catalog uses `SEAvatarOutfit.selectableEntries` with ten choices.
- Added runtime-overridable `avatarStageScale = 0.95` and applied it in the shared
  stage used by Builder and Account. Scale the artwork proportionally and anchor
  it at the bottom so the waist crop stays aligned. Background, overlay controls,
  stage size and tap area are preserved.

- Verification passed app/Storybook debug builds, app unit tests (including legacy
  outfit round trips), both lint tasks, four builder emulator checks and five
  editor/profile checks. Reviewed the final 95% preview captures and installed
  the updated app and Storybook builds.


## Smaller avatar previews, 2026-12-28

- Reduced the shared `avatarStageScale` default from 0.95 to 0.85 in response to
  the oversized builder and Account previews. Both hosts inherit the same value;
  the artwork remains bottom-anchored and stage/control dimensions are unchanged.

- App/Storybook debug builds and the two targeted editor/profile emulator checks
  passed. Reviewed the updated 85% preview captures and installed both builds.

## Group identities and navigation, 2026-12-28

- Group-member responses now include saved names, avatars and avatar revisions,
  loaded with GORM association preloading. Identity is available only to group
  members; emails and credentials are excluded. Registration remains available.
- Removed global user discovery and ID lookup from the API, OpenAPI, repository,
  ViewModel and member screen. Owners retain member removal. Adding members in
  the app will return with the separately planned invitation flow.
- Added reusable `SEAvatarLabel` with a Storybook example, plus avatar slots in
  selects and checkboxes. Member rows, expense payers and participants, balances,
  payment suggestions, settlements, confirmations and group-owner details show
  saved avatars with a compatible default for older profiles.
- Groups use borderless two-column cards with a shared monogram cover in the
  detail header. Narrow screens and large fonts fall back to one column. Search
  within loaded groups, pagination, refresh, FAB creation and scroll-to-top remain.
- Expenses, Balances and Members stay directly accessible; Insights contains
  spending and budgets. Owner settings retain group and membership management.
- Expense details use a scrolling summary and participant list with fixed edit
  and delete actions. Creator/owner permissions and versioned mutations remain.

- Verification: the full PostgreSQL-backed Go suite passed, including group-only
  avatar identity, private-field exclusion, pagination and removed-route tests.
  App/Storybook builds, app unit tests and app/design-system lint passed. All ten
  focused emulator checks passed for grid/filter/FAB, member navigation, expense
  editor and long expense sheets at 200% text. Reviewed native card/member
  renders. The local development API is updated; no database migration is needed.

## Bottom navigation selection motion, 2026-12-28

- The shared bottom bar now glides one flat selection pill between tabs and
  interpolates icon/label colors using `bottomBarSelectionMillis` (220 ms) and
  the active theme easing. Drawing follows RTL placement and current tab widths.
- Retained icon-only app tabs, tab semantics, disabled/reselection handling,
  haptics and the existing screen-slide transitions. Rapid changes retarget the
  current animation; timing remains runtime-overridable and follows Compose's
  system animator-duration scale.

- App/Storybook builds, design-system lint and the bottom-bar interaction check
  passed. The broader chrome run encountered a modal-back emulator focus error;
  an isolated retry also hit a focus error in a different modal-back check.
  Bottom-bar semantics/reselection/disabled behavior passed both runs; the
  remaining chrome checks passed. No modal implementation was changed.

## Invitation flow design started, 2026-12-28

- Proposed owner-managed reusable invitation links and QR codes, group preview,
  authentication return, explicit join, expiry/revocation and safe duplicate joins
  in [INVITE_FLOW.md](INVITE_FLOW.md). Backend/API work precedes Android.
- The draft covers the existing 100-member cap and privacy boundaries, and calls
  out the production link domain and no-app installation fallback. No invite
  endpoints, database changes or screens are implemented yet.
- Recorded the deferred avatar-group/background/You-label request in that draft;
  no avatar behavior was changed for it.

## HTTPS invitations, friends and member profiles, 2026-12-28

- Implemented separate seven-day friend and per-group invitations, explicit
  acceptance, owner-controlled revoke/regenerate, copied/shared links and QR
  display. QR quiet zones and module placement use whole pixels and decode in
  both themes. Standalone Storybook includes friend/group sample controls.
- Added migration 011 for digest-only invitations and unique mutual friendships.
  Acceptance rechecks validity while sharing the owner/group locks with revoke
  and membership mutations. Concurrent requests preserve the 100-member cap and
  create one friendship. Public previews expose no roster or financial data.
- Friends are reachable from Account; existing connections can be selected during
  group creation or added to an existing group by its owner. Added read-only
  member profiles, reachable from member identity rows and friends. A profile
  requires friendship/shared membership and excludes email. No profile friend
  request or pending-request system was introduced.
- Invite origin/path derive from the existing `API_BASE_URL`; only HTTPS invites
  pass validation. The activity handles incoming and warm-start intents, and
  pending invitations restore across authentication/state recreation without
  auto-acceptance. Cancelled/old-account responses cannot navigate a new account.
  Outgoing links reuse the existing encrypted no-backup session store.
- Added minimal non-mutating web fallback and the public association endpoint,
  configured with `ANDROID_APP_SHA256`. Public Atlas routing and automatic
  Android verification must be checked after deployment with the actual HTTPS
  server property and installed app's signing certificate. No custom scheme,
  short group code, remote deployment, or deferred avatar-group work was added.
- Verification: full PostgreSQL-backed Go suite (including simultaneous joins and
  friendship creation), fresh/upgrade migrations, focused OpenAPI/web contracts,
  and `go vet` passed. App/Storybook builds, 21 app JVM tests and both lint tasks
  passed. Device checks passed: 12 existing group-flow tests, 7 social UX tests,
  3 session/lifecycle tests, 1 Android-to-disposable-backend invite journey, and
  2 light/dark QR decode tests. The HTTPS fixture run had no skipped checks.
- Installed final app/Storybook builds. Applied the additive migration to the
  confirmed local development database and restarted only the known workspace
  API (readiness 200). Cleaned up the disposable API/schema and stopped the
  isolated PostgreSQL test service. The original HTTP development URL property
  remains unchanged; share-link generation is disabled until built with HTTPS.
- Atlas setup: [backend invitation guide](../../../../backend/docs/INVITATIONS.md).
  UX/behavior details: [INVITE_FLOW.md](INVITE_FLOW.md). Changes remain uncommitted.

## Kotlin import cleanup, 2026-12-28

- Replaced inline fully qualified types/functions/annotations with imports across
  app, design-system, Storybook and test sources, including `PublicProfileDTO` in
  group-flow fixtures. Used explicit aliases for conflicting Android/Compose
  colors and design-system resources. Package strings and documentation URLs are
  preserved; behavior is unchanged.
- Added the Kotlin imports rule in `docs/AGENTS.md`: import symbols at the top and
  use aliases for collisions rather than fully qualified inline references.
- Verified all app/design-system/Storybook Kotlin sources, app JVM test sources,
  and app/design-system instrumented test sources compile. A source scan found
  no remaining inline fully qualified symbols; `git diff --check` passed.

## Required final standards review, 2026-12-28

- Added a repository-wide final review requirement in root `AGENTS.md`, covering
  standard language/framework usage, architecture, correctness, security,
  compatibility, readability, scoped verification and staged-file hygiene.
- Linked it from the Android instructions with Kotlin/Compose, lifecycle,
  imports, saved-state, accessibility, token and minimum-SDK checks. The review
  applies before completing code changes and before each authorized commit.
- Documentation-only change; checked links and `git diff --check`. No runtime
  tests were needed, and no commit or push was performed.

## Plain-language errors and selective support references, 2026-12-28

- Replaced the invitation HTTPS setup instruction with a neutral unavailable
  notice and the non-translatable SE001 support reference. Kept the HTTPS guard
  and disabled creation behavior unchanged. Documented the maintainer diagnosis
  in [ERROR_CODES.md](ERROR_CODES.md).
- Removed server/protocol/cache wording from invalid invitations, unavailable
  shared links and expense recovery copy; simplified session-restoration wording.
  Preserved specific product rules and advice to check for an already recorded
  expense before retrying. No codes were added to ordinary validation errors.
- Added the user-facing error policy to `docs/AGENTS.md`. Reviewed app and
  design-system string resources; checked code/resource references and XML,
  app debug assembly, lint and `git diff --check`. Runtime logic is unchanged.

## Navigation-driven refresh audit, 2026-12-28

- Replaced unconditional entry reloads with ViewModel-owned initial-load guards
  for Friends, Group Details, member profiles, expense editors and create-group
  friend options. Empty and failed attempts remain stable across re-entry;
  explicit retry/pull-to-refresh still fetches. Retained pages and drafts are not
  reset merely by returning from a child screen.
- Kept confirmed-change invalidation: accepted friend/group invitations refresh
  the relevant cache once; changes received while a friend/group request is
  running are coalesced and replayed after it. Friend option revisions propagate
  new connections without refreshing on every create-screen visit.
- Group creation no longer cancels and restarts an existing Groups page. Merging
  recent creations preserves rows inserted during in-flight recent-ID checks.
  Group-list invalidations now track name/deletion metadata separately from
  financial changes; Home/Activity retain their existing ledger-change guards.
- Change-reporting counters live with the ledger ViewModel rather than saveable
  composition counters, preventing notification replay on child-screen returns
  and missed notifications after process recreation.
- Split ordinary busy/loading state from manual refresh indicators. Account uses
  the complete login profile without another immediate profile GET. A restored
  profile is checked once without showing a pull-refresh ring; avatar editing
  still waits for that check. Manual Account refresh remains available.
- Added a navigation/refresh rule to `docs/AGENTS.md`. Verification passed 13
  request-count checks covering retained pagination, empty/failure handling,
  mutation-during-load queues, creation/join races, metadata notifications and
  Account profile reuse. Group/navigation/expense/social regressions, app JVM
  tests and lint passed; final packaging follows the same verified behavior.
- Final app packaging and lint passed after preserving Account's avatar-edit
  protection during its one-time restored-profile check. No backend changes were
  needed for this refresh fix.

## Full compact avatars and profile friendship action, 2026-12-30

- Compact group, identity and member-picker avatars now use full artwork framing
  with rectangular artwork bounds; circular group backdrops no longer clip hair
  or clothing. Increased group avatars from 32 to 40 dp and member avatars from
  48 to 56 dp. Removed group-avatar overlap and raised the minimum group-card
  width to keep the larger identities and overflow count visible.
- Non-friend member profiles expose Add friend, excluding the viewer's own
  profile. Loading prevents duplicate taps; failures retain a retryable action.
  Confirmed additions update the profile and invalidate the friends cache once.
- Added idempotent POST /api/friends/{id}, restricted to shared-group members
  or existing friends, using the existing mutual-friendship table. No migration
  is required. Added OpenAPI documentation and authorization/idempotency tests.
- Verification: PostgreSQL-backed backend suite, four new profile emulator tests,
  Android unit tests, app/design-system lint and source line-length checks passed.
  All 16 profile/group emulator regressions passed with the final card width.
