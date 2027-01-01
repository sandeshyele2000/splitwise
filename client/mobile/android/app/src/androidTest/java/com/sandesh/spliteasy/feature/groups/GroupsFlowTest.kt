package com.sandesh.spliteasy.feature.groups

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.dto.CreateGroupRequest
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import io.github.sandeshyele2000.popkit.components.PopKitFab
import io.github.sandeshyele2000.popkit.components.PopKitFabAction
import io.github.sandeshyele2000.popkit.components.PopKitScaffold
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class GroupsFlowTest {
    @get:Rule val compose = createComposeRule()
    private val store = ViewModelStore()
    private lateinit var api: FakeGroupsApi
    private lateinit var repository: GroupsRepository
    private var viewModelCount = 0

    @Before
    fun setUp() {
        api = FakeGroupsApi()
        repository = GroupsRepository(api)
    }

    @After
    fun tearDown() {
        compose.runOnIdle { store.clear() }
    }

    @Test
    fun validatesUnicodeLengthAndTrimsSubmittedName() {
        val vm = createViewModel()
        compose.runOnIdle {
            vm.onNameChange("  ")
            vm.createGroup()
            assertTrue(vm.uiState.value.nameError)
            assertFalse(vm.uiState.value.createRequested)
            vm.onNameChange("😀".repeat(101))
            vm.createGroup()
            assertTrue(vm.uiState.value.nameError)
            assertTrue(api.creates.isEmpty())
            vm.onNameChange("  ${"😀".repeat(100)}  ")
            vm.onCurrencyChange(GroupCurrency.USD)
            vm.createGroup()
        }
        compose.waitUntil { vm.uiState.value.createdGroup != null }
        assertEquals(CreateGroupRequest("😀".repeat(100), "USD"), api.creates.single())
        assertTrue(vm.uiState.value.createRequested)
    }

    @Test
    fun savingBlocksDuplicateSubmitsAndEdits() {
        val response = CompletableDeferred<GroupDTO>()
        api.create = { response.await() }
        val vm = createViewModel()
        compose.runOnIdle {
            vm.onNameChange("Trip")
            vm.createGroup()
            vm.createGroup()
            vm.onNameChange("Changed")
            vm.onCurrencyChange(GroupCurrency.EUR)
            assertTrue(vm.uiState.value.isSaving)
            assertEquals("Trip", vm.uiState.value.name)
            assertEquals(GroupCurrency.INR, vm.uiState.value.currency)
            assertEquals(1, api.creates.size)
            response.complete(group(40))
        }
        compose.waitUntil { vm.uiState.value.createdGroup != null }
        compose.runOnIdle { vm.createGroup() }
        assertEquals(1, api.creates.size)
        assertTrue(vm.uiState.value.createRequested)
    }

    @Test
    fun failedCreateRetainsDraftAndDoesNotAutomaticallyRetry() {
        api.create = { throw IOException("Offline") }
        val vm = createViewModel()
        compose.runOnIdle {
            vm.onNameChange("House")
            vm.onCurrencyChange(GroupCurrency.GBP)
            vm.createGroup()
        }
        compose.waitUntil { vm.uiState.value.hasError }
        assertFalse(vm.uiState.value.isSaving)
        assertEquals("House", vm.uiState.value.name)
        assertEquals(GroupCurrency.GBP, vm.uiState.value.currency)
        assertEquals(1, api.creates.size)
    }

    @Test
    fun openingAndEditingDraftDoesNotRequestAListRefresh() {
        val saved = SavedStateHandle()
        val vm = createViewModel(saved)
        compose.runOnIdle {
            vm.onNameChange("Draft only")
            vm.onCurrencyChange(GroupCurrency.EUR)
        }
        assertFalse(vm.uiState.value.createRequested)
        assertTrue(api.creates.isEmpty())
        val restored =
            createViewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        assertFalse(restored.uiState.value.createRequested)
    }

    @Test
    fun draftAndConfirmedResponseRestoreWithoutSubmittingAgain() {
        val saved = SavedStateHandle()
        val vm = createViewModel(saved)
        compose.runOnIdle {
            vm.onNameChange("Flat")
            vm.onCurrencyChange(GroupCurrency.CAD)
        }
        val draft =
            createViewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        assertEquals("Flat", draft.uiState.value.name)
        assertEquals(GroupCurrency.CAD, draft.uiState.value.currency)
        compose.runOnIdle { vm.createGroup() }
        compose.waitUntil { vm.uiState.value.createdGroup != null }
        val restored =
            createViewModel(SavedStateHandle(saved.keys().associateWith { saved.get<Any?>(it) }))
        compose.runOnIdle { restored.createGroup() }
        assertEquals(vm.uiState.value.createdGroup, restored.uiState.value.createdGroup)
        assertEquals(1, api.creates.size)
    }

    @Test
    fun newlyCreatedGroupStaysVisibleWithoutSkippingOrDuplicatingPages() {
        val all = (1L..45L).map(::group)
        api.page = { limit, offset -> all.drop(offset).take(limit) }
        api.byId = { group(it) }
        val vm = groupsViewModel()
        compose.runOnIdle { vm.onGroupCreated(group(45)) }
        compose.waitUntil { !vm.uiState.value.isLoading }
        assertEquals(45L, vm.uiState.value.groups.first().id)
        compose.runOnIdle { vm.loadMore() }
        compose.waitUntil { !vm.uiState.value.isLoadingMore }
        assertEquals(41, vm.uiState.value.groups.size)
        compose.runOnIdle { vm.loadMore() }
        compose.waitUntil { !vm.uiState.value.isLoadingMore }
        assertEquals(listOf(45L) + (1L..44L).toList(), vm.uiState.value.groups.map { it.id })
        assertFalse(vm.uiState.value.canLoadMore)
        assertEquals(listOf(0, 0, 20, 40), api.offsets)
    }

    @Test
    fun failedPaginationRetriesSameOffsetAndKeepsLoadedRows() {
        var fail = true
        api.page = { limit, offset ->
            if (offset > 0 && fail) throw IOException("Offline")
            (1L..21L).map(::group).drop(offset).take(limit)
        }
        val vm = groupsViewModel()
        compose.runOnIdle { vm.loadMore() }
        compose.waitUntil { vm.uiState.value.loadMoreFailed }
        assertEquals(20, vm.uiState.value.groups.size)
        fail = false
        compose.runOnIdle { vm.loadMore() }
        compose.waitUntil { !vm.uiState.value.isLoadingMore }
        assertEquals(21, vm.uiState.value.groups.size)
        assertEquals(listOf(0, 20, 20), api.offsets)
    }

    @Test
    fun refreshFailureKeepsContentAndRetryReplacesIt() {
        api.page = { _, _ -> listOf(group(1)) }
        val vm = groupsViewModel()
        api.page = { _, _ -> throw IOException("Offline") }
        compose.runOnIdle { vm.loadGroups() }
        compose.waitUntil { vm.uiState.value.hasError }
        assertEquals(listOf(group(1)), vm.uiState.value.groups)
        api.page = { _, _ -> listOf(group(2)) }
        compose.runOnIdle { vm.loadGroups() }
        compose.waitUntil { !vm.uiState.value.isLoading }
        assertEquals(listOf(group(2)), vm.uiState.value.groups)
        assertFalse(vm.uiState.value.hasError)
    }

    @Test
    fun refreshCancelsOlderPaginationResult() {
        val oldPage = CompletableDeferred<List<GroupDTO>>()
        api.page = { _, offset -> if (offset == 0) (1L..20L).map(::group) else oldPage.await() }
        val vm = groupsViewModel()
        compose.runOnIdle { vm.loadMore() }
        api.page = { _, _ -> listOf(group(100)) }
        compose.runOnIdle {
            vm.loadGroups()
            oldPage.complete(listOf(group(21)))
        }
        compose.waitUntil { !vm.uiState.value.isLoading }
        assertEquals(listOf(group(100)), vm.uiState.value.groups)
        assertFalse(vm.uiState.value.isLoadingMore)
    }

    @Test
    fun refreshDropsRecentlyCreatedGroupWhenServerReportsDeletion() {
        api.page = { _, _ -> (1L..20L).map(::group) }
        api.byId = { group(it) }
        val vm = groupsViewModel()
        compose.runOnIdle { vm.onGroupCreated(group(100)) }
        compose.waitUntil { !vm.uiState.value.isLoading }
        api.byId = { throw HttpException(Response.error<GroupDTO>(404, "".toResponseBody())) }
        compose.runOnIdle { vm.loadGroups() }
        compose.waitUntil { !vm.uiState.value.isLoading }
        assertFalse(vm.uiState.value.groups.any { it.id == 100L })
    }

    @Test
    fun emptyScreenOffersFabCreationAndRefresh() {
        var creates = 0
        var refreshes = 0
        compose.setContent {
            SplitEasyTheme {
                PopKitScaffold { padding ->
                    GroupsScreen(
                        state = GroupsUiState(),
                        onRefresh = { refreshes++ },
                        onLoadMore = {},
                        onDismissConfirmation = {},
                        modifier = Modifier.padding(padding),
                        floatingActionButton = {
                            PopKitFab(
                                "Add",
                                listOf(
                                    PopKitFabAction("Create group") { creates++ },
                                    PopKitFabAction("Add expense") {},
                                ),
                            )
                        },
                    )
                }
            }
        }
        compose.onNodeWithText("Better together").assertIsDisplayed()
        compose.onNodeWithContentDescription("Add").performClick()
        compose.onNodeWithText("Create group", ignoreCase = true).performClick()
        compose.onNodeWithContentDescription("Refresh groups").assertDoesNotExist()
        compose.onNode(hasScrollAction()).performTouchInput { swipeDown() }
        compose.waitUntil { refreshes == 1 }
        assertEquals(1, creates)
        assertEquals(1, refreshes)
    }

    @Test
    fun formShowsValidationAndSubmitsSelectedCurrency() {
        val vm = createViewModel()
        var cancels = 0
        compose.setContent {
            val state by vm.uiState.collectAsStateWithLifecycle()
            SplitEasyTheme {
                PopKitScaffold { padding ->
                    CreateGroupScreen(
                        state,
                        vm::onNameChange,
                        vm::onCurrencyChange,
                        vm::createGroup,
                        { cancels++ },
                        Modifier.padding(padding),
                    )
                }
            }
        }
        compose
            .onNode(hasText("Create group", ignoreCase = true) and hasClickAction())
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("Enter a group name of 1–100 characters.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Group name").performTextInput("Mountain trip")
        compose.onNodeWithContentDescription("Currency").performScrollTo().performClick()
        compose
            .onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .performScrollToNode(hasText("EUR"))
        compose.onNodeWithText("EUR").performClick()
        compose
            .onNode(hasText("Create group", ignoreCase = true) and hasClickAction())
            .performScrollTo()
            .performClick()
        compose.waitUntil { vm.uiState.value.createdGroup != null }
        assertEquals(CreateGroupRequest("Mountain trip", "EUR"), api.creates.single())
        assertEquals(0, cancels)
    }

    private fun createViewModel(
        saved: SavedStateHandle = SavedStateHandle()
    ): CreateGroupViewModel {
        lateinit var vm: CreateGroupViewModel
        compose.runOnIdle { vm = own(CreateGroupViewModel(repository, saved)) }
        return vm
    }

    private fun groupsViewModel(): GroupsViewModel {
        lateinit var vm: GroupsViewModel
        compose.runOnIdle { vm = own(GroupsViewModel(repository)) }
        compose.waitUntil { !vm.uiState.value.isLoading }
        return vm
    }

    private fun <T : ViewModel> own(vm: T): T = vm.also { store.put("vm-${viewModelCount++}", it) }

    private fun group(id: Long) = GroupDTO(id, 1, "Group $id", "INR", "2026-12-23T00:00:00Z")

    private class FakeGroupsApi : GroupsApi {
        override suspend fun friends(limit: Int, offset: Int): List<PublicProfileDTO> = emptyList()

        val creates = mutableListOf<CreateGroupRequest>()
        val offsets = mutableListOf<Int>()
        var create: suspend (CreateGroupRequest) -> GroupDTO = {
            GroupDTO(100, 1, it.name, it.currency, "2026-12-23T00:00:00Z")
        }
        var page: suspend (Int, Int) -> List<GroupDTO> = { _, _ -> emptyList() }
        var byId: suspend (Long) -> GroupDTO = { error("No group fixture for $it") }

        override suspend fun createGroup(request: CreateGroupRequest): GroupDTO {
            creates += request
            return create(request)
        }

        override suspend fun getGroups(limit: Int, offset: Int): List<GroupDTO> {
            offsets += offset
            return page(limit, offset)
        }

        override suspend fun getGroup(id: Long): GroupDTO = byId(id)
    }
}
