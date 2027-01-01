package com.sandesh.spliteasy.feature.ledger

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.sandesh.spliteasy.data.remote.dto.CategorySpendingDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.LedgerAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.PersonalSpendingDTO
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import org.junit.Rule
import org.junit.Test

class AnalyticsChartTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun switchesBetweenGroupTotalsAndPersonalShares() {
        chart(
            LedgerAnalyticsDTO(
                "2026-12-01",
                "2026-12-25",
                "400",
                2,
                PersonalSpendingDTO(
                    "200",
                    listOf(
                        CategorySpendingDTO("food", "100"),
                        CategorySpendingDTO("groceries", "100"),
                    ),
                ),
                listOf(CategorySpendingDTO("food", "300"), CategorySpendingDTO("transport", "100")),
            )
        )
        compose.onNodeWithText("75%", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Your share").performScrollTo().performClick()
        compose.onNodeWithText("Groceries").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Transport").assertDoesNotExist()
        compose.onAllNodesWithText("50%", substring = true).assertCountEquals(2)
    }

    @Test
    fun emptyPeriodShowsAnEmptyState() {
        chart(
            LedgerAnalyticsDTO(
                "2026-12-01",
                "2026-12-25",
                "0",
                0,
                PersonalSpendingDTO("0"),
                emptyList(),
            )
        )
        compose.onNodeWithText("No spending in this period.").assertIsDisplayed()
    }

    @Test
    fun missingBreakdownDoesNotImplyZeroSpending() {
        chart(
            LedgerAnalyticsDTO(
                "2026-12-01",
                "2026-12-25",
                "400",
                2,
                PersonalSpendingDTO("200"),
                listOf(CategorySpendingDTO("food", "400")),
            )
        )
        compose.onNodeWithText("Your share").performClick()
        compose
            .onNodeWithText("Category breakdown is unavailable for this period.")
            .assertIsDisplayed()
        compose.onNodeWithText("No spending in this period.").assertDoesNotExist()
    }

    @Test
    fun veryLargeAggregatesProduceFiniteChartFractions() {
        val amount = "1" + "0".repeat(50)
        chart(
            LedgerAnalyticsDTO(
                "2026-12-01",
                "2026-12-25",
                amount,
                1,
                PersonalSpendingDTO("0"),
                listOf(CategorySpendingDTO("food", amount)),
            )
        )
        compose.onNodeWithText("100%", substring = true).performScrollTo().assertIsDisplayed()
    }

    private fun chart(analytics: LedgerAnalyticsDTO) {
        compose.setContent {
            SplitEasyTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    GroupAnalytics(
                        GroupDTO(2, 1, "Trip", "USD", "2026-01-01T00:00:00Z"),
                        GroupLedgerState(analytics = analytics),
                        onLoad = {},
                    )
                }
            }
        }
    }
}
