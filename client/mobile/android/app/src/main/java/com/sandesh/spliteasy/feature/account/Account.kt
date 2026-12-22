package com.sandesh.spliteasy.feature.account

import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R

@Composable
fun AccountScreen(
    name: String,
    isSigningOut: Boolean,
    logoutFailed: Boolean,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SESpacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(
            SESpacing.itemGap,
        ),
    ) {
        SEText(
            text = stringResource(R.string.account_title),
            style = SETheme.typography.headlineLarge,
        )

        SEText(
            text = name,
            style = SETheme.typography.titleMedium,
        )

        if (logoutFailed) {
            SEText(
                text = stringResource(R.string.sign_out_failed),
                color = SETheme.colors.error,
            )
        }

        SEButton(
            text = stringResource(
                if (isSigningOut) {
                    R.string.signing_out
                } else {
                    R.string.sign_out
                },
            ),
            enabled = !isSigningOut,
            onClick = onSignOut,
            loading = isSigningOut,
        )
    }
}
