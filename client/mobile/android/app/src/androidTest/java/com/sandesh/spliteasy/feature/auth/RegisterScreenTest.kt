package com.sandesh.spliteasy.feature.auth

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import com.sandesh.spliteasy.data.remote.dto.RegisterRequest
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class RegisterScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun errorsFocusFirstFieldAndKeyboardSubmitsTrimmedDetails() {
        var request: RegisterRequest? = null
        compose.setContent {
            SplitEasyTheme { RegisterScreen(RegisterState(), { request = it }, {}) }
        }
        compose
            .onNode(hasText("CREATE ACCOUNT") and hasClickAction())
            .performScrollTo()
            .performClick()
        compose.onNodeWithContentDescription("Name").assertIsFocused()
        assertNull(request)
        compose.onNodeWithContentDescription("Name").performTextInput("  Alex  ")
        compose.onNodeWithContentDescription("Name").performImeAction()
        compose.onNodeWithContentDescription("Email").assertIsFocused()
        compose.onNodeWithContentDescription("Email").performTextInput("alex")
        compose.onNodeWithContentDescription("Email").performImeAction()
        compose.onNodeWithContentDescription("Password").assertIsFocused()
        compose.onNodeWithContentDescription("Password").performTextInput("a-long-test-password")
        compose.onNodeWithContentDescription("Password").performImeAction()
        assertEquals("Alex", request?.name)
        assertEquals("alex@spliteasy.com", request?.email)
        assertEquals("a-long-test-password", request?.password)
    }

    @Test
    fun pastedAddressUsesFixedDomainAndBlankUsernameCannotSubmit() {
        var request: RegisterRequest? = null
        compose.setContent {
            SplitEasyTheme { RegisterScreen(RegisterState(), { request = it }, {}) }
        }
        compose.onNodeWithContentDescription("Name").performTextInput("Alex")
        compose.onNodeWithContentDescription("Password").performTextInput("test-password")
        compose.onNodeWithContentDescription("Password").performImeAction()
        compose.onNodeWithContentDescription("Email").assertIsFocused()
        assertNull(request)
        compose.onNodeWithContentDescription("Email").performTextInput("alex@other.test")
        compose.onNodeWithContentDescription("Email").assertTextContains("alex")
        compose.onNodeWithText("@spliteasy.com").assertExists()
        compose.onNodeWithContentDescription("Password").performImeAction()
        assertEquals("alex@spliteasy.com", request?.email)
    }

    @Test
    fun passwordVisibilityAndUtf8LimitPreserveBackendPolicy() {
        var submits = 0
        compose.setContent { SplitEasyTheme { RegisterScreen(RegisterState(), { submits++ }, {}) } }
        compose.onNodeWithContentDescription("Name").performTextInput("Alex")
        compose.onNodeWithContentDescription("Email").performTextInput("alex")
        compose.onNodeWithContentDescription("Password").performTextInput("é".repeat(65))
        compose.onNodeWithContentDescription("Show password").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Hide password").assertExists()
        compose.onNodeWithContentDescription("Password").performImeAction()
        compose
            .onNodeWithText("This password is too long. Shorten it or use fewer symbols.")
            .performScrollTo()
            .assertIsDisplayed()
        assertEquals(0, submits)
        compose.onNodeWithContentDescription("Password").performTextReplacement("test-password")
        compose.onNodeWithContentDescription("Password").performImeAction()
        assertEquals(1, submits)
    }

    @Test
    fun failureRetainsDetailsAndBusyPreventsResubmitInDarkLargeText() {
        val state = mutableStateOf(RegisterState())
        var submits = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                SplitEasyTheme(darkTheme = true) {
                    RegisterScreen(
                        state.value,
                        { submits++ },
                        {},
                        onEdit = { state.value = state.value.copy(failed = false) },
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Name").performScrollTo().performTextInput("Alex")
        compose.onNodeWithContentDescription("Email").performScrollTo().performTextInput("alex")
        compose
            .onNodeWithContentDescription("Password")
            .performScrollTo()
            .performTextInput("test-password")
        compose.runOnIdle { state.value = RegisterState(failed = true) }
        compose.onNodeWithContentDescription("Email").assertTextContains("alex")
        compose
            .onNodeWithContentDescription("Name")
            .performScrollTo()
            .performTextReplacement("Morgan")
        compose.runOnIdle { assertEquals(false, state.value.failed) }
        compose.runOnIdle { state.value = RegisterState(busy = true) }
        compose.onNodeWithText("CREATING ACCOUNT…").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Email").assertIsNotEnabled()
        assertEquals(0, submits)
    }
}
