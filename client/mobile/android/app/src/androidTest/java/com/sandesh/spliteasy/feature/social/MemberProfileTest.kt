package com.sandesh.spliteasy.feature.social

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.spliteasy.designsystem.theme.SETheme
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
            SETheme {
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
            SETheme { MemberProfileScreen(ProfileState(profile = profile), 2, {}, {}) }
        }
        compose.onNodeWithText("ADD FRIEND").assertDoesNotExist()
    }

    @Test
    fun connectedProfileShowsFriends() {
        compose.setContent {
            SETheme {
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
            SETheme {
                MemberProfileScreen(ProfileState(profile = profile, addingFriend = true), 1, {}, {})
            }
        }
        compose.onNodeWithText("ADD FRIEND").assertIsNotEnabled()
    }
}
