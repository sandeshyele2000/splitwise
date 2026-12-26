package com.sandesh.spliteasy.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.Density
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.spliteasy.designsystem.theme.SETheme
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
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                SETheme(darkTheme = true) {
                    AccountScreen(
                        user = UserDTO(1, "Morgan Avery", "morgan.avery@example.test", "2025-04-17T12:00:00Z"),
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
        assertTrue(avatar.height > 0f && avatar.height <= screen.height * 0.30f)
        assertEquals(screen.center.x, avatar.center.x, 1f)
        compose.onNodeWithText("Morgan Avery").assertIsDisplayed()
        compose.onNodeWithText("morgan.avery@example.test").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Log out").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, signOuts) }
    }

    @Test
    fun profileStillRefreshesWithAPullGesture() {
        var refreshes = 0
        compose.setContent {
            SETheme {
                AccountScreen(
                    user = UserDTO(1, "Morgan Avery", "morgan@example.test", "2025-04-17T12:00:00Z"),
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
}
