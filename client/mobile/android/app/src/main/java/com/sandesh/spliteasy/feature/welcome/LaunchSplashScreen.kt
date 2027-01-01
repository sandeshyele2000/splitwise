package com.sandesh.spliteasy.feature.welcome

import androidx.compose.foundation.layout.Arrangement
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
import io.github.sandeshyele2000.popkit.components.PopKitIllustration
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
fun LaunchSplashScreen(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(PopKitSpacing.screenPadding),
            verticalArrangement =
                Arrangement.spacedBy(
                    space = PopKitSpacing.sectionGap,
                    alignment = Alignment.CenterVertically,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PopKitIllustration(
                painterResource(R.drawable.mascot_welcome),
                contentDescription = null,
                size = PopKitTheme.dimensions.illustrationHero,
                animateEntrance = true,
            )
            PopKitText(
                text = stringResource(R.string.app_name),
                style = PopKitTheme.typography.titleMedium,
                color = PopKitTheme.colors.primary,
            )

            PopKitText(
                text = stringResource(R.string.welcome_title),
                style = PopKitTheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )

            PopKitText(
                text = stringResource(R.string.welcome_description),
                style = PopKitTheme.typography.bodyLarge,
                color = PopKitTheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
