package com.spliteasy.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.SEBottomSheet
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SECheckbox
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
class SEInteractionTest {
    @get:Rule val compose = createComposeRule()

    private class HapticRecorder : HapticFeedback {
        val events = mutableListOf<HapticFeedbackType>()
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            events += hapticFeedbackType
        }
    }

    @Test
    fun quickTapShowsDepressionAndActivatesExactlyOnce() {
        val haptics = HapticRecorder()
        var clicks = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme { SEButton("Quick tap", { clicks++ }) }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val restingTop = compose.onNodeWithText("Quick tap", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top

        compose.onNodeWithText("Quick tap").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(32)
        val pressedTop = compose.onNodeWithText("Quick tap", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        assertTrue("A fast tap must move the face down", pressedTop > restingTop)

        compose.mainClock.advanceTimeBy(300)
        val releasedTop = compose.onNodeWithText("Quick tap", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.top
        assertEquals(restingTop, releasedTop, 0.5f)
        compose.runOnIdle {
            assertEquals(1, clicks)
            assertEquals(1, haptics.events.size)
        }
    }

    @Test
    fun draggingOffButtonCancelsActivationAndHaptics() {
        var clicks = 0
        val haptics = HapticRecorder()
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme { SEButton("Cancel me", { clicks++ }) }
            }
        }
        compose.onNodeWithText("Cancel me").performTouchInput {
            down(center)
            moveTo(Offset(width + 100f, height + 100f))
            up()
        }
        compose.runOnIdle {
            assertEquals(0, clicks)
            assertTrue(haptics.events.isEmpty())
        }
    }

    @Test
    fun disabledAndLoadingButtonsCannotActivate() {
        var clicks = 0
        val haptics = HapticRecorder()
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme {
                    Column {
                        SEButton("Disabled", { clicks++ }, enabled = false, modifier = Modifier.testTag("disabled"))
                        SEButton("Saving", { clicks++ }, loading = true, modifier = Modifier.testTag("loading"))
                    }
                }
            }
        }
        compose.onNodeWithTag("disabled").assertIsNotEnabled().performTouchInput { click() }
        compose.onNodeWithTag("loading").assertIsNotEnabled().performTouchInput { click() }
        compose.onNodeWithTag("loading").assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo),
        )
        compose.runOnIdle {
            assertEquals(0, clicks)
            assertTrue(haptics.events.isEmpty())
        }
    }

    @Test
    fun checkboxLabelTogglesOneAccessibleControl() {
        var changes = 0
        val haptics = HapticRecorder()
        compose.setContent {
            var checked by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme {
                    SECheckbox(
                        checked = checked,
                        onCheckedChange = { checked = it; changes++ },
                        label = "Choose me",
                    )
                }
            }
        }
        compose.onNodeWithText("Choose me").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("Choose me").performClick().assertIsOff()
        compose.runOnIdle {
            assertEquals(2, changes)
            assertEquals(2, haptics.events.size)
        }
    }

    @Test
    fun globalHapticsSwitchDoesNotDisableActions() {
        var clicks = 0
        val haptics = HapticRecorder()
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme(hapticsEnabled = false) {
                    SEButton("Silent", { clicks++ })
                }
            }
        }
        compose.onNodeWithText("Silent").performClick()
        compose.runOnIdle {
            assertEquals(1, clicks)
            assertTrue(haptics.events.isEmpty())
        }
    }

    @Test
    fun keyboardActivationUsesSameClickAndHapticPath() {
        var clicks = 0
        val haptics = HapticRecorder()
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme {
                    val inputMode = LocalInputModeManager.current
                    SideEffect { inputMode.requestInputMode(InputMode.Keyboard) }
                    SEButton("Keyboard", { clicks++ })
                }
            }
        }
        compose.onNodeWithText("Keyboard")
            .performSemanticsAction(SemanticsActions.RequestFocus) { it() }
        compose.waitForIdle()
        compose.onNodeWithText("Keyboard").assertIsFocused().performKeyInput {
            keyDown(Key.Enter)
            advanceEventTime(80)
            keyUp(Key.Enter)
        }
        compose.runOnIdle {
            assertEquals(1, clicks)
            assertEquals(1, haptics.events.size)
        }
    }

    @Test
    fun sheetActionAnimatesDismissalAndCallsOwnerOnce() {
        var dismissals = 0
        compose.setContent {
            var open by remember { mutableStateOf(true) }
            SETheme {
                if (open) {
                    SEBottomSheet("Details", onDismissRequest = { open = false; dismissals++ }) { dismiss ->
                        SEButton("Done", dismiss)
                    }
                }
            }
        }
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Details").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, dismissals) }
    }

    @Test
    fun largeTextRemainsInsideButtonInDarkTheme() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                SETheme(darkTheme = true) {
                    SEButton(
                        "A longer action that wraps",
                        {},
                        modifier = Modifier.width(200.dp).testTag("large"),
                    )
                }
            }
        }
        val button = compose.onNodeWithTag("large").fetchSemanticsNode().boundsInRoot
        val text = compose.onNodeWithText("A longer action that wraps", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(text.top >= button.top)
        assertTrue(text.bottom <= button.bottom)
        assertTrue(text.left >= button.left)
        assertTrue(text.right <= button.right)
    }
}
