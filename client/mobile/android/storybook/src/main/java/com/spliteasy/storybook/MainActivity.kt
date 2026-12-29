package com.spliteasy.storybook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.spliteasy.designsystem.theme.SETheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var dark by rememberSaveable { mutableStateOf(systemDark) }
            var haptics by rememberSaveable { mutableStateOf(true) }
            var textScale by rememberSaveable { mutableStateOf(TextScale.System) }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides
                    Density(density.density, density.fontScale * textScale.multiplier)
            ) {
                SETheme(darkTheme = dark, hapticsEnabled = haptics) {
                    StorybookScreen(
                        dark = dark,
                        onDarkChange = { dark = it },
                        haptics = haptics,
                        onHapticsChange = { haptics = it },
                        textScale = textScale,
                        onTextScaleChange = { textScale = it },
                    )
                }
            }
        }
    }
}
