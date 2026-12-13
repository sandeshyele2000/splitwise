package com.sandesh.spliteasy.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.designsystem.components.SEButton
import com.sandesh.spliteasy.core.designsystem.theme.SplitEasySpacing

@Composable
fun SessionStartupScreen(
    hasError: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(SplitEasySpacing.screenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            space = SplitEasySpacing.itemGap,
            alignment = Alignment.CenterVertically,
        ),
    ) {
        Text(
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
            CircularProgressIndicator()
        }
    }
}