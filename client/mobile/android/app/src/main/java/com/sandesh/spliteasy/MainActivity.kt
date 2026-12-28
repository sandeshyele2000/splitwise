package com.sandesh.spliteasy

import com.spliteasy.designsystem.theme.SETheme

import android.os.Bundle
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sandesh.spliteasy.feature.auth.SignInViewModel
import com.sandesh.spliteasy.navigation.AppNavigation
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var incomingLink by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingLink = intent.dataString
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) incomingLink = intent.dataString
        enableEdgeToEdge()
        setContent {
            val signInViewModel: SignInViewModel = viewModel()

            SETheme {
                AppNavigation(
                    signInViewModel = signInViewModel,
                    incomingLink = incomingLink,
                    onIncomingConsumed = { incomingLink = null },
                )
            }
        }
    }
}
