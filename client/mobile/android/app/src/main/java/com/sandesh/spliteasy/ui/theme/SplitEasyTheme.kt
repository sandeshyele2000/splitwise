package com.sandesh.spliteasy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

// SplitEasy owns its complete palette; PopKit supplies component structure and behavior.
internal val SplitEasyLightColors =
    SplitEasyBaseLightColors.copy(
        primary = Color(0xFF6941C6),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFEDE4FF),
        onPrimaryContainer = Color(0xFF2D1457),
        inversePrimary = Color(0xFFCCB5FF),
        surfaceTint = Color(0xFF6941C6),
        tertiary = Color(0xFF6941C6),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFEDE4FF),
        onTertiaryContainer = Color(0xFF2D1457),
    )
internal val SplitEasyDarkColors =
    SplitEasyBaseDarkColors.copy(
        primary = Color(0xFFCCB5FF),
        onPrimary = Color(0xFF30145F),
        primaryContainer = Color(0xFF43305F),
        onPrimaryContainer = Color(0xFFF0E7FF),
        inversePrimary = Color(0xFF6941C6),
        surfaceTint = Color(0xFFCCB5FF),
        tertiary = Color(0xFFCCB5FF),
        onTertiary = Color(0xFF30145F),
        tertiaryContainer = Color(0xFF43305F),
        onTertiaryContainer = Color(0xFFF0E7FF),
    )

@Composable
internal fun SplitEasyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    PopKitTheme(
        palette =
            splitEasyBasePalette(darkTheme)
                .copy(colors = if (darkTheme) SplitEasyDarkColors else SplitEasyLightColors),
        content = content,
    )
}

object SplitEasyFinanceColors {
    val moneyOwed: Color
        @Composable get() = PopKitTheme.feedback.warning

    val moneyReceivable: Color
        @Composable get() = PopKitTheme.feedback.success
}
