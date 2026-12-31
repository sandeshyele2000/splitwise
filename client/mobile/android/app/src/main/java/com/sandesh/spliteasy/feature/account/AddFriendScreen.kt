package com.sandesh.spliteasy.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SETheme

@Composable
internal fun AddFriendScreen(onBack: () -> Unit, onInvite: () -> Unit, onPaste: () -> Unit) {
    SEScreen(title = stringResource(R.string.friend_add), onBack = onBack) {
        Column(
            Modifier.fillMaxWidth().padding(SETheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large),
        ) {
            SEText(stringResource(R.string.friend_add_help))
            SEButton(stringResource(R.string.invite_friend), onInvite, Modifier.fillMaxWidth())
            SEButton(
                stringResource(R.string.invite_paste_title),
                onPaste,
                Modifier.fillMaxWidth(),
                style = SEButtonStyle.Secondary,
                elevated = false,
            )
        }
    }
}
