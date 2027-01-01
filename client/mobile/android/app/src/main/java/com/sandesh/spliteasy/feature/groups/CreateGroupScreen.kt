package com.sandesh.spliteasy.feature.groups

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.feature.ledger.userLabel
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitCheckbox
import io.github.sandeshyele2000.popkit.components.PopKitProgressIndicator
import io.github.sandeshyele2000.popkit.components.PopKitScreen
import io.github.sandeshyele2000.popkit.components.PopKitSelect
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.components.PopKitTextField
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatar
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarFraming
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
fun CreateGroupScreen(
    state: CreateGroupUiState,
    onNameChange: (String) -> Unit,
    onCurrencyChange: (GroupCurrency) -> Unit,
    onCreate: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onFriendToggle: (Long) -> Unit = {},
    onLoadFriends: () -> Unit = {},
    onMoreFriends: () -> Unit = {},
) {
    val enabled = !state.isSaving && state.createdGroup == null
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        onCreate()
    }
    BackHandler {
        if (enabled) onCancel()
    }

    PopKitScreen(
        title = stringResource(R.string.create_group),
        modifier = modifier,
        onBack = if (enabled) onCancel else null,
    ) {
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(PopKitSpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
        ) {
            PopKitText(
                text = stringResource(R.string.create_group_description),
                style = PopKitTheme.typography.bodyLarge,
                color = PopKitTheme.colors.onSurfaceVariant,
            )

            PopKitTextField(
                value = state.name,
                onValueChange = onNameChange,
                labelText = stringResource(R.string.group_name),
                singleLine = true,
                placeholder = { PopKitText(stringResource(R.string.group_name_placeholder)) },
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { if (enabled) submit() }),
                enabled = enabled,
                isError = state.nameError,
                supportingText =
                    if (state.nameError) {
                        { PopKitText(stringResource(R.string.group_name_error)) }
                    } else null,
                modifier = Modifier.fillMaxWidth(),
            )

            CurrencySelector(
                currency = state.currency,
                onCurrencyChange = onCurrencyChange,
                enabled = enabled,
            )

            PopKitText(
                text = stringResource(R.string.group_currency_hint),
                style = PopKitTheme.typography.bodySmall,
                color = PopKitTheme.colors.onSurfaceVariant,
            )

            PopKitText(
                stringResource(R.string.friends_select_optional),
                style = PopKitTheme.typography.titleSmall,
            )
            if (state.selectedFriends.isNotEmpty())
                PopKitText(
                    stringResource(R.string.friends_selected_count, state.selectedFriends.size),
                    style = PopKitTheme.typography.bodySmall,
                    color = PopKitTheme.colors.secondary,
                )
            if (state.friendsLoading)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PopKitProgressIndicator()
                }
            if (state.friendsFailed)
                PopKitButton(
                    stringResource(R.string.invite_retry),
                    onLoadFriends,
                    enabled = !state.friendsLoading,
                    style = PopKitButtonStyle.Text,
                )
            if (state.friends.isEmpty() && !state.friendsLoading && !state.friendsFailed)
                PopKitText(
                    stringResource(R.string.friends_empty),
                    style = PopKitTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            state.friends.forEach { friend ->
                PopKitCheckbox(
                    checked = friend.id in state.selectedFriends,
                    onCheckedChange = { onFriendToggle(friend.id) },
                    label = userLabel(friend.id, friend.name),
                    enabled =
                        enabled &&
                            (friend.id in state.selectedFriends || state.selectedFriends.size < 99),
                    leadingContent = {
                        PopKitAvatar(
                            friend.avatar?.toConfig() ?: PopKitAvatarConfig(),
                            Modifier.size(PopKitTheme.dimensions.memberAvatar),
                            null,
                            shape = CircleShape,
                            framing = PopKitAvatarFraming.Full,
                            showBackground = false,
                        )
                    },
                )
            }
            if (state.moreFriends)
                PopKitButton(
                    stringResource(R.string.friends_more),
                    onMoreFriends,
                    enabled = !state.friendsLoading,
                    style = PopKitButtonStyle.Text,
                )

            if (state.hasError) {
                PopKitText(
                    text = stringResource(R.string.create_group_failed),
                    color = PopKitTheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }

            PopKitButton(
                text =
                    stringResource(
                        if (state.isSaving) {
                            R.string.creating_group
                        } else {
                            R.string.create_group
                        }
                    ),
                onClick = submit,
                loading = state.isSaving,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )

            PopKitButton(
                text =
                    stringResource(
                        if (state.hasError) R.string.back_to_groups else R.string.cancel
                    ),
                onClick = onCancel,
                enabled = enabled,
                style = PopKitButtonStyle.Text,
                elevated = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CurrencySelector(
    currency: GroupCurrency,
    onCurrencyChange: (GroupCurrency) -> Unit,
    enabled: Boolean,
) {
    PopKitSelect(
        label = stringResource(R.string.group_currency_label),
        options = GroupCurrency.entries,
        selected = currency,
        onSelected = onCurrencyChange,
        optionLabel = { it.name },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
}
