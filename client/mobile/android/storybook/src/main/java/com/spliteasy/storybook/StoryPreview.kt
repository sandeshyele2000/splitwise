package com.spliteasy.storybook

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.R as DesignSystemR
import com.spliteasy.designsystem.components.*
import com.spliteasy.designsystem.components.SEAccordion
import com.spliteasy.designsystem.components.SECategoryIcon
import com.spliteasy.designsystem.components.SELineChart
import com.spliteasy.designsystem.components.SELineChartItem
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarBuilder
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarExpression
import com.spliteasy.designsystem.components.avatar.SEAvatarFraming
import com.spliteasy.designsystem.components.avatar.SEAvatarGroup
import com.spliteasy.designsystem.components.avatar.SEAvatarHairColor
import com.spliteasy.designsystem.components.avatar.SEAvatarLabel
import com.spliteasy.designsystem.components.avatar.SEAvatarSize
import com.spliteasy.designsystem.components.avatar.SEAvatarSkin
import com.spliteasy.designsystem.components.avatar.SEAvatarStage
import com.spliteasy.designsystem.components.seCategoryIcon
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme
import java.time.LocalDate
import java.util.Locale

@Composable
fun StoryPreview(
    story: ComponentStory,
    options: StoryOptions,
    onChange: (StoryOptions) -> Unit,
    onActivate: () -> Unit,
) {
    val primaryIcon = painterResource(R.drawable.ic_groups)
    when (story) {
        ComponentStory.Accordion ->
            SEAccordion(
                options.text,
                options.checked,
                { onChange(options.copy(checked = it)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = options.enabled,
            ) {
                SEText(stringResource(R.string.card_body))
                SEButton(stringResource(R.string.primary_button), onActivate, elevated = false)
            }
        ComponentStory.LineChart ->
            SELineChart(
                listOf(
                    SELineChartItem("1", .2f, "20"),
                    SELineChartItem("2", .8f, "80"),
                    SELineChartItem("3", .4f, "40"),
                    SELineChartItem("4", 1f, "100"),
                ),
                maximumLabel = "100",
                minimumLabel = "0",
                modifier = Modifier.fillMaxWidth(),
            )
        ComponentStory.CategoryIcon ->
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(SESpacing.small),
            ) {
                SECategoryIcon.entries.forEach { icon ->
                    SEIcon(seCategoryIcon(icon), icon.name, tint = Color.Unspecified)
                }
            }
        ComponentStory.Banner -> SEBanner(stringResource(R.string.story_banner_message))
        ComponentStory.QrCode ->
            SEQrCode(
                "https://example.com/invite/${if (options.checked) "group" else "friend"}/" +
                    "a".repeat(43),
                stringResource(R.string.story_qr),
            )
        ComponentStory.ColorPicker -> {
            val initial = SETheme.avatarColors.hair.getValue(SEAvatarHairColor.Ink)
            var colorHex by rememberSaveable { mutableStateOf<String?>(null) }
            val color = colorHex?.let { Color(AndroidColor.parseColor(it)) } ?: initial
            SEColorPicker(
                color,
                {
                    colorHex = String.format(Locale.ROOT, "#%06X", it.toArgb() and 0xFFFFFF)
                    onActivate()
                },
                Modifier.fillMaxWidth(),
                options.enabled,
            )
        }
        ComponentStory.AvatarStage ->
            SEAvatarStage(
                SEAvatarConfig(),
                Modifier.fillMaxWidth().height(StorybookTokens.viewportHeight),
                onClick = onActivate,
                enabled = options.enabled,
            )
        ComponentStory.Avatar -> {
            val config =
                SEAvatarConfig(
                    expression =
                        SEAvatarExpression.entries[
                                options.selection % SEAvatarExpression.entries.size]
                )
            SEAvatar(
                config,
                size = options.avatarSize,
                framing = if (options.cropAvatar) SEAvatarFraming.Head else SEAvatarFraming.Full,
            )
        }
        ComponentStory.AvatarGroup ->
            SEAvatarGroup(
                SEAvatarSkin.entries.take(3).map { SEAvatarConfig(skin = it) },
                description = stringResource(R.string.story_avatar_group),
                totalCount = if (options.checked) 8 else 3,
                size = options.avatarSize,
                framing = if (options.cropAvatar) SEAvatarFraming.Head else SEAvatarFraming.Full,
            )
        ComponentStory.AvatarLabel ->
            Column(verticalArrangement = Arrangement.spacedBy(SETheme.spacing.large)) {
                SEAvatarLabel(
                    options.text,
                    supportingText = stringResource(R.string.story_member_role),
                )
                SECheckbox(
                    options.checked,
                    {
                        onChange(options.copy(checked = it))
                        onActivate()
                    },
                    label = options.text,
                    enabled = options.enabled,
                    leadingContent = {
                        SEAvatar(
                            SEAvatarConfig(),
                            Modifier.size(SETheme.dimensions.memberAvatar),
                            null,
                            framing = SEAvatarFraming.Full,
                        )
                    },
                )
            }
        ComponentStory.AvatarBuilder -> {
            var config by
                rememberSaveable(stateSaver = SEAvatarConfig.Saver) {
                    mutableStateOf(SEAvatarConfig())
                }
            SEAvatarBuilder(
                config,
                {
                    config = it
                    onActivate()
                },
                Modifier.fillMaxWidth().height(StorybookTokens.avatarBuilderHeight),
                enabled = options.enabled,
            )
        }
        ComponentStory.Fab ->
            SEFab(
                label = options.text,
                actions =
                    listOf(
                        SEFabAction(stringResource(R.string.fab_new_group), onActivate),
                        SEFabAction(stringResource(R.string.fab_new_expense), onActivate),
                    ),
            )
        ComponentStory.SlideButton ->
            Column {
                key(options.selection, options.enabled, options.text) {
                    SESlideButton(options.text, onActivate, enabled = options.enabled)
                }
                SEButton(
                    stringResource(R.string.slide_reset),
                    {
                        onChange(options.copy(selection = options.selection + 1))
                    },
                    style = SEButtonStyle.Text,
                )
            }
        ComponentStory.Button ->
            SEButton(
                options.text,
                onActivate,
                enabled = options.enabled,
                loading = options.loading,
                style = options.style,
                modifier = Modifier.fillMaxWidth(),
                elevated = options.elevated,
                shine = options.shine,
                face = if (options.softFace) SEButtonFace.Soft else SEButtonFace.Solid,
                color = options.buttonColor,
                leadingIcon = if (options.showLeft) ({ SEIcon(primaryIcon, null) }) else null,
                trailingIcon =
                    if (options.showRight)
                        ({
                            SEIcon(
                                painterResource(DesignSystemR.drawable.se_ic_calendar_next),
                                null,
                            )
                        })
                    else null,
                hapticFeedback =
                    when (options.haptic) {
                        HapticChoice.Tap -> HapticFeedbackType.VirtualKey
                        HapticChoice.None -> null
                        HapticChoice.Success -> HapticFeedbackType.Confirm
                        HapticChoice.Error -> HapticFeedbackType.Reject
                    },
            )
        ComponentStory.Text ->
            SEText(
                options.text,
                modifier = Modifier.fillMaxWidth(),
                style =
                    when (options.textRole) {
                        TextRole.Body -> SETheme.typography.bodyLarge
                        TextRole.Title -> SETheme.typography.titleLarge
                        TextRole.Headline -> SETheme.typography.headlineLarge
                        TextRole.Label -> SETheme.typography.labelLarge
                    },
                textAlign =
                    when (options.alignment) {
                        TextAlignment.Start -> TextAlign.Start
                        TextAlignment.Center -> TextAlign.Center
                        TextAlignment.End -> TextAlign.End
                    },
            )
        ComponentStory.Checkbox ->
            SECheckbox(
                options.checked,
                {
                    onChange(options.copy(checked = it))
                    onActivate()
                },
                label = options.text.takeIf { options.showLabel },
                enabled = options.enabled,
            )
        ComponentStory.Switch ->
            SESwitch(
                options.checked,
                {
                    onChange(options.copy(checked = it))
                    onActivate()
                },
                label = options.text.takeIf { options.showLabel },
                enabled = options.enabled,
            )
        ComponentStory.TextArea ->
            SETextArea(
                options.text,
                { onChange(options.copy(text = it)) },
                label = stringResource(R.string.story_notes_label),
                maxCharacters = 5000,
                enabled = options.enabled,
                readOnly = options.readOnly,
                isError = options.error,
                modifier = Modifier.fillMaxWidth(),
            )
        ComponentStory.TextField ->
            SETextField(
                options.text,
                { onChange(options.copy(text = it)) },
                enabled = options.enabled,
                readOnly = options.readOnly,
                isError = options.error,
                labelText = stringResource(R.string.name_label),
                supportingText = {
                    if (options.error) SEText(stringResource(R.string.field_error))
                },
                modifier = Modifier.fillMaxWidth(),
            )
        ComponentStory.Select -> {
            val labels =
                listOf(
                    stringResource(R.string.option_small),
                    stringResource(R.string.option_medium),
                    stringResource(R.string.option_large),
                )
            SESelect(
                stringResource(R.string.select_label),
                labels.indices.toList(),
                options.selection,
                {
                    onChange(options.copy(selection = it))
                    onActivate()
                },
                { labels[it] },
                modifier = Modifier.fillMaxWidth(),
                enabled = options.enabled,
            )
        }
        ComponentStory.PlanCard ->
            SEPlanCard(
                stringResource(R.string.plan_title),
                listOf(
                    stringResource(R.string.plan_benefit_one),
                    stringResource(R.string.plan_benefit_two),
                ),
                stringResource(R.string.plan_action),
                onActivate,
                modifier = Modifier.fillMaxWidth(),
                offer = stringResource(R.string.plan_offer),
                enabled = options.enabled,
                illustration = { SEAvatar(SEAvatarConfig(), size = SEAvatarSize.Medium) },
            )
        ComponentStory.Card ->
            SECard(
                modifier = Modifier.fillMaxWidth(),
                enabled = options.enabled,
                onClick = if (options.interactive) onActivate else null,
            ) {
                SEText(options.text, style = SETheme.typography.titleMedium)
                SEText(stringResource(R.string.card_body), color = SETheme.colors.onSurfaceVariant)
            }
        ComponentStory.BottomSheet -> SheetPreview(options, onActivate)
        ComponentStory.Modal -> ModalPreview(options, onActivate)
        ComponentStory.PieChart ->
            SEPieChart(
                listOf(
                    SEPieChartItem(stringResource(R.string.chart_food), .5f, "50%"),
                    SEPieChartItem(stringResource(R.string.chart_transport), .3f, "30%"),
                    SEPieChartItem(stringResource(R.string.chart_other), .2f, "20%"),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        ComponentStory.BarChart ->
            SEBarChart(
                items =
                    listOf(
                        SEBarChartItem(stringResource(R.string.chart_food), .5f, "50%"),
                        SEBarChartItem(stringResource(R.string.chart_transport), .3f, "30%"),
                        SEBarChartItem(stringResource(R.string.chart_other), .2f, "20%"),
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
        ComponentStory.Tabs,
        ComponentStory.IconTabs -> {
            val labels =
                listOf(
                    stringResource(R.string.components),
                    stringResource(R.string.foundations),
                    stringResource(R.string.more_tab),
                )
            if (story == ComponentStory.IconTabs)
                SEIconTabs(
                    items =
                        labels.mapIndexed { index, label ->
                            SEIconTabItem(
                                index,
                                label,
                                primaryIcon,
                                index != 2 || !options.disableLastTab,
                            )
                        },
                    selected = options.selection,
                    onSelect = {
                        onChange(options.copy(selection = it))
                        onActivate()
                    },
                    enabled = options.enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            else
                SETabs(
                    items =
                        labels.mapIndexed { index, label ->
                            SETabItem(index, label, enabled = index != 2 || !options.disableLastTab)
                        },
                    selected = options.selection,
                    enabled = options.enabled,
                    onSelect = {
                        onChange(options.copy(selection = it))
                        onActivate()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
        }
        ComponentStory.BottomBar -> ExampleBottomBar(options, onChange, onActivate)
        ComponentStory.TopBar ->
            SETopBar(
                left = {
                    if (options.showLeft)
                        SEIconButton(
                            primaryIcon,
                            stringResource(R.string.left_action),
                            onActivate,
                            enabled = options.enabled,
                        )
                },
                center = {
                    if (options.customCenter)
                        SETextField(
                            options.text,
                            { onChange(options.copy(text = it)) },
                            labelText = stringResource(R.string.search_components),
                            enabled = options.enabled,
                        )
                    else SEText(options.text, style = SETheme.typography.titleMedium, maxLines = 2)
                },
                right = {
                    if (options.showRight)
                        SEButton(
                            stringResource(R.string.sheet_done),
                            onActivate,
                            style = SEButtonStyle.Text,
                            enabled = options.enabled,
                        )
                },
            )
        ComponentStory.Icon -> SEIcon(primaryIcon, options.text)
        ComponentStory.Calendar -> {
            var selected by rememberSaveable { mutableStateOf("2026-12-10") }
            SECalendar(
                selectedDate = LocalDate.parse(selected),
                onDateSelected = {
                    selected = it.toString()
                    onActivate()
                },
                expanded = options.interactive,
                onExpandedChange = { onChange(options.copy(interactive = it)) },
                activeDays = setOf(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 15)),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ComponentStory.Illustration ->
            SEIllustration(
                painterResource(R.drawable.sample_illustration),
                contentDescription = options.text.takeIf { options.showLabel },
                animateEntrance = options.interactive,
                size =
                    when (options.selection) {
                        0 -> SETheme.dimensions.illustrationCompact
                        2 -> SETheme.dimensions.illustrationHero
                        else -> SETheme.dimensions.illustration
                    },
            )
        ComponentStory.IconButton ->
            SEIconButton(
                primaryIcon,
                options.text,
                onActivate,
                enabled = options.enabled,
                elevated = options.elevated,
            )
        ComponentStory.Progress -> SEProgressIndicator()
        ComponentStory.Divider -> SEDivider(modifier = Modifier.fillMaxWidth())
        ComponentStory.Scaffold ->
            Box(Modifier.fillMaxWidth().height(StorybookTokens.viewportHeight)) {
                SEScaffold(
                    topBar = { SETopBar(options.text) },
                    bottomBar = { ExampleBottomBar(options, onChange, onActivate) },
                ) { padding ->
                    Column(
                        Modifier.padding(padding)
                            .consumeWindowInsets(padding)
                            .padding(SESpacing.large),
                        verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
                    ) {
                        SEText(stringResource(R.string.card_body))
                        SEButton(stringResource(R.string.primary_button), onActivate)
                    }
                }
            }
        ComponentStory.Snackbar -> SnackBarPreview(options, onActivate)
        ComponentStory.Carousel -> CarouselPreview(options, onActivate)
        ComponentStory.Tooltip -> TooltipPreview(options, onActivate)
        ComponentStory.Ftuj -> FtujPreview(options, onActivate)
        ComponentStory.Screen ->
            Box(Modifier.fillMaxWidth().height(StorybookTokens.viewportHeight)) {
                SEScreen(
                    title = options.text,
                    onBack = if (options.showLeft) onActivate else null,
                    isRefreshing = options.loading,
                    refreshEnabled = options.enabled,
                    onRefresh = if (options.interactive) onActivate else null,
                ) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(5) {
                            SEText(
                                stringResource(R.string.screen_scroll_hint),
                                Modifier.padding(SESpacing.large),
                            )
                        }
                    }
                }
            }
    }
}

@Composable
private fun ExampleBottomBar(
    options: StoryOptions,
    onChange: (StoryOptions) -> Unit,
    onActivate: () -> Unit,
) {
    SEBottomBar(
        items =
            buildList {
                add(
                    SENavigationItem(
                        0,
                        stringResource(R.string.components),
                        seNavigationIcon(SENavigationIcon.Groups),
                        preserveIconColors = true,
                    )
                )
                add(
                    SENavigationItem(
                        1,
                        stringResource(R.string.foundations),
                        seNavigationIcon(SENavigationIcon.Account),
                        preserveIconColors = true,
                        enabled = !options.disableLastTab || options.extraTab,
                    )
                )
                if (options.extraTab)
                    add(
                        SENavigationItem(
                            2,
                            stringResource(R.string.more_tab),
                            seNavigationIcon(SENavigationIcon.Groups),
                            preserveIconColors = true,
                            enabled = !options.disableLastTab,
                        )
                    )
            },
        selected = options.selection,
        enabled = options.enabled,
        showLabels = options.showLabel,
        onSelect = {
            onChange(options.copy(selection = it))
            onActivate()
        },
    )
}

@Composable
private fun SheetPreview(options: StoryOptions, onActivate: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var note by rememberSaveable { mutableStateOf("") }
    SEButton(
        stringResource(R.string.open_sheet),
        {
            open = true
            onActivate()
        },
        modifier = Modifier.fillMaxWidth(),
    )
    if (open) {
        SEBottomSheet(options.text, onDismissRequest = { open = false }) { dismiss ->
            SEText(stringResource(R.string.sheet_body))
            SETextField(
                note,
                { note = it },
                labelText = stringResource(R.string.sheet_note),
                modifier = Modifier.fillMaxWidth(),
            )
            SEButton(
                stringResource(R.string.sheet_done),
                dismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ModalPreview(options: StoryOptions, onActivate: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    SEButton(
        stringResource(R.string.open_modal),
        { open = true },
        modifier = Modifier.fillMaxWidth(),
    )
    if (open) {
        SEModal(
            title = options.text,
            onDismissRequest = { open = false },
            dismissOnBackPress = options.dismissOnBack,
            dismissOnClickOutside = options.dismissOnOutside,
            showCloseButton = options.showClose,
            actions = {
                SEButton(
                    stringResource(R.string.cancel_modal),
                    { open = false },
                    style = SEButtonStyle.Text,
                )
                SEButton(
                    stringResource(R.string.confirm_modal),
                    {
                        onActivate()
                        open = false
                    },
                )
            },
        ) {
            SEText(stringResource(R.string.modal_body))
        }
    }
}
