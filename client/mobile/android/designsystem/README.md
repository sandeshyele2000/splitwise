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

- `SEButton`: primary, secondary, danger and text; enabled, disabled and loading; optional activation haptic.
- `SEText` and `SETextField`: theme typography and accessible text entry.
- `SESelect`: a scrollable single-choice bottom sheet with the current selection highlighted.
- `SECheckbox` and `SESwitch`: accessible toggles with optional labels.
- `SECard`, `SEIcon`, `SEIconButton`, `SEDivider`, `SEProgressIndicator`.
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

`SEBottomBar` uses raised, outlined selection pills, fixed hit targets, tab semantics and selection haptics. Set `showLabels = false` for icons with accessible names, or `enabled = false` on an individual `SENavigationItem`. Selecting the current tab does not fire another selection event. All styling follows the active theme tokens.

Set `elevated = false` on `SEButton` or `SEIconButton` for a flat face with standard bounded ripple feedback instead of a raised edge/depth translation. The default is `true` for source compatibility. Click handling, disabled/loading semantics and haptics are independent of elevation. Text-style buttons stay flat.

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
