# SE Design System

Standalone Android Compose library. It has no dependency on SplitEasy, Hilt, networking, navigation or Storybook. Figtree and its OFL license ship in the AAR. Android 6/API 23+; consuming apps provide a compatible Compose/AGP toolchain.

```kotlin
implementation(project(":designsystem"))
```

```kotlin
SETheme(darkTheme = isSystemInDarkTheme(), hapticsEnabled = true) {
    SEButton(text = "Continue", onClick = onContinue)
}
```

The library uses Material 3 internally. Consumers use `SETheme`, `SESpacing`, `SEDimensions` and SE components rather than building app-local copies. The root `checkDesignSystemUsage` task enforces that rule for SplitEasy and Storybook. Basic layout primitives such as Row, Column and Box remain available to consumers.

## Components

- `SEButton`: primary, secondary, danger and text styles, with `SEButtonColor.Primary`, `Secondary`, or `Tertiary` theme colors. Supports enabled, disabled and loading states, optional leading/trailing icon slots and activation haptics. Raised buttons use a 6 dp depth by default.
- `SEText`, `SETextField` and `SETextArea`: theme typography and accessible text
  entry. The textarea provides multiline input and a Unicode character counter.
- `SEDatePickerDialog`: a themed calendar with configurable year range and UTC-midnight date values.
- `SESelect`: a scrollable single-choice bottom sheet with the current selection highlighted.
- `SECheckbox` and `SESwitch`: accessible toggles with optional labels.
- `SECard`: flat surfaces with optional click handling and focus feedback.
- `SETabs`: scrollable horizontal tabs with caller-owned selection and disabled states.
- `SEBarChart`: labeled horizontal bars with fractions from zero to one and caller-formatted values.
- `SEIcon`, `SEIconButton`, `SEDivider`, `SEProgressIndicator`.
- `SETopBar`, `SEBottomBar`, `SEScaffold`: reusable layout; navigation keys and callbacks belong to the host.
- `SEBottomSheet`: native modal focus, scrim, Back and drag handling. Its content receives an animated `dismiss` callback.

```kotlin
if (open) {
    SEBottomSheet(title = "Details", onDismissRequest = { open = false }) { dismiss ->
        SEText("Content")
        SEButton("Done", onClick = dismiss)
    }
}
```

## Interaction contract

Raised controls depress their face within a fixed hit target. The darker edge stays below the face and disappears at full press. Presses are instantaneous; release uses the shared motion token. An 80 ms minimum visible press prevents fast taps from disappearing between frames. Dragging off cancels activation. Disabled/loading buttons never activate or emit haptics. Keyboard and accessibility activation use the same callback as touch.

Haptics use `LocalHapticFeedback`, respect system settings, require no vibration permission, and can be disabled through `SETheme`. Unsupported newer effects fall back to a basic platform tap on older Android versions. `rememberSEHapticFeedback()` is available for app-specific success/error feedback. Physical feel depends on device hardware; emulator tests verify requests, not motor output.

Colors, shapes, dimensions and motion live in `theme/`. Pass a custom ColorScheme/Typography/Shapes/feedbackColors to `SETheme` to reuse the module in another app. Duolingo-inspired raised edges and feedback are implemented; proprietary Duolingo animation/haptic timings are not claimed as an exact cross-version replica.

## Build and verify

From the Android root:

```sh
./gradlew :designsystem:assembleRelease
./gradlew :designsystem:connectedDebugAndroidTest
./gradlew checkDesignSystemUsage
```

AAR: `designsystem/build/outputs/aar/designsystem-release.aar`. For reuse, prefer a Gradle module dependency; when distributing an AAR directly the consumer must also supply the Compose dependencies listed in this module's build file.

Run `:storybook` in Android Studio for a searchable component catalog, live previews and controls. See `../storybook/README.md`.

## Runtime overrides (future `/api/ui` integration)

`SETheme` accepts `colors`, `feedbackColors`, `typography`, `shapes`, `spacing`, `dimensions`, `motion`, and `appearance`. The existing local values remain the defaults. Passing new immutable values recomposes existing components; `SESpacing` / `SEDimensions` shorthand reads the active theme too.

```kotlin
val localColors = if (darkTheme) SEDarkColors else SELightColors
SETheme(
    darkTheme = darkTheme,
    colors = localColors.copy(primary = configuredPrimary),
    spacing = SESpacingTokens(screenPadding = configuredPadding.dp),
    dimensions = SEDimensionTokens(buttonDepth = configuredDepth.dp),
    appearance = SEAppearanceTokens(edgeBlend = configuredDarkening),
) {
    AppContent()
}
```

