package com.spliteasy.designsystem.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Categorical chart colors: labels and exact values always carry the meaning too. */
internal val LocalChartColors = staticCompositionLocalOf {
    listOf(
        Color(0xFF1CB0F6),
        Color(0xFFA560E8),
        Color(0xFF58CC02),
        Color(0xFFFF9600),
        Color(0xFFFF70B7),
        Color(0xFF2AD4DF),
    )
}
