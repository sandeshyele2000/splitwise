package com.spliteasy.designsystem

import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Rule
import org.junit.Test

class SEButtonTextCaseTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun primaryIsUppercaseAndSupportingButtonsKeepTheirLabels() {
        compose.setContent {
            SETheme {
                Column {
                    SEButton("Save expense", {})
                    SEButton("Save expense", {}, style = SEButtonStyle.Secondary)
                    SEButton("Save expense", {}, style = SEButtonStyle.Text)
                }
            }
        }
        compose.onNodeWithText("SAVE EXPENSE").assertExists()
        compose.onAllNodesWithText("Save expense").assertCountEquals(2)
    }

    @Test
    fun casingUsesTheActiveLocale() {
        compose.setContent {
            val configuration =
                Configuration(LocalConfiguration.current).apply {
                    setLocales(LocaleList.forLanguageTags("tr-TR"))
                }
            CompositionLocalProvider(LocalConfiguration provides configuration) {
                SETheme { SEButton("iş", {}) }
            }
        }
        compose.onNodeWithText("İŞ").assertExists()
    }
}
