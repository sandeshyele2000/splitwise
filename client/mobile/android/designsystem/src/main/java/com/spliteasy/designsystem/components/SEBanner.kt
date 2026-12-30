package com.spliteasy.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.theme.SETheme

/** Optional app-wide status below each screen's top bar. */
val LocalSEScreenBanner = staticCompositionLocalOf<@Composable () -> Unit> { {} }

@Composable
fun SEBanner(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .background(SETheme.feedback.warningContainer)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = SETheme.spacing.medium, vertical = SETheme.spacing.small)
    ) {
        SEText(
            message,
            Modifier.fillMaxWidth(),
            style = SETheme.typography.bodySmall,
            color = SETheme.feedback.warning,
            textAlign = TextAlign.Center,
        )
    }
}
