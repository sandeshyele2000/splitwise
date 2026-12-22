package com.spliteasy.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import com.spliteasy.designsystem.R


private val FigtreeFontFamily = FontFamily(
    Font(R.font.se_figtree_regular, FontWeight.Normal),
    Font(R.font.se_figtree_medium, FontWeight.Medium),
    Font(R.font.se_figtree_semibold, FontWeight.SemiBold),
    Font(R.font.se_figtree_bold, FontWeight.Bold),
    Font(R.font.se_figtree_extrabold, FontWeight.ExtraBold),
    Font(R.font.se_figtree_black, FontWeight.Black),
)

private val DefaultTypography = Typography()

val SETypography = Typography(
    displayLarge = DefaultTypography.displayLarge.copy(
        fontFamily = FigtreeFontFamily,
    ),
    displayMedium = DefaultTypography.displayMedium.copy(
        fontFamily = FigtreeFontFamily,
    ),
    displaySmall = DefaultTypography.displaySmall.copy(
        fontFamily = FigtreeFontFamily,
    ),
    headlineLarge = DefaultTypography.headlineLarge.copy(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.ExtraBold,
    ),
    headlineMedium = DefaultTypography.headlineMedium.copy(
        fontFamily = FigtreeFontFamily,
    ),
    headlineSmall = DefaultTypography.headlineSmall.copy(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Bold,
    ),
    titleLarge = DefaultTypography.titleLarge.copy(
        fontFamily = FigtreeFontFamily,
    ),
    titleMedium = DefaultTypography.titleMedium.copy(
        fontFamily = FigtreeFontFamily,
    ),
    titleSmall = DefaultTypography.titleSmall.copy(
        fontFamily = FigtreeFontFamily,
    ),
    bodyLarge = DefaultTypography.bodyLarge.copy(
        fontFamily = FigtreeFontFamily,
    ),
    bodyMedium = DefaultTypography.bodyMedium.copy(
        fontFamily = FigtreeFontFamily,
    ),
    bodySmall = DefaultTypography.bodySmall.copy(
        fontFamily = FigtreeFontFamily,
    ),
    labelLarge = DefaultTypography.labelLarge.copy(
        fontFamily = FigtreeFontFamily,
        fontWeight = FontWeight.Bold,
    ),
    labelMedium = DefaultTypography.labelMedium.copy(
        fontFamily = FigtreeFontFamily,
    ),
    labelSmall = DefaultTypography.labelSmall.copy(
        fontFamily = FigtreeFontFamily,
    ),
)
