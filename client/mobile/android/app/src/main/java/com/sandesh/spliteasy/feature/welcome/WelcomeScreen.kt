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
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SEIllustration
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(SESpacing.screenPadding),
            verticalArrangement =
                Arrangement.spacedBy(
                    space = SESpacing.sectionGap,
                    alignment = Alignment.CenterVertically,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SEIllustration(
                painterResource(R.drawable.mascot_welcome),
                contentDescription = null,
                size = SETheme.dimensions.illustrationHero,
                animateEntrance = true,
            )
            SEText(
                text = stringResource(R.string.app_name),
                style = SETheme.typography.titleMedium,
                color = SETheme.colors.primary,
            )

            SEText(
                text = stringResource(R.string.welcome_title),
                style = SETheme.typography.headlineLarge,
                textAlign = TextAlign.Center,
            )

            SEText(
                text = stringResource(R.string.welcome_description),
                style = SETheme.typography.bodyLarge,
                color = SETheme.colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            SEButton(
                text = stringResource(R.string.get_started),
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth(),
                color = SEButtonColor.Primary,
                shine = true,
            )
        }
    }
}
