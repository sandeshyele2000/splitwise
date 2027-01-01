package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.SettlementCheckpointDTO
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.LedgerMember
import com.sandesh.spliteasy.data.repository.LedgerRepository
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import org.junit.Rule
import org.junit.Test
import retrofit2.Retrofit

class ExpenseCheckpointTest {
    @get:Rule val compose = createComposeRule()
    private val group = GroupDTO(2, 1, "Trip", "USD", "2026-12-01T00:00:00Z")

    private fun expense(id: Long, name: String) =
        ExpenseDTO(id, name, 1000, 1, 1, "equal", "2026-12-01", 1, emptyList())

    @Test
    fun settledHistoryShowsOnlyItsInlineLoader() {
        // No requests are made: this fixture holds an already-started loading state.
        val retrofit = Retrofit.Builder().baseUrl("https://example.test/").build()
        val model =
            GroupLedgerViewModel(
                GroupsRepository(retrofit.create(GroupsApi::class.java)),
                LedgerRepository(retrofit.create(LedgerApi::class.java)),
            )
        compose.setContent {
            SplitEasyTheme {
                GroupLedgerScreen(
                    id = group.id,
                    viewer = 1,
                    state =
                        GroupLedgerState(
                            group = group,
                            busy = true,
                            settledLoading = true,
                            checkpoint = SettlementCheckpointDTO(10, 1, "2026-12-01T10:00:00Z"),
                        ),
                    viewModel = model,
                    onBack = {},
                    onAddExpense = {},
                    onEditExpense = {},
                )
            }
        }
        compose.onNodeWithText("Previously settled").performClick()
        compose
            .onAllNodes(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .assertCountEquals(1)
    }

    @Test
    fun coveredExpensesAreCollapsedAndRemainInspectable() {
        show(
            GroupLedgerState(
                group = group,
                members = listOf(LedgerMember(1, "Morgan")),
                expenses = listOf(expense(2, "New dinner")),
                checkpoint = SettlementCheckpointDTO(10, 1, "2026-12-01T10:00:00Z"),
                settledExpenses = listOf(expense(1, "Old lunch")),
            )
        )
        compose.onNodeWithText("New dinner").assertIsDisplayed()
        compose.onNodeWithText("Old lunch").assertDoesNotExist()
        compose.onNodeWithText("Previously settled").performClick()
        compose.onNodeWithText("Old lunch").assertIsDisplayed()
        compose
            .onNode(hasText("Old lunch") and hasAnyAncestor(hasTestTag("settled-expenses-group")))
            .assertExists()
        saveGroupScreenshot("expense-checkpoint-expanded.png")
        compose.onNodeWithText("Previously settled").performClick()
        compose.onNodeWithText("Old lunch").assertDoesNotExist()
        saveGroupScreenshot("expense-checkpoint-collapsed.png")
    }

    @Test
    fun aNewCheckpointClosesThePreviousSection() {
        var state by
            mutableStateOf(
                GroupLedgerState(
                    group = group,
                    checkpoint = SettlementCheckpointDTO(10, 1, "2026-12-01T10:00:00Z"),
                    settledExpenses = listOf(expense(1, "Old lunch")),
                )
            )
        compose.setContent { Content(state) }
        compose.onNodeWithText("Previously settled").performClick()
        compose.onNodeWithText("Old lunch").assertIsDisplayed()
        compose.runOnIdle {
            state = state.copy(checkpoint = SettlementCheckpointDTO(11, 1, "2026-12-02T10:00:00Z"))
        }
        compose.onNodeWithText("Old lunch").assertDoesNotExist()
        compose.onNodeWithText("Previously settled").performClick()
        compose.onNodeWithText("Old lunch").assertIsDisplayed()
    }

    private fun show(state: GroupLedgerState) {
        compose.setContent { Content(state) }
    }

    @Composable
    private fun Content(state: GroupLedgerState) {
        SplitEasyTheme {
            Column(
                Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(PopKitTheme.spacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.small),
            ) {
                GroupExpenses(state, group, 1, {}, {}, {}, {}, {}, {}, { byteArrayOf() })
            }
        }
    }
}
