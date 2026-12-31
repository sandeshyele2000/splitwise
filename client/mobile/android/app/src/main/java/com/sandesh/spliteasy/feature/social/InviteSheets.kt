package com.sandesh.spliteasy.feature.social

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.invites.InviteLinks
import com.spliteasy.designsystem.components.SEBottomSheet
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEModal
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEQrCode
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.theme.SETheme

@Composable
internal fun ShareInviteSheet(
    state: SocialState,
    onDismiss: () -> Unit,
    onIssue: () -> Unit,
    onRevoke: () -> Unit,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    val title =
        stringResource(if (state.group == null) R.string.invite_friend else R.string.invite_group)
    var confirm by rememberSaveable { mutableStateOf<String?>(null) }
    var copied by remember(state.link) { mutableStateOf(false) }
    val chooser = stringResource(R.string.invite_share)
    SEBottomSheet(title, { if (!state.busy) onDismiss() }) {
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large),
        ) {
            SEText(
                stringResource(
                    if (state.group == null) R.string.invite_friend_help
                    else R.string.invite_group_help
                )
            )
            if (!InviteLinks.configured())
                SEText(
                    stringResource(
                        R.string.invite_sharing_unavailable,
                        stringResource(R.string.error_code_invite_configuration),
                    ),
                    style = SETheme.typography.bodySmall,
                    color = SETheme.colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            if (state.busy)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SEProgressIndicator()
                }
            if (state.failed) {
                if (state.invitation == null)
                    SEIllustration(
                        painterResource(R.drawable.mascot_retry),
                        null,
                        Modifier.fillMaxWidth(),
                        size = SETheme.dimensions.illustrationCompact,
                    )
                SEText(
                    stringResource(R.string.invite_failed),
                    color = SETheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                SEButton(
                    stringResource(R.string.invite_retry),
                    onRetry,
                    enabled = !state.busy,
                    style = SEButtonStyle.Text,
                )
            }
            state.invitation?.let { invite ->
                SEText(
                    stringResource(R.string.invite_expires, displayInviteDate(invite.expiresAt)),
                    style = SETheme.typography.bodySmall,
                )
            }
            state.link?.let { link ->
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SEQrCode(link, stringResource(R.string.invite_qr))
                }
                SEButton(
                    chooser,
                    {
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, link)
                                },
                                chooser,
                            )
                        )
                    },
                    Modifier.fillMaxWidth(),
                    enabled = !state.busy,
                )
                SEButton(
                    stringResource(if (copied) R.string.invite_copied else R.string.invite_copy),
                    {
                        val clip = ClipData.newPlainText(title, link)
                        if (Build.VERSION.SDK_INT >= 33)
                            clip.description.extras =
                                PersistableBundle().apply {
                                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                                }
                        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
                        copied = true
                    },
                    Modifier.fillMaxWidth(),
                    enabled = !state.busy,
                    style = SEButtonStyle.Secondary,
                )
            }
            if (state.invitation != null && state.link == null && !state.busy && !state.failed) {
                SEText(
                    stringResource(R.string.invite_other_device),
                    style = SETheme.typography.bodySmall,
                )
            }
            if (!state.failed)
                SEButton(
                    stringResource(
                        if (state.invitation == null) R.string.invite_create
                        else R.string.invite_regenerate
                    ),
                    {
                        if (state.invitation == null) onIssue() else confirm = "replace"
                    },
                    Modifier.fillMaxWidth(),
                    enabled = !state.busy && InviteLinks.configured(),
                    style = if (state.link == null) SEButtonStyle.Primary else SEButtonStyle.Text,
                )
            if (state.invitation != null)
                SEButton(
                    stringResource(R.string.invite_revoke),
                    { confirm = "revoke" },
                    Modifier.fillMaxWidth(),
                    enabled = !state.busy,
                    style = SEButtonStyle.Text,
                    color = SEButtonColor.Danger,
                )
        }
    }
    confirm?.let { action ->
        SEModal(
            stringResource(
                if (action == "replace") R.string.invite_regenerate else R.string.invite_revoke
            ),
            onDismissRequest = { confirm = null },
            actions = {
                SEButton(
                    stringResource(R.string.cancel),
                    { confirm = null },
                    style = SEButtonStyle.Text,
                )
                SEButton(
                    stringResource(R.string.invite_confirm),
                    {
                        confirm = null
                        if (action == "replace") onIssue() else onRevoke()
                    },
                    color =
                        if (action == "revoke") SEButtonColor.Danger else SEButtonColor.Secondary,
                )
            },
        ) {
            SEText(stringResource(R.string.invite_replace_help))
        }
    }
}

