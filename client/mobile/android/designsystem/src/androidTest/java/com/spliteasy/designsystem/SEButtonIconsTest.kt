package com.spliteasy.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SEButtonIconsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun iconsSurroundTheLabelAndKeepOneButtonAction() {
        var clicks = 0
        compose.setContent {
            SETheme {
                SEButton(
                    "Explore analytics",
                    { clicks++ },
                    style = SEButtonStyle.Secondary,
                    leadingIcon = {
                        SEIcon(
                            painterResource(R.drawable.se_ic_calendar_next),
                            null,
                            Modifier.testTag("leading"),
                        )
                    },
                    trailingIcon = {
                        SEIcon(
                            painterResource(R.drawable.se_ic_calendar_next),
                            null,
                            Modifier.testTag("trailing"),
                        )
                    },
                )
            }
        }
        val leading =
            compose
                .onNodeWithTag("leading", useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
        val text =
            compose
                .onNodeWithText("Explore analytics", useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
        val trailing =
            compose
                .onNodeWithTag("trailing", useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot
        assertTrue(leading.right <= text.left)
        assertTrue(text.right <= trailing.left)
        compose.onNodeWithText("Explore analytics").performClick()
        compose.runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun loadingReplacesIconsAndDisabledButtonsDoNotActivate() {
        var loading by mutableStateOf(false)
        var clicks = 0
        compose.setContent {
            SETheme {
                SEButton(
                    "Continue",
                    { clicks++ },
                    enabled = false,
                    loading = loading,
                    style = SEButtonStyle.Secondary,
                    leadingIcon = {
                        SEIcon(
                            painterResource(R.drawable.se_ic_calendar_next),
                            null,
                            Modifier.testTag("leading"),
                        )
                    },
                    trailingIcon = {
                        SEIcon(
                            painterResource(R.drawable.se_ic_calendar_next),
                            null,
                            Modifier.testTag("trailing"),
                        )
                    },
                )
            }
        }
        compose.onNodeWithTag("leading", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("trailing", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Continue").assertIsNotEnabled().performClick()
        compose.runOnIdle {
            assertEquals(0, clicks)
            loading = true
        }
        compose.onNodeWithTag("leading", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("trailing", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Continue").assertIsNotEnabled()
    }
}
