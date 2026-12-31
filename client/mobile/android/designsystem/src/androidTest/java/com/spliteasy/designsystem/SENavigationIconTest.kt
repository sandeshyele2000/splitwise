package com.spliteasy.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.spliteasy.designsystem.components.SEIcon
import com.spliteasy.designsystem.components.SENavigationIcon
import com.spliteasy.designsystem.components.seNavigationIcon
import com.spliteasy.designsystem.theme.SENavigationColors
import com.spliteasy.designsystem.theme.SETheme
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SENavigationIconTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun resourceArtworkSupportsRuntimePaletteOverrides() {
        val blue = Color(0xFFCD39E8)
        compose.setContent {
            SETheme(navigationColors = SENavigationColors(blue = blue)) {
                Row {
                    SENavigationIcon.entries.forEach { icon ->
                        SEIcon(
                            seNavigationIcon(icon),
                            null,
                            Modifier.testTag(icon.name),
                            tint = Color.Unspecified,
                        )
                    }
                }
            }
        }
        SENavigationIcon.entries.forEach { icon ->
            val pixels = compose.onNodeWithTag(icon.name).captureToImage().toPixelMap()
            var recolored = 0
            for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                if (pixels[x, y].toArgb() == blue.toArgb()) recolored++
            }
            assertTrue("${icon.name} must apply the runtime palette", recolored > 0)
        }
    }

    @Test
    fun everyIconHasDistinctVisibleArtworkInBothThemesAndSelectionStates() {
        val backgrounds = mutableMapOf<String, Color>()
        compose.setContent {
            Column {
                for (dark in listOf(false, true)) {
                    SETheme(darkTheme = dark) {
                        for (selected in listOf(false, true)) {
                            Row {
                                SENavigationIcon.entries.forEach { icon ->
                                    IconExample(icon, dark, selected, backgrounds)
                                }
                            }
                        }
                    }
                }
            }
        }
        backgrounds.forEach { (tag, background) ->
            val pixels = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
            val lightTag = tag.replace("-true-", "-false-")
            val light = compose.onNodeWithTag(lightTag).captureToImage().toPixelMap()
            val point =
                when {
                    tag.startsWith("Home") -> 7 to 17
                    tag.startsWith("Groups") -> 7 to 18
                    tag.startsWith("Activity") -> 5 to 10
                    else -> 3 to 12
                }
            assertEquals(
                "$tag must keep the illustration color in either theme",
                light[light.width * point.first / 24, light.height * point.second / 24].toArgb(),
                pixels[pixels.width * point.first / 24, pixels.height * point.second / 24].toArgb(),
            )
            if (tag.startsWith("Account")) {
                assertEquals(
                    "The person must be clipped by its circle",
                    background.toArgb(),
                    pixels[pixels.width * 4 / 24, pixels.height * 21 / 24].toArgb(),
                )
            }
            val base = background.luminance()
            var visible = 0
            for (y in 0 until pixels.height) for (x in 0 until pixels.width) {
                val ink = pixels[x, y].luminance()
                if ((max(ink, base) + .05f) / (min(ink, base) + .05f) >= 3f) visible++
            }
            assertTrue(
                "$tag must remain distinguishable from its background",
                visible > pixels.width,
            )
        }
    }

    @Composable
    private fun IconExample(
        icon: SENavigationIcon,
        dark: Boolean,
        selected: Boolean,
        backgrounds: MutableMap<String, Color>,
    ) {
        val tag = "$icon-$dark-$selected"
        val background =
            if (selected) SETheme.colors.secondaryContainer
            else SETheme.colors.surfaceContainerLowest
        backgrounds[tag] = background
        SEIcon(
            seNavigationIcon(icon),
            icon.name,
            Modifier.background(background).testTag(tag),
            tint = Color.Unspecified,
            size = SETheme.dimensions.navigationIcon,
        )
    }
}
