package com.sandesh.spliteasy.feature.groups

import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEDivider
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.GroupDTO

@Composable
fun GroupsScreen(
    state: GroupsUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(SESpacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(
            SESpacing.itemGap,
        ),
    ) {
        item {
            SEText(
                text = stringResource(R.string.groups_title),
                style = SETheme.typography.headlineLarge,
            )
        }

        if (state.isLoading) {
            item {
                SEProgressIndicator()
            }
        }

        if (state.hasError) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(
                        SESpacing.itemGap,
                    ),
                ) {
                    SEText(
                        text = stringResource(
                            R.string.groups_load_failed,
                        ),
                        color = SETheme.colors.error,
                    )

                    SEButton(
                        text = stringResource(R.string.retry),
                        onClick = onRetry,
                        enabled = !state.isLoading,
                    )
                }
            }
        }

        if (
            !state.isLoading &&
            !state.hasError &&
            state.groups.isEmpty()
        ) {
            item {
                SEText(stringResource(R.string.groups_empty))
            }
        }

        items(
            items = state.groups,
            key = { group -> group.id },
        ) { group ->
            GroupRow(group = group)
        }

    }
}

@Composable
private fun GroupRow(
    group: GroupDTO,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(
            SESpacing.small,
        ),
    ) {
        SEText(
            text = group.name,
            style = SETheme.typography.titleMedium,
        )

        SEText(
            text = group.currency,
            style = SETheme.typography.bodyMedium,
            color = SETheme.colors.onSurfaceVariant,
        )

        SEDivider()
    }
}