The app will fetch `/api/ui`, validate its DTO, and map supported fields onto these types later. Keep fetching, parsing, caching and fallback handling outside this library. No `/api/ui` call or response schema is introduced now. Spacing/dimensions reject negatives, interactive targets stay at least 48 dp, and opacity/darkening factors must be in 0..1. Unspecified values use local defaults.

Button variants: `Primary` (brand fill), `Secondary` (outlined surface), `Danger` (error fill), and `Text` (flat). Filled variants derive the raised edge by darkening their own fill, including custom colors and dark mode. The darkening factor is `appearance.edgeBlend`; it never blends toward an unrelated semantic color.

## Popup modal and navigation chrome

`SEModal` is a centered native dialog with a title, scrollable content and a trailing actions row. Dismissal is controlled by `dismissOnBackPress`, `dismissOnClickOutside`, and `showCloseButton`. The host owns visibility and confirmation logic; the library handles focus containment and theme styling.

```kotlin
SEModal(
    title = "Confirm change",
    onDismissRequest = onCancel,
    actions = {
        SEButton("Cancel", onCancel, style = SEButtonStyle.Text)
        SEButton("Confirm", onConfirm)
    },
) {
    SEText("Your content goes here.")
}
```

`SETopBar(left = { ... }, center = { ... }, right = { ... })` accepts arbitrary composable content. The center is screen-centered, with symmetric space reserved for the larger side, so unequal side actions cannot overlap it. Side slots are width-constrained and mirrored in RTL. The original title/onBack/actions overload remains supported.

`SEBottomBar` uses filled selection pills, fixed hit targets, tab semantics and selection haptics. Set `showLabels = false` for icons with accessible names, or `enabled = false` on an individual `SENavigationItem`. Selecting the current tab does not fire another selection event. All styling follows the active theme tokens.

Set `elevated = false` on `SEButton` or `SEIconButton` for a flat face with standard bounded ripple feedback instead of a raised edge/depth translation. The default is `true` for source compatibility. Click handling, disabled/loading semantics and haptics are independent of elevation. Text-style buttons stay flat.

## Horizontal tabs

`SETabs` scrolls horizontally when its items exceed the available width. Supply unique keys and a selected key present in the list. The host owns selection and the content displayed below the tabs. Empty lists render no tabs.

```kotlin
SETabs(
    items = listOf(
        SETabItem("expenses", "Expenses"),
        SETabItem("balances", "Balances"),
        SETabItem("settlements", "Settlements"),
    ),
    selected = selectedTab,
    onSelect = { selectedTab = it },
)
```

## Shared screen

`SEScreen` owns the top bar, body insets, optional bottom bar, and optional native Material 3 pull-to-refresh. Providing `onRefresh` enables the pull gesture. The host owns refresh state and data; entering, recomposing, or resuming a screen never invokes the callback.

```kotlin
SEScreen(
    title = title,
    isRefreshing = state.isLoading,
    onRefresh = viewModel::refresh,
    refreshEnabled = !state.isLoadingMore,
) {
    LazyColumn(Modifier.fillMaxSize()) { /* screen content */ }
}
```

Omit `onRefresh` for forms and other screens without refresh. Use `onBack`, `actions`, and `bottomBar` for ordinary chrome; override `topBar` with `SETopBar(left = ..., center = ..., right = ...)` for arbitrary slot content. Content must be scrollable for the pull gesture, including an empty/error view when refresh should remain available. Styling uses the active theme. Storybook includes refresh, refreshing, enablement and Back controls.

## Feedback and first-use guidance

`SESnackbarHost` renders queued messages from `rememberSESnackbarState()`. Call the suspending `show` function from a coroutine and use its Boolean result to handle an optional action. `SESnackbar` can also render a message directly with a tone, shape, and action or dismissal callbacks.

`SECarousel` renders a list with a content slot for each item. Swiping, the page counter and the final action are configurable. `SETooltip` uses that carousel in a floating popup and points to its parent. It can prefer either side, flip when space is limited, and constrain its size. `SEFTUJ` wraps a target and anchors the tooltip to it. The host owns visibility and decides whether completion is persisted.

