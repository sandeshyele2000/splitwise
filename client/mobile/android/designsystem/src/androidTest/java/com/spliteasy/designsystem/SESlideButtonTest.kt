package com.spliteasy.designsystem

import android.view.KeyEvent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import com.spliteasy.designsystem.components.SESlideButton
import com.spliteasy.designsystem.theme.SETheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SESlideButtonTest {
    @get:Rule val compose = createComposeRule()
    private var confirmations = 0

    private fun show(enabled: Boolean = true, rtl: Boolean = false) {
        compose.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                SETheme {
                    SESlideButton("Slide to confirm", { confirmations++ }, enabled = enabled)
                }
            }
        }
    }

    private fun slide(fraction: Float = 1f) {
        compose.onNodeWithContentDescription("Slide to confirm").performTouchInput {
            swipe(Offset(40f, centerY), Offset((width - 2) * fraction, centerY))
        }
    }

    @Test
    fun partialDragResetsAndCompleteDragConfirmsOnlyOnce() {
        show()
        slide(0.35f)
        compose.runOnIdle { assertEquals(0, confirmations) }
        slide()
        compose.runOnIdle { assertEquals(1, confirmations) }
        slide()
        compose.runOnIdle { assertEquals(1, confirmations) }
    }

    @Test
    fun physicalLeftToRightStillWorksInRtl() {
        show(rtl = true)
        slide()
        compose.runOnIdle { assertEquals(1, confirmations) }
    }

    @Test
    fun disabledIgnoresDrag() {
        show(enabled = false)
        compose.onNodeWithContentDescription("Slide to confirm").assertIsNotEnabled()
        slide()
        compose.runOnIdle { assertEquals(0, confirmations) }
    }

    @Test
    fun keyboardCanConfirm() {
        show()
        compose.onNodeWithContentDescription("Slide to confirm").performSemanticsAction(
            SemanticsActions.RequestFocus
        ) {
            it()
        }
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_ENTER)
        compose.runOnIdle { assertEquals(1, confirmations) }
    }

    @Test
    fun accessibilityActionConfirmsOnce() {
        show()
        compose.onNodeWithContentDescription("Slide to confirm").performSemanticsAction(
            SemanticsActions.OnClick
        ) {
            it()
        }
        compose.runOnIdle { assertEquals(1, confirmations) }
        compose.onNodeWithContentDescription("Slide to confirm").assertIsNotEnabled()
    }
}
