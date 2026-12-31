package com.spliteasy.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SETheme

/** A controlled disclosure with one outline around its header and inset contents. */
@Composable
fun SEAccordion(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val status =
        stringResource(
            if (expanded) R.string.se_accordion_expanded else R.string.se_accordion_collapsed
        )
    val rotation by
        animateFloatAsState(
            if (expanded) 0f else 180f,
            tween(SETheme.motion.selectionMillis, easing = SETheme.motion.easing),
            label = "Accordion chevron",
        )
    SECard(
        modifier = modifier,
        shape = SETheme.shapes.medium,
        containerColor = SETheme.colors.surfaceContainerHighest,
        contentPadding =
            PaddingValues(if (expanded) SETheme.spacing.medium else SETheme.spacing.none),
        header = {
            SECard(
                Modifier.fillMaxWidth().heightIn(min = SETheme.dimensions.touchTarget).semantics {
                    stateDescription = status
                },
                onClick = { onExpandedChange(!expanded) },
                enabled = enabled,
                outlined = false,
                shape = SETheme.shapes.medium,
                containerColor = SETheme.colors.surfaceContainerHighest,
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leadingIcon?.invoke()
                    Column(Modifier.weight(1f)) {
                        SEText(title, style = SETheme.typography.titleMedium)
                        supportingText?.let {
                            SEText(
                                it,
                                style = SETheme.typography.bodySmall,
                                color = SETheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                    SEIcon(
                        painterResource(R.drawable.se_ic_calendar_chevron_up),
                        null,
                        modifier = Modifier.rotate(rotation),
                        tint = SETheme.colors.onSurfaceVariant,
                    )
                }
            }
        },
    ) {
        if (expanded) {
            SEDivider()
            content()
        }
    }
}
