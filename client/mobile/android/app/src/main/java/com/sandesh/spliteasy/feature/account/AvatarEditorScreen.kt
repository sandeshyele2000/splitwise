package com.sandesh.spliteasy.feature.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.UserDTO
import com.spliteasy.designsystem.components.SEAvatarBuilder
import com.spliteasy.designsystem.components.SEAvatarConfig
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun AvatarEditorScreen(
    user: UserDTO,
    state: AvatarEditorState,
    onSave: (SEAvatarConfig, Long) -> Unit,
    onBack: () -> Unit,
) {
    var draft by rememberSaveable(user.id, stateSaver = SEAvatarConfig.Saver) {
        mutableStateOf(user.avatar?.toConfig() ?: SEAvatarConfig())
    }
    val version = rememberSaveable(user.id) { user.avatarVersion }
    val supported = user.avatar?.supported != false
    BackHandler(enabled = state.saving) { /* Keep an in-flight save attached to its editor. */ }
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    SEScreen(
        title = stringResource(R.string.avatar_title),
        onBack = onBack.takeUnless { state.saving },
        bottomBar = {
            Column(Modifier.fillMaxWidth().padding(SETheme.spacing.large),
                verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small)) {
                if (state.failed || state.conflict || !supported) {
                    SEText(stringResource(when {
                        !supported -> R.string.avatar_update_required
                        state.conflict -> R.string.avatar_conflict
                        else -> R.string.avatar_save_failed
                    }), color = SETheme.colors.error, style = SETheme.typography.bodySmall)
                }
                SEButton(stringResource(R.string.avatar_save), { onSave(draft, version) },
                    modifier = Modifier.fillMaxWidth(), loading = state.saving,
                    enabled = supported && !state.conflict)
                SEButton(stringResource(R.string.avatar_cancel), onBack,
                    modifier = Modifier.fillMaxWidth(), enabled = !state.saving,
                    style = SEButtonStyle.Text, elevated = false)
            }
        },
    ) {
        SEAvatarBuilder(draft, { draft = it }, Modifier.fillMaxSize(),
            enabled = !state.saving && !state.conflict && supported)
    }
}
