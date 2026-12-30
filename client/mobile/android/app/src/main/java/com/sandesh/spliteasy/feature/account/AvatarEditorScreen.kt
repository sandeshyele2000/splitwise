package com.sandesh.spliteasy.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.spliteasy.designsystem.R as DSR
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.components.avatar.SEAvatarBuilder
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun AvatarEditorScreen(
    user: UserDTO,
    state: AvatarEditorState,
    onSave: (SEAvatarConfig, Long) -> Unit,
    onBack: () -> Unit,
) {
    var draft by
        rememberSaveable(user.id, stateSaver = SEAvatarConfig.Saver) {
            mutableStateOf(user.avatar?.toConfig() ?: SEAvatarConfig())
        }
    val version = rememberSaveable(user.id) { user.avatarVersion }
    val supported = user.avatar?.supported != false
    BackHandler(enabled = state.saving) {}
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    SEScreen(
        title = stringResource(R.string.avatar_title),
        topBar = {
            SETopBar(
                left = {
                    SEIconButton(
                        painterResource(DSR.drawable.se_ic_close),
                        stringResource(R.string.avatar_close),
                        onBack,
                        enabled = !state.saving,
                        elevated = false,
                        outlined = false,
                    )
                },
                center = {
                    SEText(
                        stringResource(R.string.avatar_title),
                        style = SETheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                },
                right = {
                    SEButton(
                        stringResource(R.string.avatar_done),
                        { onSave(draft, version) },
                        style = SEButtonStyle.Text,
                        color = SEButtonColor.Secondary,
                        elevated = false,
                        loading = state.saving,
                        enabled = supported && !state.conflict && !state.saved,
                        contentPadding = PaddingValues(SETheme.spacing.small),
                    )
                },
            )
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (state.failed || state.conflict || !supported) {
                SEText(
                    stringResource(
                        when {
                            !supported -> R.string.avatar_update_required
                            state.conflict -> R.string.avatar_conflict
                            else -> R.string.avatar_save_failed
                        }
                    ),
                    modifier = Modifier.padding(SETheme.spacing.large).fillMaxWidth(),
                    color = SETheme.colors.error,
                    style = SETheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
            SEAvatarBuilder(
                draft,
                { draft = it },
                Modifier.weight(1f),
                enabled = !state.saving && !state.conflict && supported,
            )
        }
    }
}
