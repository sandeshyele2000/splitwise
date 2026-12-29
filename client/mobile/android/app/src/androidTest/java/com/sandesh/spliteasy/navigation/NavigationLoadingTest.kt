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
import com.sandesh.spliteasy.data.remote.dto.ExpenseDTO
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.MemberDTO
import com.sandesh.spliteasy.data.remote.dto.PaymentDTO
import com.sandesh.spliteasy.data.remote.dto.PublicProfileDTO
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.sandesh.spliteasy.data.repository.AuthRepository
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.LedgerRepository
import com.sandesh.spliteasy.data.repository.SocialRepository
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import com.sandesh.spliteasy.feature.auth.SignInViewModel
import com.sandesh.spliteasy.feature.groups.CreateGroupViewModel
import com.sandesh.spliteasy.feature.groups.GroupsViewModel
import com.sandesh.spliteasy.feature.home.HomeViewModel
import com.sandesh.spliteasy.feature.ledger.ExpenseEditorViewModel
import com.sandesh.spliteasy.feature.ledger.GroupLedgerViewModel
import com.sandesh.spliteasy.feature.social.ProfileViewModel
import com.sandesh.spliteasy.feature.social.SocialViewModel
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
                            path == "/api/transactions" ->
                                "{\"userId\":1,\"items\":[],\"nextCursor\":null}"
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
                                check(groupsGate?.await(10, TimeUnit.SECONDS) != false)
                                if (failGroups) {
                                    code = 503
                                    "{}"
                                } else {
                                    val offset = request.url.queryParameter("offset")?.toInt() ?: 0
                                    val limit = request.url.queryParameter("limit")?.toInt() ?: 20
                                    json.encodeToString(groupRows.drop(offset).take(limit))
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
    fun homeGroupPaginationSurvivesReentryAndRetriesFailures() = runBlocking {
        groupRows = (1L..21L).map { group.copy(id = it, owed = "100", receivable = "0") }
        val vm = model { HomeViewModel(transactions, ledger, groups) }
        main { vm.refreshIfLedgerChanged(0, 0) }
        withTimeout(5000) { vm.uiState.first { !it.isLoading } }
        assertEquals(20, vm.uiState.value.groups.size)
        main { vm.loadMoreGroups() }
        withTimeout(5000) { vm.uiState.first { !it.loadingMoreGroups } }
        main { repeat(3) { vm.refreshIfLedgerChanged(0, 0) } }
        assertEquals(21, vm.uiState.value.groups.size)
        assertEquals(2, calls("/api/groups"))
        failGroups = true
        main { vm.refresh() }
        withTimeout(5000) { vm.uiState.first { !it.isLoading && it.groupsFailed } }
        assertEquals(21, vm.uiState.value.groups.size)
        failGroups = false
        main { vm.refresh() }
        withTimeout(5000) { vm.uiState.first { !it.isLoading && !it.groupsFailed } }
        assertEquals(20, vm.uiState.value.groups.size)
    }

    @Test
    fun homeQueuesMembershipAndLedgerChangesDuringLoad() = runBlocking {
        val gate = CountDownLatch(1)
        groupsGate = gate
        val vm = model { HomeViewModel(transactions, ledger, groups) }
        main {
            vm.refreshIfLedgerChanged(0, 0)
            vm.refreshIfLedgerChanged(1, 0)
            vm.refreshIfLedgerChanged(1, 1)
        }
        gate.countDown()
        withTimeout(5000) {
            vm.uiState.first { !it.isLoading && calls("/api/groups") == 2 }
        }
        assertEquals(2, calls("/api/groups"))
    }
}
