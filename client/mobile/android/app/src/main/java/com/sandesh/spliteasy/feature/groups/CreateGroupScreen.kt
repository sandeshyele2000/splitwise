package com.sandesh.spliteasy.feature.groups

import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SESelect
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R

@Composable
fun CreateGroupScreen(
    state: CreateGroupUiState,
    onNameChange: (String) -> Unit,
    onCurrencyChange: (GroupCurrency) -> Unit,
    onCreate: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = !state.isSaving && state.createdGroupId == null

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(SESpacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(
            SESpacing.itemGap,
        ),
    ) {
        SEText(
            text = stringResource(R.string.create_group),
            style = SETheme.typography.headlineLarge,
        )

        SETextField(
            value = state.name,
            onValueChange = onNameChange,
            label = { SEText(stringResource(R.string.group_name)) },
            singleLine = true,
            enabled = enabled,
            isError = state.nameError,
            supportingText = {
                if (state.nameError) {
                    SEText(stringResource(R.string.group_name_error))
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        CurrencySelector(
            currency = state.currency,
            onCurrencyChange = onCurrencyChange,
            enabled = enabled,
        )

        SEText(
            text = stringResource(R.string.group_currency_hint),
            style = SETheme.typography.bodySmall,
            color = SETheme.colors.onSurfaceVariant,
        )

        if (state.hasError) {
            SEText(
                text = stringResource(R.string.create_group_failed),
                color = SETheme.colors.error,
            )
        }

        SEButton(
            text = stringResource(
                if (state.isSaving) {
                    R.string.creating_group
                } else {
                    R.string.create_group
                },
            ),
            onClick = onCreate,
            loading = state.isSaving,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )

        SEButton(
            text = stringResource(R.string.cancel),
            onClick = onCancel,
            enabled = !state.isSaving,
            style = SEButtonStyle.Text,
        )
    }

}

@Composable
private fun CurrencySelector(
    currency: GroupCurrency,
    onCurrencyChange: (GroupCurrency) -> Unit,
    enabled: Boolean,
) {
    SESelect(
        label = stringResource(R.string.group_currency_label),
        options = GroupCurrency.entries,
        selected = currency,
        onSelected = onCurrencyChange,
        optionLabel = { it.name },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}
