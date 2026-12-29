package com.spliteasy.designsystem

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.spliteasy.designsystem.theme.LocalSEHapticsEnabled

/** Uses platform feedback, respecting device support and the user's system settings. */
@Composable
fun rememberSEHapticFeedback(): HapticFeedback {
    val platform = LocalHapticFeedback.current
    val enabled = LocalSEHapticsEnabled.current
    return remember(platform, enabled) {
        object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                if (!enabled) return
                val effect =
                    when (hapticFeedbackType) {
                        HapticFeedbackType.ToggleOn,
                        HapticFeedbackType.ToggleOff,
                        HapticFeedbackType.SegmentTick,
                        HapticFeedbackType.SegmentFrequentTick ->
                            if (Build.VERSION.SDK_INT >= 34) hapticFeedbackType
                            else HapticFeedbackType.VirtualKey
                        HapticFeedbackType.Confirm,
                        HapticFeedbackType.Reject,
                        HapticFeedbackType.GestureEnd ->
                            if (Build.VERSION.SDK_INT >= 30) hapticFeedbackType
                            else HapticFeedbackType.VirtualKey
                        else -> hapticFeedbackType
                    }
                platform.performHapticFeedback(effect)
            }
        }
    }
}
