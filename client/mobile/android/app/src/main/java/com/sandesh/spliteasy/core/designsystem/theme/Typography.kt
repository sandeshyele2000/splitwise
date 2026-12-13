package com.sandesh.spliteasy.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import com.sandesh.spliteasy.R


private val FigtreeFontFamily = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
)

private val DefaultTypography = Typography()

val splitEasyTypography = Typography(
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
    ),
    headlineMedium = DefaultTypography.headlineMedium.copy(
        fontFamily = FigtreeFontFamily,
    ),
    headlineSmall = DefaultTypography.headlineSmall.copy(
        fontFamily = FigtreeFontFamily,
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
    ),
    labelMedium = DefaultTypography.labelMedium.copy(
        fontFamily = FigtreeFontFamily,
    ),
    labelSmall = DefaultTypography.labelSmall.copy(
        fontFamily = FigtreeFontFamily,
    ),
)
