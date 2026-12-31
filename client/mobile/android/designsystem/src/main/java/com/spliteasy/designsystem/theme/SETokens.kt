package com.spliteasy.designsystem.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class SESpacingTokens(
    val none: Dp = 0.dp,
    val extraSmall: Dp = 4.dp,
    val small: Dp = 8.dp,
    val medium: Dp = 12.dp,
    val large: Dp = 16.dp,
    val extraLarge: Dp = 24.dp,
    val huge: Dp = 32.dp,
    val screenPadding: Dp = medium,
    val sectionGap: Dp = extraLarge,
    val itemGap: Dp = medium,
) {
    init {
        require(
            listOf(
                    none,
                    extraSmall,
                    small,
                    medium,
                    large,
                    extraLarge,
                    huge,
                    screenPadding,
                    sectionGap,
                    itemGap,
                )
                .all { it >= 0.dp }
        ) {
            "Dimensions must be non-negative"
        }
    }
}

@Immutable
data class SEDimensionTokens(
    val touchTarget: Dp = 48.dp,
    val buttonHeight: Dp = 52.dp,
    val buttonDepth: Dp = 6.dp,
    val cardDepth: Dp = 2.dp,
    val border: Dp = 2.dp,
    val focusBorder: Dp = 2.dp,
    val icon: Dp = 24.dp,
    val checkbox: Dp = 26.dp,
    val checkStroke: Dp = 3.dp,
    val progress: Dp = 24.dp,
    val buttonProgress: Dp = 18.dp,
    val progressStroke: Dp = 2.dp,
    val topBarHeight: Dp = 64.dp,
    val sheetHandleWidth: Dp = 36.dp,
    val sheetHandleHeight: Dp = 4.dp,
    val switchThumb: Dp = 22.dp,
    val switchThumbDepth: Dp = 2.dp,
    val switchInset: Dp = 4.dp,
    val switchTravel: Dp = 20.dp,
    val tooltipMaxWidth: Dp = 320.dp,
    val tooltipMaxHeight: Dp = 320.dp,
    val illustrationCompact: Dp = 88.dp,
    val illustration: Dp = 144.dp,
    val illustrationHero: Dp = 216.dp,
    val fab: Dp = 56.dp,
    val floatingActionsInset: Dp = 144.dp,
    val calendarSelection: Dp = 36.dp,
    val avatarPreview: Dp = 216.dp,
    val avatarPreviewMinimum: Dp = 80.dp,
    val avatarOption: Dp = 104.dp,
    val avatarThumbnail: Dp = 72.dp,
    val colorPickerMaxHeight: Dp = 440.dp,
    val colorSpectrumHeight: Dp = 12.dp,
    val iconTabWidth: Dp = 64.dp,
    val avatarSwatch: Dp = 28.dp,
    val profileSheetMaxHeight: Dp = 480.dp,
    val qrCode: Dp = 200.dp,
    val memberAvatar: Dp = 56.dp,
    val avatarGroup: Dp = 40.dp,
    val memberTrailingMaxWidth: Dp = 144.dp,
    val iconButtonSmall: Dp = 36.dp,
    val iconSmall: Dp = 20.dp,
    val groupCoverHeight: Dp = 96.dp,
    val groupCoverCompact: Dp = 56.dp,
    val groupCardMinimumWidth: Dp = 160.dp,
    val expensePhotoPreview: Dp = 144.dp,
    val expensePhotoCardWidth: Dp = 200.dp,
    val avatarLarge: Dp = 80.dp,
    val chartDiameter: Dp = 200.dp,
    val chartBarHeight: Dp = 12.dp,
    val chartTrendHeight: Dp = 160.dp,
    val chartPointRadius: Dp = 3.dp,
    val chartSwatch: Dp = 12.dp,
    val buttonRim: Dp = 2.dp,
    val navigationIcon: Dp = 26.dp,
    val navigationItem: Dp = 56.dp,
    val avatarGroupBorder: Dp = 2.dp,
    val friendCardWidth: Dp = 144.dp,
    val settlementAvatar: Dp = 64.dp,
    val settlementArrowWidth: Dp = 40.dp,
) {
    init {
        require(
            listOf(
                    touchTarget,
                    buttonHeight,
                    buttonDepth,
                    buttonRim,
                    navigationIcon,
                    navigationItem,
                    avatarGroupBorder,
                    friendCardWidth,
                    settlementAvatar,
                    settlementArrowWidth,
                    cardDepth,
                    border,
                    focusBorder,
                    icon,
                    checkbox,
                    checkStroke,
                    progress,
                    buttonProgress,
                    progressStroke,
                    topBarHeight,
                    sheetHandleWidth,
                    sheetHandleHeight,
                    switchThumb,
                    switchThumbDepth,
                    switchInset,
                    switchTravel,
                    tooltipMaxWidth,
                    tooltipMaxHeight,
                    illustrationCompact,
                    illustration,
                    illustrationHero,
                    fab,
                    floatingActionsInset,
                    calendarSelection,
                    avatarPreview,
                    avatarPreviewMinimum,
                    avatarOption,
                    avatarThumbnail,
                    colorPickerMaxHeight,
                    colorSpectrumHeight,
                    iconTabWidth,
                    avatarSwatch,
                    profileSheetMaxHeight,
                    expensePhotoPreview,
                    expensePhotoCardWidth,
                    avatarLarge,
                    chartDiameter,
                    chartBarHeight,
                    chartTrendHeight,
                    chartPointRadius,
                    chartSwatch,
                )
                .all { it >= 0.dp }
        ) {
            "Dimensions must be non-negative"
        }
        require(
            iconTabWidth >= touchTarget &&
                avatarSwatch > 0.dp &&
                avatarSwatch <= touchTarget &&
                profileSheetMaxHeight >= touchTarget
        )
        require(qrCode >= touchTarget)
        require(avatarGroup > 0.dp)
        require(
            memberAvatar > 0.dp &&
                groupCoverHeight > 0.dp &&
                groupCoverCompact > 0.dp &&
                groupCardMinimumWidth > 0.dp
        )
        require(colorPickerMaxHeight >= touchTarget)
        require(
            avatarPreview >= avatarPreviewMinimum &&
                avatarPreviewMinimum > 0.dp &&
                avatarOption >= touchTarget &&
                avatarThumbnail > 0.dp
        )
        require(calendarSelection > 0.dp && calendarSelection <= touchTarget) {
            "Keep the calendar highlight within its touch target"
        }
        require(touchTarget >= 48.dp && buttonHeight >= touchTarget) {
            "Keep interactive targets at least 48 dp"
        }
    }
}

