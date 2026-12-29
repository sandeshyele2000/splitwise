package com.sandesh.spliteasy.feature.ledger

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.sandesh.spliteasy.data.remote.dto.ExpenseRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.spliteasy.designsystem.components.SEFab
import com.spliteasy.designsystem.components.SEFabAction
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExpenseFabTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun actionSheetUsesTwoColumnsAndKeepsAnOddFinalActionInOneColumn() {
        var chosen: String? = null
        compose.setContent {
            SETheme {
                SEFab(
                    "Add",
                    listOf(
                        SEFabAction("New group") { chosen = "group" },
                        SEFabAction("Add expense") { chosen = "expense" },
                        SEFabAction("Settle up") { chosen = "settlement" },
                    ),
                )
            }
        }
        compose.onNodeWithContentDescription("Add").performClick()
        val first = compose.onNodeWithText("New group").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithText("Add expense").fetchSemanticsNode().boundsInRoot
        val third = compose.onNodeWithText("Settle up").fetchSemanticsNode().boundsInRoot
        assertEquals(first.center.y, second.center.y, 1f)
        assertTrue(first.right <= second.left)
        assertTrue(third.top > first.bottom)
        assertEquals(first.width, third.width, 1f)
        compose.onNodeWithText("Settle up").performClick()
        compose.runOnIdle { assertEquals("settlement", chosen) }
        compose.onNodeWithText("New group").assertDoesNotExist()
    }

    @Test
    fun fabOpensExpensePickerThenSubmitsForSelectedGroup() {
        val group = GroupDTO(2, 1, "Trip", "USD", "2026-01-01T00:00:00Z")
        var request: ExpenseRequest? = null
        compose.setContent {
            var editor by remember { mutableStateOf(false) }
            var selected by remember { mutableStateOf<GroupDTO?>(null) }
            SETheme {
                if (editor) {
                    ExpenseEditorScreen(
                        state =
                            ExpenseEditorState(
                                groups = listOf(group),
                                group = selected,
                                members =
                                    listOf(LedgerMember(1, "Morgan"), LedgerMember(2, "Alex")),
                            ),
                        editing = false,
                        viewerId = 1,
                        onBack = {},
                        onGroup = { selected = group },
                        onLoadMore = {},
                        onReload = {},
                        onSave = { request = it },
                    )
                } else {
                    SEFab(
                        "Add",
                        listOf(
                            SEFabAction("New group") {},
                            SEFabAction("Add expense") { editor = true },
                        ),
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Add").performClick()
        compose.onNodeWithText("Add expense").performClick()
        compose.onNodeWithText("Trip").performClick()
        compose.onNodeWithContentDescription("Description").performTextInput("Lunch")
        compose.onNodeWithContentDescription("Amount").performTextInput("12.50")
        compose.onNodeWithText("Review expense", ignoreCase = true).performClick()
        compose.onNodeWithText("Save expense", ignoreCase = true).performClick()
        compose.runOnIdle {
            assertEquals(1250L, request?.amount)
            assertEquals("equal", request?.splitType)
            assertEquals(listOf(1L, 2L), request?.participants?.map { it.userId })
        }
    }
}
