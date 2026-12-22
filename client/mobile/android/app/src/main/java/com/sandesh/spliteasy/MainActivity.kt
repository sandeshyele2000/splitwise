package com.sandesh.spliteasy

import com.spliteasy.designsystem.theme.SETheme

import android.os.Bundle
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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val signInViewModel: SignInViewModel = viewModel()

            SETheme {
                AppNavigation(
                    signInViewModel = signInViewModel,
                )
            }
        }
    }
}
