package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.rememberSEHapticFeedback
import com.spliteasy.designsystem.theme.SEDimensions
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun <T> SESelect(
    label: String,
    options: List<T>,
    selected: T,
    onSelected: (T) -> Unit,
    optionLabel: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingContent: (@Composable (T) -> Unit)? = null,
) {
    var expanded by remember(enabled) { mutableStateOf(false) }
    val feedback = rememberSEHapticFeedback()
    val currentOnSelected by rememberUpdatedState(onSelected)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(SESpacing.extraSmall)) {
        SEText(label)
        val colors = SETheme.colors
        SEPressable(
            onClick = {
                feedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                expanded = true
            },
            enabled = enabled,
            face = colors.surfaceContainerLowest,
            edge = colors.outlineVariant,
            border = colors.outlineVariant,
            shape = SETheme.shapes.medium,
            depth = SESpacing.none,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        ) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .heightIn(min = SEDimensions.buttonHeight)
                        .padding(horizontal = SESpacing.large, vertical = SESpacing.medium),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SESpacing.medium),
            ) {
                val color =
                    if (enabled) colors.onSurface
                    else colors.onSurface.copy(SETheme.appearance.disabledContent)
                leadingContent?.invoke(selected)
                SEText(optionLabel(selected), modifier = Modifier.weight(1f), color = color)
                SEIcon(painterResource(R.drawable.se_ic_expand), null, tint = color)
            }
        }
    }
    if (expanded) {
        var commitSelection by remember { mutableStateOf<(() -> Unit)?>(null) }
        SEBottomSheet(
            title = label,
            onDismissRequest = {
                val commit = commitSelection
                commitSelection = null
                expanded = false
                commit?.invoke()
            },
        ) { dismiss ->
            var closing by remember { mutableStateOf(false) }
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(SESpacing.extraSmall),
            ) {
                items(options) { option ->
                    val isSelected = option == selected
                    val shape = SETheme.shapes.small
                    Row(
                        modifier =
                            Modifier.fillMaxWidth()
                                .heightIn(min = SEDimensions.touchTarget)
                                .clip(shape)
                                .background(
                                    if (isSelected) SETheme.colors.secondaryContainer
                                    else SETheme.colors.surfaceContainerLow
                                )
                                .selectable(
                                    selected = isSelected,
                                    enabled = !closing,
                                    role = Role.RadioButton,
                                    onClick = {
                                        if (!closing) {
                                            closing = true
                                            if (!isSelected) {
                                                feedback.performHapticFeedback(
                                                    HapticFeedbackType.SegmentTick
                                                )
                                                commitSelection = { currentOnSelected(option) }
                                            }
                                            dismiss()
                                        }
                                    },
                                )
                                .padding(horizontal = SESpacing.large, vertical = SESpacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
                    ) {
                        leadingContent?.invoke(option)
                        SEText(
                            optionLabel(option),
                            color =
                                if (isSelected) SETheme.colors.onSecondaryContainer
                                else SETheme.colors.onSurface,
                        )
                    }
                }
            }
        }
    }
}
