package com.spliteasy.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.SECarousel
import com.spliteasy.designsystem.components.SEFTUJ
import com.spliteasy.designsystem.components.SESnackbarDuration
import com.spliteasy.designsystem.components.SESnackbarHost
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETooltip
import com.spliteasy.designsystem.components.SETooltipPlacement
import com.spliteasy.designsystem.components.TooltipPointer
import com.spliteasy.designsystem.components.TooltipPositionProvider
import com.spliteasy.designsystem.components.rememberSESnackbarState
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEGuidanceTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun snackbarReturnsTheActionAndLeavesTheHost() {
        var action: Boolean? = null
        compose.setContent {
            SETheme {
                val snackbar = rememberSESnackbarState()
                LaunchedEffect(snackbar) {
                    action =
                        snackbar.show(
                            "Group created",
                            actionLabel = "Undo",
                            duration = SESnackbarDuration.Indefinite,
                        )
                }
                SESnackbarHost(snackbar)
            }
        }
        compose.onNodeWithText("Group created").assertIsDisplayed()
        compose.onNodeWithText("Undo").performClick()
        compose.onNodeWithText("Group created").assertDoesNotExist()
        compose.runOnIdle { assertEquals(true, action) }
    }

    @Test
    fun carouselNavigatesWithoutSwipeAndInvokesFinishOnLastPage() {
        var finished = 0
        compose.setContent {
            SETheme {
                SECarousel(
                    listOf("First page", "Second page"),
                    swipeEnabled = false,
                    onFinish = { finished++ },
                ) {
                    SEText(it)
                }
            }
        }
        compose
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1 of 2"))
            .assertIsDisplayed()
        compose.onNodeWithText("Next", ignoreCase = true).performClick()
        compose.onNodeWithText("Second page").assertIsDisplayed()
        compose.onNodeWithText("Previous", ignoreCase = true).performClick()
        compose.onNodeWithText("First page").assertIsDisplayed()
        compose.onNodeWithText("Next", ignoreCase = true).performClick()
        compose.onNodeWithText("Done", ignoreCase = true).performClick()
        compose.runOnIdle { assertEquals(1, finished) }
    }

    @Test
    fun swipeAdvancesThePageAndUpdatesTheIndicators() {
        compose.setContent {
            SETheme {
                SECarousel(listOf("First page", "Second page")) {
                    Box(Modifier.height(120.dp)) { SEText(it) }
                }
            }
        }
        compose.onNode(hasScrollAction()).performTouchInput { swipeLeft() }
        compose.onNodeWithText("Second page").assertIsDisplayed()
        compose
            .onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2 of 2"))
            .assertIsDisplayed()
    }

    @Test
    fun firstUseWrapsContentAndFinishesTheTooltipSequence() {
        var finished = 0
        compose.setContent {
            SETheme {
                var visible by remember { mutableStateOf(true) }
                Box(Modifier.padding(SESpacing.huge)) {
                    SEFTUJ(
                        visible = visible,
                        instructions = listOf("Start here", "Second instruction"),
                        onDismissRequest = { visible = false },
                        onFinish = {
                            visible = false
                            finished++
                        },
                        instructionContent = { SEText(it) },
                    ) {
                        SEText("Target view")
                    }
                }
            }
        }
        compose.onNodeWithText("Start here").assertIsDisplayed()
        compose.onNodeWithText("Next", ignoreCase = true).performClick()
        compose.onNodeWithText("Second instruction").assertIsDisplayed()
        compose.onNodeWithText("Done", ignoreCase = true).performClick()
        compose.onNodeWithText("Second instruction").assertDoesNotExist()
        compose.onNodeWithText("Target view").assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, finished) }
    }

    @Test fun tooltipBottomPointerHasNoBorderAcrossTheJoin() = assertSeamlessPointer(above = true)

    @Test fun tooltipTopPointerHasNoBorderAcrossTheJoin() = assertSeamlessPointer(above = false)

    private fun assertSeamlessPointer(above: Boolean) {
        compose.setContent {
            SETheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box {
                        SEText("Target")
                        SETooltip(
                            visible = true,
                            items = listOf("Guide"),
                            onDismissRequest = {},
                            modifier = Modifier.testTag("tooltip"),
                            placement =
                                if (above) SETooltipPlacement.Above else SETooltipPlacement.Below,
                            maxWidth = 200.dp,
                            containerColor = Color.White,
                            borderColor = Color.Red,
                        ) {
                            SEText(it)
                        }
                    }
                }
            }
        }
        val pixels = compose.onNodeWithTag("tooltip").captureToImage().toPixelMap()
        val edgeInset = with(compose.density) { 9.dp.roundToPx() }
        val y = if (above) pixels.height - edgeInset else edgeInset
        assertEquals(Color.Red, pixels[pixels.width / 4, y])
        assertEquals(Color.White, pixels[pixels.width / 2, y])
    }

    @Test
    fun tooltipFlipsAboveWhenBelowDoesNotFitAndKeepsPointingAtTheAnchor() {
        var pointer: TooltipPointer? = null
        val position =
            TooltipPositionProvider(SETooltipPlacement.Auto, margin = 12) { pointer = it }
        val result =
            position.calculatePosition(
                anchorBounds = IntRect(270, 400, 300, 430),
                windowSize = IntSize(320, 450),
                layoutDirection = LayoutDirection.Ltr,
                popupContentSize = IntSize(180, 100),
            )
        assertEquals(IntOffset(128, 300), result)
        assertEquals(TooltipPointer(above = true, centerX = 157), pointer)
    }
}
