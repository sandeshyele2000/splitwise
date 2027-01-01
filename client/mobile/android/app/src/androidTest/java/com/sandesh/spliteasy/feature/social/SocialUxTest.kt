package com.sandesh.spliteasy.feature.social

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import com.sandesh.spliteasy.data.remote.dto.*
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.feature.ledger.LocalMemberProfile
import com.sandesh.spliteasy.feature.ledger.MemberIdentity
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SocialUxTest {
    @get:Rule val compose = createComposeRule()
    private val preview =
        InvitePreviewDTO("group", "Weekend trip", 2, "USD", 3, "2030-01-01T00:00:00Z")

    @Test
    fun invitationRequiresExplicitAcceptance() {
        var accepted = 0
        compose.setContent {
            SplitEasyTheme {
                IncomingInviteSheet(
                    IncomingInviteState(link = "fixture", preview = preview),
                    true,
                    {},
                    {},
                    { accepted++ },
                    {},
                )
            }
        }
        compose.onNodeWithText("Weekend trip").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, accepted) }
        compose.onNodeWithText("Join group", ignoreCase = true).performClick()
        compose.runOnIdle { assertEquals(1, accepted) }
    }

    @Test
    fun signedOutInviteAsksForAuthenticationWithoutJoining() {
        var signIns = 0
        var accepted = 0
        compose.setContent {
            SplitEasyTheme {
                IncomingInviteSheet(
                    IncomingInviteState(link = "fixture", preview = preview.copy(kind = "friend")),
                    false,
                    {},
                    { signIns++ },
                    { accepted++ },
                    {},
                )
            }
        }
        compose.onNodeWithText("Add friend", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("Sign in to continue", ignoreCase = true).performClick()
        compose.runOnIdle {
            assertEquals(1, signIns)
            assertEquals(0, accepted)
        }
    }

    @Test
    fun expiredInviteCannotBeAccepted() {
        compose.setContent {
            SplitEasyTheme {
                IncomingInviteSheet(
                    IncomingInviteState(link = "fixture", error = 410),
                    true,
                    {},
                    {},
                    { error("must not accept") },
                    {},
                )
            }
        }
        compose.onNodeWithText("Join group", ignoreCase = true).assertDoesNotExist()
        compose
            .onNodeWithText(
                "This invitation is unavailable, expired or revoked. " +
                    "Ask the sender for a fresh link."
            )
            .assertIsDisplayed()
    }

    @Test
    fun revocationNeedsConfirmationAndLongSheetScrolls() {
        var revoked = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SplitEasyTheme(darkTheme = true) {
                    ShareInviteSheet(
                        SocialState(
                            sharing = true,
                            invitation = InvitationDTO("friend", "2030-01-01T00:00:00Z"),
                            link = "https://example.com/invite/friend/" + "a".repeat(43),
                        ),
                        {},
                        {},
                        { revoked++ },
                        {},
                    )
                }
            }
        }
        compose.onNodeWithText("Revoke link", ignoreCase = true).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(0, revoked) }
        compose.onNodeWithText("Confirm", ignoreCase = true).performClick()
        compose.runOnIdle { assertEquals(1, revoked) }
    }

    @Test
    fun memberIdentityOpensReadonlyProfile() {
        var member: Long? = null
        compose.setContent {
            SplitEasyTheme {
                CompositionLocalProvider(LocalMemberProfile provides { member = it }) {
                    MemberIdentity(7, listOf(LedgerMember(7, "Morgan")))
                }
            }
        }
        compose.onNodeWithText("Morgan").performClick()
        compose.runOnIdle { assertEquals(7L, member) }
    }

    @Test
    fun friendSelectionUsesExistingConnections() {
        var selected by mutableStateOf(emptySet<Long>())
        var added = false
        compose.setContent {
            SplitEasyTheme {
                FriendsScreen(
                    SocialState(
                        friends =
                            listOf(PublicProfileDTO(7, "Morgan", "2026-01-01T00:00:00Z", true))
                    ),
                    {},
                    {},
                    {},
                    {},
                    {},
                    {},
                    group = 2,
                    selected = selected,
                    onToggle = { selected = if (it in selected) selected - it else selected + it },
                    onAdd = { added = true },
                )
            }
        }
        compose.onNodeWithText("Registered users").assertDoesNotExist()
        compose.onNodeWithText("Morgan").performClick()
        compose
            .onAllNodesWithText("Add friends", ignoreCase = true)
            .filter(hasClickAction())
            .onFirst()
            .performClick()
        compose.runOnIdle {
            assertEquals(setOf(7L), selected)
            assertTrue(added)
        }
    }

    @Test
    fun profileHasNoFriendRequestOrEmailAction() {
        compose.setContent {
            SplitEasyTheme {
                MemberProfileScreen(
                    ProfileState(PublicProfileDTO(7, "Morgan", "2026-01-01T00:00:00Z", true)),
                    1,
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithText("Morgan").assertIsDisplayed()
        compose.onNodeWithText("Add friend", ignoreCase = true).assertDoesNotExist()
        compose.onNodeWithText("Email").assertDoesNotExist()
    }
}
