package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SEOpacity
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

/** Text has no raised edge; the other variants share the same tactile press behavior. */
enum class SEButtonStyle {
    Primary,
    Secondary,
    Danger,
    Text,
}

enum class SEButtonColor {
    Primary,
    Secondary,
    Tertiary,
    Danger,
    Neutral,
}

/**
 * Filled actions default to blue; routine actions to neutral. Green is an explicit pre-login
 * choice.
 */
@Composable
fun SEButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    style: SEButtonStyle = SEButtonStyle.Primary,
    hapticFeedback: HapticFeedbackType? = HapticFeedbackType.VirtualKey,
    elevated: Boolean = true,
    shine: Boolean = false,
    color: SEButtonColor =
        if (style == SEButtonStyle.Primary) SEButtonColor.Secondary else SEButtonColor.Neutral,
    contentPadding: PaddingValues =
        PaddingValues(horizontal = SESpacing.extraLarge, vertical = SESpacing.medium),
) {
    val locale = LocalConfiguration.current.locales[0]
    val displayText = if (style == SEButtonStyle.Primary) text.uppercase(locale) else text
    val colors = SETheme.colors
    val (accentFill, onAccentFill) =
        when (color) {
            SEButtonColor.Primary -> colors.primary to colors.onPrimary
            SEButtonColor.Secondary -> colors.secondary to colors.onSecondary
            SEButtonColor.Tertiary -> colors.tertiaryContainer to colors.onTertiaryContainer
            SEButtonColor.Danger -> colors.error to colors.onError
            SEButtonColor.Neutral -> colors.surfaceContainerHigh to colors.onSurface
        }
    val accentText =
        when (color) {
            SEButtonColor.Primary,
            SEButtonColor.Neutral -> colors.onSurface
            SEButtonColor.Secondary -> colors.secondary
            SEButtonColor.Tertiary -> colors.tertiary
            SEButtonColor.Danger -> colors.error
        }
    val feedback = rememberSEHapticFeedback()
    val active = enabled && !loading
    val isText = style == SEButtonStyle.Text
    val fill =
        when {
            !active && !isText -> colors.surfaceContainerHighest
            isText -> Color.Transparent
            style == SEButtonStyle.Primary -> accentFill
            style == SEButtonStyle.Danger -> colors.error
            else -> colors.surfaceContainerLowest
        }
    val contentColor =
        when {
            !active -> colors.onSurface.copy(alpha = SEOpacity.disabledContent)
            style == SEButtonStyle.Primary -> onAccentFill
            style == SEButtonStyle.Danger -> colors.onError
            else -> accentText
        }
    val border =
        when {
            isText -> Color.Transparent
            style == SEButtonStyle.Secondary && active ->
                if (color == SEButtonColor.Primary || color == SEButtonColor.Neutral)
                    colors.outlineVariant
                else accentText
            else -> fill
        }
    val edge =
        when {
            isText -> Color.Transparent
            !active -> colors.outlineVariant
            style == SEButtonStyle.Secondary -> border
            else -> lerp(fill, Color.Black, SEOpacity.edgeBlend)
        }
    val loadingLabel = stringResource(R.string.se_loading)

    SEPressable(
        onClick = {
            if (active) {
                hapticFeedback?.let(feedback::performHapticFeedback)
                onClick()
            }
        },
        enabled = active,
        face = fill,
        edge = edge,
        border = border,
        shape = SETheme.shapes.medium,
        shine = shine && !isText,
        depth = if (isText || !elevated) SESpacing.none else SEDimensions.buttonDepth,
        modifier =
            modifier.semantics {
                if (loading) {
                    stateDescription = loadingLabel
                    progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                }
            },
    ) {
        Row(
            modifier =
                Modifier.defaultMinSize(minHeight = SEDimensions.buttonHeight)
                    .padding(contentPadding),
            horizontalArrangement =
                Arrangement.spacedBy(SESpacing.small, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (loading) {
                SEProgressIndicator(
                    modifier = Modifier.size(SEDimensions.buttonProgress),
                    color = contentColor,
                )
            }
            SEText(text = displayText, color = contentColor, style = SETheme.typography.labelLarge)
        }
    }
}
