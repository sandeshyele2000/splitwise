package com.spliteasy.storybook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SECarousel
import com.spliteasy.designsystem.components.SEFTUJ
import com.spliteasy.designsystem.components.SESnackbarDuration
import com.spliteasy.designsystem.components.SESnackbarHost
import com.spliteasy.designsystem.components.SESnackbarTone
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETooltip
import com.spliteasy.designsystem.components.SETooltipPlacement
import com.spliteasy.designsystem.components.rememberSESnackbarState
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import kotlinx.coroutines.launch

@Composable
internal fun SnackBarPreview(options: StoryOptions, onActivate: () -> Unit) {
    val snackBar = rememberSESnackbarState()
    val scope = rememberCoroutineScope()
    val actionLabel = stringResource(R.string.snackbar_action)
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.small)) {
        SEButton(
            stringResource(R.string.show_snackbar),
            {
                scope.launch {
                    val acted =
                        snackBar.show(
                            message = options.text,
                            tone =
                                if (options.error) SESnackbarTone.Error else SESnackbarTone.Success,
                            actionLabel = actionLabel.takeIf { options.showRight },
                            duration = SESnackbarDuration.Long,
                            dismissible = options.showClose,
                        )
                    if (acted) onActivate()
                }
            },
            elevated = false,
        )
        SESnackbarHost(snackBar)
    }
}

@Composable
internal fun CarouselPreview(options: StoryOptions, onActivate: () -> Unit) {
    SECard(Modifier.fillMaxWidth()) {
        SECarousel(
            items = guidePages(options.text),
            onFinish = onActivate,
            showPageCount = options.showLabel,
            swipeEnabled = options.interactive,
        ) {
            GuidePage(it)
        }
    }
}

@Composable
internal fun TooltipPreview(options: StoryOptions, onActivate: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column {
        SEButton(stringResource(R.string.show_tooltip), { open = true }, elevated = false)
        SETooltip(
            visible = open,
            items = guidePages(options.text),
            placement = if (options.showLeft) SETooltipPlacement.Above else SETooltipPlacement.Auto,
            onDismissRequest = { open = false },
            onFinish = {
                open = false
                onActivate()
            },
            showPageCount = options.showLabel,
            dismissOnOutsideClick = options.dismissOnOutside,
        ) {
            GuidePage(it)
        }
    }
}

@Composable
internal fun FtujPreview(options: StoryOptions, onActivate: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap)) {
        SEButton(
            stringResource(R.string.show_guide),
            { open = true },
            style = SEButtonStyle.Secondary,
            elevated = false,
        )
        SEFTUJ(
            visible = open,
            instructions = guidePages(options.text),
            placement = if (options.showLeft) SETooltipPlacement.Above else SETooltipPlacement.Auto,
            onDismissRequest = { open = false },
            onFinish = {
                open = false
                onActivate()
            },
            dismissOnOutsideClick = options.dismissOnOutside,
            instructionContent = { GuidePage(it) },
        ) {
            SECard(modifier = Modifier.fillMaxWidth()) {
                SEText(
                    stringResource(R.string.guide_anchor),
                    style = SETheme.typography.titleMedium,
                )
                SEText(stringResource(R.string.guide_anchor_description))
            }
        }
    }
}

private data class GuideInstruction(val title: String, val body: String)

@Composable
private fun guidePages(text: String): List<GuideInstruction> =
    listOf(
        GuideInstruction(stringResource(R.string.guide_start_title), text),
        GuideInstruction(
            stringResource(R.string.guide_next_title),
            stringResource(R.string.guide_next_body),
        ),
    )

@Composable
private fun GuidePage(page: GuideInstruction) {
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.small)) {
        SEText(page.title, style = SETheme.typography.titleMedium)
        SEText(page.body, style = SETheme.typography.bodyMedium)
    }
}