@Composable
internal fun IncomingInviteSheet(
    state: IncomingInviteState,
    signedIn: Boolean,
    onDismiss: () -> Unit,
    onSignIn: () -> Unit,
    onAccept: () -> Unit,
    onRetry: () -> Unit,
) {
    SEBottomSheet(stringResource(R.string.invite_preview), { if (!state.busy) onDismiss() }) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large),
        ) {
            if (state.busy)
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SEProgressIndicator()
                }
            state.preview?.let { preview ->
                if (preview.ownInvite && preview.kind == "friend")
                    SEText(stringResource(R.string.invite_own_friend))
                SEText(preview.name, style = SETheme.typography.headlineSmall)
                if (preview.kind == "group")
                    SEText(
                        pluralStringResource(
                            R.plurals.group_member_count,
                            preview.memberCount.toInt(),
                            preview.memberCount,
                        )
                    )
                SEText(
                    stringResource(
                        if (preview.kind == "group") R.string.invite_group_help
                        else R.string.invite_friend_help
                    )
                )
                SEText(
                    stringResource(R.string.invite_expires, displayInviteDate(preview.expiresAt)),
                    style = SETheme.typography.bodySmall,
                )
            }
            state.error?.let { code ->
                if (state.preview == null)
                    SEIllustration(
                        painterResource(R.drawable.mascot_retry),
                        null,
                        Modifier.fillMaxWidth(),
                        size = SETheme.dimensions.illustrationCompact,
                    )
                SEText(
                    stringResource(
                        when (code) {
                            400 -> R.string.invite_invalid
                            404,
                            410 -> R.string.invite_unavailable
                            409 ->
                                if (state.preview?.kind == "group") R.string.invite_group_full
                                else R.string.invite_own_friend
                            else -> R.string.invite_failed
                        }
                    ),
                    color = SETheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                if (code !in listOf(400, 404, 410))
                    SEButton(
                        stringResource(R.string.invite_retry),
                        onRetry,
                        enabled = !state.busy,
                        style = SEButtonStyle.Text,
                    )
            }
        }
        if (
            state.preview != null &&
                state.error !in listOf(400, 404, 410) &&
                !(state.preview.ownInvite && state.preview.kind == "friend")
        ) {
            SEButton(
                stringResource(
                    when {
                        !signedIn -> R.string.invite_signin
                        state.preview.alreadyMember && state.preview.kind == "group" ->
                            R.string.invite_open_group
                        state.preview.alreadyMember -> R.string.invite_open_friends
                        state.preview.kind == "group" -> R.string.invite_join_group
                        else -> R.string.invite_add_friend
                    }
                ),
                if (signedIn) onAccept else onSignIn,
                Modifier.fillMaxWidth(),
                enabled = !state.busy,
            )
        }
    }
}

@Composable
internal fun PasteInviteSheet(onDismiss: () -> Unit, onOpen: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    SEBottomSheet(stringResource(R.string.invite_paste_title), onDismiss) {
        SETextField(
            value,
            {
                value = it
                submitted = false
            },
            labelText = stringResource(R.string.invite_link),
            isError = submitted && InviteLinks.parse(value) == null,
            modifier = Modifier.fillMaxWidth(),
        )
        if (submitted && InviteLinks.parse(value) == null)
            SEText(
                stringResource(R.string.invite_invalid),
                color = SETheme.colors.error,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        SEButton(
            stringResource(R.string.invite_preview),
            {
                submitted = true
                if (InviteLinks.parse(value) != null) onOpen(value.trim())
            },
            Modifier.fillMaxWidth(),
            enabled = value.isNotBlank(),
        )
    }
}
