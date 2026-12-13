package com.sandesh.spliteasy.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.core.designsystem.components.SEButton
import com.sandesh.spliteasy.core.designsystem.theme.SplitEasySpacing


@Composable
fun SignInScreen(
    modifier: Modifier = Modifier,
    viewModel: SignInViewModel
) {

   val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(SplitEasySpacing.screenPadding),
        verticalArrangement = Arrangement.spacedBy(
            SplitEasySpacing.itemGap,
        ),
    ) {
        Text(
            text = stringResource(R.string.sign_in_title),
            style = MaterialTheme.typography.headlineLarge,
        )

        OutlinedTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = { Text(stringResource(R.string.email_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
            ),
            isError = state.emailError,
            supportingText = {
                if (state.emailError) {
                    Text(stringResource(R.string.email_error))
                }
            },
            enabled = !state.isLoading && state.signedInName == null,
            modifier = Modifier.fillMaxWidth(),

        )

        OutlinedTextField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = { Text(stringResource(R.string.password_label)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
            ),
            isError = state.passwordError,
            supportingText = {
                if (state.passwordError) {
                    Text(stringResource(R.string.password_error))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.isLoading && state.signedInName == null,
        )

        if (state.hasError) {
            Text(
                text = stringResource(R.string.sign_in_failed),
                color = MaterialTheme.colorScheme.error,
            )
        }

        state.signedInName?.let { name ->
            Text(
                text = stringResource(R.string.sign_in_success, name),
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
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
