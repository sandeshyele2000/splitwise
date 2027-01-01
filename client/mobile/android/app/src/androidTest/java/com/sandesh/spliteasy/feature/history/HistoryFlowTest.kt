package com.sandesh.spliteasy.feature.history

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandesh.spliteasy.data.remote.api.TransactionsApi
import com.sandesh.spliteasy.data.remote.dto.PersonalAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionPageDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionPersonDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import io.github.sandeshyele2000.popkit.components.PopKitScaffold
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class HistoryFlowTest {
    @get:Rule val compose = createComposeRule()
    private val store = ViewModelStore()
    private lateinit var api: FakeTransactionsApi
    private lateinit var repository: TransactionsRepository
    private var vmCount = 0

    @Before
    fun setUp() {
        api = FakeTransactionsApi()
        repository = TransactionsRepository(api)
    }

    @After
    fun tearDown() {
        compose.runOnIdle { store.clear() }
    }

    @Test
    fun overlappingExpenseAndSettlementIdsBothRemainVisible() {
        val items = listOf(expense(1), settlement(1))
        api.respond = { page(items) }
        val vm = viewModel()
        compose.waitUntil(5_000) { !vm.uiState.value.isLoading }
        assertEquals(items, vm.uiState.value.transactions)
        assertEquals(7L, vm.uiState.value.userId)
        assertEquals(20, api.requests.single().limit)
        assertNull(api.requests.single().cursor)
        assertEquals(
            activityDayBounds(vm.uiState.value.selectedDate, ZoneId.of(vm.uiState.value.zoneId))
                .first,
            api.requests.single().from,
        )
    }

    @Test
    fun paginationDeduplicatesByTypeAndIdAndPreventsConcurrentRequests() {
        val pending = CompletableDeferred<TransactionPageDTO>()
        api.respond = {
            if (it.cursor == null) page(listOf(expense(1)), "page-two") else pending.await()
        }
        val vm = viewModel()
        compose.runOnIdle {
            vm.loadMore()
            vm.loadMore()
        }
        assertEquals(2, api.requests.size)
        compose.runOnIdle { pending.complete(page(listOf(expense(1), settlement(1)))) }
        compose.waitUntil(5_000) { !vm.uiState.value.isLoadingMore }
        assertEquals(listOf(expense(1), settlement(1)), vm.uiState.value.transactions)
        assertNull(vm.uiState.value.nextCursor)
        compose.runOnIdle { vm.loadMore() }
        assertEquals(2, api.requests.size)
    }

    @Test
    fun paginationFailureRetainsRowsAndRetriesSameCursor() {
        var fail = true
        api.respond = {
            if (it.cursor == null) page(listOf(expense(1)), "next")
            else if (fail) throw IOException("Offline") else page(listOf(expense(2)))
        }
        val vm = viewModel()
        compose.runOnIdle { vm.loadMore() }
        compose.waitUntil(5_000) { vm.uiState.value.loadMoreFailed }
        assertEquals(listOf(expense(1)), vm.uiState.value.transactions)
        fail = false
        compose.runOnIdle { vm.loadMore() }
        compose.waitUntil(5_000) { !vm.uiState.value.isLoadingMore }
        assertEquals(listOf(null, "next", "next"), api.requests.map { it.cursor })
        assertEquals(2, vm.uiState.value.transactions.size)
    }

    @Test
    fun filterChangeCancelsOldResponseAndPersistsSelection() {
        val pending = CompletableDeferred<TransactionPageDTO>()
        api.respond = { if (it.type == null) pending.await() else page(listOf(settlement(1))) }
        val saved = SavedStateHandle()
        val vm = viewModel(saved, awaitLoaded = false)
        compose.runOnIdle {
            vm.onFilterChange(HistoryFilter.Settlements)
            pending.complete(page(listOf(expense(1))))
        }
        compose.waitUntil(5_000) { !vm.uiState.value.isLoading }
        assertEquals(HistoryFilter.Settlements, vm.uiState.value.filter)
        assertEquals(listOf(settlement(1)), vm.uiState.value.transactions)
        val restored =
            viewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        assertEquals(HistoryFilter.Settlements, restored.uiState.value.filter)
        assertEquals("settlement", api.requests.last().type)
    }

    @Test
    fun refreshFailureKeepsContentThenRetryReplacesIt() {
        api.respond = { page(listOf(expense(1))) }
        val vm = viewModel()
        api.respond = { throw IOException("Offline") }
        compose.runOnIdle { vm.refresh() }
        compose.waitUntil(5_000) { vm.uiState.value.hasError }
        assertEquals(listOf(expense(1)), vm.uiState.value.transactions)
        api.respond = { page(listOf(expense(2))) }
        compose.runOnIdle { vm.refresh() }
        compose.waitUntil(5_000) { !vm.uiState.value.isLoading }
        assertEquals(listOf(expense(2)), vm.uiState.value.transactions)
        assertFalse(vm.uiState.value.hasError)
    }

    @Test
    fun selectingAnotherDayCancelsOldRowsAndPersistsDate() {
        val pending = CompletableDeferred<TransactionPageDTO>()
        val day = LocalDate.of(2026, 12, 23)
        val initialFrom = activityDayBounds(day, ZoneId.systemDefault()).first
        api.respond = {
            if (it.from == initialFrom) pending.await() else page(listOf(settlement(2)))
        }
        val saved = SavedStateHandle(mapOf("activity_date" to day.toString()))
        val vm = viewModel(saved, awaitLoaded = false)
        compose.runOnIdle {
            vm.onDateSelected(day.plusDays(1))
            pending.complete(page(listOf(expense(1))))
        }
        compose.waitUntil(5_000) { !vm.uiState.value.isLoading }
        assertEquals(day.plusDays(1), vm.uiState.value.selectedDate)
        assertEquals(listOf(settlement(2)), vm.uiState.value.transactions)
        assertNull(api.requests.last().cursor)
        assertEquals(day.plusDays(1).toString(), saved.get<String>("activity_date"))
    }

    @Test
    fun rangeClampsSelectionAndRestoresWithoutRequestingTheWholeRange() {
        val day = LocalDate.of(2026, 12, 23)
        val saved = SavedStateHandle(mapOf("activity_date" to day.toString()))
        val vm = viewModel(saved)
        val start = day.minusDays(10)
        val end = day.minusDays(5)
        compose.runOnIdle { vm.applyFilters(HistoryFilter.Expenses, start, end) }
        compose.waitUntil(5_000) { !vm.uiState.value.isLoading }
        assertEquals(end, vm.uiState.value.selectedDate)
        assertEquals(
            activityDayBounds(end, ZoneId.of(vm.uiState.value.zoneId)).first,
            api.requests.last().from,
        )
        val requests = api.requests.size
        compose.runOnIdle { vm.onDateSelected(end.plusDays(1)) }
        assertEquals(requests, api.requests.size)
        val restored =
            viewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        assertEquals(start, restored.uiState.value.rangeStart)
        assertEquals(end, restored.uiState.value.rangeEnd)
        assertEquals(end, restored.uiState.value.selectedDate)
        assertEquals("expense", api.requests.last().type)
    }

    @Test
    fun calendarModeIsLocalAndWeekNavigationLoadsOnlyTheNewDay() {
        val date = LocalDate.of(2026, 12, 23)
        api.respond = { page(listOf(expense(1).copy(description = it.from!!))) }
        val vm = viewModel(SavedStateHandle(mapOf("activity_date" to date.toString())))
        compose.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            SplitEasyTheme {
                ActivityScreen(
                    state,
                    vm::onDateSelected,
                    vm::applyFilters,
                    vm::refresh,
                    vm::loadMore,
                )
            }
        }
        compose.onNodeWithContentDescription("Month view").assertExists()
        compose.onNodeWithContentDescription("Week view").assertDoesNotExist()
        assertEquals(1, api.requests.size)
        compose.onNodeWithContentDescription("Next week").performClick()
        compose.waitUntil(5_000) { !vm.uiState.value.isLoading }
        assertEquals(date.plusWeeks(1), vm.uiState.value.selectedDate)
        val expected =
            activityDayBounds(date.plusWeeks(1), ZoneId.of(vm.uiState.value.zoneId)).first
        compose.onNodeWithText(expected).performScrollTo().assertIsDisplayed()
        assertEquals(2, api.requests.size)
    }

    @Test
    fun emptyScreenFiltersThroughViewModelAndRefreshes() {
        val vm = viewModel()
        compose.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            SplitEasyTheme {
                PopKitScaffold { padding ->
                    ActivityScreen(
                        state,
                        vm::onDateSelected,
                        vm::applyFilters,
                        vm::refresh,
                        vm::loadMore,
                        Modifier.padding(padding),
                    )
                }
            }
        }
        compose.onNodeWithText("No activity on this day").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Activity type").assertDoesNotExist()
        compose.onNodeWithContentDescription("Filter activity").performClick()
        compose.onNodeWithText("Start date · Choose date").assertExists()
        compose.onNodeWithText("End date · Choose date").assertExists()
        compose.onNodeWithContentDescription("Activity type").performClick()
        compose.onNodeWithText("Expenses").performClick()
        compose.onNodeWithText("APPLY FILTERS").performScrollTo().performClick()
        compose.onNodeWithText("No activity on this day").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Refresh transaction history").assertDoesNotExist()
        compose.onNodeWithContentDescription("Month view").performScrollTo()
        compose
            .onNode(
                hasScrollAction() and
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
            )
            .performTouchInput { swipeDown() }
        compose.waitUntil { api.requests.size == 3 }
        assertEquals(listOf(null, "expense", "expense"), api.requests.map { it.type })
    }

    @Test
    fun cardsDistinguishExpenseTotalShareAndPaymentDirection() {
        compose.setContent {
            SplitEasyTheme {
                PopKitScaffold { padding ->
                    ActivityScreen(
                        HistoryUiState(
                            userId = 7,
                            transactions = listOf(expense(1), settlement(1)),
                        ),
                        {},
                        { _, _, _ -> },
                        {},
                        {},
                        Modifier.padding(padding),
                    )
                }
            }
        }
        compose.onNodeWithText("Lunch").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Expense total").assertIsDisplayed()
        compose.onNodeWithText("Your share: $61.72").assertIsDisplayed()
        compose
            .onNode(
                hasScrollAction() and
                    SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
            )
            .performScrollToNode(hasText("You paid Alex"))
        compose.onNodeWithText("You paid Alex").assertIsDisplayed()
        compose.onNodeWithText("$15.00").assertIsDisplayed()
    }

    @Test
    fun incomingSettlementNamesTheSenderAndRefreshIsDisabledWhileLoading() {
        val incoming =
            settlement(2)
                .copy(
                    payer = TransactionPersonDTO(8, "Alex"),
                    payee = TransactionPersonDTO(7, "Viewer"),
                )
        compose.setContent {
            SplitEasyTheme {
                PopKitScaffold { padding ->
                    ActivityScreen(
                        HistoryUiState(
                            userId = 7,
                            transactions = listOf(incoming),
                            isLoading = true,
                        ),
                        {},
                        { _, _, _ -> },
                        {},
                        {},
                        Modifier.padding(padding),
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Refresh transaction history").assertDoesNotExist()
        compose.onNodeWithText("Alex paid you").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Paid by Alex").assertIsDisplayed()
    }

    private fun viewModel(
        saved: SavedStateHandle = SavedStateHandle(),
        awaitLoaded: Boolean = true,
    ): HistoryViewModel {
        lateinit var vm: HistoryViewModel
        compose.runOnIdle {
            vm = HistoryViewModel(repository, saved)
            store.put("history-${vmCount++}", vm)
        }
        if (awaitLoaded) compose.waitUntil(5_000) { !vm.uiState.value.isLoading }
        return vm
    }

    private fun expense(id: Long) =
        TransactionDTO(
            id,
            TransactionType.Expense,
            1,
            "Weekend",
            "USD",
            12345,
            TransactionPersonDTO(7, "Viewer"),
            "2026-12-23T10:00:00Z",
            "Lunch",
            6172,
        )

    private fun settlement(id: Long) =
        TransactionDTO(
            id,
            TransactionType.Settlement,
            1,
            "Weekend",
            "USD",
            1500,
            TransactionPersonDTO(7, "Viewer"),
            "2026-12-23T10:00:00Z",
            payee = TransactionPersonDTO(8, "Alex"),
        )

    private fun page(items: List<TransactionDTO> = emptyList(), next: String? = null) =
        TransactionPageDTO(7, items, next)

    private data class HistoryRequest(
        val limit: Int,
        val cursor: String?,
        val type: String?,
        val from: String?,
        val to: String?,
    )

    private class FakeTransactionsApi : TransactionsApi {
        override suspend fun analytics(from: String, to: String) = PersonalAnalyticsDTO(7, from, to)

        val requests = mutableListOf<HistoryRequest>()
        var respond: suspend (HistoryRequest) -> TransactionPageDTO = {
            TransactionPageDTO(7, emptyList(), null)
        }

        override suspend fun getTransactions(
            limit: Int,
            cursor: String?,
            type: String?,
            from: String?,
            to: String?,
        ): TransactionPageDTO {
            val request = HistoryRequest(limit, cursor, type, from, to)
            requests += request
            return respond(request)
        }
    }
}
