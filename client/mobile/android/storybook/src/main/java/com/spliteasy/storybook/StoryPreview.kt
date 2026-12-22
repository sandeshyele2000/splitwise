package com.spliteasy.storybook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun StoryPreview(story: ComponentStory, options: StoryOptions, onChange: (StoryOptions) -> Unit, onActivate: () -> Unit) {
    val primaryIcon = painterResource(R.drawable.ic_groups)
    when (story) {
        ComponentStory.Button -> SEButton(
            options.text, onActivate, enabled = options.enabled, loading = options.loading,
            style = options.style, modifier = Modifier.fillMaxWidth(),
            hapticFeedback = when (options.haptic) {
                HapticChoice.Tap -> HapticFeedbackType.VirtualKey
                HapticChoice.None -> null
                HapticChoice.Success -> HapticFeedbackType.Confirm
                HapticChoice.Error -> HapticFeedbackType.Reject
            },
        )
        ComponentStory.Text -> SEText(
            options.text, modifier = Modifier.fillMaxWidth(),
            style = when (options.textRole) {
                TextRole.Body -> SETheme.typography.bodyLarge
                TextRole.Title -> SETheme.typography.titleLarge
                TextRole.Headline -> SETheme.typography.headlineLarge
                TextRole.Label -> SETheme.typography.labelLarge
            },
            textAlign = when (options.alignment) {
                TextAlignment.Start -> TextAlign.Start
                TextAlignment.Center -> TextAlign.Center
                TextAlignment.End -> TextAlign.End
            },
        )
        ComponentStory.Checkbox -> SECheckbox(
            options.checked, { onChange(options.copy(checked = it)); onActivate() },
            label = options.text.takeIf { options.showLabel }, enabled = options.enabled,
        )
        ComponentStory.TextField -> SETextField(
            options.text, { onChange(options.copy(text = it)) }, enabled = options.enabled,
            readOnly = options.readOnly, isError = options.error,
            label = { SEText(stringResource(R.string.name_label)) },
            supportingText = { if (options.error) SEText(stringResource(R.string.field_error)) },
            modifier = Modifier.fillMaxWidth(),
        )
        ComponentStory.Select -> {
            val labels = listOf(stringResource(R.string.option_small), stringResource(R.string.option_medium), stringResource(R.string.option_large))
            SESelect(stringResource(R.string.select_label), labels.indices.toList(), options.selection,
                { onChange(options.copy(selection = it)); onActivate() }, { labels[it] },
                modifier = Modifier.fillMaxWidth(), enabled = options.enabled)
        }
        ComponentStory.Card -> SECard(
            modifier = Modifier.fillMaxWidth(), enabled = options.enabled,
            onClick = if (options.interactive) onActivate else null,
        ) {
            SEText(options.text, style = SETheme.typography.titleMedium)
            SEText(stringResource(R.string.card_body), color = SETheme.colors.onSurfaceVariant)
        }
        ComponentStory.BottomSheet -> SheetPreview(options, onActivate)
        ComponentStory.BottomBar -> ExampleBottomBar(options, onChange, onActivate)
        ComponentStory.TopBar -> SETopBar(options.text, onBack = if (options.interactive) onActivate else null)
        ComponentStory.Icon -> SEIcon(primaryIcon, options.text)
        ComponentStory.IconButton -> SEIconButton(primaryIcon, options.text, onActivate, enabled = options.enabled)
        ComponentStory.Progress -> SEProgressIndicator()
        ComponentStory.Divider -> SEDivider(modifier = Modifier.fillMaxWidth())
        ComponentStory.Scaffold -> Box(Modifier.fillMaxWidth().height(StorybookTokens.viewportHeight)) {
            SEScaffold(topBar = { SETopBar(options.text) }, bottomBar = { ExampleBottomBar(options, onChange, onActivate) }) { padding ->
                Column(Modifier.padding(padding).consumeWindowInsets(padding).padding(SESpacing.large),
                    verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap)) {
                    SEText(stringResource(R.string.card_body))
                    SEButton(stringResource(R.string.primary_button), onActivate)
                }
            }
        }
    }
}

@Composable
private fun ExampleBottomBar(options: StoryOptions, onChange: (StoryOptions) -> Unit, onActivate: () -> Unit) {
    SEBottomBar(
        items = listOf(
            SENavigationItem(0, stringResource(R.string.components), painterResource(R.drawable.ic_groups)),
            SENavigationItem(1, stringResource(R.string.foundations), painterResource(R.drawable.ic_account)),
        ),
        selected = options.selection,
        enabled = options.enabled,
        onSelect = { onChange(options.copy(selection = it)); onActivate() },
    )
}

@Composable
private fun SheetPreview(options: StoryOptions, onActivate: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var note by rememberSaveable { mutableStateOf("") }
    SEButton(stringResource(R.string.open_sheet), { open = true; onActivate() }, modifier = Modifier.fillMaxWidth())
    if (open) {
        SEBottomSheet(options.text, onDismissRequest = { open = false }) { dismiss ->
            SEText(stringResource(R.string.sheet_body))
            SETextField(note, { note = it }, label = { SEText(stringResource(R.string.sheet_note)) }, modifier = Modifier.fillMaxWidth())
            SEButton(stringResource(R.string.sheet_done), dismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}
