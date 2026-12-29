package com.spliteasy.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
import com.spliteasy.designsystem.components.SEIconButton
import com.spliteasy.designsystem.components.SESelect
import com.spliteasy.designsystem.components.SESwitch
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class SEInteractionTest {
    @get:Rule val compose = createComposeRule()

    private class HapticRecorder : HapticFeedback {
        val events = mutableListOf<HapticFeedbackType>()

        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            events += hapticFeedbackType
        }
    }

    @Test
    fun quickTapDepressesWithoutExposingTheUpperEdge() {
        val haptics = HapticRecorder()
        var clicks = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme {
                    SEButton(
                        "Quick tap",
                        { clicks++ },
                        modifier = Modifier.background(Color.Magenta),
                    )
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val button = compose.onNodeWithText("Quick tap", ignoreCase = true)
        val resting = button.captureToImage().toPixelMap()
        val restingTop =
            compose
                .onNodeWithText("Quick tap", ignoreCase = true, useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
                .top

        compose.onNodeWithText("Quick tap", ignoreCase = true).performTouchInput { click() }
        compose.mainClock.advanceTimeBy(32)
        val pressedTop =
            compose
                .onNodeWithText("Quick tap", ignoreCase = true, useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
                .top
        val pressed = button.captureToImage().toPixelMap()
        val center = resting.width / 2
        assertTrue("A fast tap must move the face down", pressedTop > restingTop)
        assertEquals(Color.Magenta, pressed[center, 0])
        assertTrue(resting[center, resting.height - 2] != pressed[center, pressed.height - 2])

        compose.mainClock.advanceTimeBy(300)
        val releasedTop =
            compose
                .onNodeWithText("Quick tap", ignoreCase = true, useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
                .top
        assertEquals(restingTop, releasedTop, 0.5f)
        compose.runOnIdle {
            assertEquals(1, clicks)
            assertEquals(1, haptics.events.size)
        }
    }

    @Test
    fun shineSweepsLeftToRightOnlyDuringPress() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            SETheme(darkTheme = false) {
                SEButton(
                    "Shine",
                    {},
                    modifier = Modifier.width(240.dp).testTag("shine"),
                    shine = true,
                )
            }
        }
        val button = compose.onNodeWithTag("shine")
        val initial = button.captureToImage().toPixelMap()
        val left = initial.width / 4
        val right = initial.width * 3 / 4
        val y = initial.height / 5

        compose.mainClock.advanceTimeBy(220)
        val idle = button.captureToImage().toPixelMap()
        assertEquals(initial[left, y], idle[left, y])
        assertEquals(initial[right, y], idle[right, y])

        button.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(260)
        val early = button.captureToImage().toPixelMap()
        val earlyStripes = shineStarts(early, y, idle[left, y])
        val lowerY = early.height * 4 / 5
        val lowerStripes = shineStarts(early, lowerY, idle[left, y])
        assertEquals("Two stripes separated by the original fill", 2, earlyStripes.size)
        assertEquals(2, lowerStripes.size)
        assertTrue(
            "Each stripe tilts to the right at the top",
            earlyStripes.zip(lowerStripes).all { (top, bottom) -> top > bottom },
        )

        compose.mainClock.advanceTimeBy(150)
        val later = button.captureToImage().toPixelMap()
        val laterStripes = shineStarts(later, y, idle[left, y])
        assertEquals(2, laterStripes.size)
        assertTrue(
            "Both stripes move right",
            laterStripes.zip(earlyStripes).all { (laterX, earlyX) -> laterX > earlyX },
        )

        button.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(120)
        val released = button.captureToImage().toPixelMap()
        assertTrue(shineStarts(released, y, idle[left, y]).isEmpty())
    }

    private fun shineStarts(pixels: PixelMap, y: Int, base: Color): List<Int> {
        val brightness = base.luminance()
        fun isLit(x: Int) = pixels[x, y].luminance() > brightness + 0.02f
        return (pixels.width / 16 until pixels.width * 15 / 16).filter { x ->
            isLit(x) && !isLit(x - 1)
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
        compose.onNodeWithText("Cancel me", ignoreCase = true).performTouchInput {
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
                        SEButton(
                            "Disabled",
                            { clicks++ },
                            enabled = false,
                            modifier = Modifier.testTag("disabled"),
                        )
                        SEButton(
                            "Saving",
                            { clicks++ },
                            loading = true,
                            modifier = Modifier.testTag("loading"),
                        )
                    }
                }
            }
        }
        compose.onNodeWithTag("disabled").assertIsNotEnabled().performTouchInput { click() }
        compose.onNodeWithTag("loading").assertIsNotEnabled().performTouchInput { click() }
        compose
            .onNodeWithTag("loading")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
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
                        onCheckedChange = {
                            checked = it
                            changes++
                        },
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
    fun selectShowsCurrentChoiceAndCommitsFromSheet() {
        val haptics = HapticRecorder()
        var changes = 0
        compose.setContent {
            var choice by remember { mutableStateOf("First") }
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme {
                    SESelect(
                        "Choice",
                        listOf("First", "Second"),
                        choice,
                        {
                            choice = it
                            changes++
                        },
                        { it },
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Choice").performClick()
        compose
            .onNode(
                hasText("First") and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
            )
            .assertIsSelected()
        compose.onNodeWithText("Second").performClick()
        compose
            .onNode(
                hasText("Second") and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
            )
            .assertDoesNotExist()
        compose.onNodeWithContentDescription("Choice").performClick()
        compose
            .onNode(
                hasText("Second") and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
            )
            .assertIsSelected()
            .performClick()
        compose
            .onNode(
                hasText("Second") and
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
            )
            .assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, changes)
            assertEquals(1, haptics.events.count { it == HapticFeedbackType.SegmentTick })
        }
    }

    @Test
    fun switchLabelTogglesAndDisabledSwitchDoesNotRespond() {
        var changes = 0
        val haptics = HapticRecorder()
        compose.setContent {
            var checked by remember { mutableStateOf(false) }
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme {
                    Column {
                        SESwitch(
                            checked,
                            {
                                checked = it
                                changes++
                            },
                            label = "Notifications",
                        )
                        SESwitch(true, { changes++ }, label = "Unavailable", enabled = false)
                    }
                }
            }
        }
        compose.onNodeWithText("Notifications").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithText("Notifications").performClick().assertIsOff()
        compose.onNodeWithText("Unavailable").assertIsNotEnabled().performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(2, changes)
            assertEquals(
                listOf(HapticFeedbackType.ToggleOn, HapticFeedbackType.ToggleOff),
                haptics.events,
            )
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
        compose.onNodeWithText("Silent", ignoreCase = true).performClick()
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
        compose.onNodeWithText("Keyboard", ignoreCase = true).performSemanticsAction(
            SemanticsActions.RequestFocus
        ) {
            it()
        }
        compose.waitForIdle()
        compose.onNodeWithText("Keyboard", ignoreCase = true).assertIsFocused().performKeyInput {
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
                    SEBottomSheet(
                        "Details",
                        onDismissRequest = {
                            open = false
                            dismissals++
                        },
                    ) { dismiss ->
                        SEButton("Done", dismiss)
                    }
                }
            }
        }
        compose.onNodeWithText("Done", ignoreCase = true).performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Details").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, dismissals) }
    }

    @Test
    fun largeTextRemainsInsideButtonInDarkTheme() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 2f)
            ) {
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
        val text =
            compose
                .onNodeWithText(
                    "A longer action that wraps",
                    ignoreCase = true,
                    useUnmergedTree = true,
                )
                .fetchSemanticsNode()
                .boundsInRoot
        assertTrue(text.top >= button.top)
        assertTrue(text.bottom <= button.bottom)
        assertTrue(text.left >= button.left)
        assertTrue(text.right <= button.right)
    }

    @Test fun flatButtonDoesNotMoveAndStillActivatesWithHaptics() = assertFlatPress(icon = false)

    @Test fun flatIconButtonDoesNotMoveAndStillActivatesWithHaptics() = assertFlatPress(icon = true)

    private fun assertFlatPress(icon: Boolean) {
        var clicks = 0
        val haptics = HapticRecorder()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                SETheme {
                    if (icon) {
                        SEIconButton(
                            ColorPainter(Color.Blue),
                            "Flat icon",
                            { clicks++ },
                            modifier = Modifier.testTag("flat"),
                            elevated = false,
                        )
                    } else {
                        SEButton(
                            "Flat",
                            { clicks++ },
                            modifier = Modifier.testTag("flat"),
                            elevated = false,
                        )
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val face =
            if (icon) compose.onNodeWithContentDescription("Flat icon", useUnmergedTree = true)
            else compose.onNodeWithText("Flat", ignoreCase = true, useUnmergedTree = true)
        val before = face.fetchSemanticsNode().boundsInRoot
        compose.onNodeWithTag("flat").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(32)
        val pressed = face.fetchSemanticsNode().boundsInRoot
        assertEquals(before.top, pressed.top, 0.5f)
        assertEquals(before.bottom, pressed.bottom, 0.5f)
        compose.onNodeWithTag("flat").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(400)
        compose.runOnIdle {
            assertEquals(1, clicks)
            assertEquals(1, haptics.events.size)
        }
    }
}
