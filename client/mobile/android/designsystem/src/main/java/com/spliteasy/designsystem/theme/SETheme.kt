package com.spliteasy.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SEFeedbackColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

private val LightFeedback = SEFeedbackColors(
    success = Color(0xFF246A3B),
    successContainer = Color(0xFFDCF3DF),
    onSuccessContainer = Color(0xFF12371E),
    warning = Color(0xFF795900),
    warningContainer = Color(0xFFFFEDB4),
    onWarningContainer = Color(0xFF352600),
)
private val DarkFeedback = SEFeedbackColors(
    success = Color(0xFF9DDBAA),
    successContainer = Color(0xFF1E4F2B),
    onSuccessContainer = Color(0xFFD3F4D9),
    warning = Color(0xFFEBC65C),
    warningContainer = Color(0xFF554100),
    onWarningContainer = Color(0xFFFFEDB4),
)

private val LocalFeedbackColors = staticCompositionLocalOf { LightFeedback }
internal val LocalSEHapticsEnabled = staticCompositionLocalOf { true }

object SETheme {
    val spacing: SESpacingTokens
        @Composable get() = LocalSpacing.current
    val dimensions: SEDimensionTokens
        @Composable get() = LocalDimensions.current
    val motion: SEMotionTokens
        @Composable get() = LocalMotion.current
    val appearance: SEAppearanceTokens
        @Composable get() = LocalAppearance.current
    val colors: ColorScheme
        @Composable get() = MaterialTheme.colorScheme
    val typography: Typography
        @Composable get() = MaterialTheme.typography
    val shapes: Shapes
        @Composable get() = MaterialTheme.shapes
    val feedback: SEFeedbackColors
        @Composable get() = LocalFeedbackColors.current
}

@Composable
fun SETheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    hapticsEnabled: Boolean = true,
    colors: ColorScheme = if (darkTheme) SEDarkColors else SELightColors,
    typography: Typography = SETypography,
    shapes: Shapes = SEShapes,
    feedbackColors: SEFeedbackColors = if (darkTheme) DarkFeedback else LightFeedback,
    spacing: SESpacingTokens = LocalSpacing.current,
    dimensions: SEDimensionTokens = LocalDimensions.current,
    motion: SEMotionTokens = LocalMotion.current,
    appearance: SEAppearanceTokens = LocalAppearance.current,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSEHapticsEnabled provides hapticsEnabled,
        LocalSpacing provides spacing,
        LocalDimensions provides dimensions,
        LocalMotion provides motion,
        LocalAppearance provides appearance,
        LocalFeedbackColors provides feedbackColors,
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
