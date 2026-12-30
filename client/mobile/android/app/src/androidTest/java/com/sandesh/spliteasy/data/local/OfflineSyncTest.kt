package com.sandesh.spliteasy.data.local

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import com.sandesh.spliteasy.data.remote.api.LedgerApi
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.UserDTO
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
import org.junit.Assert.assertNull
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class OfflineSyncTest {
    private suspend fun withDatabase(
        db: OfflineDatabase,
        block: suspend (OfflineDatabase) -> Unit,
    ) {
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    @Test
    fun queuedChangesSurviveRestartAndReplayForTheirOwner() = runBlocking {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "offline-test-${UUID.randomUUID()}"
        fun open() = Room.databaseBuilder(ctx, OfflineDatabase::class.java, name).build()
        val item =
            PendingExpense(
                "stable",
                1,
                2,
                null,
                0,
                "Lunch",
                """
                |{"description":"Lunch","amount":20,"paidBy":1,"splitType":"equal",
                |"participants":[],
                |"expenseDate":"2026-12-30"}
                """
                    .trimMargin(),
            )
        withDatabase(open()) { db ->
            db.dao().enqueue(item)
            db.dao().enqueue(item)
            db.dao().enqueue(item.copy(key = "delete", expenseId = 17, version = 3))
            db.dao().requestRemoval(1, "stable")
            db.dao().enqueue(item.copy(key = "other", owner = 9))
        }
        var connected = false
        val calls = mutableListOf<String>()
        val client =
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    if (!connected) throw IOException("Offline")
                    val req = chain.request()
                    assertEquals("Bearer test", req.header("Authorization"))
                    calls += req.method
                    val response =
                        Response.Builder().request(req).protocol(Protocol.HTTP_1_1).message("OK")
                    if (req.method == "DELETE") {
                        val expected = if (req.url.pathSegments.last() == "17") "3" else "1"
                        assertEquals(expected, req.header("Expense-Version"))
                        response.code(204).body("".toResponseBody()).build()
                    } else {
                        assertEquals("stable", req.header("Idempotency-Key"))
                        val json =
                            """
                            |{"id":8,"description":"Lunch","amount":20,"paidBy":1,"createdBy":1,
                            |"splitType":"equal","expenseDate":"2026-12-30","version":1,"shares":[]}
                            """
                                .trimMargin()
                        response.code(201).body(json.toResponseBody()).build()
                    }
                }
                .build()
        val api =
            Retrofit.Builder()
                .baseUrl("https://example.test/")
                .client(client)
                .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(LedgerApi::class.java)
        val session =
            LoginResponse("test", "2099-01-01T00:00:00Z", UserDTO(1, "A", "a@example.test", ""))
        try {
            withDatabase(open()) { db ->
                assertEquals(
                    ListenableWorker.Result.retry(),
                    replay(db.dao(), Json, api) { session },
                )
                connected = true
                assertEquals(
                    ListenableWorker.Result.success(),
                    replay(db.dao(), Json, api) { session },
                )
                assertEquals(listOf("POST", "DELETE", "DELETE"), calls)
                assertNull(db.dao().next(1))
                assertEquals("other", db.dao().next(9)?.key)
            }
        } finally {
            ctx.deleteDatabase(name)
        }
    }
}
