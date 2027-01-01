package com.sandesh.spliteasy.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AccountScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun customAvatarFitsTheHeaderAndLogoutWorksAtLargeText() {
        var signOuts = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 2f)
            ) {
                SplitEasyTheme(darkTheme = true) {
                    AccountScreen(
                        user =
                            UserDTO(
                                1,
                                "Morgan Avery",
                                "morgan.avery@example.test",
                                "2025-04-17T12:00:00Z",
                            ),
                        isSigningOut = false,
                        isRefreshing = false,
                        profileRefreshFailed = false,
                        logoutFailed = false,
                        onRefresh = {},
                        onSignOut = { signOuts++ },
                        modifier = Modifier.fillMaxSize().testTag("account"),
                        avatar = { Box(it.testTag("avatar")) },
                    )
                }
            }
        }

        compose.onNodeWithText("Account").assertDoesNotExist()
        val screen = compose.onNodeWithTag("account").fetchSemanticsNode().boundsInRoot
        val avatar = compose.onNodeWithTag("avatar").fetchSemanticsNode().boundsInRoot
        assertTrue(avatar.height > 0f && avatar.height <= screen.height * 0.38f)
        assertEquals(screen.center.x, avatar.center.x, 1f)
        compose.onNodeWithText("Morgan Avery").assertIsDisplayed()
        compose.onNodeWithText("morgan.avery@example.test").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Account settings").performClick()
        compose.onNodeWithText("Log out").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, signOuts) }
    }

    @Test
    fun profileStillRefreshesWithAPullGesture() {
        var refreshes = 0
        compose.setContent {
            SplitEasyTheme {
                AccountScreen(
                    user =
                        UserDTO(1, "Morgan Avery", "morgan@example.test", "2025-04-17T12:00:00Z"),
                    isSigningOut = false,
                    isRefreshing = false,
                    profileRefreshFailed = false,
                    logoutFailed = false,
                    onRefresh = { refreshes++ },
                    onSignOut = {},
                )
            }
        }
        compose.onNode(hasScrollAction()).performTouchInput { swipeDown() }
        compose.waitUntil { refreshes == 1 }
    }

    @Test
    fun emptyFriendsCardOffersAddFriendNavigation() {
        var adds = 0
        compose.setContent {
            SplitEasyTheme {
                AccountScreen(
                    UserDTO(1, "Example", "example@example.test", "2026-01-01T00:00:00Z"),
                    false,
                    false,
                    false,
                    false,
                    {},
                    {},
                    onAddFriend = { adds++ },
                )
            }
        }
        compose.onNodeWithText("No friends yet").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Add friend").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, adds) }
    }

    @Test
    fun addFriendScreenOffersInviteAndPasteActions() {
        var invites = 0
        var pastes = 0
        compose.setContent { SplitEasyTheme { AddFriendScreen({}, { invites++ }, { pastes++ }) } }
        compose.onNodeWithText("Invite a friend", ignoreCase = true).performClick()
        compose.onNodeWithText("Join from invite", ignoreCase = true).performClick()
        compose.runOnIdle {
            assertEquals(1, invites)
            assertEquals(1, pastes)
        }
    }

    @Test
    fun avatarAndFriendCardsOpenWithoutInlineRemoval() {
        var edits = 0
        var opened = 0L
        compose.setContent {
            SplitEasyTheme(darkTheme = false) {
                AccountScreen(
                    UserDTO(1, "Example", "example@example.test", "2026-01-01T00:00:00Z"),
                    false,
                    false,
                    false,
                    false,
                    {},
                    {},
                    onEditAvatar = { edits++ },
                    friends =
                        (1L..12L).map {
                            PublicProfileDTO(it, "Friend $it", "2026-01-01T00:00:00Z", true)
                        },
                    onOpenFriend = { opened = it },
                )
            }
        }
        saveAvatarScreenshot(compose, "profile-reference.png")
        compose.onNodeWithText("Edit avatar").assertExists()
        compose.onNodeWithContentDescription("Edit avatar").performClick()
        compose.onNodeWithText("Your space").assertDoesNotExist()
        compose.onNodeWithText("Friend 1").performScrollTo().performClick()
        compose.onNodeWithText("Remove friend", ignoreCase = true).assertDoesNotExist()
        compose.runOnIdle {
            assertEquals(1, edits)
            assertEquals(1L, opened)
        }
        compose.onNodeWithTag("account-friends").performScrollToNode(hasText("Friend 10"))
        compose.onNodeWithText("Friend 10").assertExists()
        compose.onNodeWithText("Friend 11").assertDoesNotExist()
    }
}
