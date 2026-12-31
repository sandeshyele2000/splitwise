package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun SECard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = SETheme.shapes.large,
    outlined: Boolean = true,
    containerColor: Color = SETheme.colors.surface,
    header: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(SESpacing.large),
    content: @Composable ColumnScope.() -> Unit,
) {
    val feedback = rememberSEHapticFeedback()
    val body: @Composable () -> Unit = {
        CompositionLocalProvider(LocalContentColor provides SETheme.colors.onSurface) {
            Column(Modifier.clip(shape)) {
                header?.invoke()
                Column(
                    modifier = Modifier.padding(contentPadding),
                    verticalArrangement = Arrangement.spacedBy(SESpacing.small),
                    content = content,
                )
            }
        }
    }
    if (onClick == null) {
        Column(
            modifier =
                modifier
                    .background(containerColor, shape)
                    .then(
                        if (outlined)
                            Modifier.border(
                                SETheme.dimensions.border,
                                SETheme.colors.outlineVariant,
                                shape,
                            )
                        else Modifier
                    )
        ) {
            body()
        }
    } else {
        SEPressable(
            onClick = {
                if (enabled) {
                    feedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onClick()
                }
            },
            enabled = enabled,
            face = if (enabled) containerColor else SETheme.colors.surfaceContainerHighest,
            edge = Color.Transparent,
            border = if (outlined) SETheme.colors.outlineVariant else Color.Transparent,
            shape = shape,
            depth = SESpacing.none,
            modifier = modifier,
            contentAlignment = Alignment.TopStart,
            content = body,
        )
    }
}
