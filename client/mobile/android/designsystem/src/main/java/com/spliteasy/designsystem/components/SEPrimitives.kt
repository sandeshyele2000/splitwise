package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SEOpacity
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun SEIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(painter, contentDescription, modifier.size(SEDimensions.icon), tint)
}

@Composable
fun SEIconButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    elevated: Boolean = true,
) {
    val feedback = rememberSEHapticFeedback()
    SEPressable(
        onClick = {
            if (enabled) {
                feedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onClick()
            }
        },
        enabled = enabled,
        face = SETheme.colors.surfaceContainerLowest,
        edge = SETheme.colors.outlineVariant,
        border = SETheme.colors.outlineVariant,
        shape = SETheme.shapes.small,
        depth = if (elevated) SEDimensions.cardDepth else SESpacing.none,
        modifier = modifier.defaultMinSize(
            minWidth = SEDimensions.touchTarget,
            minHeight = SEDimensions.touchTarget,
        ),
    ) {
        SEIcon(
            painter,
            contentDescription,
            tint = if (enabled) SETheme.colors.onSurface
                else SETheme.colors.onSurface.copy(alpha = SEOpacity.disabledContent),
        )
    }
}

@Composable
fun SEDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, color = SETheme.colors.outlineVariant)
}

@Composable
fun SEProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = SETheme.colors.primary,
    progress: (() -> Float)? = null,
) {
    val size = modifier.size(SEDimensions.progress)
    val strokeWidth = SEDimensions.progressStroke
    val trackColor = color.copy(alpha = SETheme.appearance.progressTrackAlpha)
    if (progress == null) {
        CircularProgressIndicator(
            modifier = size,
            color = color,
            strokeWidth = strokeWidth,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round,
        )
    } else {
        CircularProgressIndicator(
            progress = progress,
            modifier = size,
            color = color,
            strokeWidth = strokeWidth,
            trackColor = trackColor,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
fun SEScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
        snackbarHost = snackbarHost,
        containerColor = SETheme.colors.background,
        contentColor = SETheme.colors.onBackground,
        content = content,
    )
}
