package com.spliteasy.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.spliteasy.designsystem.R

private val FigtreeFontFamily =
    FontFamily(
        Font(R.font.se_figtree_regular, FontWeight.Normal),
        Font(R.font.se_figtree_medium, FontWeight.Medium),
        Font(R.font.se_figtree_semibold, FontWeight.SemiBold),
        Font(R.font.se_figtree_bold, FontWeight.Bold),
        Font(R.font.se_figtree_extrabold, FontWeight.ExtraBold),
        Font(R.font.se_figtree_black, FontWeight.Black),
    )

private val DefaultTypography = Typography()
private const val TypographyScale = 0.875f

val SETypography =
    Typography(
        displayLarge =
            DefaultTypography.displayLarge.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 57.sp * TypographyScale,
                lineHeight = DefaultTypography.displayLarge.lineHeight * TypographyScale,
            ),
        displayMedium =
            DefaultTypography.displayMedium.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 45.sp * TypographyScale,
                lineHeight = DefaultTypography.displayMedium.lineHeight * TypographyScale,
            ),
        displaySmall =
            DefaultTypography.displaySmall.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 36.sp * TypographyScale,
                lineHeight = DefaultTypography.displaySmall.lineHeight * TypographyScale,
            ),
        headlineLarge =
            DefaultTypography.headlineLarge.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 32.sp * TypographyScale,
                lineHeight = DefaultTypography.headlineLarge.lineHeight * TypographyScale,
                fontWeight = FontWeight.ExtraBold,
            ),
        headlineMedium =
            DefaultTypography.headlineMedium.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 28.sp * TypographyScale,
                fontWeight = FontWeight.Bold,
                lineHeight = DefaultTypography.headlineMedium.lineHeight * TypographyScale,
            ),
        headlineSmall =
            DefaultTypography.headlineSmall.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 24.sp * TypographyScale,
                lineHeight = DefaultTypography.headlineSmall.lineHeight * TypographyScale,
                fontWeight = FontWeight.Bold,
            ),
        titleLarge =
            DefaultTypography.titleLarge.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 22.sp * TypographyScale,
                fontWeight = FontWeight.Bold,
                lineHeight = DefaultTypography.titleLarge.lineHeight * TypographyScale,
            ),
        titleMedium =
            DefaultTypography.titleMedium.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 16.sp * TypographyScale,
                fontWeight = FontWeight.Medium,
                lineHeight = DefaultTypography.titleMedium.lineHeight * TypographyScale,
            ),
        titleSmall =
            DefaultTypography.titleSmall.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 14.sp * TypographyScale,
                lineHeight = DefaultTypography.titleSmall.lineHeight * TypographyScale,
            ),
        bodyLarge =
            DefaultTypography.bodyLarge.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 16.sp * TypographyScale,
                lineHeight = DefaultTypography.bodyLarge.lineHeight * TypographyScale,
            ),
        bodyMedium =
            DefaultTypography.bodyMedium.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 14.sp * TypographyScale,
                lineHeight = DefaultTypography.bodyMedium.lineHeight * TypographyScale,
            ),
        bodySmall =
            DefaultTypography.bodySmall.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 12.sp * TypographyScale,
                lineHeight = DefaultTypography.bodySmall.lineHeight * TypographyScale,
            ),
        labelLarge =
            DefaultTypography.labelLarge.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 14.sp * TypographyScale,
                lineHeight = DefaultTypography.labelLarge.lineHeight * TypographyScale,
                fontWeight = FontWeight.Bold,
            ),
        labelMedium =
            DefaultTypography.labelMedium.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 12.sp * TypographyScale,
                lineHeight = DefaultTypography.labelMedium.lineHeight * TypographyScale,
            ),
        labelSmall =
            DefaultTypography.labelSmall.copy(
                fontFamily = FigtreeFontFamily,
                fontSize = 11.sp * TypographyScale,
                lineHeight = DefaultTypography.labelSmall.lineHeight * TypographyScale,
            ),
    )
