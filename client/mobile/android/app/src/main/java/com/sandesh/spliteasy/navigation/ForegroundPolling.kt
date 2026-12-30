package com.sandesh.spliteasy.navigation

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/** Poll only the current destination; suspending reads are cancelled on pause or navigation. */
@Composable
internal fun ForegroundPolling(
    enabled: Boolean,
    intervalMillis: Long = 30_000L,
    poll: suspend () -> Boolean,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentPoll by rememberUpdatedState(poll)
    LaunchedEffect(lifecycle, enabled, intervalMillis) {
        if (!enabled) return@LaunchedEffect
        var interval = intervalMillis
        var nextPoll = SystemClock.elapsedRealtime() + interval
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (currentCoroutineContext().isActive) {
                delay((nextPoll - SystemClock.elapsedRealtime()).coerceAtLeast(0))
                interval =
                    if (currentPoll()) intervalMillis
                    else (interval * 2).coerceAtMost(intervalMillis * 4)
                nextPoll = SystemClock.elapsedRealtime() + interval
            }
        }
    }
}
