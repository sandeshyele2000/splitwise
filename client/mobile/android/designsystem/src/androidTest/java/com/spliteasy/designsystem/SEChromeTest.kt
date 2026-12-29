package com.spliteasy.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import com.spliteasy.designsystem.components.SEBottomBar
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SECheckbox
import com.spliteasy.designsystem.components.SEModal
import com.spliteasy.designsystem.components.SENavigationItem
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.components.SETopBar
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SEChromeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun topBarAcceptsInteractiveSlotsAndKeepsCenterCentered() {
        var actions = 0
        compose.setContent {
            var checked by remember { mutableStateOf(false) }
            var text by remember { mutableStateOf("") }
            SETheme {
                SETopBar(
                    modifier = Modifier.testTag("bar"),
                    left = { SECheckbox(checked, { checked = it }, label = "Left") },
                    center = {
                        SETextField(text, { text = it }, modifier = Modifier.testTag("center"))
                    },
                    right = { SEButton("Right", { actions++ }) },
                )
            }
        }
        val bar = compose.onNodeWithTag("bar").fetchSemanticsNode().boundsInRoot
        val center = compose.onNodeWithTag("center").fetchSemanticsNode().boundsInRoot
        assertEquals(bar.center.x, center.center.x, 1f)
        compose.onNodeWithText("Left").performClick().assertIsOn()
        compose.onNode(hasSetTextAction()).performTextInput("Search")
        compose.onNodeWithText("Right", ignoreCase = true).performClick()
        compose.runOnIdle { assertEquals(1, actions) }
    }

    @Test
    fun bottomBarUsesTabSemanticsAndIgnoresReselectionAndDisabledItems() {
        var selections = 0
        compose.setContent {
            var selected by remember { mutableStateOf(0) }
            SETheme {
                SEBottomBar(
                    items =
                        listOf(
                            SENavigationItem(0, "First", ColorPainter(Color.Red)),
                            SENavigationItem(1, "Second", ColorPainter(Color.Blue)),
                            SENavigationItem(
                                2,
                                "Disabled",
                                ColorPainter(Color.Gray),
                                enabled = false,
                            ),
                        ),
                    selected = selected,
                    onSelect = {
                        selected = it
                        selections++
                    },
                )
            }
        }
        compose
            .onNodeWithText("Second")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
            .performClick()
            .assertIsSelected()
        compose.onNodeWithText("Second").performClick()
        compose.onNodeWithText("Disabled").assertIsNotEnabled()
        compose.runOnIdle { assertEquals(1, selections) }
    }

    @Test
    fun modalHonorsBackPolicyAndAllowsExplicitAction() {
        var confirmations = 0
        var dismissals = 0
        compose.setContent {
            var open by remember { mutableStateOf(true) }
            SETheme {
                if (open)
                    SEModal(
                        title = "Decision",
                        onDismissRequest = {
                            dismissals++
                            open = false
                        },
                        dismissOnBackPress = false,
                        showCloseButton = false,
                        actions = {
                            SEButton(
                                "Confirm",
                                {
                                    confirmations++
                                    open = false
                                },
                            )
                        },
                    ) {
                        SETextField("", {}, label = { SEText("Content") })
                    }
            }
        }
        Espresso.pressBack()
        compose.onNodeWithText("Confirm", ignoreCase = true).performClick()
        compose.runOnIdle {
            assertEquals(0, dismissals)
            assertEquals(1, confirmations)
        }
    }

    @Test
    fun modalBackDismissesExactlyOnceByDefault() {
        var dismissals = 0
        compose.setContent {
            var open by remember { mutableStateOf(true) }
            SETheme {
                if (open)
                    SEModal(
                        "Dismiss",
                        {
                            open = false
                            dismissals++
                        },
                    ) {
                        SEText("Content")
                    }
            }
        }
        Espresso.pressBack()
        compose.runOnIdle { assertEquals(1, dismissals) }
    }
}
