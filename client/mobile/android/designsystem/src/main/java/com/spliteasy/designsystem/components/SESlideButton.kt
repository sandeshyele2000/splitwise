package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SETheme
import kotlin.math.roundToInt

/** Physical left-to-right confirmation. Recreate with key(...) to allow another confirmation. */
@Composable
fun SESlideButton(
    label: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val currentConfirm by rememberUpdatedState(onConfirm)
    val feedback = rememberSEHapticFeedback()
    val inset = SETheme.spacing.extraSmall
    val thumb = SETheme.dimensions.touchTarget
    val density = LocalDensity.current
    val insetPx = with(density) { inset.toPx() }
    val thumbPx = with(density) { thumb.toPx() }
    var width by remember { mutableIntStateOf(0) }
    var offset by remember(enabled, width) { mutableFloatStateOf(0f) }
    var confirmed by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val active = enabled && !confirmed
    val travel = (width - thumbPx - insetPx * 2).coerceAtLeast(0f)
    fun confirm() {
        if (enabled && !confirmed) {
            confirmed = true
            feedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
            currentConfirm()
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .onSizeChanged { width = it.width }
            .clip(SETheme.shapes.large)
            .background(SETheme.colors.secondaryContainer)
            .border(
                SETheme.dimensions.border,
                if (focused) SETheme.colors.secondary else SETheme.colors.outlineVariant,
                SETheme.shapes.large,
            )
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent {
                if (active && (it.key == Key.Enter || it.key == Key.Spacebar)) {
                    if (it.type == KeyEventType.KeyUp) confirm()
                    true
                } else false
            }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = label
                if (!active) disabled()
                else
                    onClick(label) {
                        confirm()
                        true
                    }
            }
            .focusable(active)
    ) {
        SEText(
            label,
            modifier =
                Modifier.fillMaxWidth()
                    .defaultMinSize(minHeight = thumb + inset * 2)
                    .padding(horizontal = thumb + inset, vertical = SETheme.spacing.large)
                    .clearAndSetSemantics {},
            color =
                if (active) SETheme.colors.onSecondaryContainer
                else SETheme.colors.onSurfaceVariant,
            style = SETheme.typography.labelLarge,
            textAlign = TextAlign.Center,
        )
        Box(
            Modifier.align(Alignment.Center)
                // Absolute alignment keeps the requested physical LTR gesture in RTL locales.
                .absoluteOffset {
                    val start = if (confirmed) travel else offset.coerceIn(0f, travel)
                    IntOffset((insetPx + start - (width - thumbPx) / 2).roundToInt(), 0)
                }
                .size(thumb)
                .clip(SETheme.shapes.large)
                .background(if (active) SETheme.colors.secondary else SETheme.colors.outlineVariant)
                .pointerInput(active, travel) {
                    if (active && travel > 0f) {
                        detectHorizontalDragGestures(
                            onDragCancel = { offset = 0f },
                            onDragEnd = {
                                if (offset >= travel * SlideCompletionFraction) confirm()
                                else offset = 0f
                            },
                            onHorizontalDrag = { change, delta ->
                                change.consume()
                                offset = (offset + delta).coerceIn(0f, travel)
                            },
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            SEIcon(
                painterResource(R.drawable.se_ic_slide_arrow),
                null,
                tint = SETheme.colors.onSecondary,
            )
        }
    }
}

private const val SlideCompletionFraction = 0.95f
