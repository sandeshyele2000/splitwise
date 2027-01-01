package com.sandesh.spliteasy.feature.social

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MemberProfileTest {
    @get:Rule val compose = createComposeRule()
    private val profile = PublicProfileDTO(2, "Alex", "2026-01-01T00:00:00Z")

    @Test
    fun nonFriendCanBeAddedAndFailuresRemainRetryable() {
        var additions = 0
        compose.setContent {
            SplitEasyTheme {
                MemberProfileScreen(
                    ProfileState(profile = profile, addFriendFailed = true),
                    viewer = 1,
                    onBack = {},
                    onRefresh = {},
                    onAddFriend = { additions++ },
                )
            }
        }
        compose.onNodeWithText("ADD FRIEND").performClick()
        assertEquals(1, additions)
        compose
            .onNodeWithText(
                "Couldn’t add friend. Check that you still share a group and try again."
            )
            .assertExists()
    }

    @Test
    fun ownProfileHasNoAddFriendAction() {
        compose.setContent {
            SplitEasyTheme { MemberProfileScreen(ProfileState(profile = profile), 2, {}, {}) }
        }
        compose.onNodeWithText("ADD FRIEND").assertDoesNotExist()
    }

    @Test
    fun connectedProfileShowsFriends() {
        compose.setContent {
            SplitEasyTheme {
                MemberProfileScreen(
                    ProfileState(profile = profile.copy(isFriend = true)),
                    1,
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithText("Friends").assertExists()
        compose.onNodeWithText("ADD FRIEND").assertDoesNotExist()
    }

    @Test
    fun pendingAdditionDisablesTheAction() {
        compose.setContent {
            SplitEasyTheme {
                MemberProfileScreen(ProfileState(profile = profile, addingFriend = true), 1, {}, {})
            }
        }
        compose.onNodeWithText("ADD FRIEND").assertIsNotEnabled()
    }

    @Test
    fun removalLivesInProfileAndRequiresConfirmation() {
        var removals = 0
        compose.setContent {
            SplitEasyTheme {
                MemberProfileScreen(
                    ProfileState(
                        profile = profile.copy(isFriend = true),
                        removeFriendFailed = true,
                    ),
                    viewer = 1,
                    onBack = {},
                    onRefresh = {},
                    onRemoveFriend = { removals++ },
                )
            }
        }
        compose
            .onNodeWithText("Could not remove this friend. Please try again.")
            .performScrollTo()
            .assertExists()
        compose.onNodeWithText("Remove friend", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Manage friendship").performClick()
        compose.onNodeWithText("Remove friend", ignoreCase = true).performClick()
        compose.runOnIdle { assertEquals(0, removals) }
        compose
            .onNode(hasText("Remove friend", ignoreCase = true) and hasAnyAncestor(isDialog()))
            .performClick()
        compose.runOnIdle { assertEquals(1, removals) }
    }
}
