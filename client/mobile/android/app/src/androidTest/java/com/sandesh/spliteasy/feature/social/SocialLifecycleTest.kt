package com.sandesh.spliteasy.feature.social

import android.content.ContextWrapper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.core.invites.InviteLinks
import com.sandesh.spliteasy.data.local.SessionStore
import com.sandesh.spliteasy.data.remote.api.*
import com.sandesh.spliteasy.data.remote.dto.*
import com.sandesh.spliteasy.data.repository.*
import java.io.File
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/** Run with an HTTPS API_BASE_URL fixture; all requests use in-memory APIs. */
class SocialLifecycleTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val owners = ViewModelStore()
    private lateinit var directory: File
    private lateinit var store: SessionStore
    private lateinit var auth: AuthRepository
    private lateinit var repository: SocialRepository
    private val api = FakeSocialApi()
    private val authApi = FakeAuthApi()
    private val token = "a".repeat(43)
    private var modelCount = 0

    @Before
    fun setup() = runBlocking {
        assertTrue(
            "Lifecycle tests require an HTTPS API_BASE_URL fixture",
            InviteLinks.configured(),
        )
        val context = instrumentation.targetContext
        directory = File(context.cacheDir, "social-test-${UUID.randomUUID()}").apply { mkdirs() }
        val isolated =
            object : ContextWrapper(context) {
                override fun getNoBackupFilesDir() = directory
            }
        store = SessionStore(isolated, Json { ignoreUnknownKeys = true })
        auth = AuthRepository(authApi, store)
        auth.login("example@example.test", "fixture-password")
        repository = SocialRepository(api, auth)
    }

    @After
    fun cleanup() {
        instrumentation.runOnMainSync { owners.clear() }
        if (::directory.isInitialized) directory.deleteRecursively()
    }

    private fun main(action: () -> Unit) = instrumentation.runOnMainSync(action)

    private fun inbox(saved: SavedStateHandle = SavedStateHandle()): IncomingInviteViewModel {
        lateinit var model: IncomingInviteViewModel
        main {
            model = IncomingInviteViewModel(repository, saved)
            owners.put("model-${modelCount++}", model)
        }
        return model
    }

    @Test
    fun pendingInviteRestoresAcrossSignInWithoutAutomaticAcceptance() = runBlocking {
        val link = InviteLinks.create("group", token)
        val saved = SavedStateHandle()
        val first = inbox(saved)
        main { first.receive(link) }
        withTimeout(5000) { first.state.first { it.preview != null && !it.busy } }
        assertEquals(0, api.accepted)
        assertEquals(link, saved.get<String>("pendingInvite"))
        val restored =
            inbox(SavedStateHandle(mapOf("pendingInvite" to saved.get<String>("pendingInvite"))))
        main { restored.sessionChanged(1) }
        withTimeout(5000) { restored.state.first { it.preview != null && !it.busy } }
        assertEquals(0, api.accepted)
        main {
            restored.accept()
            restored.accept()
        }
        withTimeout(5000) { restored.state.first { it.accepted != null } }
        assertEquals(1, api.accepted)
        assertEquals(1L, restored.state.value.acceptedForUser)
    }

    @Test
    fun cancelledAcceptanceCannotClearAnotherAccountsPendingInvite() = runBlocking {
        val gate = CompletableDeferred<InvitePreviewDTO>()
        api.acceptance = { withContext(NonCancellable) { gate.await() } }
        val saved = SavedStateHandle()
        val model = inbox(saved)
        val link = InviteLinks.create("group", token)
        main {
            model.sessionChanged(1)
            model.receive(link)
        }
        withTimeout(5000) { model.state.first { it.preview != null && !it.busy } }
        main {
            model.accept()
            model.sessionChanged(2)
        }
        gate.complete(InvitePreviewDTO("group", "Trip", 2))
        withTimeout(5000) { model.state.first { it.preview != null && !it.busy } }
        main {}
        assertNull(model.state.value.accepted)
        assertEquals(link, saved.get<String>("pendingInvite"))
    }

    @Test
    fun outgoingLinkSurvivesEncryptedRestoreAndIgnoresLateAccountWrites() = runBlocking {
        val (_, link) = repository.issue(null)
        assertEquals(1, api.issued)
        assertEquals(link, store.read()?.savedInvites?.get("friend"))
        val restoredAuth = AuthRepository(authApi, store)
        restoredAuth.restoreSession()
        val restored = SocialRepository(api, restoredAuth)
        assertEquals(link, restored.savedLink(null))
        // Reading or reopening metadata must not rotate the invitation.
        assertNotNull(restored.invitation(null))
        assertEquals(1, api.issued)
        authApi.user = authApi.user.copy(id = 2)
        restoredAuth.login("other@example.test", "fixture-password")
        restoredAuth.saveInvite(1, "friend", "late-link")
        assertTrue(restoredAuth.session.value?.savedInvites.orEmpty().isEmpty())
    }

    @Test
    fun removingAFriendKeepsRowsOnFailureAndUpdatesTheSharedListOnSuccess() = runBlocking {
        lateinit var model: SocialViewModel
        main {
            model = SocialViewModel(repository)
            owners.put("friends", model)
            model.ensureFriendsLoaded()
        }
        withTimeout(5000) { model.state.first { !it.busy && it.friends.size == 1 } }
        api.failRemoval = true
        main { model.removeFriend(7) }
        withTimeout(5000) { model.state.first { !it.busy && it.friendsFailed } }
        assertEquals(1, model.state.value.friends.size)
        api.failRemoval = false
        main { model.removeFriend(7) }
        withTimeout(5000) { model.state.first { !it.busy && it.friends.isEmpty() } }
        assertFalse(model.state.value.friendsFailed)
    }

    @Test
    fun profileRemovalRetainsFriendshipOnFailureAndInvalidatesOnSuccess() = runBlocking {
        lateinit var model: ProfileViewModel
        main {
            model = ProfileViewModel(repository)
            owners.put("profile-removal", model)
            model.ensureLoaded(7)
        }
        withTimeout(5000) { model.state.first { !it.busy && it.profile != null } }
        api.failRemoval = true
        main { model.removeFriend() }
        withTimeout(5000) { model.state.first { !it.removingFriend && it.removeFriendFailed } }
        assertTrue(model.state.value.profile?.isFriend == true)
        assertFalse(model.state.value.friendRemoved)
        api.failRemoval = false
        main { model.removeFriend() }
        withTimeout(5000) { model.state.first { !it.removingFriend && it.friendRemoved } }
        assertFalse(model.state.value.profile?.isFriend == true)
        assertFalse(model.state.value.removeFriendFailed)
        main { model.friendChangeHandled() }
        assertFalse(model.state.value.friendRemoved)
    }

    private class FakeAuthApi : AuthApi {
        var user = UserDTO(1, "Example", "example@example.test", "2026-01-01T00:00:00Z")

        override suspend fun login(request: LoginRequest) =
            LoginResponse("fixture-session", "2099-01-01T00:00:00Z", user)

        override suspend fun register(request: RegisterRequest) = user

        override suspend fun me(authorization: String) = user

        override suspend fun saveAvatar(authorization: String, request: SaveAvatarRequest) = user

        override suspend fun logout(authorization: String) {}
    }

    private class FakeSocialApi : SocialApi {
        var rows = listOf(PublicProfileDTO(7, "Friend", "2026-01-01T00:00:00Z", true))
        var failRemoval = false

        override suspend fun removeFriend(id: Long, bearer: String) {
            assertEquals("Bearer fixture-session", bearer)
            if (failRemoval) throw HttpException(Response.error<Unit>(503, "{}".toResponseBody()))
            rows = rows.filterNot { it.id == id }
        }

        override suspend fun addFriend(id: Long) {}

        var accepted = 0
        var issued = 0
        var active: InvitationDTO? = null
        var acceptance: suspend () -> InvitePreviewDTO = { InvitePreviewDTO("group", "Trip", 2) }

        override suspend fun friends(limit: Int, offset: Int) = rows.drop(offset).take(limit)

        override suspend fun profile(id: Long) =
            PublicProfileDTO(id, "Example", "2026-01-01T00:00:00Z", rows.any { it.id == id })

        override suspend fun friendInvite() =
            active?.copy(token = null)
                ?: throw HttpException(Response.error<Unit>(404, "{}".toResponseBody()))

        override suspend fun createFriendInvite(): InvitationDTO {
            issued++
            return InvitationDTO("friend", "2099-01-01T00:00:00Z", token = "b".repeat(43)).also {
                active = it
            }
        }

        override suspend fun revokeFriendInvite() {
            active = null
        }

        override suspend fun groupInvite(id: Long) = error("unused")

        override suspend fun createGroupInvite(id: Long) = error("unused")

        override suspend fun revokeGroupInvite(id: Long) {}

        override suspend fun addFriends(id: Long, request: AddFriendsRequest) {}

        override suspend fun preview(request: InviteTokenRequest) =
            if (request.token.startsWith("b")) {
                InvitePreviewDTO(
                    "friend",
                    "Example",
                    expiresAt = "2099-01-01T00:00:00Z",
                    ownInvite = true,
                )
            } else InvitePreviewDTO("group", "Trip", 2, expiresAt = "2099-01-01T00:00:00Z")

        override suspend fun accept(request: InviteTokenRequest): InvitePreviewDTO {
            accepted++
            return acceptance()
        }
    }
}
