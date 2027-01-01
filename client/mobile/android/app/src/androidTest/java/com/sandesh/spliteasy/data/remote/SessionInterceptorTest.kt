package com.sandesh.spliteasy.data.remote

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.data.local.SessionStore
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.dto.AvatarDTO
import com.sandesh.spliteasy.data.remote.dto.LoginRequest
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.RegisterRequest
import com.sandesh.spliteasy.data.remote.dto.SaveAvatarRequest
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.sandesh.spliteasy.data.repository.AuthRepository
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import java.io.File
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SessionInterceptorTest {
    private val base = "https://example.test/prefix/".toHttpUrl()
    private lateinit var directory: File
    private lateinit var store: SessionStore
    private lateinit var auth: AuthRepository
    private var nextToken = "starting-token"
    private var saveResult: suspend (String, SaveAvatarRequest) -> UserDTO = { _, _ ->
        error("Not called")
    }
    private var profileResult: suspend () -> UserDTO = { error("Not called") }

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        directory =
            Files.createTempDirectory(context.cacheDir.toPath(), "network-session-test").toFile()
        val isolated =
            object : ContextWrapper(context) {
                override fun getNoBackupFilesDir() = directory
            }
        store = SessionStore(isolated, Json)
        auth =
            AuthRepository(
                object : AuthApi {
                    override suspend fun register(request: RegisterRequest) = error("Not called")

                    override suspend fun login(request: LoginRequest) =
                        LoginResponse(
                            nextToken,
                            "2099-01-01T00:00:00Z",
                            UserDTO(1, "Test User", request.email, "2026-01-01T00:00:00Z"),
                        )

                    override suspend fun saveAvatar(
                        authorization: String,
                        request: SaveAvatarRequest,
                    ): UserDTO = saveResult(authorization, request)

                    override suspend fun me(authorization: String): UserDTO = profileResult()

                    override suspend fun logout(authorization: String) = Unit
                },
                store,
            )
        runBlocking { signIn() }
    }

    @After
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun protected401ClearsTheSavedSessionAndEmitsOneEvent() = runBlocking {
        val client = client { request ->
            assertEquals("Bearer starting-token", request.header("Authorization"))
            401
        }
        assertEquals(401, execute(client, "api/transactions"))
        withTimeout(1_000) { auth.sessionExpired.first() }
        assertNull(auth.session.value)
        assertNull(store.read())
        assertNull(withTimeoutOrNull(100) { auth.sessionExpired.first() })
    }

    @Test
    fun concurrent401sEmitOnlyOneExpiryEvent() = runBlocking {
        val inFlight = CountDownLatch(2)
        val client = client {
            inFlight.countDown()
            check(inFlight.await(5, TimeUnit.SECONDS))
            401
        }
        val groups = async(Dispatchers.IO) { execute(client, "api/groups") }
        val history = async(Dispatchers.IO) { execute(client, "api/transactions") }
        assertEquals(401, groups.await())
        assertEquals(401, history.await())
        withTimeout(1_000) { auth.sessionExpired.first() }
        assertNull(withTimeoutOrNull(100) { auth.sessionExpired.first() })
        assertNull(store.read())
    }

    @Test
    fun signedOutRequestsDoNotInvalidateAnything() = runBlocking {
        auth.logout()
        assertEquals(
            401,
            execute(
                client { request ->
                    assertNull(request.header("Authorization"))
                    401
                },
                "api/groups",
            ),
        )
        assertNull(store.read())
        assertNull(withTimeoutOrNull(100) { auth.sessionExpired.first() })
    }

    @Test
    fun loginAndForeignOriginDoNotReceiveTheSessionOrClearIt() = runBlocking {
        val client = client { request ->
            assertNull(request.header("Authorization"))
            401
        }
        assertEquals(401, execute(client, "api/auth/login"))
        assertEquals(401, execute(client, "https://other.test/api/groups"))
        assertEquals("starting-token", auth.session.value?.token)
        assertEquals("starting-token", store.read()?.token)
        assertNull(withTimeoutOrNull(100) { auth.sessionExpired.first() })
    }

    @Test
    fun late401CannotInvalidateAReplacementSession() = runBlocking {
        val client = client { request ->
            assertEquals("Bearer starting-token", request.header("Authorization"))
            nextToken = "replacement-token"
            runBlocking { signIn() }
            401
        }
        assertEquals(401, execute(client, "api/groups"))
        assertEquals("replacement-token", auth.session.value?.token)
        assertEquals("replacement-token", store.read()?.token)
        assertNull(withTimeoutOrNull(100) { auth.sessionExpired.first() })
    }

    @Test
    fun explicitLogout401ClearsWithoutAnExpiryMessage() = runBlocking {
        val client = client { 401 }
        assertEquals(401, execute(client, "api/auth/logout"))
        assertNull(auth.session.value)
        assertNull(store.read())
        assertNull(withTimeoutOrNull(100) { auth.sessionExpired.first() })
    }

    @Test
    fun otherCredentialsAndForbiddenResponsesKeepTheSession() = runBlocking {
        assertEquals(
            401,
            execute(
                client { request ->
                    assertEquals("Bearer other", request.header("Authorization"))
                    401
                },
                "api/groups",
                "Bearer other",
            ),
        )
        assertEquals(403, execute(client { 403 }, "api/groups"))
        assertTrue(auth.session.value != null)
        assertNull(withTimeoutOrNull(100) { auth.sessionExpired.first() })
    }

    @Test
    fun avatarSavePersistsAndAnOlderRefreshCannotRollItBack() = runBlocking {
        val original = checkNotNull(auth.session.value).user
        val slowProfile = CompletableDeferred<UserDTO>()
        profileResult = { slowProfile.await() }
        val refresh = async(start = CoroutineStart.UNDISPATCHED) { auth.getProfile() }
        val avatar = AvatarDTO.fromConfig(PopKitAvatarConfig())
        saveResult = { bearer, request ->
            assertEquals("Bearer starting-token", bearer)
            assertEquals(0L, request.version)
            original.copy(avatar = request.avatar, avatarVersion = 1)
        }
        auth.saveAvatar(SaveAvatarRequest(avatar, 0))
        slowProfile.complete(original)
        assertEquals(1L, refresh.await().avatarVersion)
        assertEquals(avatar, auth.session.value?.user?.avatar)
        assertEquals(avatar, store.read()?.user?.avatar)
        assertEquals(avatar, auth.restoreSession()?.user?.avatar)
    }

    @Test
    fun avatarResponseFromPreviousSessionCannotReplaceTheNewSession() = runBlocking {
        val original = checkNotNull(auth.session.value).user
        val response = CompletableDeferred<UserDTO>()
        saveResult = { _, _ -> response.await() }
        val save =
            async(start = CoroutineStart.UNDISPATCHED) {
                try {
                    auth.saveAvatar(
                        SaveAvatarRequest(AvatarDTO.fromConfig(PopKitAvatarConfig()), 0)
                    )
                    false
                } catch (_: CancellationException) {
                    true
                }
            }
        nextToken = "replacement-token"
        signIn()
        response.complete(
            original.copy(avatar = AvatarDTO.fromConfig(PopKitAvatarConfig()), avatarVersion = 1)
        )
        assertTrue(save.await())
        assertEquals("replacement-token", auth.session.value?.token)
        assertNull(auth.session.value?.user?.avatar)
        assertNull(store.read()?.user?.avatar)
    }

    private suspend fun signIn() = auth.login("test@example.test", "test-password")

    private fun client(status: (Request) -> Int): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(
                SessionInterceptor(base, { auth.session.value?.token }, auth::invalidateSession)
            )
            .addInterceptor { chain ->
                val request = chain.request()
                Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(status(request))
                    .message("Test response")
                    .body("".toResponseBody())
                    .build()
            }
            .build()

    private fun execute(client: OkHttpClient, path: String, authorization: String? = null): Int {
        val request = Request.Builder().url(checkNotNull(base.resolve(path)))
        if (authorization != null) request.header("Authorization", authorization)
        return client.newCall(request.build()).execute().use { it.code }
    }
}
