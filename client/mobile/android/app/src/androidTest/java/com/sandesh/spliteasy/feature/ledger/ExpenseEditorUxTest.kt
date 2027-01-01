package com.sandesh.spliteasy.feature.ledger

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.sandesh.spliteasy.data.remote.dto.ExpenseRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class ExpenseEditorUxTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun reviewStaysVisibleAndEqualSharesRemainAccurate() {
        var saved: ExpenseRequest? = null
        editor(onSave = { saved = it })
        compose.onNodeWithContentDescription("Description").performTextInput("Lunch")
        compose.onNodeWithContentDescription("Amount").performTextInput("10.01")
        compose.onNodeWithText("Selected participants · 2").performScrollTo().assertIsDisplayed()
        compose
            .onNodeWithText("Review expense", ignoreCase = true)
            .assertIsDisplayed()
            .performClick()
        compose.onNodeWithText("Save expense", ignoreCase = true).performClick()
        compose.runOnIdle {
            assertEquals(1001L, saved?.amount)
            assertEquals(listOf(1L, 2L), saved?.participants?.map { it.userId })
        }
    }

    @Test
    fun backProtectsAnUnsavedDraft() {
        var left = false
        editor(onBack = { left = true })
        compose.onNodeWithContentDescription("Description").performTextInput("Lunch")
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("Keep editing").assertIsDisplayed().performClick()
        compose.runOnIdle { assertFalse(left) }
        compose.onNodeWithContentDescription("Back").performClick()
        // The dialog title and action share the same wording.
        compose.onNodeWithText("Your unsaved changes will be lost.").assertIsDisplayed()
    }

    @Test
    fun datePickerCanBeCancelledWithoutLeavingTheForm() {
        editor()
        compose.onNodeWithText("Date · ", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        compose.onNodeWithText("Review expense", ignoreCase = true).assertIsDisplayed()
    }

    private fun editor(onBack: () -> Unit = {}, onSave: (ExpenseRequest?) -> Unit = {}) {
        compose.setContent {
            SplitEasyTheme {
                ExpenseEditorScreen(
                    state =
                        ExpenseEditorState(
                            group = GroupDTO(2, 1, "Trip", "USD", "2026-01-01T00:00:00Z"),
                            members = listOf(LedgerMember(1, "Morgan"), LedgerMember(2, "Alex")),
                        ),
                    editing = false,
                    viewerId = 1,
                    onBack = onBack,
                    onGroup = {},
                    onLoadMore = {},
                    onReload = {},
                    onSave = onSave,
                )
            }
        }
    }
}
