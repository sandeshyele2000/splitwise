package com.sandesh.spliteasy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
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

            BackHandler(enabled = showSignIn) {
                showSignIn = false
            }

            SpliteasyTheme {
                Scaffold { innerPadding ->
                    val screenModifier = Modifier.padding(innerPadding)

                    if(showSignIn) {
                        SignInScreen(
                            modifier = screenModifier,
                            viewModel = signInViewModel
                        )
                    } else {
                        WelcomeScreen(
                            modifier = Modifier.padding(innerPadding),
                            onGetStarted = {
                                showSignIn = true
                            },
                        )
                    }

                }
            }
        }
    }
}
