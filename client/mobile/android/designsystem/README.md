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
- `SEText`, `SETextField`, `SESelect`: theme typography, keyboard/selection support and error/disabled states.
- `SECheckbox`: a single accessible toggle including its optional label.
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

Raised buttons and pressable cards move their face down while their hit target stays fixed. Presses are instantaneous; release uses the shared motion token. An 80 ms minimum visible press prevents fast taps from disappearing between frames. Dragging off cancels activation. Disabled/loading buttons never activate or emit haptics. Keyboard and accessibility activation use the same callback as touch.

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
