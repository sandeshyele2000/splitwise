package com.sandesh.spliteasy.feature.auth

import android.util.Patterns
import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.RegisterRequest
import com.spliteasy.designsystem.components.SEButton
import com.spliteasy.designsystem.components.SEButtonColor
import com.spliteasy.designsystem.components.SEScreen
import com.spliteasy.designsystem.components.SEText
import com.spliteasy.designsystem.components.SETextField
import com.spliteasy.designsystem.theme.SESpacing
import com.spliteasy.designsystem.theme.SETheme

@Composable
internal fun RegisterScreen(
    state: RegisterState,
    onRegister: (RegisterRequest) -> Unit,
    onBack: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var invalid by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = state.busy) {}
    SEScreen(
        title = stringResource(R.string.register_title),
        onBack = onBack.takeUnless { state.busy },
    ) {
        Column(
            Modifier.fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(SESpacing.screenPadding),
            verticalArrangement = Arrangement.spacedBy(SESpacing.itemGap),
        ) {
            SETextField(
                name,
                { name = it },
                Modifier.fillMaxWidth(),
                enabled = !state.busy,
                labelText = stringResource(R.string.register_name),
            )
            SETextField(
                email,
                { email = it },
                Modifier.fillMaxWidth(),
                enabled = !state.busy,
                labelText = stringResource(R.string.email_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            SETextField(
                password,
                { password = it },
                Modifier.fillMaxWidth(),
                enabled = !state.busy,
                labelText = stringResource(R.string.password_label),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
            if (invalid)
                SEText(
                    stringResource(R.string.register_validation),
                    color = SETheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            if (state.failed)
                SEText(
                    stringResource(R.string.register_failed),
                    color = SETheme.colors.error,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            SEButton(
                stringResource(R.string.register_title),
                onClick = {
                    val request = RegisterRequest(name.trim(), email.trim(), password)
                    invalid =
                        request.name.codePointCount(0, request.name.length) !in 1..100 ||
                            request.email.codePointCount(0, request.email.length) !in 1..255 ||
                            !Patterns.EMAIL_ADDRESS.matcher(request.email).matches() ||
                            request.password.encodeToByteArray().size !in 12..128
                    if (!invalid) onRegister(request)
                },
                modifier = Modifier.fillMaxWidth(),
                loading = state.busy,
                color = SEButtonColor.Primary,
            )
        }
    }
}
