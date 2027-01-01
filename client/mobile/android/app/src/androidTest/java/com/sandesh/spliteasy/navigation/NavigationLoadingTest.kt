package com.sandesh.spliteasy.navigation

import android.content.ContextWrapper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.data.local.SessionStore
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.api.SocialApi
import com.sandesh.spliteasy.data.remote.api.TransactionsApi
import com.sandesh.spliteasy.data.remote.dto.CategorySpendingDTO
import com.sandesh.spliteasy.data.remote.dto.CurrencyAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.DailySpendingDTO
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.ExpenseHistoryPageDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.MemberDTO
import com.sandesh.spliteasy.data.remote.dto.PaymentDTO
import com.sandesh.spliteasy.data.remote.dto.PersonalAnalyticsDTO
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.remote.dto.SettlementCheckpointDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionPageDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionPersonDTO
import com.sandesh.spliteasy.data.remote.dto.TransactionType
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.sandesh.spliteasy.data.repository.AuthRepository
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.LedgerRepository
import com.sandesh.spliteasy.data.repository.SocialRepository
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import com.sandesh.spliteasy.feature.analytics.AnalyticsViewModel
import com.sandesh.spliteasy.feature.auth.SignInViewModel
import com.sandesh.spliteasy.feature.groups.CreateGroupViewModel
import com.sandesh.spliteasy.feature.groups.GroupsViewModel
import com.sandesh.spliteasy.feature.history.HistoryFilter
import com.sandesh.spliteasy.feature.history.HistoryViewModel
import com.sandesh.spliteasy.feature.home.HomeViewModel
import com.sandesh.spliteasy.feature.ledger.ExpenseEditorViewModel
import com.sandesh.spliteasy.feature.ledger.GroupLedgerViewModel
import com.sandesh.spliteasy.feature.social.ProfileViewModel
import com.sandesh.spliteasy.feature.social.SocialViewModel
import java.io.File
import java.time.LocalDate
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/** Request-count checks use Retrofit with an in-memory OkHttp transport, never a live server. */
class NavigationLoadingTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val store = ViewModelStore()
    private val json = Json { ignoreUnknownKeys = true }
    private val counts = ConcurrentHashMap<String, AtomicInteger>()
    private val group = GroupDTO(2, 1, "Trip", "USD", "2026-01-01T00:00:00Z")
    private val user = UserDTO(1, "Owner", "owner@example.test", "2026-01-01T00:00:00Z")
    @Volatile
    private var friends = listOf(PublicProfileDTO(7, "Morgan", "2026-01-01T00:00:00Z", true))
    @Volatile private var failFriends = false
    @Volatile private var failGroup = false
    @Volatile private var groupRows = listOf(group)
    @Volatile private var failGroups = false
    @Volatile private var failAnalytics = false
    @Volatile private var analyticsGate: CountDownLatch? = null
    @Volatile private var personalAmount = "300"
    @Volatile private var transactionRows = emptyList<TransactionDTO>()
    @Volatile private var transactionsGate: CountDownLatch? = null
    @Volatile private var failTransactions = false
    @Volatile private var groupsRead: CountDownLatch? = null
    private lateinit var transactions: TransactionsRepository
    @Volatile private var friendsGate: CountDownLatch? = null
    @Volatile private var groupsGate: CountDownLatch? = null
    @Volatile private var ledgerGate: CountDownLatch? = null
    @Volatile private var expenses = emptyList<ExpenseDTO>()
    private lateinit var directory: File
    private lateinit var groups: GroupsRepository
    private lateinit var ledger: LedgerRepository
    private lateinit var social: SocialRepository
    private lateinit var auth: AuthRepository
    @Volatile private var historySupported = false
    @Volatile private var historyCheckpoint: SettlementCheckpointDTO? = null
    @Volatile private var settledRows = emptyList<ExpenseDTO>()
    @Volatile private var failSettledHistory = false
    private var modelIndex = 0

    @Before
    fun setup() = runBlocking {
        val client =
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request()
                    val path = request.url.encodedPath
                    counts
                        .computeIfAbsent("${request.method} $path") { AtomicInteger() }
                        .incrementAndGet()
                    var code = 200
                    val body =
                        when {
                            path == "/api/auth/login" ->
                                json.encodeToString(
                                    LoginResponse("fixture-token", "2099-01-01T00:00:00Z", user)
                                )
                            path == "/api/transactions" -> {
                                check(transactionsGate?.await(10, TimeUnit.SECONDS) != false)
                                if (failTransactions) code = 503
                                val offset = request.url.queryParameter("cursor")?.toInt() ?: 0
                                val rows =
                                    transactionRows
                                        .drop(offset)
                                        .take(request.url.queryParameter("limit")?.toInt() ?: 20)
                                json.encodeToString(
                                    TransactionPageDTO(
                                        1,
                                        rows,
                                        (offset + rows.size)
                                            .takeIf {
                                                it < transactionRows.size
                                            }
                                            ?.toString(),
                                    )
                                )
                            }
                            path == "/api/me/analytics" -> {
                                check(analyticsGate?.await(10, TimeUnit.SECONDS) != false)
                                if (failAnalytics) {
                                    code = 503
                                    "{}"
                                } else
                                    json.encodeToString(
                                        PersonalAnalyticsDTO(
                                            1,
                                            request.url.queryParameter("from")!!,
                                            request.url.queryParameter("to")!!,
                                            listOf(
                                                CurrencyAnalyticsDTO(
                                                    "USD",
                                                    personalAmount,
                                                    personalAmount,
                                                    listOf(
                                                        CategorySpendingDTO("food", personalAmount)
                                                    ),
                                                    listOf(
                                                        DailySpendingDTO(
                                                            LocalDate.now().toString(),
                                                            personalAmount,
                                                        )
                                                    ),
                                                )
                                            ),
                                        )
                                    )
                            }
                            path == "/api/me" -> json.encodeToString(user)
                            path == "/api/friends" -> {
                                check(friendsGate?.await(10, TimeUnit.SECONDS) != false)
                                if (failFriends) {
                                    code = 503
                                    "{}"
                                } else {
                                    val offset = request.url.queryParameter("offset")?.toInt() ?: 0
                                    json.encodeToString(friends.drop(offset).take(100))
                                }
                            }
                            path == "/api/profiles/7" -> json.encodeToString(friends.first())
                            path == "/api/groups" -> {
                                val snapshot = groupRows
                                val gate = groupsGate
                                groupsRead?.countDown()
                                check(gate?.await(10, TimeUnit.SECONDS) != false)
                                if (failGroups) {
                                    code = 503
                                    "{}"
                                } else {
                                    val offset = request.url.queryParameter("offset")?.toInt() ?: 0
                                    val limit = request.url.queryParameter("limit")?.toInt() ?: 20
                                    json.encodeToString(snapshot.drop(offset).take(limit))
                                }
                            }
                            path == "/api/groups/2" -> {
                                check(ledgerGate?.await(10, TimeUnit.SECONDS) != false)
                                if (failGroup) {
                                    code = 503
                                    "{}"
                                } else json.encodeToString(group)
                            }
                            path == "/api/groups/2/members" ->
                                json.encodeToString(listOf(MemberDTO(1, "Owner")))
                            path == "/api/groups/2/expense-history" -> {
                                val settled = request.url.queryParameter("section") == "settled"
                                val expected =
                                    request.url.queryParameter("checkpointId")?.toLongOrNull()
                                when {
                                    !historySupported -> {
                                        code = 404
                                        "{}"
                                    }
                                    expected != null &&
                                        expected != (historyCheckpoint?.id ?: 0L) -> {
                                        code = 409
                                        "{}"
                                    }
                                    settled && failSettledHistory -> {
                                        code = 503
                                        "{}"
                                    }
                                    else -> {
                                        val offset =
                                            request.url.queryParameter("offset")?.toInt() ?: 0
                                        val rows = if (settled) settledRows else expenses
                                        json.encodeToString(
                                            ExpenseHistoryPageDTO(
                                                expenses = rows.drop(offset).take(20),
                                                checkpoint = historyCheckpoint,
                                                nextOffset =
                                                    (offset + 20).takeIf { it < rows.size },
                                            )
                                        )
                                    }
                                }
                            }
                            path == "/api/groups/2/expenses" -> {
                                val offset = request.url.queryParameter("offset")?.toInt() ?: 0
                                json.encodeToString(expenses.drop(offset).take(20))
                            }
                            path == "/api/groups/2/balances" ->
                                "{\"balances\":[],\"suggestedPayments\":[]}"
                            path == "/api/groups/2/settlements" && request.method == "POST" ->
                                "{\"id\":1,\"fromUserId\":1" +
                                    ",\"toUserId\":7,\"amount\":100,\"createdBy\":1}"
                            path == "/api/groups/2/settlements" -> "[]"
                            else -> {
                                code = 204
                                ""
                            }
                        }
                    Response.Builder()
                        .request(request)
                        .protocol(Protocol.HTTP_1_1)
                        .code(code)
                        .message("fixture")
                        .body(body.toResponseBody("application/json".toMediaType()))
                        .build()
                }
                .build()
        val retrofit =
            Retrofit.Builder()
                .baseUrl("https://example.test/")
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
        directory =
            File(instrumentation.targetContext.cacheDir, "load-test-${UUID.randomUUID()}").apply {
                mkdirs()
            }
        val context =
            object : ContextWrapper(instrumentation.targetContext) {
                override fun getNoBackupFilesDir() = directory
            }
        auth = AuthRepository(retrofit.create(AuthApi::class.java), SessionStore(context, json))
        auth.login(user.email, "fixture-password")
        transactions = TransactionsRepository(retrofit.create(TransactionsApi::class.java))
        groups = GroupsRepository(retrofit.create(GroupsApi::class.java))
        ledger = LedgerRepository(retrofit.create(LedgerApi::class.java))
        social = SocialRepository(retrofit.create(SocialApi::class.java), auth)
    }

    @After
    fun cleanup() {
        friendsGate?.countDown()
        groupsGate?.countDown()
        transactionsGate?.countDown()
        ledgerGate?.countDown()
        main { store.clear() }
        if (::directory.isInitialized) directory.deleteRecursively()
    }

    private fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)

    private fun <T : ViewModel> model(create: () -> T): T {
        lateinit var result: T
        main {
            result = create()
            store.put("vm-${modelIndex++}", result)
        }
        return result
    }

    private fun calls(path: String, method: String = "GET") = counts["$method $path"]?.get() ?: 0

    @Test
    fun friendsReentryKeepsLoadedPagesAndManualRefreshStillWorks() = runBlocking {
        friends =
            (1L..101L).map { PublicProfileDTO(it, "Friend $it", "2026-01-01T00:00:00Z", true) }
        val vm = model { SocialViewModel(social) }
        main {
            vm.ensureFriendsLoaded()
            vm.ensureFriendsLoaded()
        }
        withTimeout(5000) { vm.state.first { it.friends.size == 100 && !it.busy } }
        main { vm.loadFriends(true) }
        withTimeout(5000) { vm.state.first { it.friends.size == 101 && !it.busy } }
        main { repeat(3) { vm.ensureFriendsLoaded() } }
        assertEquals(2, calls("/api/friends"))
        assertEquals(101, vm.state.value.friends.size)
        main {
            vm.refreshFriends()
            assertTrue(vm.state.value.refreshing)
        }
        withTimeout(5000) { vm.state.first { !it.busy } }
        assertEquals(3, calls("/api/friends"))
    }

    @Test
    fun emptyAndFailedFriendsDoNotTriggerEntryRetryLoops() = runBlocking {
        friends = emptyList()
        val empty = model { SocialViewModel(social) }
        main { empty.ensureFriendsLoaded() }
        withTimeout(5000) { empty.state.first { !it.busy } }
        main { empty.ensureFriendsLoaded() }
        assertEquals(1, calls("/api/friends"))
        failFriends = true
        val failed = model { SocialViewModel(social) }
        main { failed.ensureFriendsLoaded() }
        withTimeout(5000) { failed.state.first { it.friendsFailed && !it.busy } }
        main { failed.ensureFriendsLoaded() }
        assertEquals(2, calls("/api/friends"))
        failFriends = false
        main { failed.refreshFriends() }
        withTimeout(5000) { failed.state.first { !it.busy } }
        assertEquals(3, calls("/api/friends"))
    }

    @Test
    fun friendChangeDuringLoadFetchesOnceAfterPendingRequest() = runBlocking {
        val gate = CountDownLatch(1)
        friendsGate = gate
        val vm = model { SocialViewModel(social) }
        main {
            vm.ensureFriendsLoaded()
            vm.friendsChanged()
            vm.ensureFriendsLoaded()
        }
        assertFalse(vm.state.value.refreshing)
        gate.countDown()
        withTimeout(5000) { vm.state.first { !it.busy && calls("/api/friends") == 2 } }
        main { vm.ensureFriendsLoaded() }
        assertEquals(2, calls("/api/friends"))
    }

    @Test
    fun groupReentryKeepsPagesButMutationAndPullRefreshReload() = runBlocking {
        expenses =
            (1L..21L).map {
                ExpenseDTO(it, "Expense $it", 100, 1, 1, "equal", "2026-01-01", 1, emptyList())
            }
        val vm = model { GroupLedgerViewModel(groups, ledger) }
        main {
            vm.ensureLoaded(2)
            vm.ensureLoaded(2)
        }
        withTimeout(5000) { vm.state.first { it.group != null && !it.busy } }
        main { vm.moreExpenses(2) }
        withTimeout(5000) { vm.state.first { it.expenses.size == 21 && !it.busy } }
        main { vm.ensureLoaded(2) }
        assertEquals(1, calls("/api/groups/2"))
        assertEquals(21, vm.state.value.expenses.size)
        main {
            vm.refreshAfterChange(2)
            assertFalse(vm.state.value.refreshing)
        }
        withTimeout(5000) { vm.state.first { !it.busy } }
        assertEquals(2, calls("/api/groups/2"))
        main {
            vm.refresh(2)
            assertTrue(vm.state.value.refreshing)
        }
        withTimeout(5000) { vm.state.first { !it.busy } }
        assertEquals(3, calls("/api/groups/2"))
    }

    @Test
    fun groupMutationDuringLoadIsNotLostOrFetchedTwiceOnReentry() = runBlocking {
        val gate = CountDownLatch(1)
        ledgerGate = gate
        val vm = model { GroupLedgerViewModel(groups, ledger) }
        main {
            vm.ensureLoaded(2)
            vm.refreshAfterChange(2)
            vm.ensureLoaded(2)
        }
        assertFalse(vm.state.value.refreshing)
        gate.countDown()
        withTimeout(5000) { vm.state.first { !it.busy && calls("/api/groups/2") == 2 } }
        main { vm.ensureLoaded(2) }
        assertEquals(2, calls("/api/groups/2"))
    }

    @Test
    fun failedGroupLoadWaitsForExplicitRetry() = runBlocking {
        failGroup = true
        val vm = model { GroupLedgerViewModel(groups, ledger) }
        main { vm.ensureLoaded(2) }
        withTimeout(5000) { vm.state.first { it.failed && !it.busy } }
        main { vm.ensureLoaded(2) }
        assertEquals(1, calls("/api/groups/2"))
        failGroup = false
        main { vm.refresh(2) }
        withTimeout(5000) { vm.state.first { it.group != null && !it.busy } }
        assertEquals(2, calls("/api/groups/2"))
    }

    @Test
    fun financialMutationDoesNotInvalidateGroupListMetadata() = runBlocking {
        val vm = model { GroupLedgerViewModel(groups, ledger) }
        main { vm.ensureLoaded(2) }
        withTimeout(5000) { vm.state.first { it.group != null && !it.busy } }
        main { vm.settle(2, PaymentDTO(1, 7, 100)) }
        withTimeout(5000) { vm.state.first { it.revision == 1 && !it.busy } }
        assertEquals(0, vm.state.value.metadataRevision)
        main {
            assertTrue(vm.consumeLedgerChange())
            assertFalse(vm.consumeLedgerChange())
            assertFalse(vm.consumeMetadataChange())
        }
        main { vm.rename(2, "Renamed") }
        withTimeout(5000) { vm.state.first { it.revision == 2 && !it.busy } }
        assertEquals(1, vm.state.value.metadataRevision)
        main {
            assertTrue(vm.consumeMetadataChange())
            assertFalse(vm.consumeMetadataChange())
        }
    }

    @Test
    fun profilesAndExpenseEditorLoadOncePerRetainedEntry() = runBlocking {
        val profile = model { ProfileViewModel(social) }
        main { profile.ensureLoaded(7) }
        withTimeout(5000) { profile.state.first { it.profile != null && !it.busy } }
        main { profile.ensureLoaded(7) }
        assertEquals(1, calls("/api/profiles/7"))
        main { profile.load(7) }
        withTimeout(5000) { profile.state.first { !it.busy } }
        assertEquals(2, calls("/api/profiles/7"))
        val editor = model { ExpenseEditorViewModel(groups, ledger, SavedStateHandle(), json) }
        main { editor.ensureLoaded(2, null) }
        withTimeout(5000) { editor.state.first { it.group != null && !it.busy } }
        main { editor.ensureLoaded(2, null) }
        assertEquals(1, calls("/api/groups/2"))
    }

    @Test
    fun createGroupFriendsReloadOnlyForActualFriendChanges() = runBlocking {
        val vm = model { CreateGroupViewModel(groups, SavedStateHandle()) }
        main { vm.ensureFriendsLoaded(0) }
        withTimeout(5000) { vm.uiState.first { it.friends.isNotEmpty() && !it.friendsLoading } }
        main { vm.ensureFriendsLoaded(0) }
        assertEquals(1, calls("/api/friends"))
        main { vm.ensureFriendsLoaded(1) }
        withTimeout(5000) { vm.uiState.first { !it.friendsLoading } }
        assertEquals(2, calls("/api/friends"))
    }

    @Test
    fun joiningGroupDoesNotDoubleFetchFirstGroupsPage() = runBlocking {
        val vm = model { GroupsViewModel(groups) }
        main { vm.refreshIfMembershipChanged(1) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        assertEquals(1, calls("/api/groups"))
        main {
            vm.refreshIfMembershipChanged(1)
            vm.refreshIfMembershipChanged(2)
        }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        assertEquals(2, calls("/api/groups"))
    }

    @Test
    fun groupsRefreshIndicatorTracksOnlyUserRefreshAndClearsOnFailure() = runBlocking {
        val initialGate = CountDownLatch(1)
        groupsGate = initialGate
        val vm = model { GroupsViewModel(groups) }
        assertTrue(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.isRefreshing)
        initialGate.countDown()
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }

        val refreshGate = CountDownLatch(1)
        groupsGate = refreshGate
        failGroups = true
        main { vm.refresh() }
        assertTrue(vm.uiState.value.isRefreshing)
        refreshGate.countDown()
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        assertFalse(vm.uiState.value.isRefreshing)
        assertTrue(vm.uiState.value.hasError)
        assertEquals(listOf(group.id), vm.uiState.value.groups.map { it.id })
    }

    @Test
    fun activityRefreshIndicatorTracksUserRefreshAndClearsOnFailure() = runBlocking {
        val initialGate = CountDownLatch(1)
        transactionsGate = initialGate
        val vm = model { HistoryViewModel(transactions, SavedStateHandle()) }
        assertTrue(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.isRefreshing)
        initialGate.countDown()
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }

        val refreshGate = CountDownLatch(1)
        transactionsGate = refreshGate
        failTransactions = true
        main { vm.refresh() }
        assertTrue(vm.uiState.value.isRefreshing)
        refreshGate.countDown()
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        assertFalse(vm.uiState.value.isRefreshing)
        assertTrue(vm.uiState.value.hasError)
    }

    @Test
    fun creationResultDoesNotRestartAnInFlightGroupsPage() = runBlocking {
        val gate = CountDownLatch(1)
        groupsGate = gate
        val vm = model { GroupsViewModel(groups) }
        main { vm.onGroupCreated(group) }
        gate.countDown()
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        assertEquals(1, calls("/api/groups"))
        assertEquals(listOf(group.id), vm.uiState.value.groups.map { it.id })
    }

    @Test
    fun freshLoginDoesNotFetchTheSameProfileAgainOnAccountEntry() = runBlocking {
        auth.logout()
        val vm = model { SignInViewModel(auth) }
        withTimeout(5000) { vm.uiState.first { !it.isRestoring } }
        main {
            vm.onEmailChange(user.email)
            vm.onPasswordChange("fixture-password")
            vm.signIn()
        }
        withTimeout(5000) { vm.uiState.first { it.user != null && !it.isLoading } }
        main { vm.loadProfile() }
        assertEquals(0, calls("/api/me"))
        main { vm.refreshProfile() }
        withTimeout(5000) { vm.uiState.first { !it.isLoadingProfile } }
        assertEquals(1, calls("/api/me"))
    }

    @Test
    fun accountAlreadyGuardsProfileLoadsAcrossVisits() = runBlocking {
        val vm = model { SignInViewModel(auth) }
        withTimeout(5000) { vm.uiState.first { it.user != null && !it.isRestoring } }
        main { vm.loadProfile() }
        withTimeout(5000) { vm.uiState.first { !it.isLoadingProfile } }
        main { vm.loadProfile() }
        assertEquals(1, calls("/api/me"))
        main { vm.refreshProfile() }
        withTimeout(5000) { vm.uiState.first { !it.isLoadingProfile } }
        assertEquals(2, calls("/api/me"))
    }

    @Test
    fun homeRetainsAnalyticsAcrossVisitsAndRetriesManualFailures() = runBlocking {
        val vm = model { HomeViewModel(transactions) }
        main { vm.refreshIfLedgerChanged(0, 0) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        main { repeat(3) { vm.refreshIfLedgerChanged(0, 0) } }
        assertEquals("300", vm.uiState.value.analytics!!.currencies.single().periodSpent)
        assertEquals(0, calls("/api/groups"))
        assertEquals(1, calls("/api/me/analytics"))
        failAnalytics = true
        main { vm.refresh() }
        withTimeout(5000) { vm.uiState.first { !it.isLoading && it.analyticsFailed } }
        assertEquals("300", vm.uiState.value.analytics!!.currencies.single().periodSpent)
        failAnalytics = false
        personalAmount = "800"
        main { vm.refresh() }
        withTimeout(5000) { vm.uiState.first { !it.isLoading && !it.analyticsFailed } }
        assertEquals("800", vm.uiState.value.analytics!!.currencies.single().periodSpent)
    }

    @Test
    fun homeAnalyticsInitialFailureWaitsForExplicitRetry() = runBlocking {
        failAnalytics = true
        val vm = model { HomeViewModel(transactions) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading && it.analyticsFailed } }
        withContext(Dispatchers.Main) { assertTrue(vm.poll()) }
        assertEquals(1, calls("/api/me/analytics"))
        failAnalytics = false
        main { vm.refresh() }
        withTimeout(5000) { vm.uiState.first { !it.isLoading && !it.analyticsFailed } }
        assertEquals(2, calls("/api/me/analytics"))
    }

    @Test
    fun detailedAnalyticsRestoresFiltersAndUsesInclusiveEndDate() = runBlocking {
        val saved =
            SavedStateHandle(
                mapOf(
                    "analyticsFrom" to "2026-01-01",
                    "analyticsThrough" to "2026-01-31",
                )
            )
        val vm = model { AnalyticsViewModel(transactions, saved) }
        withTimeout(5000) { vm.uiState.first { !it.loading } }
        assertEquals("2026-01-01", vm.uiState.value.analytics!!.from)
        assertEquals("2026-02-01", vm.uiState.value.analytics!!.to)
        main {
            vm.refreshIfLedgerChanged(0, 0)
            vm.applyRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31))
        }
        assertEquals(1, calls("/api/me/analytics"))
        main { vm.applyRange(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 1)) }
        withTimeout(5000) { vm.uiState.first { !it.loading } }
        assertEquals("2026-02-01", vm.uiState.value.analytics!!.from)
        assertEquals("2026-02-02", vm.uiState.value.analytics!!.to)
        assertEquals("2026-02-01", saved.get<String>("analyticsFrom"))
        val cached = vm.uiState.value.analytics
        failAnalytics = true
        main { vm.refresh() }
        withTimeout(5000) { vm.uiState.first { !it.loading } }
        assertTrue(vm.uiState.value.failed)
        assertEquals(cached, vm.uiState.value.analytics)
        failAnalytics = false
        main { vm.refresh() }
        withTimeout(5000) { vm.uiState.first { !it.loading } }
        assertFalse(vm.uiState.value.failed)
    }

    @Test
    fun detailedAnalyticsCoalescesChangesDuringInitialLoad() = runBlocking {
        val gate = CountDownLatch(1)
        analyticsGate = gate
        val vm = model { AnalyticsViewModel(transactions, SavedStateHandle()) }
        main {
            vm.refreshIfLedgerChanged(0, 0)
            vm.refreshIfLedgerChanged(1, 0)
            vm.refreshIfLedgerChanged(1, 1)
        }
        gate.countDown()
        withTimeout(5000) { vm.uiState.first { !it.loading && calls("/api/me/analytics") == 2 } }
        assertEquals(2, calls("/api/me/analytics"))
    }

    @Test
    fun homeQueuesMembershipAndLedgerChangesDuringLoad() = runBlocking {
        val gate = CountDownLatch(1)
        analyticsGate = gate
        val vm = model { HomeViewModel(transactions) }
        main {
            vm.refreshIfLedgerChanged(0, 0)
            vm.refreshIfLedgerChanged(1, 0)
            vm.refreshIfLedgerChanged(1, 1)
        }
        gate.countDown()
        withTimeout(5000) {
            vm.uiState.first { !it.isLoading && calls("/api/me/analytics") == 2 }
        }
        assertEquals(2, calls("/api/me/analytics"))
    }

    @Test
    fun pollingDoesNotRetryFailedInitialLoads() = runBlocking {
        failGroups = true
        val groupVm = model { GroupsViewModel(groups) }
        withTimeout(5000) { groupVm.uiState.first { !it.isLoading && it.hasError } }
        failGroup = true
        val ledgerVm = model { GroupLedgerViewModel(groups, ledger) }
        main { ledgerVm.ensureLoaded(2) }
        withTimeout(5000) { ledgerVm.state.first { !it.busy && it.failed } }
        val groupCalls = calls("/api/groups")
        val ledgerCalls = calls("/api/groups/2")
        withContext(Dispatchers.Main) {
            groupVm.poll()
            ledgerVm.poll(2)
        }
        assertEquals(groupCalls, calls("/api/groups"))
        assertEquals(ledgerCalls, calls("/api/groups/2"))
    }

    @Test
    fun quietGroupPollPreservesPagesAndRetainsDataOnFailure() = runBlocking {
        groupRows = (1L..21L).map { group.copy(id = it) }
        val vm = model { GroupsViewModel(groups) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        main { vm.loadMore() }
        withTimeout(5000) { vm.uiState.first { !it.isLoadingMore && it.groups.size == 21 } }
        groupRows = groupRows.map { it.copy(name = "Updated ${it.id}") }
        withContext(Dispatchers.Main) { assertTrue(vm.poll()) }
        assertEquals(21, vm.uiState.value.groups.size)
        assertEquals("Updated 21", vm.uiState.value.groups.last().name)
        assertFalse(vm.uiState.value.isLoading)
        val cached = vm.uiState.value
        failGroups = true
        withContext(Dispatchers.Main) { assertFalse(vm.poll()) }
        assertEquals(cached, vm.uiState.value)
    }

    @Test
    fun olderPollCannotOverwriteManualRefresh() = runBlocking {
        val vm = model { GroupsViewModel(groups) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        val gate = CountDownLatch(1)
        val started = CountDownLatch(1)
        groupsGate = gate
        groupsRead = started
        val polling = async(Dispatchers.Main) { vm.poll() }
        assertTrue(started.await(5, TimeUnit.SECONDS))
        groupRows = listOf(group.copy(name = "Latest"))
        groupsGate = null
        main { vm.loadGroups() }
        withTimeout(5000) {
            vm.uiState.first { !it.isLoading && it.groups.single().name == "Latest" }
        }
        gate.countDown()
        assertTrue(polling.await())
        assertEquals("Latest", vm.uiState.value.groups.single().name)
    }

    @Test
    fun homeSummaryUsesTheCurrentCalendarMonth() = runBlocking {
        val vm = model { HomeViewModel(transactions) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        assertEquals(
            LocalDate.now().withDayOfMonth(1).toString(),
            vm.uiState.value.analytics!!.from,
        )
        assertEquals(LocalDate.now().plusDays(1).toString(), vm.uiState.value.analytics!!.to)
    }

    @Test
    fun quietHomePollUpdatesPersonalSpendingWithoutShowingRefresh() = runBlocking {
        val vm = model { HomeViewModel(transactions) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        personalAmount = "800"
        withContext(Dispatchers.Main) { assertTrue(vm.poll()) }
        assertEquals("800", vm.uiState.value.analytics!!.currencies.single().periodSpent)
        assertFalse(vm.uiState.value.isLoading)
        assertFalse(vm.uiState.value.refreshing)
        assertEquals(0, calls("/api/groups"))
    }

    @Test
    fun quietHistoryPollPreservesPagesAndFiltersAndRemovesDeletedRows() = runBlocking {
        transactionRows =
            (21L downTo 1L).map {
                TransactionDTO(
                    it,
                    TransactionType.Expense,
                    2,
                    "Trip",
                    "USD",
                    100,
                    TransactionPersonDTO(1, "Owner"),
                    "2026-12-01T00:00:00Z",
                )
            }
        val vm = model { HistoryViewModel(transactions, SavedStateHandle()) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        main { vm.onFilterChange(HistoryFilter.Expenses) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        main { vm.loadMore() }
        withTimeout(5000) { vm.uiState.first { !it.isLoadingMore && it.transactions.size == 21 } }
        val date = vm.uiState.value.selectedDate
        transactionRows = transactionRows.drop(1).map { it.copy(description = "Edited") }
        withContext(Dispatchers.Main) { assertTrue(vm.poll()) }
        assertEquals(transactionRows, vm.uiState.value.transactions)
        assertEquals(HistoryFilter.Expenses, vm.uiState.value.filter)
        assertEquals(date, vm.uiState.value.selectedDate)
        assertNull(vm.uiState.value.nextCursor)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun quietLedgerPollPreservesPagesAndAppliesRemoteEditsAndCheckpointChanges() = runBlocking {
        historySupported = true
        expenses = (21L downTo 1L).map(::historyExpense)
        val vm = model { GroupLedgerViewModel(groups, ledger) }
        main { vm.ensureLoaded(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.group != null } }
        main { vm.moreExpenses(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.expenses.size == 21 } }
        expenses =
            listOf(historyExpense(22)) +
                expenses.drop(1).map {
                    it.copy(description = "Edited", version = 2)
                }
        withContext(Dispatchers.Main) { assertTrue(vm.poll(2)) }
        assertEquals(expenses, vm.state.value.expenses)
        assertFalse(vm.state.value.busy)
        assertFalse(vm.state.value.refreshing)
        historyCheckpoint = SettlementCheckpointDTO(50, 21, "2026-12-01T10:00:00Z")
        settledRows = expenses
        expenses = emptyList()
        withContext(Dispatchers.Main) { assertTrue(vm.poll(2)) }
        assertEquals(historyCheckpoint, vm.state.value.checkpoint)
        assertTrue(vm.state.value.expenses.isEmpty())
        main { vm.ensureSettledExpenses(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.settledExpenses.size == 20 } }
        main { vm.loadSettledExpenses(2, more = true) }
        withTimeout(5000) { vm.state.first { !it.busy && it.settledExpenses.size == 21 } }
        withContext(Dispatchers.Main) { assertTrue(vm.poll(2)) }
        assertEquals(settledRows, vm.state.value.settledExpenses)
        val cached = vm.state.value
        failGroup = true
        withContext(Dispatchers.Main) { assertFalse(vm.poll(2)) }
        assertEquals(cached, vm.state.value)
    }

    private fun historyExpense(id: Long) =
        ExpenseDTO(
            id,
            "Expense $id",
            1000,
            1,
            1,
            "equal",
            "2026-12-01",
            1,
            emptyList(),
        )

    @Test
    fun settledHistoryLoadsLazilyAndKeepsItsPagesAcrossReentry() = runBlocking {
        historySupported = true
        historyCheckpoint = SettlementCheckpointDTO(50, 21, "2026-12-01T10:00:00Z")
        settledRows = (21L downTo 1L).map(::historyExpense)
        expenses = listOf(historyExpense(22))
        val vm = model { GroupLedgerViewModel(groups, ledger) }
        main { vm.ensureLoaded(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.group != null } }
        assertEquals(1, calls("/api/groups/2/expense-history"))
        assertTrue(vm.state.value.settledExpenses.isEmpty())
        main { repeat(3) { vm.ensureSettledExpenses(2) } }
        withTimeout(5000) { vm.state.first { !it.busy && it.settledExpenses.size == 20 } }
        main { vm.loadSettledExpenses(2, more = true) }
        withTimeout(5000) { vm.state.first { !it.busy && it.settledExpenses.size == 21 } }
        main {
            repeat(3) {
                vm.ensureSettledExpenses(2)
                vm.ensureLoaded(2)
            }
        }
        assertEquals(3, calls("/api/groups/2/expense-history"))
        assertEquals(listOf(22L), vm.state.value.expenses.map { it.id })
    }

    @Test
    fun invalidatedCheckpointClearsCoverageAndReloadsCurrentHistory() = runBlocking {
        historySupported = true
        historyCheckpoint = SettlementCheckpointDTO(50, 21, "2026-12-01T10:00:00Z")
        settledRows = (21L downTo 1L).map(::historyExpense)
        val vm = model { GroupLedgerViewModel(groups, ledger) }
        main { vm.ensureLoaded(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.group != null } }
        main { vm.ensureSettledExpenses(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.settledExpenses.size == 20 } }
        historyCheckpoint = null
        expenses = settledRows
        main { vm.loadSettledExpenses(2, more = true) }
        withTimeout(5000) {
            vm.state.first { !it.busy && it.checkpoint == null && it.expenses.size == 20 }
        }
        assertTrue(vm.state.value.settledExpenses.isEmpty())
        assertFalse(vm.state.value.moreSettledExpenses)
        assertEquals(4, calls("/api/groups/2/expense-history"))
    }

    @Test
    fun settledHistoryFailureWaitsForExplicitRetry() = runBlocking {
        historySupported = true
        historyCheckpoint = SettlementCheckpointDTO(50, 1, "2026-12-01T10:00:00Z")
        settledRows = listOf(historyExpense(1))
        val vm = model { GroupLedgerViewModel(groups, ledger) }
        main { vm.ensureLoaded(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.group != null } }
        failSettledHistory = true
        main { vm.ensureSettledExpenses(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.settledFailed } }
        main { repeat(3) { vm.ensureSettledExpenses(2) } }
        assertEquals(2, calls("/api/groups/2/expense-history"))
        failSettledHistory = false
        main { vm.loadSettledExpenses(2) }
        withTimeout(5000) { vm.state.first { !it.busy && it.settledExpenses.size == 1 } }
        assertFalse(vm.state.value.settledFailed)
    }
}