```kotlin
SEFTUJ(
    visible = showGuide,
    instructions = localizedInstructions,
    onDismissRequest = { showGuide = false },
    onFinish = {
        showGuide = false
        onGuideCompleted()
    },
    instructionContent = { instruction -> SEText(instruction) },
) {
    TargetView()
}
```

## Button colors and action sheets

Button appearance follows the action's role. Keep one dominant action in each screen or dialog.

| Use | Treatment | Examples |
| --- | --- | --- |
| Commit or continuation | Raised, filled primary | Sign in, Create group, Review expense, Save |
| Peer navigation choices | Raised, blue outlined | Create group and Add expense in the FAB sheet |
| Compact inline commit | Flat, filled primary | Add the selected member inside a result card |
| Prominent navigation | Blue filled, flat inside a screen or raised as a FAB | View groups, View history, Add |
| Supporting picker | Flat, neutral outlined | Choose a date |
| Routine action | Flat, neutral text | Cancel, Dismiss, Edit, Manage members, Load more |
| Destructive action | Red text to open confirmation, raised red fill to confirm | Delete, Remove, Undo settlement, Discard draft |

`SEButtonStyle.Primary` is filled, `Secondary` is outlined, and `Text` is transparent. `elevated` controls raised depth for filled and outlined buttons. Text buttons stay flat. The default filled color is the theme primary, while default text and outlined labels use neutral `onSurface`. `Primary` labels render uppercase using the active locale; secondary, text and danger variants preserve their supplied casing.

`SEButtonColor.Danger` gives a text or outlined action an explicit destructive foreground. `SEButtonStyle.Danger` provides the final filled destructive action. Use `SEButtonColor.Secondary` for prominent navigation and exploration. Explicit accent colors also tint outlined borders and lower edges. Tertiary highlights remain available for feature-specific uses. Routine controls retain neutral labels. Green fills are reserved for explicit Welcome/sign-in/registration actions. After login, commit and continuation actions use blue; routine/cancel actions use neutral text or outlines, and destructive actions use red. `SEButtonStyle.Primary` controls emphasis and casing, independently of the palette.

`SEFab` presents multiple actions as equally weighted blue outlined navigation choices in two columns. An odd final action retains one column's width. Long lists scroll within the sheet. A single action runs directly.

## Returning to the top

Pass `scrollToTop = rememberSEScrollToTopAction(scrollState)` to `SEScreen`.
The helper supports ordinary scrolls, lazy lists and grids. Its floating outline
action appears whenever content can scroll backward, including within the first
item or on short forms. Activation clears input focus, dismisses the keyboard
and animates to the beginning. `floatingActionsBottomPadding` reserves room for
a screen's fixed footer; floating controls also avoid the keyboard.

## Illustrations

`SEIllustration(painter, contentDescription)` displays artwork without tinting or cropping. Its default size uses `SETheme.dimensions.illustration`; `illustrationCompact` and `illustrationHero` support greeting cards and welcome layouts. All three dimensions support theme overrides. The painter remains owned by the consumer, keeping app mascot resources outside the library. Use a null description for decorative artwork beside explanatory text. Storybook provides size, description and light/dark controls.

`animateEntrance = true` adds a short fade using the shared motion duration and Compose's system animation-duration support. It does not loop or block interactions. This is native Compose animation; a Rive asset/runtime is not included.

## Calendar

`SECalendar` is a controlled, collapsible month/week calendar. Consumers supply the selected date, expansion state and callbacks. Previous/next controls move by month or week; toggling modes preserves selection and triggers no fetching. `minDate` and `maxDate` disable out-of-range dates and navigation. Optional `activeDays` support recorded-activity highlighting without owning any data source.

The grid follows the locale's first weekday and announces full dates and selection. It keeps minimum touch-target widths and scrolls horizontally on narrow surfaces. Height transitions use shared motion tokens and system animation duration. A centered, borderless up/down chevron matches the side navigation icons and rotates with expansion. No extra gap is added between the date grid and its toggle. A single compact selection highlight slides between fixed date targets, with animated foreground colors. The visible highlight defaults to 36 dp with the theme’s extra-small corners, while each date retains its minimum 48 dp touch area. Override `calendarSelection` and `calendarSelectionMillis` through theme tokens to adjust its size and motion. `SEMonthCalendar` remains available as the reusable month-only grid. Storybook previews both modes, with light/dark and font-scale controls.

