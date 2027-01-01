package com.sandesh.spliteasy.feature.guidance

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.sandesh.spliteasy.feature.groups.GroupsScreen
import com.sandesh.spliteasy.feature.groups.GroupsUiState
import com.sandesh.spliteasy.feature.home.HomeScreen
import com.sandesh.spliteasy.feature.home.HomeUiState
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FirstUseJourneyTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun homeGuideFinishesWithoutNavigatingOrMutatingExpenses() {
        var dismissed = 0
        var navigation = 0
        compose.setContent {
            var visible by remember { mutableStateOf(true) }
            SplitEasyTheme {
                HomeScreen(
                    HomeUiState(),
                    {},
                    { navigation++ },
                    showFirstUse = visible,
                    onDismissFirstUse = {
                        dismissed++
                        visible = false
                    },
                )
            }
        }
        compose.onNodeWithText("Your recent activity").assertIsDisplayed()
        compose.onNodeWithText("NEXT").performClick()
        compose.onNodeWithText("Your spending, together").assertIsDisplayed()
        compose.onNodeWithText("DONE").performClick()
        compose.onNodeWithText("Your spending, together").assertDoesNotExist()
        assertEquals(1, dismissed)
        assertEquals(0, navigation)
        compose.onNodeWithText("View activity", ignoreCase = true).performScrollTo().performClick()
        assertEquals(1, navigation)
    }

    @Test
    fun groupsGuideCanBeSkippedAndLeavesItsActionUsable() {
        var tapped = 0
        compose.setContent {
            var visible by remember { mutableStateOf(true) }
            SplitEasyTheme {
                GroupsScreen(
                    GroupsUiState(),
                    {},
                    {},
                    {},
                    floatingActionButton = { PopKitButton("Add", { tapped++ }) },
                    showFirstUse = visible,
                    onDismissFirstUse = { visible = false },
                )
            }
        }
        compose.onNodeWithText("Create your shared space").assertIsDisplayed()
        compose.onNodeWithText("Skip these tips").performClick()
        compose.onNodeWithText("Create your shared space").assertDoesNotExist()
        compose.onNodeWithText("ADD").performClick()
        assertEquals(1, tapped)
    }

    @Test
    fun ledgerGuideRemainsUsableInDarkThemeAtLargeText() {
        var dismissed = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SplitEasyTheme(darkTheme = true) {
                    FirstUseTip(FirstUseGuide.Ledger, true, { dismissed++ }) {
                        PopKitText("Group sections")
                    }
                }
            }
        }
        compose.onNodeWithText("Add your first expense").assertIsDisplayed()
        compose.onNodeWithText("NEXT").performClick()
        compose.onNodeWithText("See who owes what").assertIsDisplayed()
        compose.onNodeWithText("NEXT").performClick()
        compose.onNodeWithText("Bring everyone together").assertIsDisplayed()
        compose.onNodeWithText("DONE").performClick()
        assertEquals(1, dismissed)
    }
}
