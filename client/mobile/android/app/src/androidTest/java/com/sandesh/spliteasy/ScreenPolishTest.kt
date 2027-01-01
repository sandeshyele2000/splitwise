package com.sandesh.spliteasy

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.remote.dto.SharedGroupDTO
import com.sandesh.spliteasy.feature.groups.GroupsScreen
import com.sandesh.spliteasy.feature.groups.GroupsUiState
import com.sandesh.spliteasy.feature.social.FriendsScreen
import com.sandesh.spliteasy.feature.social.MemberProfileScreen
import com.sandesh.spliteasy.feature.social.ProfileState
import com.sandesh.spliteasy.feature.social.SocialState
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import io.github.sandeshyele2000.popkit.components.PopKitFab
import io.github.sandeshyele2000.popkit.components.PopKitFabAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ScreenPolishTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun friendsSearchKeepsTheListAndShowsNoMatch() {
        compose.setContent {
            SplitEasyTheme {
                FriendsScreen(
                    SocialState(
                        friends =
                            listOf(
                                PublicProfileDTO(2, "Alex", "2026-01-01T00:00:00Z"),
                                PublicProfileDTO(3, "Priya", "2026-01-01T00:00:00Z"),
                            )
                    ),
                    {},
                    {},
                    {},
                    {},
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithContentDescription("Find in loaded friends").performTextInput("priya")
        compose.onNodeWithText("Priya").assertExists()
        compose.onNodeWithText("Alex").assertDoesNotExist()
        compose
            .onNodeWithContentDescription("Find in loaded friends")
            .performTextReplacement("missing")
        compose.onNodeWithText("No matching friends in this list.").assertExists()
    }

    @Test
    fun knownSharedGroupsOpenWithoutExposingPrivateGroups() {
        var opened = 0L
        compose.setContent {
            SplitEasyTheme {
                MemberProfileScreen(
                    ProfileState(
                        profile =
                            PublicProfileDTO(
                                2,
                                "Alex",
                                "2026-01-01T00:00:00Z",
                                sharedGroups = listOf(SharedGroupDTO(5, "Shared trip", "USD")),
                            )
                    ),
                    1,
                    {},
                    {},
                    onOpenGroup = { opened = it },
                )
            }
        }
        compose.onNodeWithText("Shared trip").performScrollTo().performClick()
        assertEquals(5L, opened)
    }

    @Test
    fun inviteActionStaysClearOfFloatingButtonAndShowsMoneyDirections() {
        compose.setContent {
            SplitEasyTheme {
                GroupsScreen(
                    GroupsUiState(
                        groups =
                            listOf(
                                GroupDTO(
                                    2,
                                    1,
                                    "Trip",
                                    "USD",
                                    "2026-01-01T00:00:00Z",
                                    owed = "300",
                                    receivable = "200",
                                )
                            )
                    ),
                    {},
                    {},
                    {},
                    onJoinInvite = {},
                    floatingActionButton = {
                        PopKitFab("Add", listOf(PopKitFabAction("Create group", {})))
                    },
                )
            }
        }
        compose.onNodeWithText("You owe $3.00").assertExists()
        compose.onNodeWithText("You’re owed $2.00").assertExists()
        compose.onNodeWithText("JOIN FROM INVITE").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Add").assertIsDisplayed()
        val invite = compose.onNodeWithText("JOIN FROM INVITE").fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithContentDescription("Add").fetchSemanticsNode().boundsInRoot
        assertTrue(invite.bottom < action.top)
    }
}