`SEButton.contentPadding` supports compact contents such as calendar dates while retaining the shared minimum button height. Its default remains unchanged.

## Floating actions

`SEFab` uses a raised blue plus icon with an accessible label. Multiple actions still open the labeled two-column sheet. `SEScreen` places an elevated, borderless Scroll to top icon above the FAB, including with a custom top bar. Screens with floating actions reserve `floatingActionsInset` at the end of their content.

### Avatar builder

`SEAvatarConfig` holds typed feature/color choices with stable string IDs and a
Compose `Saver`. `SEAvatar(config)` renders bundled, tintable original vector layers.
`SEAvatarBuilder(config, onConfigChange, modifier, enabled)` provides a pinned live
preview, horizontal feature tabs, labeled color options and a scrolling style grid.
Provide a bounded height (normally the remaining screen height).

```kotlin
var draft by rememberSaveable(stateSaver = SEAvatarConfig.Saver) {
    mutableStateOf(SEAvatarConfig())
}
SEAvatarBuilder(draft, { draft = it }, Modifier.fillMaxSize())
```

The host owns Save/Cancel, DTO mapping and persistence. The library has no network,
app, navigation or storage dependency. Both components have interactive Storybook
stories; Builder supports the shared enabled, dark-mode and large-text controls.
Theme dimensions and `SETheme.avatarColors` control sizing and artwork colors.
Selection has a visible border and accessible selected state, with minimum touch
targets and keyboard support inherited from `SEPressable`.

See [the source-art catalog](../../../../assets/avatar/README.md) for layer alignment,
asset locations and extension rules. Artwork colors intentionally stay consistent
across light/dark themes while the editor uses the active theme's surface colors.

### Approved avatar expression study

The [approved sheet](../../../../assets/avatar/reference/approved-expression-study.png)
is implemented as bundled native masks. The current catalog replaces independent
facial selectors with twelve complete `SEAvatarExpression` presets. Eyes are large
and close, with a connected white notch in each open pupil. Six eye colors remain
available. One fixed teardrop nose uses explicit skin/nose color pairs; eyebrows,
face selection and nose/mouth tabs are removed.

The artboard is 200 × 182 with a 100 × 102 fixed head and waist-up clothing.
Three body widths, fourteen rounded hairstyles, twelve outfits, HSV/hex hair
coloring, accessories and backgrounds remain. `SEAvatar` defaults to circular
`SEAvatarFraming.Full` artwork. The layers retain their proportions inside the
square bounds of the circle. `SEAvatarFraming.Head` remains available for cropped
portraits, and the existing shape argument supports other shapes when needed.
`SEAvatarGroup` overlaps its circles with separating borders and accepts the same
framing choice, defaulting to Full. Avatar and Avatar Group Storybook controls
preview both framings. `SEAvatarStage` uses a circular full preview on the screen
surface. The host owns close/DONE, save state, navigation and networking.

Schema V4 stores an expression. Backend V1–V3 remain valid and Android maps old
independent facial choices to their closest preset. The Saver preserves legacy
positions and appends the expression ID. All source SVGs, packaged masks and the
native catalog regenerate together via `assets/avatar/generate.py`.

The builder rail contains six accessible icon tabs and compact color swatches.
`SEColorPicker` uses HSV sliders and a validated hex field; partial edits remain
local. Standalone Avatar Storybook controls now select all twelve expressions;
Builder, Stage and ColorPicker retain dark/large-text controls.

`SEButton` defaults to `Secondary` (blue) for Primary-style fills and `Neutral`
for text/outlined styles. `SEButtonColor.Primary` remains available as an explicit
pre-login choice. The neutral palette also supports deliberate neutral fills.

The approved study now supplies traced contours in `reference/traced-study.json`:
53-unit torso, higher eye line, shorter teardrop nose, measured hair and waist
shapes. Default colors are sampled from the painted sheet. Waist band and loops
have independent `outfitDetail` and `outfitSeam` palette maps. The native render
is checked against an independent reference crop in `SEAvatarReferenceTest`.

Glasses use independent lens counters plus bridge and temple paths. The accessory
catalog now includes Sunglasses, with separate opaque lens, frame and reflection
colors (`SEAvatarColors.sunglassesLens` / `sunglassesReflection`). Eye masks are
hidden behind this opaque accessory, while mouth and external tears remain.

