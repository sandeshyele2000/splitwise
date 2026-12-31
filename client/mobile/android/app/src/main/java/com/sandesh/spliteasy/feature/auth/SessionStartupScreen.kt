package com.sandesh.spliteasy.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun SessionStartupScreen(
    hasError: Boolean,
    isRestoring: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SEScreen(
        title = stringResource(R.string.app_name),
        modifier = modifier,
        onRefresh = onRefresh,
        isRefreshing = isRestoring,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(SESpacing.screenPadding),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SETheme.spacing.medium),
                ) {
                    if (hasError)
                        SEIllustration(
                            painterResource(R.drawable.mascot_retry),
                            null,
                            Modifier.fillMaxWidth(),
                            size = SETheme.dimensions.illustrationCompact,
                        )
                    SEText(
                        stringResource(
                            if (hasError) R.string.session_restore_failed
                            else R.string.session_restoring
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
