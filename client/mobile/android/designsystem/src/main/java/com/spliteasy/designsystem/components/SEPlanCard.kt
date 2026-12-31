package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.theme.SETheme

/** Presentation only: the host owns plan availability, billing and offer wording. */
@Composable
fun SEPlanCard(
    title: String,
    benefits: List<String>,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    offer: String? = null,
    enabled: Boolean = true,
    illustration: (@Composable () -> Unit)? = null,
) {
    SECard(
        modifier,
        header = {
            offer?.let {
                SEText(
                    it,
                    Modifier.fillMaxWidth()
                        .background(SETheme.colors.secondaryContainer)
                        .padding(SETheme.spacing.large),
                    color = SETheme.colors.onSecondaryContainer,
                    style = SETheme.typography.labelLarge,
                )
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large)) {
            Row(horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.medium)) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large),
                ) {
                    SEText(title, style = SETheme.typography.titleLarge)
                    benefits.forEach { benefit ->
                        Row(horizontalArrangement = Arrangement.spacedBy(SETheme.spacing.small)) {
                            SEText(
                                stringResource(R.string.se_plan_check),
                                Modifier.clearAndSetSemantics {},
                                color = SETheme.colors.secondary,
                                style = SETheme.typography.titleMedium,
                            )
                            SEText(benefit, Modifier.weight(1f))
                        }
                    }
                }
                illustration?.invoke()
            }
            SEButton(
                actionLabel,
                onAction,
                Modifier.fillMaxWidth(),
                enabled = enabled,
                style = SEButtonStyle.Secondary,
                color = SEButtonColor.Secondary,
            )
        }
    }
}
