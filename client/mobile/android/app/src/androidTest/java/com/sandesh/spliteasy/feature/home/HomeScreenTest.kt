package com.sandesh.spliteasy.feature.home

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.sandesh.spliteasy.data.remote.dto.CategoryDayDTO
import com.sandesh.spliteasy.data.remote.dto.CategorySpendingDTO
import com.sandesh.spliteasy.data.remote.dto.CurrencyAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.DailySpendingDTO
import com.sandesh.spliteasy.data.remote.dto.PersonalAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionPersonDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.sandesh.spliteasy.feature.analytics.AnalyticsScreen
import com.sandesh.spliteasy.feature.analytics.AnalyticsUiState
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun analyticsFiltersSupportOtherDetails() {
        val data =
            PersonalAnalyticsDTO(
                1,
                "2026-12-01",
                "2026-12-15",
                listOf(
                    CurrencyAnalyticsDTO(
                        "USD",
                        "300",
                        "300",
                        spendingByCategory = listOf(CategorySpendingDTO("other", "300")),
                        spendingByDay = listOf(DailySpendingDTO("2026-12-01", "300")),
                        categorySpendingByDay =
                            listOf(CategoryDayDTO("2026-12-01", "other", "medical", "300")),
                    )
                ),
            )
        compose.setContent {
            SplitEasyTheme {
                AnalyticsScreen(
                    AnalyticsUiState(
                        from = LocalDate.of(2026, 12, 1),
                        through = LocalDate.of(2026, 12, 14),
                        analytics = data,
                    ),
                    { _, _ -> },
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithContentDescription("Analytics filters").performClick()
        compose.onNodeWithContentDescription("Trend category").performScrollTo().performClick()
        compose
            .onNode(
                hasText("Other") and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)
            )
            .performScrollTo()
            .performClick()
        compose
            .onNodeWithContentDescription("Other category detail")
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("medical").performClick()
        compose.onNodeWithText("Apply filters", ignoreCase = true).performScrollTo().performClick()
        compose.onNodeWithText("Weekly expense shares · medical").performScrollTo().assertExists()
    }

    @Test
    fun invalidAmountsAreUnavailableRatherThanShownAsZero() {
        val data =
            PersonalAnalyticsDTO(
                1,
                "2026-12-01",
                "2026-12-31",
                listOf(CurrencyAnalyticsDTO("USD", "unknown", "unknown")),
            )
        compose.setContent { SplitEasyTheme { HomeScreen(HomeUiState(analytics = data), {}, {}) } }
        compose
            .onNodeWithText("Spending summary is unavailable. Pull down to refresh.")
            .assertExists()
        compose.onNodeWithText("$0.00").assertDoesNotExist()
    }

    @Test
    fun homeShowsOnlyRecentActivityAndAnalytics() {
        compose.setContent { SplitEasyTheme { HomeScreen(HomeUiState(), {}, {}) } }
        compose.onNodeWithText("Recent activity").assertExists()
        compose.onNodeWithText("Analytics").assertExists()
        compose.onNodeWithText("Your group balances").assertDoesNotExist()
        compose.onNodeWithText("Spending calendar").assertDoesNotExist()
        compose.onNodeWithText("Your milestones").assertDoesNotExist()
    }

    @Test
    fun recentSettlementShowsPayerTextAndLargeAvatar() {
        val payment =
            TransactionDTO(
                1,
                TransactionType.Settlement,
                2,
                "Trip",
                "USD",
                300,
                TransactionPersonDTO(8, "Alex"),
                "2026-12-30T00:00:00Z",
                payee = TransactionPersonDTO(7, "Morgan"),
                actor = TransactionPersonDTO(9, "Sam"),
            )
        compose.setContent {
            SplitEasyTheme { HomeScreen(HomeUiState(recentTransactions = listOf(payment)), {}, {}) }
        }
        compose.onNodeWithText("Paid by Alex").assertIsDisplayed()
        compose.onNodeWithContentDescription("Recorded by Sam").assertIsDisplayed()
    }

    @Test
    fun homeNavigationButtonsOpenAnalyticsAndActivities() {
        var opened = 0
        var activities = 0
        val data =
            PersonalAnalyticsDTO(
                1,
                "2026-12-01",
                "2026-12-31",
                listOf(CurrencyAnalyticsDTO("USD", "0", "0")),
            )
        compose.setContent {
            SplitEasyTheme {
                HomeScreen(
                    HomeUiState(analytics = data),
                    {},
                    { activities++ },
                    onAnalytics = { opened++ },
                )
            }
        }
        compose.onNodeWithText("Explore analytics").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, opened) }
        compose.onNodeWithText("Spending by category").assertDoesNotExist()
        compose.onNodeWithText("Spending over time").assertDoesNotExist()
        compose.onNodeWithText("View activity", ignoreCase = true).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(1, activities) }
    }

    @Test
    fun homeShowsBarSummaryBeforeRecentActivityWithoutTheDetailedPie() {
        val data =
            PersonalAnalyticsDTO(
                1,
                "2026-12-01",
                "2026-12-31",
                listOf(
                    CurrencyAnalyticsDTO(
                        "USD",
                        "300",
                        "300",
                        listOf(CategorySpendingDTO("food", "300")),
                        listOf(DailySpendingDTO("2026-12-02", "300")),
                    )
                ),
            )
        compose.setContent { SplitEasyTheme { HomeScreen(HomeUiState(analytics = data), {}, {}) } }
        compose.onNodeWithText("Expenditure this month").assertExists()
        compose
            .onNodeWithText("Your expense shares across your current groups", substring = true)
            .assertDoesNotExist()
        compose.onNodeWithText("Spending over time").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Spending by category").assertDoesNotExist()
        compose.onNodeWithText("Recent activity").performScrollTo()
        val explore =
            compose.onNodeWithText("Explore analytics").fetchSemanticsNode().boundsInRoot.top
        val chart =
            compose.onNodeWithText("Spending over time").fetchSemanticsNode().boundsInRoot.top
        assertTrue(explore > chart)
        val recent = compose.onNodeWithText("Recent activity").fetchSemanticsNode().boundsInRoot.top
        val trend =
            compose.onNodeWithText("Spending over time").fetchSemanticsNode().boundsInRoot.top
        assertTrue(recent > trend)
    }

    @Test
    fun detailedAnalyticsAppliesDatePreset() {
        var applied: Pair<LocalDate, LocalDate>? = null
        compose.setContent {
            SplitEasyTheme {
                AnalyticsScreen(
                    AnalyticsUiState(),
                    { from, through -> applied = from to through },
                    {},
                    {},
                )
            }
        }
        compose.onNodeWithContentDescription("Date range").assertDoesNotExist()
        compose.onNodeWithContentDescription("Analytics filters").performClick()
        compose.onNodeWithContentDescription("Date range").performClick()
        compose.onNodeWithText("Last 90 days").performClick()
        compose.onNodeWithText("Apply filters", ignoreCase = true).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(LocalDate.now().minusDays(89) to LocalDate.now(), applied)
        }
    }

    @Test
    fun dismissingTheFilterSheetDoesNotApplyTheDraft() {
        var applies = 0
        compose.setContent {
            SplitEasyTheme { AnalyticsScreen(AnalyticsUiState(), { _, _ -> applies++ }, {}, {}) }
        }
        compose.onNodeWithContentDescription("Analytics filters").performClick()
        compose.onNodeWithContentDescription("Date range").performClick()
        compose.onNodeWithText("Last 90 days").performClick()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNodeWithContentDescription("Date range").assertDoesNotExist()
        compose.runOnIdle { assertEquals(0, applies) }
    }

    @Test
    fun personalChartsKeepCurrenciesSeparateAndRemainScrollable() {
        val data =
            PersonalAnalyticsDTO(
                1,
                "2026-12-01",
                "2026-12-31",
                listOf(
                    CurrencyAnalyticsDTO(
                        "USD",
                        "300",
                        "300",
                        listOf(CategorySpendingDTO("food", "300")),
                        listOf(DailySpendingDTO("2026-12-02", "300")),
                    ),
                    CurrencyAnalyticsDTO(
                        "JPY",
                        "900",
                        "900",
                        listOf(CategorySpendingDTO("transport", "900")),
                        listOf(DailySpendingDTO("2026-12-03", "900")),
                    ),
                ),
            )
        compose.setContent {
            SplitEasyTheme {
                AnalyticsScreen(AnalyticsUiState(analytics = data), { _, _ -> }, {}, {})
            }
        }
        compose.onAllNodesWithText("$3.00").assertCountEquals(2)
        compose.onNodeWithText("Spending by category").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Spending over time").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Analytics filters").performClick()
        compose.onNodeWithContentDescription("Currency").performScrollTo().performClick()
        compose.onNodeWithText("JPY").performClick()
        compose.onNodeWithText("Apply filters", ignoreCase = true).performScrollTo().performClick()
        compose.onAllNodesWithText("$3.00").assertCountEquals(0)
        compose.onNodeWithText("All-time expense shares", substring = true).assertExists()
    }
}
