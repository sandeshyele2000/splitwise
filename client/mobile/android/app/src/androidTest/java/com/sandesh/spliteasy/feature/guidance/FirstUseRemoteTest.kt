package com.sandesh.spliteasy.feature.guidance

import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.data.local.OfflineLedger
import com.sandesh.spliteasy.data.local.SessionStore
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.remote.api.FirstUseApi
import com.sandesh.spliteasy.data.remote.dto.FirstUseDTO
import com.sandesh.spliteasy.data.remote.dto.LoginResponse
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.sandesh.spliteasy.data.repository.AuthRepository
import com.sandesh.spliteasy.data.repository.FirstUseRepository
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class FirstUseRemoteTest {
    @Test
    fun serverProgressSurvivesClearedLocalStorageAndLocalCompletionsMigrate() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directories = mutableListOf<File>()
        val databases = mutableListOf<OfflineLedger>()
        val completed = mutableSetOf("home-v1")
        var rejectUpload = false
        val remote =
            object : FirstUseApi {
                override suspend fun progress(bearer: String): FirstUseDTO {
                    assertEquals("Bearer fixture", bearer)
                    return FirstUseDTO(completed.toList())
                }

                override suspend fun complete(bearer: String, guide: String) {
                    assertEquals("Bearer fixture", bearer)
                    if (rejectUpload) throw IOException("Offline fixture")
                    completed += guide
                }
            }
        suspend fun fresh(): FirstUseRepository {
            val directory =
                File(context.cacheDir, "guide-remote-${UUID.randomUUID()}").apply {
                    mkdirs()
                    directories += this
                }
            val isolated =
                object : ContextWrapper(context) {
                    override fun getNoBackupFilesDir() = directory
                }
            val store = SessionStore(isolated, Json)
            store.save(
                LoginResponse(
                    "fixture",
                    "2099-01-01T00:00:00Z",
                    UserDTO(1, "Example", "example@example.test", "2026-01-01T00:00:00Z"),
                )
            )
            val authApi =
                Retrofit.Builder()
                    .baseUrl("https://example.test/")
                    .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
                    .build()
                    .create(AuthApi::class.java)
            val auth = AuthRepository(authApi, store)
            auth.restoreSession()
            return FirstUseRepository(
                OfflineLedger(isolated, auth, Json).also { databases += it },
                remote,
            )
        }
        try {
            val first = fresh()
            first.complete(1, "groups-v1")
            rejectUpload = true
            assertTrue(runCatching { first.completed(1) }.isFailure)
            // Keep downloaded completions even if uploading a pending guide fails.
            assertTrue(first.isCompleted(1, "home-v1"))
            rejectUpload = false
            assertTrue(first.completed(1).contains("groups-v1"))
            assertEquals(setOf("home-v1", "groups-v1"), completed)
            // New local DB and auth session, as after reinstall or on another device.
            val anotherDevice = fresh()
            assertEquals(completed, anotherDevice.completed(1))
            assertTrue(anotherDevice.isCompleted(1, "home-v1"))
        } finally {
            databases.forEach { it.close() }
            directories.forEach { it.deleteRecursively() }
        }
    }
}
