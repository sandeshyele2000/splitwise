package com.sandesh.spliteasy.ui.theme

import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandContrastTest {
    @Test
    fun brandTextHasAccessibleContrastInBothThemes() {
        for (colors in listOf(SplitEasyLightColors, SplitEasyDarkColors)) {
            for ((foreground, background) in
                listOf(
                    colors.onPrimary to colors.primary,
                    colors.onPrimaryContainer to colors.primaryContainer,
                    colors.primary to colors.primaryContainer,
                    colors.tertiary to colors.surface,
                    colors.onTertiaryContainer to colors.tertiaryContainer,
                )) {
                val light = maxOf(foreground.luminance(), background.luminance())
                val dark = minOf(foreground.luminance(), background.luminance())
                assertTrue(
                    "Brand text needs 4.5:1 contrast",
                    (light + 0.05f) / (dark + 0.05f) >= 4.5f,
                )
            }
        }
    }
}
