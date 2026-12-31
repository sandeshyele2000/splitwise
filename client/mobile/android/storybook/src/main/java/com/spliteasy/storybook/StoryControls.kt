package com.spliteasy.storybook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.spliteasy.designsystem.R as DesignSystemR
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECheckbox
import com.spliteasy.designsystem.components.SEDivider
import com.spliteasy.designsystem.components.SESelect
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.components.avatar.SEAvatarExpression
import com.spliteasy.designsystem.components.avatar.SEAvatarSize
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
        SESelect(
            stringResource(R.string.text_scale),
            TextScale.entries,
            textScale,
            onTextScaleChange,
            { stringResource(it.label) },
            modifier = Modifier.fillMaxWidth(),
        )
        SEDivider()

        if (
            story !in
                setOf(
                    ComponentStory.IconTabs,
                    ComponentStory.AvatarStage,
                    ComponentStory.ColorPicker,
                    ComponentStory.Avatar,
                    ComponentStory.AvatarBuilder,
                    ComponentStory.Progress,
                    ComponentStory.Divider,
                    ComponentStory.BottomBar,
                    ComponentStory.Tabs,
                    ComponentStory.BarChart,
                    ComponentStory.PieChart,
                    ComponentStory.Calendar,
                )
        ) {
            SETextField(
                options.text,
                { onChange(options.copy(text = it)) },
                labelText = stringResource(R.string.content_label),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
            )
        }
        if (
            story in
                setOf(
                    ComponentStory.AvatarLabel,
                    ComponentStory.IconTabs,
                    ComponentStory.AvatarStage,
                    ComponentStory.ColorPicker,
                    ComponentStory.AvatarBuilder,
                    ComponentStory.Button,
                    ComponentStory.SlideButton,
                    ComponentStory.Checkbox,
                    ComponentStory.TextField,
                    ComponentStory.TextArea,
                    ComponentStory.Select,
                    ComponentStory.Switch,
                    ComponentStory.Card,
                    ComponentStory.IconButton,
                    ComponentStory.BottomBar,
                    ComponentStory.Tabs,
                    ComponentStory.TopBar,
                )
        ) {
            SECheckbox(
                options.enabled,
                { onChange(options.copy(enabled = it)) },
                label = stringResource(R.string.enabled),
            )
        }
        if (story == ComponentStory.Button || story == ComponentStory.IconButton) {
            SECheckbox(
                options.elevated,
                { onChange(options.copy(elevated = it)) },
                label = stringResource(R.string.elevated_press),
            )
        }
        if (story == ComponentStory.Button) {
            SECheckbox(
                options.softFace,
                { onChange(options.copy(softFace = it)) },
                label = stringResource(R.string.soft_button_face),
            )
        }
        if (story == ComponentStory.Avatar || story == ComponentStory.AvatarGroup) {
            SESelect(
                stringResource(R.string.story_avatar_size),
                SEAvatarSize.entries,
                options.avatarSize,
                { onChange(options.copy(avatarSize = it)) },
                { stringResource(it.label) },
                modifier = Modifier.fillMaxWidth(),
            )
            SECheckbox(
                options.cropAvatar,
                { onChange(options.copy(cropAvatar = it)) },
                label = stringResource(R.string.story_avatar_cropped),
            )
        }
        when (story) {
            ComponentStory.Accordion ->
                SECheckbox(
                    options.checked,
                    { onChange(options.copy(checked = it)) },
                    label = stringResource(R.string.story_accordion_expanded),
                )
            ComponentStory.AvatarGroup ->
                SECheckbox(
                    options.checked,
                    { onChange(options.copy(checked = it)) },
                    label = stringResource(R.string.story_avatar_group_overflow),
                )
            ComponentStory.QrCode ->
                SECheckbox(
                    options.checked,
                    { onChange(options.copy(checked = it)) },
                    label = stringResource(R.string.story_qr_group),
                )
            ComponentStory.Avatar -> {
                SESelect(
                    stringResource(DesignSystemR.string.se_avatar_expression),
                    SEAvatarExpression.entries,
                    SEAvatarExpression.entries[options.selection % SEAvatarExpression.entries.size],
                    { onChange(options.copy(selection = it.ordinal)) },
                    { stringResource(it.label) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ComponentStory.Calendar ->
                SECheckbox(
                    options.interactive,
                    { onChange(options.copy(interactive = it)) },
                    label = stringResource(R.string.calendar_month_mode),
                )
            ComponentStory.Illustration -> {
                SECheckbox(
                    options.interactive,
                    { onChange(options.copy(interactive = it)) },
                    label = stringResource(R.string.illustration_motion),
                )
                val sizes =
                    listOf(
                        stringResource(R.string.option_small),
                        stringResource(R.string.option_medium),
                        stringResource(R.string.option_large),
                    )
                SESelect(
                    stringResource(R.string.illustration_size),
                    sizes.indices.toList(),
                    options.selection,
                    { onChange(options.copy(selection = it)) },
                    { sizes[it] },
                    modifier = Modifier.fillMaxWidth(),
                )
                SECheckbox(
                    options.showLabel,
                    { onChange(options.copy(showLabel = it)) },
                    label = stringResource(R.string.illustration_description),
                )
            }
            ComponentStory.Snackbar -> {
                SECheckbox(
                    options.error,
                    { onChange(options.copy(error = it)) },
                    label = stringResource(R.string.show_error),
                )
                SECheckbox(
                    options.showRight,
                    { onChange(options.copy(showRight = it)) },
                    label = stringResource(R.string.show_snackbar_action),
                )
                SECheckbox(
                    options.showClose,
                    { onChange(options.copy(showClose = it)) },
                    label = stringResource(R.string.show_close_button),
                )
            }
            ComponentStory.Carousel -> {
                SECheckbox(
                    options.interactive,
                    { onChange(options.copy(interactive = it)) },
                    label = stringResource(R.string.carousel_swipe),
                )
                SECheckbox(
                    options.showLabel,
                    { onChange(options.copy(showLabel = it)) },
                    label = stringResource(R.string.carousel_page_count),
                )
            }
            ComponentStory.Tooltip,
            ComponentStory.Ftuj -> {
                SECheckbox(
                    options.showLeft,
                    { onChange(options.copy(showLeft = it)) },
                    label = stringResource(R.string.tooltip_prefer_above),
                )
                SECheckbox(
                    options.dismissOnOutside,
                    { onChange(options.copy(dismissOnOutside = it)) },
                    label = stringResource(R.string.dismiss_on_outside),
                )
                if (story == ComponentStory.Tooltip) {
                    SECheckbox(
                        options.showLabel,
                        { onChange(options.copy(showLabel = it)) },
                        label = stringResource(R.string.carousel_page_count),
                    )
                }
            }
            ComponentStory.Screen -> {
                SECheckbox(
                    options.interactive,
                    { onChange(options.copy(interactive = it)) },
                    label = stringResource(R.string.pull_to_refresh),
                )
                SECheckbox(
                    options.loading,
                    { onChange(options.copy(loading = it)) },
                    label = stringResource(R.string.refreshing),
                )
                SECheckbox(
                    options.enabled,
                    { onChange(options.copy(enabled = it)) },
                    label = stringResource(R.string.refresh_enabled),
                )
                SECheckbox(
                    options.showLeft,
                    { onChange(options.copy(showLeft = it)) },
                    label = stringResource(R.string.show_left_slot),
                )
            }
            ComponentStory.Button -> {
                SECheckbox(
                    options.showLeft,
                    { onChange(options.copy(showLeft = it)) },
                    label = stringResource(R.string.button_leading_icon),
                )
                SECheckbox(
                    options.showRight,
                    { onChange(options.copy(showRight = it)) },
                    label = stringResource(R.string.button_trailing_icon),
                )
                SESelect(
                    stringResource(R.string.button_color),
                    SEButtonColor.entries,
                    options.buttonColor,
                    { onChange(options.copy(buttonColor = it)) },
                    { color ->
                        stringResource(
                            when (color) {
                                SEButtonColor.Primary -> R.string.color_primary
                                SEButtonColor.Secondary -> R.string.color_secondary
                                SEButtonColor.Tertiary -> R.string.color_tertiary
                                SEButtonColor.Danger -> R.string.color_danger
                                SEButtonColor.Neutral -> R.string.color_neutral
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                SECheckbox(
                    options.shine,
                    { onChange(options.copy(shine = it)) },
                    label = stringResource(R.string.button_shine),
                )
                SESelect(
                    stringResource(R.string.variant),
                    SEButtonStyle.entries,
                    options.style,
                    { onChange(options.copy(style = it)) },
                    { style ->
                        stringResource(
                            when (style) {
                                SEButtonStyle.Primary -> R.string.variant_primary
                                SEButtonStyle.Secondary -> R.string.variant_secondary
                                SEButtonStyle.Danger -> R.string.variant_danger
                                SEButtonStyle.Text -> R.string.variant_text
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                SECheckbox(
                    options.loading,
                    { onChange(options.copy(loading = it)) },
                    label = stringResource(R.string.loading),
                )
                SESelect(
                    stringResource(R.string.haptic_effect),
                    HapticChoice.entries,
                    options.haptic,
                    { onChange(options.copy(haptic = it)) },
                    { stringResource(it.label) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ComponentStory.Text -> {
                SESelect(
                    stringResource(R.string.text_role),
                    TextRole.entries,
                    options.textRole,
                    { onChange(options.copy(textRole = it)) },
                    { stringResource(it.label) },
                    modifier = Modifier.fillMaxWidth(),
                )
                SESelect(
                    stringResource(R.string.alignment),
                    TextAlignment.entries,
                    options.alignment,
                    { onChange(options.copy(alignment = it)) },
                    { stringResource(it.label) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            ComponentStory.AvatarLabel,
            ComponentStory.Checkbox,
            ComponentStory.Switch -> {
                SECheckbox(
                    options.checked,
                    { onChange(options.copy(checked = it)) },
                    label = stringResource(R.string.checked),
                )
                SECheckbox(
                    options.showLabel,
                    { onChange(options.copy(showLabel = it)) },
                    label = stringResource(R.string.show_label),
                )
            }
            ComponentStory.TextField,
            ComponentStory.TextArea -> {
                SECheckbox(
                    options.error,
                    { onChange(options.copy(error = it)) },
                    label = stringResource(R.string.show_error),
                )
                SECheckbox(
                    options.readOnly,
                    { onChange(options.copy(readOnly = it)) },
                    label = stringResource(R.string.read_only),
                )
            }
            ComponentStory.Card ->
                SECheckbox(
                    options.interactive,
                    { onChange(options.copy(interactive = it)) },
                    label = stringResource(R.string.interactive),
                )
            ComponentStory.TopBar -> {
                SECheckbox(
                    options.showLeft,
                    { onChange(options.copy(showLeft = it)) },
                    label = stringResource(R.string.show_left_slot),
                )
                SECheckbox(
                    options.showRight,
                    { onChange(options.copy(showRight = it)) },
                    label = stringResource(R.string.show_right_slot),
                )
                SECheckbox(
                    options.customCenter,
                    { onChange(options.copy(customCenter = it)) },
                    label = stringResource(R.string.custom_center_slot),
                )
            }
            ComponentStory.Tabs,
            ComponentStory.IconTabs -> {
                SECheckbox(
                    options.disableLastTab,
                    { onChange(options.copy(disableLastTab = it)) },
                    label = stringResource(R.string.disable_last_tab),
                )
            }
            ComponentStory.BottomBar -> {
                SECheckbox(
                    options.showLabel,
                    { onChange(options.copy(showLabel = it)) },
                    label = stringResource(R.string.show_label),
                )
                SECheckbox(
                    options.extraTab,
                    { onChange(options.copy(extraTab = it, selection = 0)) },
                    label = stringResource(R.string.extra_tab),
                )
                SECheckbox(
                    options.disableLastTab,
                    { onChange(options.copy(disableLastTab = it)) },
                    label = stringResource(R.string.disable_last_tab),
                )
            }
            ComponentStory.Modal -> {
                SECheckbox(
                    options.dismissOnBack,
                    { onChange(options.copy(dismissOnBack = it)) },
                    label = stringResource(R.string.dismiss_on_back),
                )
                SECheckbox(
                    options.dismissOnOutside,
                    { onChange(options.copy(dismissOnOutside = it)) },
                    label = stringResource(R.string.dismiss_on_outside),
                )
                SECheckbox(
                    options.showClose,
                    { onChange(options.copy(showClose = it)) },
                    label = stringResource(R.string.show_close_button),
                )
            }
            else -> Unit
        }
    }
}
