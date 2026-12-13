package com.sandesh.spliteasy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sandesh.spliteasy.core.designsystem.components.SEButton
import com.sandesh.spliteasy.core.designsystem.theme.SplitEasySpacing
import com.sandesh.spliteasy.feature.auth.SessionStartupScreen
import com.sandesh.spliteasy.feature.auth.SignInScreen
import com.sandesh.spliteasy.feature.auth.SignInViewModel
import com.sandesh.spliteasy.feature.welcome.WelcomeScreen
import com.sandesh.spliteasy.ui.theme.SpliteasyTheme
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var showSignIn: Boolean by rememberSaveable { mutableStateOf(false) }
            val signInViewModel: SignInViewModel = viewModel()
            val state by signInViewModel.uiState.collectAsStateWithLifecycle()

            BackHandler(
                enabled = showSignIn &&
                        !state.isRestoring &&
                        !state.restoreFailed &&
                        state.signedInName == null,
            ) {
                showSignIn = false
            }

            SpliteasyTheme {
                Scaffold { innerPadding ->
                    val screenModifier = Modifier.padding(innerPadding)

                    when {
                        state.isRestoring || state.restoreFailed -> {
                            SessionStartupScreen(
                                hasError = state.restoreFailed,
                                onRetry = signInViewModel::restoreSession,
                                modifier = screenModifier,
                            )
                        }

                        state.signedInName != null -> {
                            Column(
                                modifier = screenModifier
                                    .padding(SplitEasySpacing.screenPadding),
                                verticalArrangement = Arrangement.spacedBy(
                                    SplitEasySpacing.itemGap,
                                ),
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.sign_in_success,
                                        state.signedInName.orEmpty(),
                                    ),
                                )

                                if (state.logoutFailed) {
                                    Text(
                                        text = stringResource(R.string.sign_out_failed),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }

                                SEButton(
                                    text = stringResource(
                                        if (state.isLoading) {
                                            R.string.signing_out
                                        } else {
                                            R.string.sign_out
                                        },
                                    ),
                                    enabled = !state.isLoading,
                                    onClick = {
                                        showSignIn = false
                                        signInViewModel.logout()
                                    },
                                )
                            }
                        }

                        showSignIn -> {
                            SignInScreen(
                                modifier = screenModifier,
                                viewModel = signInViewModel,
                            )
                        }

                        else -> {
                            WelcomeScreen(
                                modifier = screenModifier,
                                onGetStarted = { showSignIn = true },
                            )
                        }
                    }

                }
            }
        }
    }
}
