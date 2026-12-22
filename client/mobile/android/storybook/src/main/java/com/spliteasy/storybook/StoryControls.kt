package com.spliteasy.storybook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECheckbox
import com.spliteasy.designsystem.components.SEDivider
import com.spliteasy.designsystem.components.SESelect
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun StoryControls(
    story: ComponentStory,
    options: StoryOptions,
    onChange: (StoryOptions) -> Unit,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    haptics: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    textScale: TextScale,
    onTextScaleChange: (TextScale) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap)) {
        SEText(stringResource(R.string.controls_hint), style = SETheme.typography.bodySmall)
        SECheckbox(dark, onDarkChange, label = stringResource(R.string.dark_mode))
        SECheckbox(haptics, onHapticsChange, label = stringResource(R.string.haptics))
        SESelect(stringResource(R.string.text_scale), TextScale.entries, textScale,
            onTextScaleChange, { stringResource(it.label) }, modifier = Modifier.fillMaxWidth())
        SEDivider()

        if (story !in setOf(ComponentStory.Progress, ComponentStory.Divider, ComponentStory.BottomBar)) {
            SETextField(options.text, { onChange(options.copy(text = it)) },
                label = { SEText(stringResource(R.string.content_label)) },
                modifier = Modifier.fillMaxWidth(), singleLine = false)
        }
        if (story in setOf(ComponentStory.Button, ComponentStory.Checkbox, ComponentStory.TextField,
                ComponentStory.Select, ComponentStory.Card, ComponentStory.IconButton, ComponentStory.BottomBar)) {
            SECheckbox(options.enabled, { onChange(options.copy(enabled = it)) }, label = stringResource(R.string.enabled))
        }
        when (story) {
            ComponentStory.Button -> {
                SESelect(stringResource(R.string.variant), SEButtonStyle.entries, options.style,
                    { onChange(options.copy(style = it)) }, { style ->
                        stringResource(when (style) {
                            SEButtonStyle.Primary -> R.string.variant_primary
                            SEButtonStyle.Secondary -> R.string.variant_secondary
                            SEButtonStyle.Danger -> R.string.variant_danger
                            SEButtonStyle.Text -> R.string.variant_text
                        })
                    }, modifier = Modifier.fillMaxWidth())
                SECheckbox(options.loading, { onChange(options.copy(loading = it)) }, label = stringResource(R.string.loading))
                SESelect(stringResource(R.string.haptic_effect), HapticChoice.entries, options.haptic,
                    { onChange(options.copy(haptic = it)) }, { stringResource(it.label) }, modifier = Modifier.fillMaxWidth())
            }
            ComponentStory.Text -> {
                SESelect(stringResource(R.string.text_role), TextRole.entries, options.textRole,
                    { onChange(options.copy(textRole = it)) }, { stringResource(it.label) }, modifier = Modifier.fillMaxWidth())
                SESelect(stringResource(R.string.alignment), TextAlignment.entries, options.alignment,
                    { onChange(options.copy(alignment = it)) }, { stringResource(it.label) }, modifier = Modifier.fillMaxWidth())
            }
            ComponentStory.Checkbox -> {
                SECheckbox(options.checked, { onChange(options.copy(checked = it)) }, label = stringResource(R.string.checked))
                SECheckbox(options.showLabel, { onChange(options.copy(showLabel = it)) }, label = stringResource(R.string.show_label))
            }
            ComponentStory.TextField -> {
                SECheckbox(options.error, { onChange(options.copy(error = it)) }, label = stringResource(R.string.show_error))
                SECheckbox(options.readOnly, { onChange(options.copy(readOnly = it)) }, label = stringResource(R.string.read_only))
            }
            ComponentStory.Card -> SECheckbox(options.interactive, { onChange(options.copy(interactive = it)) }, label = stringResource(R.string.interactive))
            ComponentStory.TopBar -> SECheckbox(options.interactive, { onChange(options.copy(interactive = it)) }, label = stringResource(R.string.interactive))
            else -> Unit
        }
    }
}
