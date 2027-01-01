package com.sandesh.spliteasy.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitScreen
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
internal fun AddFriendScreen(onBack: () -> Unit, onInvite: () -> Unit, onPaste: () -> Unit) {
    PopKitScreen(title = stringResource(R.string.friend_add), onBack = onBack) {
        Column(
            Modifier.fillMaxWidth().padding(PopKitTheme.spacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(PopKitTheme.spacing.large),
        ) {
            PopKitText(stringResource(R.string.friend_add_help))
            PopKitButton(stringResource(R.string.invite_friend), onInvite, Modifier.fillMaxWidth())
            PopKitButton(
                stringResource(R.string.invite_paste_title),
                onPaste,
                Modifier.fillMaxWidth(),
                style = PopKitButtonStyle.Secondary,
                elevated = false,
            )
        }
    }
}
