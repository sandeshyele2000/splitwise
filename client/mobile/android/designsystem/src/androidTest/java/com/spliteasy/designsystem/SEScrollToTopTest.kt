package com.spliteasy.designsystem

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import com.spliteasy.designsystem.components.SEFab
import com.spliteasy.designsystem.components.SEFabAction
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.rememberSEScrollToTopAction
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SEScrollToTopTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun shortColumnShowsActionBeforeScrollingAWholeViewport() {
        lateinit var scroll: ScrollState
        compose.setContent {
            scroll = rememberScrollState()
            SETheme {
                SEScreen("Short form", scrollToTop = rememberSEScrollToTopAction(scroll)) {
                    Column(Modifier.height(240.dp).verticalScroll(scroll)) {
                        repeat(5) { SEText("Short $it", Modifier.height(60.dp)) }
                    }
                }
            }
        }
        compose.onNodeWithText("Short 4").performScrollTo()
        compose.runOnIdle { assertTrue(scroll.value in 1 until scroll.viewportSize) }
        compose.onNodeWithContentDescription("Scroll to top").performClick()
        compose.waitUntil(5000) { scroll.value == 0 }
    }

    @Test
    fun columnShowsActionAfterScrollingAndReturnsToTop() {
        lateinit var scroll: ScrollState
        compose.setContent {
            scroll = rememberScrollState()
            SETheme {
                SEScreen(
                    "List",
                    scrollToTop = rememberSEScrollToTopAction(scroll),
                    floatingActionButton = { SEFab("Add", listOf(SEFabAction("Create") {})) },
                ) {
                    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                        repeat(80) { SEText("Item $it", Modifier.height(48.dp)) }
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Scroll to top").assertDoesNotExist()
        compose.onNodeWithText("Add").assertDoesNotExist()
        compose.onNodeWithText("Item 79").performScrollTo()
        val arrow =
            compose.onNodeWithContentDescription("Scroll to top").fetchSemanticsNode().boundsInRoot
        val fab = compose.onNodeWithContentDescription("Add").fetchSemanticsNode().boundsInRoot
        assertTrue("Scroll action should sit above the FAB", arrow.bottom <= fab.top)
        compose.onNodeWithContentDescription("Scroll to top").performClick()
        compose.waitUntil(timeoutMillis = 5_000) { scroll.value == 0 }
        compose.onNodeWithContentDescription("Scroll to top").assertDoesNotExist()
    }

    @Test
    fun lazyListReturnsToFirstItem() {
        lateinit var scroll: LazyListState
        compose.setContent {
            scroll = rememberLazyListState()
            SETheme {
                SEScreen("List", scrollToTop = rememberSEScrollToTopAction(scroll)) {
                    LazyColumn(Modifier.fillMaxSize().testTag("list"), state = scroll) {
                        items(80) { SEText("Item $it", Modifier.height(48.dp)) }
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Scroll to top").assertDoesNotExist()
        compose.onNodeWithTag("list").performScrollToIndex(79)
        compose.onNodeWithContentDescription("Scroll to top").performClick()
        compose.waitUntil(timeoutMillis = 5_000) {
            scroll.firstVisibleItemIndex == 0 && scroll.firstVisibleItemScrollOffset == 0
        }
    }
}
