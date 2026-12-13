package com.sandesh.spliteasy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.sandesh.spliteasy.core.designsystem.theme.SplitEasyDarkColors
import com.sandesh.spliteasy.core.designsystem.theme.SplitEasyLightColors
import com.sandesh.spliteasy.core.designsystem.theme.splitEasyTypography


@Composable
fun SpliteasyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val splitEasyColorScheme = if (darkTheme) {
        SplitEasyDarkColors
    } else {
        SplitEasyLightColors
    }

    MaterialTheme(
        colorScheme = splitEasyColorScheme,
        typography = splitEasyTypography,
        content = content
    )
}
