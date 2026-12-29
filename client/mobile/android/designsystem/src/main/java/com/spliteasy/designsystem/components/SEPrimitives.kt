package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Scaffold
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.Dp
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SEOpacity
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun SEIcon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = SEDimensions.icon,
) {
    Icon(painter, contentDescription, modifier.size(size), tint)
}

/** Size controls the visible face; the interactive area stays at least 48 dp. */
@Composable
fun SEIconButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    elevated: Boolean = true,
    size: Dp = SEDimensions.touchTarget,
    iconSize: Dp = SEDimensions.icon,
    outlined: Boolean = true,
    containerColor: Color =
        if (outlined || elevated) SETheme.colors.surfaceContainerLowest else Color.Transparent,
    contentColor: Color = SETheme.colors.onSurface,
    edgeColor: Color = SETheme.colors.outlineVariant,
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
        face = containerColor,
        edge = edgeColor,
        border = if (outlined) SETheme.colors.outlineVariant else Color.Transparent,
        shape = SETheme.shapes.small,
        depth = if (elevated) SEDimensions.cardDepth else SESpacing.none,
        modifier = modifier.minimumInteractiveComponentSize().size(size),
    ) {
        SEIcon(
            painter,
            contentDescription,
            size = iconSize,
            tint =
                if (enabled) contentColor else contentColor.copy(alpha = SEOpacity.disabledContent),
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
