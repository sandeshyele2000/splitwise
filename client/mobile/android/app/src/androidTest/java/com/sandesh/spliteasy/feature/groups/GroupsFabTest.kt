package com.sandesh.spliteasy.feature.groups

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.feature.ledger.saveGroupScreenshot
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import io.github.sandeshyele2000.popkit.components.PopKitFab
import io.github.sandeshyele2000.popkit.components.PopKitFabAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GroupsFabTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun groupsUseTwoColumns() {
        compose.setContent {
            SplitEasyTheme {
                GroupsScreen(
                    state =
                        GroupsUiState(
                            groups =
                                listOf(
                                    GroupDTO(1, 1, "Trip", "INR", "2026-12-01T00:00:00Z"),
                                    GroupDTO(2, 1, "House", "USD", "2026-12-01T00:00:00Z"),
                                )
                        ),
                    onRefresh = {},
                    onLoadMore = {},
                    onDismissConfirmation = {},
                )
            }
        }
        val first = compose.onNodeWithText("Trip").fetchSemanticsNode().boundsInRoot
        val second = compose.onNodeWithText("House").fetchSemanticsNode().boundsInRoot
        assertEquals(first.top, second.top, 1f)
        assertTrue(second.left > first.right)
        saveGroupScreenshot("group-grid.png")
    }

    @Test
    fun filteringKeepsPaginationAvailableForUnloadedMatches() {
        compose.setContent {
            SplitEasyTheme {
                GroupsScreen(
                    state =
                        GroupsUiState(
                            groups =
                                listOf(
                                    GroupDTO(1, 1, "Trip", "INR", "2026-12-01T00:00:00Z"),
                                    GroupDTO(2, 1, "House", "USD", "2026-12-01T00:00:00Z"),
                                ),
                            canLoadMore = true,
                        ),
                    onRefresh = {},
                    onLoadMore = {},
                    onDismissConfirmation = {},
                )
            }
        }
        compose.onNodeWithContentDescription("Find in loaded groups").performTextInput("unloaded")
        compose.onNodeWithText("Trip").assertDoesNotExist()
        compose.onNodeWithText("House").assertDoesNotExist()
        compose.onNodeWithText("Load more groups").assertExists()
    }

    @Test
    fun fabOwnsCreationWithoutADuplicateButton() {
        var created = 0
        compose.setContent {
            SplitEasyTheme {
                GroupsScreen(
                    state = GroupsUiState(),
                    onRefresh = {},
                    onLoadMore = {},
                    onDismissConfirmation = {},
                    floatingActionButton = {
                        PopKitFab(
                            "Add",
                            listOf(
                                PopKitFabAction("Create group") { created++ },
                                PopKitFabAction("Add expense") {},
                            ),
                        )
                    },
                )
            }
        }
        compose.onNodeWithText("Create group", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Add").performClick()
        compose.onNodeWithText("Create group", ignoreCase = true).performClick()
        compose.runOnIdle { assertEquals(1, created) }
    }
}
