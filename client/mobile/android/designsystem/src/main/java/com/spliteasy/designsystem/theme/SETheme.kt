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
    val qrInk: Color = Color.Black,
    val qrPaper: Color = Color.White,
    val moneyOwed: Color = warning,
    val moneyReceivable: Color = success,
)

private val LightFeedback =
    SEFeedbackColors(
        success = Color(0xFF3C7800),
        successContainer = Color(0xFFD7FFB8),
        onSuccessContainer = Color(0xFF173800),
        warning = Color(0xFF785900),
        warningContainer = Color(0xFFFFF5CC),
        onWarningContainer = Color(0xFF493600),
    )
private val DarkFeedback =
    SEFeedbackColors(
        success = Color(0xFF89E219),
        successContainer = Color(0xFF284A19),
        onSuccessContainer = Color(0xFFD7FFB8),
        warning = Color(0xFFFFC800),
        warningContainer = Color(0xFF4D401C),
        onWarningContainer = Color(0xFFFFF5CC),
    )

@Immutable
data class SENavigationColors(
    val blue: Color = Color(0xFF1CB0F6),
    val yellow: Color = Color(0xFFFFC800),
    val ink: Color = Color(0xFF173544),
    val paper: Color = Color(0xFFFFFFFF),
)

private val LocalNavigationColors = staticCompositionLocalOf { SENavigationColors() }
private val LocalFeedbackColors = staticCompositionLocalOf { LightFeedback }
internal val LocalSEHapticsEnabled = staticCompositionLocalOf { true }

object SETheme {
    val chartColors: List<Color>
        @Composable get() = LocalChartColors.current

    val navigationColors: SENavigationColors
        @Composable get() = LocalNavigationColors.current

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

    val avatarColors: SEAvatarColors
        @Composable get() = LocalAvatarColors.current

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
    avatarColors: SEAvatarColors = LocalAvatarColors.current,
    navigationColors: SENavigationColors = LocalNavigationColors.current,
    chartColors: List<Color> = LocalChartColors.current,
    content: @Composable () -> Unit,
) {
    require(chartColors.isNotEmpty())
    CompositionLocalProvider(
        LocalChartColors provides chartColors,
        LocalNavigationColors provides navigationColors,
        LocalSEHapticsEnabled provides hapticsEnabled,
        LocalSpacing provides spacing,
        LocalAvatarColors provides avatarColors,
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
