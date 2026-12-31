package com.spliteasy.storybook

import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.avatar.SEAvatarSize

enum class ComponentStory(val title: String, val description: Int) {
    Banner("SEBanner", R.string.story_banner),
    QrCode("SEQrCode", R.string.story_qr),
    SlideButton("SESlideButton", R.string.story_slide_button),
    Button("SEButton", R.string.story_button),
    Fab("SEFab", R.string.story_fab),
    Text("SEText", R.string.story_text),
    Checkbox("SECheckbox", R.string.story_checkbox),
    TextField("SETextField", R.string.story_field),
    TextArea("SETextArea", R.string.story_text_area),
    Select("SESelect", R.string.story_select),
    Switch("SESwitch", R.string.story_switch),
    Card("SECard", R.string.story_card),
    Accordion("SEAccordion", R.string.story_accordion),
    LineChart("SELineChart", R.string.story_line_chart),
    CategoryIcon("SECategoryIcon", R.string.story_category_icon),
    PlanCard("SEPlanCard", R.string.story_plan_card),
    BottomSheet("SEBottomSheet", R.string.story_sheet),
    Modal("SEModal", R.string.story_modal),
    BottomBar("SEBottomBar", R.string.story_bottom_bar),
    IconTabs("SEIconTabs", R.string.story_icon_tabs),
    AvatarStage("SEAvatarStage", R.string.story_avatar_stage),
    Tabs("SETabs", R.string.story_tabs),
    BarChart("SEBarChart", R.string.story_bar_chart),
    PieChart("SEPieChart", R.string.story_pie_chart),
    TopBar("SETopBar", R.string.story_top_bar),
    Icon("SEIcon", R.string.story_icon),
    Illustration("SEIllustration", R.string.story_illustration),
    ColorPicker("SEColorPicker", R.string.story_color_picker),
    Avatar("SEAvatar", R.string.story_avatar),
    AvatarGroup("SEAvatarGroup", R.string.story_avatar_group),
    AvatarLabel("SEAvatarLabel", R.string.story_avatar_label),
    AvatarBuilder("SEAvatarBuilder", R.string.story_avatar_builder),
    Calendar("SECalendar", R.string.story_calendar),
    IconButton("SEIconButton", R.string.story_icon_button),
    Progress("SEProgressIndicator", R.string.story_progress),
    Divider("SEDivider", R.string.story_divider),
    Scaffold("SEScaffold", R.string.story_scaffold),
    Screen("SEScreen", R.string.story_screen),
    Snackbar("SESnackbar", R.string.story_snackbar),
    Carousel("SECarousel", R.string.story_carousel),
    Tooltip("SETooltip", R.string.story_tooltip),
    Ftuj("SEFTUJ", R.string.story_ftuj),
}

enum class TextScale(val multiplier: Float, val label: Int) {
    System(1f, R.string.scale_system),
    Large(1.3f, R.string.scale_large),
    ExtraLarge(1.6f, R.string.scale_extra_large),
    Huge(2f, R.string.scale_huge),
}

enum class TextRole(val label: Int) {
    Body(R.string.role_body),
    Title(R.string.role_title),
    Headline(R.string.role_headline),
    Label(R.string.role_label),
}

enum class TextAlignment(val label: Int) {
    Start(R.string.align_start),
    Center(R.string.align_center),
    End(R.string.align_end),
}

enum class HapticChoice(val label: Int) {
    Tap(R.string.haptic_tap),
    None(R.string.haptic_none),
    Success(R.string.success_feedback),
    Error(R.string.error_feedback),
}

object StorybookTokens {
    val avatarBuilderHeight = 560.dp
    val previewHeight = 240.dp
    val viewportHeight = 320.dp
    val controlsMaxHeight = 480.dp
}

data class StoryOptions(
    val text: String,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val checked: Boolean = false,
    val error: Boolean = false,
    val readOnly: Boolean = false,
    val interactive: Boolean = true,
    val showLabel: Boolean = true,
    val style: SEButtonStyle = SEButtonStyle.Primary,
    val textRole: TextRole = TextRole.Body,
    val alignment: TextAlignment = TextAlignment.Start,
    val selection: Int = 0,
    val haptic: HapticChoice = HapticChoice.Tap,
    val showLeft: Boolean = true,
    val showRight: Boolean = true,
    val customCenter: Boolean = false,
    val dismissOnBack: Boolean = true,
    val dismissOnOutside: Boolean = true,
    val showClose: Boolean = true,
    val extraTab: Boolean = false,
    val disableLastTab: Boolean = false,
    val elevated: Boolean = true,
    val shine: Boolean = false,
    val buttonColor: SEButtonColor = SEButtonColor.Secondary,
    val cropAvatar: Boolean = false,
    val avatarSize: SEAvatarSize = SEAvatarSize.Small,
    val softFace: Boolean = false,
) {
    companion object {
        val Saver =
            listSaver<StoryOptions, Any>(
                save = {
                    listOf(
                        it.text,
                        it.enabled,
                        it.loading,
                        it.checked,
                        it.error,
                        it.readOnly,
                        it.interactive,
                        it.showLabel,
                        it.style.ordinal,
                        it.textRole.ordinal,
                        it.alignment.ordinal,
                        it.selection,
                        it.haptic.ordinal,
                        it.showLeft,
                        it.showRight,
                        it.customCenter,
                        it.dismissOnBack,
                        it.dismissOnOutside,
                        it.showClose,
                        it.extraTab,
                        it.disableLastTab,
                        it.elevated,
                        it.shine,
                        it.buttonColor.ordinal,
                        it.cropAvatar,
                        it.avatarSize.ordinal,
                        it.softFace,
                    )
                },
                restore = {
                    StoryOptions(
                        it[0] as String,
                        it[1] as Boolean,
                        it[2] as Boolean,
                        it[3] as Boolean,
                        it[4] as Boolean,
                        it[5] as Boolean,
                        it[6] as Boolean,
                        it[7] as Boolean,
                        SEButtonStyle.entries[it[8] as Int],
                        TextRole.entries[it[9] as Int],
                        TextAlignment.entries[it[10] as Int],
                        it[11] as Int,
                        HapticChoice.entries[it[12] as Int],
                        (it.getOrNull(13) as? Boolean) ?: true,
                        (it.getOrNull(14) as? Boolean) ?: true,
                        (it.getOrNull(15) as? Boolean) ?: false,
                        (it.getOrNull(16) as? Boolean) ?: true,
                        (it.getOrNull(17) as? Boolean) ?: true,
                        (it.getOrNull(18) as? Boolean) ?: true,
                        (it.getOrNull(19) as? Boolean) ?: false,
                        (it.getOrNull(20) as? Boolean) ?: false,
                        (it.getOrNull(21) as? Boolean) ?: true,
                        (it.getOrNull(22) as? Boolean) ?: false,
                        SEButtonColor.entries[(it.getOrNull(23) as? Int) ?: 0],
                        (it.getOrNull(24) as? Boolean) ?: false,
                        SEAvatarSize.entries[(it.getOrNull(25) as? Int) ?: 0],
                        (it.getOrNull(26) as? Boolean) ?: false,
                    )
                },
            )
    }
}
