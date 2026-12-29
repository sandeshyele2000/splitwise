package com.spliteasy.storybook

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.spliteasy.designsystem.components.SEBottomSheet
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SECard
import com.spliteasy.designsystem.components.SEScaffold
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.components.SETopBar
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
fun StorybookScreen(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    haptics: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    textScale: TextScale,
    onTextScaleChange: (TextScale) -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf<ComponentStory?>(null) }
    var controlsOpen by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = selected != null && !controlsOpen) { selected = null }

    val story = selected
    if (story == null) {
        ComponentCatalog(onSelect = { selected = it })
    } else {
        key(story) {
            val defaultText = stringResource(R.string.sample_text)
            var options by
                rememberSaveable(stateSaver = StoryOptions.Saver) {
                    mutableStateOf(StoryOptions(defaultText))
                }
            var activations by rememberSaveable { mutableIntStateOf(0) }
            SEScaffold(
                topBar = { SETopBar(story.title, onBack = { selected = null }) },
                bottomBar = {
                    SEButton(
                        stringResource(R.string.controls),
                        { controlsOpen = true },
                        modifier =
                            Modifier.fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(SESpacing.screenPadding),
                    )
                },
            ) { padding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
                    contentPadding = PaddingValues(SESpacing.screenPadding),
                    verticalArrangement = Arrangement.spacedBy(SESpacing.sectionGap),
                ) {
                    item {
                        SEText(
                            stringResource(story.description),
                            color = SETheme.colors.onSurfaceVariant,
                        )
                    }
                    item {
                        SEText(
                            stringResource(R.string.preview),
                            style = SETheme.typography.titleMedium,
                        )
                    }
                    item {
                        SECard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .heightIn(min = StorybookTokens.previewHeight),
                                contentAlignment = Alignment.Center,
                            ) {
                                StoryPreview(story, options, { options = it }, { activations++ })
                            }
                        }
                    }
                    item {
                        SEText(
                            stringResource(R.string.event_count, activations),
                            style = SETheme.typography.labelLarge,
                        )
                    }
                }
            }
            if (controlsOpen) {
                SEBottomSheet(
                    stringResource(R.string.preview_controls),
                    onDismissRequest = { controlsOpen = false },
                ) { dismiss ->
                    Column(
                        modifier =
                            Modifier.heightIn(max = StorybookTokens.controlsMaxHeight)
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
                    ) {
                        StoryControls(
                            story,
                            options,
                            { options = it },
                            dark,
                            onDarkChange,
                            haptics,
                            onHapticsChange,
                            textScale,
                            onTextScaleChange,
                        )
                        SEButton(
                            stringResource(R.string.reset_controls),
                            {
                                options = StoryOptions(defaultText)
                                activations = 0
                            },
                            style = SEButtonStyle.Secondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SEButton(
                            stringResource(R.string.apply_controls),
                            dismiss,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComponentCatalog(onSelect: (ComponentStory) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val stories =
        ComponentStory.entries
            .map { it to stringResource(it.description) }
            .filter { (story, description) ->
                story.title.contains(query, true) || description.contains(query, true)
            }
    SEScaffold(topBar = { SETopBar(stringResource(R.string.showcase_title)) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            contentPadding = PaddingValues(SESpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
        ) {
            item {
                SETextField(
                    query,
                    { query = it },
                    labelText = stringResource(R.string.search_components),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                SEText(
                    pluralStringResource(R.plurals.component_count, stories.size, stories.size),
                    color = SETheme.colors.onSurfaceVariant,
                )
            }
            if (stories.isEmpty()) item { SEText(stringResource(R.string.no_components)) }
            items(stories, key = { it.first.name }) { (story, description) ->
                SECard(modifier = Modifier.fillMaxWidth(), onClick = { onSelect(story) }) {
                    SEText(story.title, style = SETheme.typography.titleMedium)
                    SEText(
                        description,
                        style = SETheme.typography.bodyMedium,
                        color = SETheme.colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatalogPreview() {
    SETheme { StorybookScreen(false, {}, true, {}, TextScale.System, {}) }
}
