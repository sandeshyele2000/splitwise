package com.sandesh.spliteasy.feature.ledger

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.data.repository.LedgerRepository
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit

class GroupNavigationTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun sectionsAreDirectAndOwnerSettingsLinkToMembers() {
        group(viewer = 1)
        compose.onNodeWithText("Expenses").assertIsSelected()
        compose.onNodeWithText("Members").performClick().assertIsSelected()
        compose.onNodeWithText("Expenses").assertIsDisplayed()
        compose.onNodeWithText("Registered users").assertDoesNotExist()
        compose.onNodeWithText("Registered user ID").assertDoesNotExist()
        compose.onNodeWithText("Find user").assertDoesNotExist()
        compose.onNodeWithText("Insights").assertIsDisplayed()
        saveGroupScreenshot("group-members.png")
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Group details").assertIsDisplayed()
        compose.onNodeWithText("Manage members").performClick()
        compose.onNodeWithText("Members").assertIsSelected()
    }

    @Test
    fun memberCanNavigateWithoutOwnerSettings() {
        group(viewer = 2)
        compose.onNodeWithContentDescription("Settings").assertDoesNotExist()
        compose.onNodeWithText("Members").performClick().assertIsSelected()
        compose.onNodeWithText("Registered users").assertDoesNotExist()
    }

    private fun group(viewer: Long) {
        // These navigation interactions use supplied state and make no API requests.
        val retrofit = Retrofit.Builder().baseUrl("http://localhost:1/").build()
        val model =
            GroupLedgerViewModel(
                GroupsRepository(retrofit.create(GroupsApi::class.java)),
                LedgerRepository(retrofit.create(LedgerApi::class.java)),
            )
        compose.setContent {
            SplitEasyTheme {
                GroupLedgerScreen(
                    id = 2,
                    viewer = viewer,
                    state =
                        GroupLedgerState(
                            group = GroupDTO(2, 1, "Trip", "USD", "2026-01-01T00:00:00Z"),
                            members = listOf(LedgerMember(1, "Morgan"), LedgerMember(2, "Alex")),
                        ),
                    viewModel = model,
                    onBack = {},
                    onAddExpense = {},
                    onEditExpense = {},
                )
            }
        }
    }
}
