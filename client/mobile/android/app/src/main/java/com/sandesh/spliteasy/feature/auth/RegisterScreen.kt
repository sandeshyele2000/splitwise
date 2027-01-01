package com.sandesh.spliteasy.feature.auth

import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.RegisterRequest
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonColor
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitIconButton
import io.github.sandeshyele2000.popkit.components.PopKitScreen
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.components.PopKitTextField
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
internal fun RegisterScreen(
    state: RegisterState,
    onRegister: (RegisterRequest) -> Unit,
    onBack: () -> Unit,
    onEdit: () -> Unit = {},
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val nameValid = name.trim().let { it.codePointCount(0, it.length) in 1..100 }
    val emailDomain = stringResource(R.string.register_email_domain)
    val fullEmail = email.trim() + emailDomain
    val emailValid = fullEmail.let {
        it.codePointCount(0, it.length) in 1..255 && Patterns.EMAIL_ADDRESS.matcher(it).matches()
    }
    val passwordBytes = password.encodeToByteArray().size
    val passwordValid = passwordBytes in 12..128
    val submit = {
        if (!state.busy && state.email == null) {
            submitted = true
            when {
                !nameValid -> nameFocus.requestFocus()
                !emailValid -> emailFocus.requestFocus()
                !passwordValid -> passwordFocus.requestFocus()
                else -> {
                    focusManager.clearFocus()
                    onRegister(RegisterRequest(name.trim(), fullEmail, password))
                }
            }
        }
    }
    BackHandler(enabled = state.busy) {}
    PopKitScreen(
        title = stringResource(R.string.register_title),
        onBack = onBack.takeUnless { state.busy },
    ) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = PopKitTheme.dimensions.authFormMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(PopKitSpacing.screenPadding),
                verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
            ) {
                PopKitText(
                    stringResource(R.string.register_heading),
                    style = PopKitTheme.typography.headlineLarge,
                    modifier = Modifier.semantics { heading() },
                )
                PopKitText(
                    stringResource(R.string.register_description),
                    color = PopKitTheme.colors.onSurfaceVariant,
                )
                PopKitTextField(
                    name,
                    {
                        name = it
                        onEdit()
                    },
                    Modifier.fillMaxWidth().focusRequester(nameFocus),
                    enabled = !state.busy,
                    labelText = stringResource(R.string.register_name),
                    singleLine = true,
                    isError = submitted && !nameValid,
                    supportingText =
                        if (submitted && !nameValid) {
                            { PopKitText(stringResource(R.string.register_name_error)) }
                        } else null,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { emailFocus.requestFocus() }),
                )
                PopKitTextField(
                    email,
                    {
                        email = it.substringBefore('@')
                        onEdit()
                    },
                    Modifier.fillMaxWidth().focusRequester(emailFocus),
                    enabled = !state.busy,
                    placeholder = {
                        PopKitText(stringResource(R.string.register_email_placeholder))
                    },
                    suffix = { PopKitText(emailDomain) },
                    labelText = stringResource(R.string.email_label),
                    singleLine = true,
                    isError = submitted && !emailValid,
                    supportingText =
                        if (submitted && !emailValid) {
                            { PopKitText(stringResource(R.string.register_email_error)) }
                        } else {
                            { PopKitText(stringResource(R.string.register_email_hint)) }
                        },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                    keyboardActions = KeyboardActions(onNext = { passwordFocus.requestFocus() }),
                )
                PopKitTextField(
                    password,
                    {
                        password = it
                        onEdit()
                    },
                    Modifier.fillMaxWidth().focusRequester(passwordFocus),
                    enabled = !state.busy,
                    labelText = stringResource(R.string.password_label),
                    singleLine = true,
                    visualTransformation =
                        if (passwordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                    trailingIcon = {
                        PopKitIconButton(
                            painterResource(
                                if (passwordVisible) R.drawable.ic_visibility_off
                                else R.drawable.ic_visibility
                            ),
                            stringResource(
                                if (passwordVisible) R.string.hide_password
                                else R.string.show_password
                            ),
                            onClick = { passwordVisible = !passwordVisible },
                            enabled = !state.busy,
                            elevated = false,
                            outlined = false,
                        )
                    },
                    isError = submitted && !passwordValid,
                    supportingText = {
                        PopKitText(
                            stringResource(
                                if (submitted && passwordBytes > 128)
                                    R.string.register_password_long
                                else if (submitted && !passwordValid)
                                    R.string.register_password_short
                                else R.string.register_password_hint
                            )
                        )
                    },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                )
                if (state.failed)
                    PopKitText(
                        stringResource(R.string.register_failed),
                        color = PopKitTheme.colors.error,
                        modifier =
                            Modifier.fillMaxWidth().semantics {
                                liveRegion = LiveRegionMode.Polite
                            },
                        textAlign = TextAlign.Center,
                    )
                PopKitButton(
                    stringResource(
                        if (state.busy) R.string.register_creating else R.string.register_title
                    ),
                    onClick = { submit() },
                    enabled = !state.busy && state.email == null,
                    modifier = Modifier.fillMaxWidth(),
                    loading = state.busy,
                    color = PopKitButtonColor.Primary,
                )
                PopKitButton(
                    stringResource(R.string.register_sign_in),
                    onBack,
                    enabled = !state.busy,
                    style = PopKitButtonStyle.Text,
                    color = PopKitButtonColor.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
