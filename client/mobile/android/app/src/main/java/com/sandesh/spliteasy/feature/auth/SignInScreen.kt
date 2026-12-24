package com.sandesh.spliteasy.feature.auth

import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonStyle
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandesh.spliteasy.R

@Composable
fun SignInScreen(
    modifier: Modifier = Modifier,
    viewModel: SignInViewModel,
    onBack: (() -> Unit)? = null,
    onRegister: (() -> Unit)? = null,
) {

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SEScreen(title = stringResource(R.string.sign_in_title), modifier = modifier, onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(SESpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(
                SESpacing.itemGap,
            ),
        ) {
            SETextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                labelText = stringResource(R.string.email_label),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                ),
                isError = state.emailError,
                supportingText = if (state.emailError) {
                    { SEText(stringResource(R.string.email_error)) }
                } else null,
                enabled = !state.isLoading && state.signedInName == null,
                modifier = Modifier.fillMaxWidth(),
            )

            SETextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                labelText = stringResource(R.string.password_label),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                ),
                isError = state.passwordError,
                supportingText = if (state.passwordError) {
                    { SEText(stringResource(R.string.password_error)) }
                } else null,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading && state.signedInName == null,
            )

            if (state.hasError) {
                SEText(
                    text = stringResource(R.string.sign_in_failed),
                    color = SETheme.colors.error,
                )
            }

            SEButton(
                text = stringResource(
                    if (state.isLoading) {
                        R.string.signing_in
                    } else {
                        R.string.sign_in
                    },
                ),
                onClick = viewModel::signIn,
                elevated = false,
                loading = state.isLoading,
                enabled = state.signedInName == null,
                modifier = Modifier.fillMaxWidth(),
            )
            if (onRegister != null) {
                SEButton(
                    stringResource(R.string.register_title), onRegister,
                    enabled = !state.isLoading, style = SEButtonStyle.Text,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
