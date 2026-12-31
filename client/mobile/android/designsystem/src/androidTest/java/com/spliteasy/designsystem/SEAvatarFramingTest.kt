package com.spliteasy.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.avatar.SEAvatar
import com.spliteasy.designsystem.components.avatar.SEAvatarConfig
import com.spliteasy.designsystem.components.avatar.SEAvatarFraming
import com.spliteasy.designsystem.components.avatar.SEAvatarGroup
import com.spliteasy.designsystem.components.avatar.SEAvatarSize
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SEAvatarFramingTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun avatarAndGroupPresetsScaleFromSmallToLarge() {
        compose.setContent {
            SETheme {
                Column {
                    SEAvatarSize.entries.forEach { size ->
                        SEAvatar(SEAvatarConfig(), Modifier.testTag(size.name), size = size)
                    }
                    SEAvatarGroup(
                        List(2) { SEAvatarConfig() },
                        "Small group",
                        size = SEAvatarSize.Small,
                    )
                    SEAvatarGroup(
                        List(2) { SEAvatarConfig() },
                        "Medium group",
                        size = SEAvatarSize.Medium,
                    )
                }
            }
        }
        fun width(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.width
        assertTrue(width("Small") < width("Medium"))
        assertTrue(width("Medium") < width("Large"))
        val small =
            compose
                .onNodeWithContentDescription("Small group")
                .fetchSemanticsNode()
                .boundsInRoot
                .width
        val medium =
            compose
                .onNodeWithContentDescription("Medium group")
                .fetchSemanticsNode()
                .boundsInRoot
                .width
        assertTrue(small < medium)
    }

    @Test
    fun defaultIsFullCircularArtworkAndCroppedModeRemainsAvailable() {
        var background = 0
        compose.setContent {
            SETheme(darkTheme = false) {
                val config = SEAvatarConfig()
                background = SETheme.avatarColors.background.getValue(config.background).toArgb()
                Column {
                    SEAvatar(config, Modifier.width(120.dp).testTag("default"))
                    SEAvatar(
                        config,
                        Modifier.width(120.dp).testTag("full"),
                        framing = SEAvatarFraming.Full,
                    )
                    SEAvatar(
                        config,
                        Modifier.width(120.dp).testTag("cropped"),
                        framing = SEAvatarFraming.Head,
                    )
                }
            }
        }
        val default = compose.onNodeWithTag("default").captureToImage()
        val full = compose.onNodeWithTag("full").captureToImage()
        val cropped = compose.onNodeWithTag("cropped").captureToImage()
        assertEquals(default.width, default.height)
        assertEquals(default.width, cropped.width)
        val a = default.toPixelMap()
        val b = full.toPixelMap()
        val c = cropped.toPixelMap()
        var fullMatches = 0
        var croppedDifferences = 0
        for (y in 0 until default.height) {
            for (x in 0 until default.width) {
                if (a[x, y] == b[x, y]) fullMatches++
                if (a[x, y] != c[x, y]) croppedDifferences++
            }
        }
        val pixels = default.width * default.height
        assertTrue("Default should render the full framing", fullMatches > pixels * .98f)
        assertTrue("Cropped framing should remain distinct", croppedDifferences > pixels * .05f)
        assertNotEquals("Circle corners must be clipped", background, a[0, 0].toArgb())
        assertEquals(background, a[default.width / 2, 1].toArgb())
    }

    @Test
    fun avatarGroupOverlapsItsCirclesAndKeepsOneAccessibleDescription() {
        var separateWidth = 0f
        compose.setContent {
            SETheme {
                separateWidth =
                    with(LocalDensity.current) {
                        (SETheme.dimensions.avatarGroup * 4).toPx()
                    }
                SEAvatarGroup(List(3) { SEAvatarConfig() }, "Eight members", totalCount = 8)
            }
        }
        val group = compose.onNodeWithContentDescription("Eight members").assertIsDisplayed()
        assertTrue(
            "Avatars and the count should overlap",
            group.fetchSemanticsNode().boundsInRoot.width < separateWidth,
        )
    }

    @Test
    fun croppedGroupsAndLargeOverflowCountsRemainSupported() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SETheme(darkTheme = true) {
                    SEAvatarGroup(
                        List(3) { SEAvatarConfig() },
                        "100 members",
                        totalCount = 100,
                        framing = SEAvatarFraming.Head,
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("100 members").assertIsDisplayed()
    }
}