All authoring paths pass through the tangent-matched corner rounding in
`assets/avatar/curves.py`. The generated curve audit covers every mask. Native
instrumentation captures the complete hair/outfit/expression/accessory/body
catalog for visual review, alongside bridge/counter and reference tests.

### Member identity components

`SEAvatarLabel` pairs a decorative saved avatar with an accessible name, optional
supporting text and a width-limited trailing slot. It uses theme dimensions,
spacing, typography and colors; the app supplies its mapped `SEAvatarConfig`.
`SESelect.leadingContent` and `SECheckbox.leadingContent` support avatar choices
without changing their selection behavior. The AvatarLabel Storybook example
covers identity rows and checkbox choices. Scroll-to-top also accepts lazy grids.

### QR invitations

`SEQrCode(value, description)` displays a ZXing 3.6.0 QR with a quiet zone,
integer-sized cells and a spoken description. Its size and high-contrast paper/ink
colors are theme tokens. Hosts own link validation, sharing, copying and all
invitation state; the design system has no network or feature dependencies.
The QR Storybook example and light/dark decoding tests cover standalone use.

### Avatar groups

`SEAvatarGroup(avatars, description, totalCount = count)` shows up to three overlapping,
theme-backed circular full avatars and a `+N` badge for remaining members.
Provide the real group count, not just the preview length, and a localized description including the member
names. The combined identity has one accessible description. The AvatarGroup
Storybook example toggles overflow, sizes and cropped framing. Groups default to
`SEAvatarSize.Small`. Activity and recent-activity rows use dividers without avatars.
`SEAvatar` accepts optional Small/Medium/Large presets while existing modifier-based
sizes remain supported. Large uses the theme's `avatarLarge` dimension. The app
uses avatar groups on group cards. Settlement cards place individual sender and recipient identities on
opposite sides of a centered payment amount and arrow. Individual member rows use `SEAvatarLabel`.

`SESlideButton(label, onConfirm, enabled = true)` requires a physical left-to-right
thumb drag and release near the end. Partial/cancelled drags reset. Completion
latches once; wrap in `key(draft)` to reset for a new confirmation. Keyboard
Enter/Space and accessibility activation invoke the same guarded callback.

`SECard` supplies the surface foreground color for default text/icons in both
themes, including standalone previews. Explicit child colors remain supported.

### Reference-inspired surfaces

`SECard` defaults to a theme outline; set `outlined = false` for a quiet surface.
Its optional `header` slot is clipped to the same rounded container and precedes
body padding. `SEPlanCard` composes that header, benefits, an optional illustration
and an action. Hosts own real offer wording and billing; Storybook uses example copy.

Raised `SEButton` faces include an inset highlight. `SEButtonFace.Soft` provides a
pale face with a contrasting label. Flat and text actions retain their existing
hierarchy. `SENavigationItem.preserveIconColors` supports original multicolor
`seNavigationIcon` painters; selection adds a blue outline and tinted fill.

Avatar stages use the configured background across a rectangular portrait hero;
identity avatars remain circular. Groups accept `maxVisible` (default three),
with size-relative overlap. The editor uses two columns of outlined choices.

Navigation illustration colors are supplied by `SETheme.navigationColors` and
stay identical in light and dark themes. Surface and selection colors remain
adaptive. The profile illustration clips its person layers inside the circle.
The app exposes scroll-to-top only on Activity and the group Expenses section.

`SETheme.chartColors` supplies the categorical palette shared by bars and pies.
`SEBarChart(color = ...)` preserves an explicit single-color override; otherwise
bars cycle through the configured palette, with readable labels and exact values.

`SEButton(leadingIcon = { SEIcon(painter, null) }, trailingIcon = { SEIcon(arrow, null) }, ...)`
places decorative icons beside the label. Slots inherit the active content tint;
loading hides both icons and shows the spinner. Existing text-only calls work unchanged.

Navigation artwork comes from the editable SVGs in `assets/navigation`, exported
as `se_nav_*.xml` VectorDrawables. `seNavigationIcon` uses AndroidX vector loading
and preserves runtime `SENavigationColors` overrides, alpha and circular clipping.

SEAccordion groups a clickable header and inset expanded content inside one
outline. Expansion is owned by the caller; disabled headers retain content state.
SELineChart plots normalized points from a zero baseline with readable scale,
date endpoints and exact accessible value labels supplied by its consumer.
seCategoryIcon loads the original category SVG/vector set with the same runtime
palette support as the navigation illustrations. Both new components and the
category icons are available in Storybook.
