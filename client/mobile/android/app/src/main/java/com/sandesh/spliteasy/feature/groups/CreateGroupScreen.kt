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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.feature.ledger.userLabel
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECheckbox
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SESelect
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarFraming
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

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

    SEScreen(
        title = stringResource(R.string.create_group),
        modifier = modifier,
        onBack = if (enabled) onCancel else null,
    ) {
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(SESpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
        ) {
            SEText(
                text = stringResource(R.string.create_group_description),
                style = SETheme.typography.bodyLarge,
                color = SETheme.colors.onSurfaceVariant,
            )

            SETextField(
                value = state.name,
                onValueChange = onNameChange,
                labelText = stringResource(R.string.group_name),
                singleLine = true,
                placeholder = { SEText(stringResource(R.string.group_name_placeholder)) },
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
                        { SEText(stringResource(R.string.group_name_error)) }
                    } else null,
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

            SEText(
                stringResource(R.string.friends_select_optional),
                style = SETheme.typography.titleSmall,
            )
            if (state.selectedFriends.isNotEmpty())
                SEText(
                    stringResource(R.string.friends_selected_count, state.selectedFriends.size),
                    style = SETheme.typography.bodySmall,
                    color = SETheme.colors.secondary,
                )
            if (state.friendsLoading)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SEProgressIndicator()
                }
            if (state.friendsFailed)
                SEButton(
                    stringResource(R.string.invite_retry),
                    onLoadFriends,
                    enabled = !state.friendsLoading,
                    style = SEButtonStyle.Text,
                )
            if (state.friends.isEmpty() && !state.friendsLoading && !state.friendsFailed)
                SEText(
                    stringResource(R.string.friends_empty),
                    style = SETheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            state.friends.forEach { friend ->
                SECheckbox(
                    checked = friend.id in state.selectedFriends,
                    onCheckedChange = { onFriendToggle(friend.id) },
                    label = userLabel(friend.id, friend.name),
                    enabled =
                        enabled &&
                            (friend.id in state.selectedFriends || state.selectedFriends.size < 99),
                    leadingContent = {
                        SEAvatar(
                            friend.avatar?.toConfig() ?: SEAvatarConfig(),
                            Modifier.size(SETheme.dimensions.memberAvatar),
                            null,
                            shape = RectangleShape,
                            framing = SEAvatarFraming.Full,
                            showBackground = false,
                        )
                    },
                )
            }
            if (state.moreFriends)
                SEButton(
                    stringResource(R.string.friends_more),
                    onMoreFriends,
                    enabled = !state.friendsLoading,
                    style = SEButtonStyle.Text,
                )

            if (state.hasError) {
                SEText(
                    text = stringResource(R.string.create_group_failed),
                    color = SETheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }

            SEButton(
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

            SEButton(
                text =
                    stringResource(
                        if (state.hasError) R.string.back_to_groups else R.string.cancel
                    ),
                onClick = onCancel,
                enabled = enabled,
                style = SEButtonStyle.Text,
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
