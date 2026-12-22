package com.sandesh.spliteasy.feature.auth

import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEProgressIndicator
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SESpacing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R

@Composable
fun SessionStartupScreen(
    hasError: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(SESpacing.screenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            space = SESpacing.itemGap,
            alignment = Alignment.CenterVertically,
        ),
    ) {
        SEText(
            text = stringResource(
                if (hasError) {
                    R.string.session_restore_failed
                } else {
                    R.string.session_restoring
                },
            ),
        )

        if (hasError) {
            SEButton(
                text = stringResource(R.string.retry),
                onClick = onRetry,
            )
        } else {
            SEProgressIndicator()
        }
    }
}
