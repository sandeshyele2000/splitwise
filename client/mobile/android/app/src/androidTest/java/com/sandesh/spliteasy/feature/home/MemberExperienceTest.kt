package com.sandesh.spliteasy.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.MemberDTO
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.feature.groups.GroupMemberAvatars
import com.sandesh.spliteasy.feature.ledger.LocalViewerId
import com.sandesh.spliteasy.feature.ledger.MemberIdentity
import com.sandesh.spliteasy.feature.ledger.memberLabel
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MemberExperienceTest {
    @get:Rule val compose = createComposeRule()
    private val group =
        GroupDTO(
            2,
            7,
            "Weekend",
            "USD",
            "2026-01-01T00:00:00Z",
            members = listOf(MemberDTO(7, "Morgan"), MemberDTO(8, "Alex"), MemberDTO(9, "Sam")),
            memberCount = 5,
            owed = "300",
            receivable = "0",
        )

    @Test
    fun memberAvatarsAnnounceYouAndTheRealMemberCount() {
        compose.setContent {
            SETheme {
                CompositionLocalProvider(LocalViewerId provides 7L) {
                    GroupMemberAvatars(group)
                }
            }
        }
        compose.onNodeWithContentDescription("5 members: You, Alex, Sam").assertExists()
        compose.onNodeWithText("+2", useUnmergedTree = true).assertExists()
    }

    @Test
    fun identityRowsAndPickerLabelsUseYouOnlyForTheViewer() {
        val members = listOf(LedgerMember(7, "Morgan"), LedgerMember(8, "Alex"))
        compose.setContent {
            SETheme {
                CompositionLocalProvider(LocalViewerId provides 7L) {
                    Column {
                        MemberIdentity(7, members)
                        SEText(memberLabel(8, members))
                    }
                }
            }
        }
        compose.onNodeWithText("You").assertExists()
        compose.onNodeWithText("Alex").assertExists()
        compose.onNodeWithText("Morgan").assertDoesNotExist()
    }

    @Test
    fun homeShowsSeparateOwedAndReceivableAndOpensTheGroup() {
        var opened = 0L
        compose.setContent {
            SETheme {
                HomeGroupBalances(HomeUiState(groups = listOf(group)), { opened = it }, {}, {})
            }
        }
        compose.onNodeWithText("You owe $3.00").assertExists()
        compose.onNodeWithText("Owed to you $0.00").assertExists()
        compose.onNodeWithText("Weekend").performClick()
        assertEquals(2L, opened)
    }

    @Test
    fun missingServerTotalsAreUnavailableRatherThanZero() {
        compose.setContent {
            SETheme {
                HomeGroupBalances(
                    HomeUiState(groups = listOf(group.copy(owed = null, receivable = null))),
                    {},
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithText("Balance unavailable").assertExists()
        compose.onNodeWithText("You owe $0.00").assertDoesNotExist()
    }

    @Test
    fun overflowCountStaysOnOneLineWithLargeText() {
        compose.setContent {
            SETheme {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    GroupMemberAvatars(group.copy(memberCount = 100))
                }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        compose
            .onNodeWithText("+97", useUnmergedTree = true)
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertEquals(1, layouts.single().lineCount)
    }

    @Test
    fun oneMemberUsesSingularAccessibleCopy() {
        compose.setContent {
            SETheme {
                CompositionLocalProvider(LocalViewerId provides 7L) {
                    GroupMemberAvatars(group.copy(members = group.members.take(1), memberCount = 1))
                }
            }
        }
        compose.onNodeWithContentDescription("1 member: You").assertExists()
    }
}
