package com.spliteasy.designsystem.components.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.spliteasy.designsystem.R
import com.spliteasy.designsystem.components.SEBottomSheet
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SEColorPicker
import com.spliteasy.designsystem.components.SEIconTabItem
import com.spliteasy.designsystem.components.SEIconTabs
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.opaqueHex
import com.spliteasy.designsystem.internal.SEPressable
import com.spliteasy.designsystem.theme.SETheme

private enum class AvatarCategory(val label: Int, val icon: Int) {
    Body(R.string.se_avatar_body, R.drawable.se_ic_avatar_body),
    Hair(R.string.se_avatar_hair, R.drawable.se_ic_avatar_hair),
    Eyes(R.string.se_avatar_expression, R.drawable.se_ic_avatar_eyes),
    Outfit(R.string.se_avatar_outfit, R.drawable.se_ic_avatar_outfit),
    Extras(R.string.se_avatar_accessory, R.drawable.se_ic_avatar_extras),
    Background(R.string.se_avatar_background, R.drawable.se_ic_avatar_background),
}

/** Controlled editor: the host owns draft persistence, Save, Cancel, and networking. */
@Composable
fun SEAvatarBuilder(
    config: SEAvatarConfig,
    onConfigChange: (SEAvatarConfig) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var colorPickerOpen by rememberSaveable { mutableStateOf(false) }
    var category by rememberSaveable { mutableStateOf(AvatarCategory.Body) }
    val spacing = SETheme.spacing
    val dimensions = SETheme.dimensions
    val colors = SETheme.avatarColors
    BoxWithConstraints(modifier.fillMaxSize()) {
        val previewHeight =
            minOf(
                    maxWidth,
                    maxHeight * SETheme.appearance.avatarPreviewHeightFraction,
                )
                .coerceAtLeast(dimensions.avatarPreviewMinimum)
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            SEAvatarStage(
                config,
                Modifier.fillMaxWidth().height(previewHeight).testTag("se_avatar_preview"),
            )
            SEIconTabs(
                AvatarCategory.entries.map {
                    SEIconTabItem(it, stringResource(it.label), painterResource(it.icon))
                },
                category,
                { category = it },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
            val options = avatarOptions(category, config)
            val colorOptions =
                when (category) {
                    AvatarCategory.Body -> SEAvatarSkin.entries.map { it to config.copy(skin = it) }
                    AvatarCategory.Eyes ->
                        SEAvatarEyeColor.entries.map { it to config.copy(eyeColor = it) }
                    AvatarCategory.Outfit ->
                        SEAvatarOutfitColor.entries.map { it to config.copy(outfitColor = it) }
                    else -> emptyList()
                }
            key(category) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(dimensions.avatarOption),
                    modifier = Modifier.fillMaxWidth().weight(1f).testTag("se_avatar_options"),
                    contentPadding = PaddingValues(spacing.large),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    verticalArrangement = Arrangement.spacedBy(spacing.small),
                ) {
                    if (category == AvatarCategory.Hair) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "hair_color_picker") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.small),
                            ) {
                                val hairColor = resolveAvatarHairColor(config, colors)
                                Box(
                                    Modifier.size(dimensions.touchTarget)
                                        .background(hairColor, SETheme.shapes.small)
                                )
                                SEText(
                                    hairColor.opaqueHex(),
                                    style = SETheme.typography.labelMedium,
                                )
                                SEButton(
                                    stringResource(R.string.se_avatar_hair_color),
                                    { colorPickerOpen = true },
                                    enabled = enabled,
                                    style = SEButtonStyle.Text,
                                    elevated = false,
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(spacing.small),
                                )
                            }
                        }
                    }
                    if (colorOptions.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SEText(
                                stringResource(
                                    when (category) {
                                        AvatarCategory.Body -> R.string.se_avatar_skin_color
                                        AvatarCategory.Eyes -> R.string.se_avatar_eye_color
                                        else -> R.string.se_avatar_outfit_color
                                    }
                                ),
                                style = SETheme.typography.labelLarge,
                            )
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                                rowItems(colorOptions, key = { it.first.id }) { (choice, candidate)
                                    ->
                                    val color =
                                        when (choice) {
                                            is SEAvatarSkin -> colors.skin.getValue(choice)
                                            is SEAvatarEyeColor -> colors.eyes.getValue(choice)
                                            is SEAvatarOutfitColor -> colors.outfit.getValue(choice)
                                            else -> colors.ink
                                        }
                                    AvatarSwatch(choice, color, candidate == config, enabled) {
                                        onConfigChange(candidate)
                                    }
                                }
                            }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SEText(
                            stringResource(
                                if (category == AvatarCategory.Eyes) R.string.se_avatar_expression
                                else category.label
                            ),
                            style = SETheme.typography.labelLarge,
                            modifier = Modifier.padding(top = spacing.small),
                        )
                    }
                    items(options, key = { "style_${it.first.id}" }) { (choice, candidate) ->
                        AvatarOption(
                            choice,
                            candidate == config,
                            enabled,
                            category == AvatarCategory.Outfit,
                            { onConfigChange(candidate) },
                        ) {
                            SEAvatar(
                                candidate,
                                Modifier.width(dimensions.avatarThumbnail),
                                contentDescription = null,
                                framing =
                                    if (
                                        category in
                                            setOf(
                                                AvatarCategory.Body,
                                                AvatarCategory.Outfit,
                                                AvatarCategory.Background,
                                            )
                                    )
                                        SEAvatarFraming.Full
                                    else SEAvatarFraming.Head,
                            )
                        }
                    }
                }
            }
        }
    }
    if (colorPickerOpen && enabled) {
        SEBottomSheet(stringResource(R.string.se_avatar_hair_color), { colorPickerOpen = false }) {
            Column(
                Modifier.heightIn(max = SETheme.dimensions.colorPickerMaxHeight)
                    .verticalScroll(rememberScrollState())
            ) {
                SEColorPicker(
                    resolveAvatarHairColor(config, colors),
                    { onConfigChange(config.copy(hairColorHex = it.opaqueHex())) },
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun avatarOptions(
    category: AvatarCategory,
    config: SEAvatarConfig,
): List<Pair<SEAvatarChoice, SEAvatarConfig>> =
    when (category) {
        AvatarCategory.Body -> SEAvatarBody.entries.map { it to config.copy(body = it) }
        AvatarCategory.Hair -> SEAvatarHair.entries.map { it to config.copy(hair = it) }
        AvatarCategory.Eyes -> SEAvatarExpression.entries.map { it to config.copy(expression = it) }
        AvatarCategory.Outfit ->
            SEAvatarOutfit.selectableEntries.map { it to config.copy(outfit = it) }
        AvatarCategory.Extras -> SEAvatarAccessory.entries.map { it to config.copy(accessory = it) }
        AvatarCategory.Background ->
            SEAvatarBackground.entries.map { it to config.copy(background = it) }
    }

@Composable
private fun AvatarOption(
    choice: SEAvatarChoice,
    selected: Boolean,
    enabled: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val label = stringResource(choice.label)
    val colors = SETheme.colors
    SEPressable(
        onClick = onClick,
        enabled = enabled,
        role = Role.RadioButton,
        face = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
        edge = Color.Transparent,
        border = if (selected) colors.secondary else Color.Transparent,
        shape = SETheme.shapes.medium,
        depth = SETheme.spacing.none,
        modifier =
            Modifier.fillMaxWidth().semantics {
                this.selected = selected
                contentDescription = label
            },
    ) {
        Column(
            Modifier.padding(SETheme.spacing.small),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SETheme.spacing.small),
        ) {
            content()
            if (showLabel)
                SEText(
                    label,
                    textAlign = TextAlign.Center,
                    style = SETheme.typography.labelMedium,
                    color = if (selected) colors.onSecondaryContainer else colors.onSurface,
                )
        }
    }
}

@Composable
private fun AvatarSwatch(
    choice: SEAvatarChoice,
    color: Color,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(choice.label)
    SEPressable(
        onClick = onClick,
        enabled = enabled,
        role = Role.RadioButton,
        face =
            if (selected) SETheme.colors.secondaryContainer
            else SETheme.colors.surfaceContainerLowest,
        edge = Color.Transparent,
        border = if (selected) SETheme.colors.secondary else SETheme.colors.outlineVariant,
        shape = SETheme.shapes.small,
        depth = SETheme.spacing.none,
        modifier =
            Modifier.size(SETheme.dimensions.touchTarget).semantics {
                this.selected = selected
                contentDescription = label
            },
    ) {
        Box(
            Modifier.size(SETheme.dimensions.avatarSwatch)
                .background(color, SETheme.shapes.extraSmall)
        )
    }
}
