package com.sandesh.spliteasy.data.local

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.api.GroupsApi
import com.sandesh.spliteasy.data.remote.api.TransactionsApi
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.sandesh.spliteasy.data.repository.AuthRepository
import com.sandesh.spliteasy.data.repository.GroupsRepository
import com.sandesh.spliteasy.data.repository.TransactionsRepository
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class OfflineGroupTest {
    @Test
    fun cachedGroupSurvivesReopenAndStaysPrivateToItsAccount() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(ctx.cacheDir, UUID.randomUUID().toString()).apply { mkdirs() }
        val isolated =
            object : ContextWrapper(ctx) {
                override fun getNoBackupFilesDir() = directory
            }
        var online = true
        val client =
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    if (!online) throw IOException("Offline")
                    val body =
                        if (chain.request().url.encodedPath == "/api/transactions") {
                            """{"userId":1,"items":[],"nextCursor":null}"""
                        } else
                            """
                            |{"id":12,"ownerId":1,"currency":"USD","name":"Trip",
                            |"createdAt":"today"}
                            """
                                .trimMargin()
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(body.toResponseBody())
                        .build()
                }
                .build()
        val retrofit =
            Retrofit.Builder()
                .baseUrl("https://example.test/")
                .client(client)
                .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
                .build()
        val sessions = SessionStore(isolated, Json)
        val ledgers = mutableListOf<OfflineLedger>()
        suspend fun repository(owner: Long): GroupsRepository {
            sessions.save(
                LoginResponse(
                    "token-$owner",
                    "2099-01-01T00:00:00Z",
                    UserDTO(owner, "Test", "test@example.test", ""),
                )
            )
            val auth = AuthRepository(retrofit.create(AuthApi::class.java), sessions)
            auth.restoreSession()
            return GroupsRepository(
                retrofit.create(GroupsApi::class.java),
                OfflineLedger(isolated, auth, Json).also(ledgers::add),
            )
        }
        try {
            val group = repository(1).getGroup(12)
            val api = retrofit.create(TransactionsApi::class.java)
            val activity = TransactionsRepository(api, ledgers.last())
            val page = activity.getTransactions(20, null, "expense", "2026-12-01", "2026-12-31")
            ledgers.removeAt(0).close()
            online = false
            assertEquals(group, repository(1).getGroup(12))
            assertEquals(
                page,
                TransactionsRepository(api, ledgers.last())
                    .getTransactions(20, null, "expense", "2026-12-01", "2026-12-31"),
            )
            val other = repository(2)
            var unavailable = false
            try {
                other.getGroup(12)
            } catch (_: IOException) {
                unavailable = true
            }
            assertEquals(true, unavailable)
            var activityUnavailable = false
            try {
                TransactionsRepository(api, ledgers.last())
                    .getTransactions(20, null, "expense", "2026-12-01", "2026-12-31")
            } catch (_: IOException) {
                activityUnavailable = true
            }
            assertEquals(true, activityUnavailable)
        } finally {
            ledgers.forEach { it.close() }
            directory.deleteRecursively()
        }
    }
}
