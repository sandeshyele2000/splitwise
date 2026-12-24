# SE Storybook

Independent launcher app for `:designsystem`. No backend, account or SplitEasy app dependency. This replaces `:designsystem-showcase`.

Select **storybook** in Android Studio and Run, or:

```sh
./gradlew :storybook:installDebug
adb shell am start -n com.spliteasy.storybook/.MainActivity
```

1. Search the component catalog and select a component.
2. Interact with the actual library component inside the preview; the activation count shows accepted actions.
3. Open **Controls**. A bottom sheet exposes options relevant to that component.
4. Change text, button variant, loading/disabled state, checkbox value, field error/read-only state, typography/alignment or card interaction.
5. Change dark appearance, global haptics and text scale to test combinations.
6. Close the sheet to interact with the updated preview. Reset component restores its options and event count.

Preview options, current component and display preferences survive activity recreation. They intentionally are not written to disk across a fresh launch. The text scale multiplies the system preference; it never reduces a user's chosen font size.

The bottom-sheet story opens a real sheet separately from the controls sheet, including a field to test the IME. Icons, navigation bars, progress and scaffold also have individual stories.

Files are deliberately explicit: `Story.kt` holds the small options model and saver; `StorybookScreen.kt` owns catalog/preview navigation; `StoryPreview.kt` renders library components; `StoryControls.kt` edits options. There is no reflection, schema engine, ViewModel or additional navigation framework.

Additional stories include `SEModal` with Back/outside/close-button controls; `SETopBar` with optional left/right content and an editable center field; and `SEBottomBar` with icon-only mode, a third tab, disabled items and selected-state changes.

Button and icon-button stories include a **Raised edge and depth animation** toggle to compare elevated and flat/ripple interaction with the same enabled/loading/haptics settings. The Button story also includes **Shine on press**. Hold the button to see the full left-to-right sweep.

`SEScreen` has a scrollable preview with optional Back and pull-to-refresh. Controls toggle refresh support, refreshing state and refresh enablement; callbacks increment the activation counter without fetching data.

`SESwitch` previews checked, unchecked and disabled states with an optional label. `SESelect` opens a scrollable choice sheet, including when used inside Storybook controls.

Snackbar, carousel, tooltip and first-use guide previews have controls for their available actions, gestures and placement. Open the guide preview to see the pointer attach to the example activity card.