@Immutable
data class SEMotionTokens(
    val minimumPressMillis: Long = 80L,
    val releaseMillis: Int = 120,
    val selectionMillis: Int = 120,
    val easing: Easing = FastOutSlowInEasing,
    val buttonShineMillis: Int = 650,
    val navigationSlideMillis: Int = 260,
    val calendarSelectionMillis: Int = 220,
    val bottomBarSelectionMillis: Int = 220,
) {
    init {
        require(
            minimumPressMillis >= 0 &&
                releaseMillis >= 0 &&
                selectionMillis >= 0 &&
                buttonShineMillis >= 0 &&
                navigationSlideMillis >= 0 &&
                calendarSelectionMillis >= 0 &&
                bottomBarSelectionMillis >= 0
        )
    }
}

@Immutable
data class SEAppearanceTokens(
    val disabledContent: Float = 0.45f,
    val edgeBlend: Float = 0.24f,
    val progressTrackAlpha: Float = 0.18f,
    val buttonShineAlpha: Float = 0.26f,
    val avatarPreviewHeightFraction: Float = 0.44f,
    val avatarProfileHeightFraction: Float = 0.38f,
    val avatarStageScale: Float = 0.85f,
    val avatarHeadZoom: Float = 1.7f,
    val avatarCornerPercent: Int = 12,
    val avatarSlimBodyWidth: Float = 0.78f,
    val avatarBroadBodyWidth: Float = 1.22f,
    val textAreaMinLines: Int = 4,
    val textAreaMaxLines: Int = 8,
    val photoPreviewAspectRatio: Float = 4f / 3f,
    val chartShineAlpha: Float = 0.22f,
    val chartShineFraction: Float = 0.3f,
    val chartShineInsetFraction: Float = 0.2f,
) {
    init {
        require(chartShineInsetFraction + chartShineFraction <= 1f)
        require(photoPreviewAspectRatio.isFinite() && photoPreviewAspectRatio > 0f)
        require(textAreaMinLines > 0 && textAreaMaxLines >= textAreaMinLines)
        require(
            avatarSlimBodyWidth > 0f &&
                avatarSlimBodyWidth < 1f &&
                avatarBroadBodyWidth > 1f &&
                avatarBroadBodyWidth <= 1.5f
        )
        require(avatarCornerPercent in 0..50)
        require(avatarStageScale in 0.1f..1f)
        require(avatarHeadZoom in 1f..2f)
        require(avatarProfileHeightFraction in 0.1f..0.5f)
        require(avatarPreviewHeightFraction in 0.1f..0.5f)
        require(
            disabledContent in 0f..1f &&
                edgeBlend in 0f..1f &&
                progressTrackAlpha in 0f..1f &&
                buttonShineAlpha in 0f..1f &&
                chartShineAlpha in 0f..1f &&
                chartShineFraction in 0f..1f &&
                chartShineInsetFraction in 0f..1f
        )
    }
}

internal val LocalSpacing = staticCompositionLocalOf { SESpacingTokens() }
internal val LocalDimensions = staticCompositionLocalOf { SEDimensionTokens() }
internal val LocalMotion = staticCompositionLocalOf { SEMotionTokens() }
internal val LocalAppearance = staticCompositionLocalOf { SEAppearanceTokens() }

// Keep existing call sites source-compatible while resolving tokens from the active theme.
val SESpacing: SESpacingTokens
    @Composable get() = LocalSpacing.current
val SEDimensions: SEDimensionTokens
    @Composable get() = LocalDimensions.current
val SEMotion: SEMotionTokens
    @Composable get() = LocalMotion.current
internal val SEOpacity: SEAppearanceTokens
    @Composable get() = LocalAppearance.current

val SEShapes =
    Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )
