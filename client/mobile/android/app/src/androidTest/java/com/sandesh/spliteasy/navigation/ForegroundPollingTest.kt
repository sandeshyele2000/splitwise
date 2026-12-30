package com.sandesh.spliteasy.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ForegroundPollingTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun failuresBackOffBeforeRetrying() {
        val times = CopyOnWriteArrayList<Long>()
        val enabled = mutableStateOf(true)
        compose.setContent {
            ForegroundPolling(enabled.value, intervalMillis = 80) {
                times += compose.mainClock.currentTime
                false
            }
        }
        compose.waitUntil(timeoutMillis = 5000) { times.size >= 4 }
        compose.runOnIdle { enabled.value = false }
        assertTrue("Poll times: $times", times[1] - times[0] >= 150)
        assertTrue("Poll times: $times", times[2] - times[1] >= 310)
        assertTrue("Poll times: $times", times[3] - times[2] >= 310)
    }

    @Test
    fun pollsOnlyResumedDestinationAndCancelsInFlightReads() {
        lateinit var registry: LifecycleRegistry
        val enabled = mutableStateOf(true)
        val started = AtomicInteger()
        val cancelled = AtomicInteger()
        val owner =
            object : LifecycleOwner {
                override val lifecycle: Lifecycle
                    get() = registry
            }
        compose.runOnUiThread {
            registry = LifecycleRegistry(owner)
            registry.currentState = Lifecycle.State.CREATED
        }
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                ForegroundPolling(enabled.value, intervalMillis = 50) {
                    started.incrementAndGet()
                    try {
                        awaitCancellation()
                    } finally {
                        cancelled.incrementAndGet()
                    }
                }
            }
        }
        Thread.sleep(150)
        assertEquals(0, started.get())
        compose.runOnUiThread { registry.currentState = Lifecycle.State.RESUMED }
        compose.waitUntil { started.get() == 1 }
        compose.runOnUiThread { registry.currentState = Lifecycle.State.CREATED }
        compose.waitUntil { cancelled.get() == 1 }
        Thread.sleep(150)
        assertEquals(1, started.get())
        compose.runOnUiThread { registry.currentState = Lifecycle.State.RESUMED }
        compose.waitUntil { started.get() == 2 }
        compose.runOnIdle { enabled.value = false }
        compose.waitUntil { cancelled.get() == 2 }
        Thread.sleep(150)
        assertEquals(2, started.get())
        compose.runOnUiThread { registry.currentState = Lifecycle.State.DESTROYED }
    }
}
