package com.sandesh.spliteasy.feature.auth

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import io.github.sandeshyele2000.popkit.components.PopKitButton
import io.github.sandeshyele2000.popkit.components.PopKitButtonColor
import io.github.sandeshyele2000.popkit.components.PopKitButtonStyle
import io.github.sandeshyele2000.popkit.components.PopKitDivider
import io.github.sandeshyele2000.popkit.components.PopKitIconButton
import io.github.sandeshyele2000.popkit.components.PopKitText
import io.github.sandeshyele2000.popkit.components.PopKitTextField
import io.github.sandeshyele2000.popkit.theme.PopKitSpacing
import io.github.sandeshyele2000.popkit.theme.PopKitTheme

@Composable
fun SignInScreen(
    modifier: Modifier = Modifier,
    viewModel: SignInViewModel,
    onBack: (() -> Unit)? = null,
    onRegister: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SignInContent(
        state = state,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onSignIn = viewModel::signIn,
        modifier = modifier,
        onBack = onBack,
        onRegister = onRegister,
    )
}

@Composable
private fun SignInContent(
    state: SignInUIState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onRegister: (() -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val enabled = !state.isLoading && !state.isRestoring && state.signedInName == null
    val submit = {
        if (enabled) {
            focusManager.clearFocus()
            onSignIn()
        }
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier =
                Modifier.widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(PopKitSpacing.screenPadding),
            verticalArrangement =
                Arrangement.spacedBy(
                    PopKitSpacing.sectionGap,
                    Alignment.CenterVertically,
                ),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(PopKitSpacing.small)) {
                PopKitText(
                    stringResource(R.string.sign_in_title),
                    style = PopKitTheme.typography.headlineLarge,
                    modifier = Modifier.semantics { heading() },
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(PopKitSpacing.large),
                verticalArrangement = Arrangement.spacedBy(PopKitSpacing.itemGap),
            ) {
                PopKitTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    labelText = stringResource(R.string.email_label),
                    placeholder = { PopKitText(stringResource(R.string.email_placeholder)) },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                    keyboardActions =
                        KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    isError = state.emailError,
                    supportingText =
                        if (state.emailError) {
                            { PopKitText(stringResource(R.string.email_error)) }
                        } else null,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )

                val visibilityDescription =
                    stringResource(
                        if (passwordVisible) R.string.hide_password else R.string.show_password
                    )
                PopKitTextField(
                    value = state.password,
                    onValueChange = onPasswordChange,
                    labelText = stringResource(R.string.password_label),
                    visualTransformation =
                        if (passwordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                    trailingIcon = {
                        PopKitIconButton(
                            painter =
                                painterResource(
                                    if (passwordVisible) R.drawable.ic_visibility_off
                                    else R.drawable.ic_visibility
                                ),
                            contentDescription = visibilityDescription,
                            onClick = { passwordVisible = !passwordVisible },
                            enabled = enabled,
                            elevated = false,
                            outlined = false,
                            size = 36.dp,
                            iconSize = 20.dp,
                        )
                    },
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    isError = state.passwordError,
                    supportingText =
                        if (state.passwordError) {
                            { PopKitText(stringResource(R.string.password_error)) }
                        } else null,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (state.hasError) {
                    PopKitText(
                        stringResource(R.string.sign_in_failed),
                        color = PopKitTheme.colors.onErrorContainer,
                        style = PopKitTheme.typography.bodyMedium,
                        modifier =
                            Modifier.fillMaxWidth()
                                .background(
                                    PopKitTheme.colors.errorContainer,
                                    PopKitTheme.shapes.small,
                                )
                                .padding(PopKitSpacing.medium)
                                .semantics { liveRegion = LiveRegionMode.Polite },
                        textAlign = TextAlign.Center,
                    )
                }

                PopKitButton(
                    text =
                        stringResource(
                            if (state.isLoading) R.string.signing_in else R.string.sign_in
                        ),
                    color = PopKitButtonColor.Primary,
                    onClick = submit,
                    loading = state.isLoading,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            PopKitDivider()

            if (onRegister != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(PopKitSpacing.extraSmall),
                ) {
                    PopKitText(
                        stringResource(R.string.sign_in_new_account),
                        color = PopKitTheme.colors.onSurfaceVariant,
                        style = PopKitTheme.typography.bodyMedium,
                    )
                    PopKitButton(
                        stringResource(R.string.register_title),
                        onRegister,
                        enabled = enabled,
                        style = PopKitButtonStyle.Text,
                        color = PopKitButtonColor.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(showBackground = true, fontScale = 2f, widthDp = 320)
@Composable
private fun SignInPreview() {
    SplitEasyTheme {
        SignInContent(
            state = SignInUIState(),
            onEmailChange = {},
            onPasswordChange = {},
            onSignIn = {},
            onBack = {},
            onRegister = {},
        )
    }
}
