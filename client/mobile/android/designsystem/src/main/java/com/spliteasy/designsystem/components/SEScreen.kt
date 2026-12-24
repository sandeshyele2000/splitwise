package com.spliteasy.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.spliteasy.designsystem.theme.SETheme

/** Screen chrome only. Loading remains owned by the host; entry/resume never calls onRefresh. */
@Composable
fun SEScreen(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    topBar: (@Composable () -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    refreshEnabled: Boolean = true,
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val refreshState = rememberPullToRefreshState()
    SEScaffold(
        modifier = modifier,
        topBar = {
            if (topBar != null) topBar() else SETopBar(title, onBack = onBack, actions = actions)
        },
        bottomBar = bottomBar,
        floatingActionButton = floatingActionButton,
    ) { padding ->
        val refreshModifier = if (onRefresh == null) Modifier else Modifier.pullToRefresh(
            isRefreshing = isRefreshing,
            state = refreshState,
            enabled = refreshEnabled && !isRefreshing,
            onRefresh = { if (refreshEnabled && !isRefreshing) onRefresh() },
        )
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).then(refreshModifier),
        ) {
            content()
            if (onRefresh != null) {
                PullToRefreshDefaults.IndicatorBox(
                    modifier = Modifier.align(Alignment.TopCenter),
                    state = refreshState,
                    isRefreshing = isRefreshing,
                    containerColor = SETheme.colors.primaryContainer,
                ) {
                    SEProgressIndicator(
                        color = SETheme.colors.onPrimaryContainer,
                        progress = if (isRefreshing) null else ({
                            refreshState.distanceFraction.coerceIn(0f, 1f)
                        }),
                    )
                }
            }
        }
    }
}
