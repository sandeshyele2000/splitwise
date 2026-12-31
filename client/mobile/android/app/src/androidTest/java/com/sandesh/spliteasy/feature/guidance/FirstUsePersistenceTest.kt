package com.sandesh.spliteasy.feature.guidance

import android.content.ContextWrapper
import androidx.lifecycle.ViewModelStore
import androidx.test.platform.app.InstrumentationRegistry
import com.sandesh.spliteasy.data.local.OfflineLedger
import com.sandesh.spliteasy.data.local.SessionStore
import com.sandesh.spliteasy.data.local.Snapshot
import com.sandesh.spliteasy.data.remote.api.AuthApi
import com.sandesh.spliteasy.data.repository.AuthRepository
import com.sandesh.spliteasy.data.repository.FirstUseRepository
import java.io.File
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class FirstUsePersistenceTest {
    @Test
    fun dismissedTipsSurviveRecreationAndStayScopedToTheirAccount() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val directory = File(context.cacheDir, "first-use-${UUID.randomUUID()}").apply { mkdirs() }
        val isolated =
            object : ContextWrapper(context) {
                override fun getNoBackupFilesDir() = directory
            }
        val api =
            Retrofit.Builder()
                .baseUrl("https://example.test/")
                .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(AuthApi::class.java)
        val auth = AuthRepository(api, SessionStore(isolated, Json))
        val stores = mutableListOf<ViewModelStore>()
        val databases = mutableListOf<OfflineLedger>()
        fun open(): OfflineLedger = OfflineLedger(isolated, auth, Json).also { databases += it }
        fun model(repository: FirstUseRepository): FirstUseViewModel {
            val result = FirstUseViewModel(repository)
            instrumentation.runOnMainSync {
                stores += ViewModelStore().apply { put("guide", result) }
            }
            return result
        }
        try {
            val first = open()
            val repository = FirstUseRepository(first)
            first.dao.save(Snapshot(1, "groups/20/0", "[]"))
            val model = model(repository)
            assertFalse(model.state.value.shouldShow(FirstUseGuide.Home))
            instrumentation.runOnMainSync { model.load(1) }
            withTimeout(5000) { model.state.first { it.ready } }
            assertTrue(model.state.value.shouldShow(FirstUseGuide.Home))
            instrumentation.runOnMainSync {
                model.dismiss(FirstUseGuide.Home)
                model.dismiss(FirstUseGuide.Home)
                stores.single().clear()
            }
            assertFalse(model.state.value.shouldShow(FirstUseGuide.Home))
            withTimeout(5000) {
                while (!repository.isCompleted(1, FirstUseGuide.Home.id)) delay(10)
            }
            first.close()

            val reopened = open()
            val restoredRepository = FirstUseRepository(reopened)
            val restored = model(restoredRepository)
            instrumentation.runOnMainSync { restored.load(1) }
            withTimeout(5000) { restored.state.first { it.ready } }
            assertFalse(restored.state.value.shouldShow(FirstUseGuide.Home))
            assertTrue(restored.state.value.shouldShow(FirstUseGuide.Groups))
            assertEquals("[]", reopened.dao.snapshot(1, "groups/20/0"))

            instrumentation.runOnMainSync { restored.load(2) }
            withTimeout(5000) { restored.state.first { it.owner == 2L && it.ready } }
            assertTrue(restored.state.value.shouldShow(FirstUseGuide.Home))
            assertFalse(restoredRepository.isCompleted(2, FirstUseGuide.Home.id))
            instrumentation.runOnMainSync { restored.load(1) }
            withTimeout(5000) { restored.state.first { it.owner == 1L && it.ready } }
            assertFalse(restored.state.value.shouldShow(FirstUseGuide.Home))
        } finally {
            instrumentation.runOnMainSync { stores.forEach { it.clear() } }
            databases.forEach { it.close() }
            directory.deleteRecursively()
        }
    }
}
