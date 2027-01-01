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
import io.github.sandeshyele2000.popkit.R as DSR
import io.github.sandeshyele2000.popkit.components.*
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarBuilder
import io.github.sandeshyele2000.popkit.components.avatar.PopKitAvatarConfig
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
fun AvatarEditorScreen(
    user: UserDTO,
    state: AvatarEditorState,
    onSave: (PopKitAvatarConfig, Long) -> Unit,
    onBack: () -> Unit,
) {
    var draft by
        rememberSaveable(user.id, stateSaver = PopKitAvatarConfig.Saver) {
            mutableStateOf(user.avatar?.toConfig() ?: PopKitAvatarConfig())
        }
    val version = rememberSaveable(user.id) { user.avatarVersion }
    val supported = user.avatar?.supported != false
    BackHandler(enabled = state.saving) {}
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    PopKitScreen(
        title = stringResource(R.string.avatar_title),
        topBar = {
            PopKitTopBar(
                left = {
                    PopKitIconButton(
                        painterResource(DSR.drawable.popkit_ic_close),
                        stringResource(R.string.avatar_close),
                        onBack,
                        enabled = !state.saving,
                        elevated = false,
                        outlined = false,
                    )
                },
                center = {
                    PopKitText(
                        stringResource(R.string.avatar_title),
                        style = PopKitTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                },
                right = {
                    PopKitButton(
                        stringResource(R.string.avatar_done),
                        { onSave(draft, version) },
                        style = PopKitButtonStyle.Text,
                        color = PopKitButtonColor.Secondary,
                        elevated = false,
                        loading = state.saving,
                        enabled = supported && !state.conflict && !state.saved,
                        contentPadding = PaddingValues(PopKitTheme.spacing.small),
                    )
                },
            )
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (state.failed || state.conflict || !supported) {
                PopKitText(
                    stringResource(
                        when {
                            !supported -> R.string.avatar_update_required
                            state.conflict -> R.string.avatar_conflict
                            else -> R.string.avatar_save_failed
                        }
                    ),
                    modifier = Modifier.padding(PopKitTheme.spacing.large).fillMaxWidth(),
                    color = PopKitTheme.colors.error,
                    style = PopKitTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
            }
            PopKitAvatarBuilder(
                draft,
                { draft = it },
                Modifier.weight(1f),
                enabled = !state.saving && !state.conflict && supported,
            )
        }
    }
}
