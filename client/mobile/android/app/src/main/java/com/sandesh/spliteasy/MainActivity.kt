package com.sandesh.spliteasy

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sandesh.spliteasy.core.network.connectivity
import com.sandesh.spliteasy.feature.auth.SignInViewModel
import com.sandesh.spliteasy.navigation.AppNavigation
import com.sandesh.spliteasy.ui.theme.SplitEasyTheme
import dagger.hilt.android.AndroidEntryPoint
import io.github.sandeshyele2000.popkit.components.LocalPopKitScreenBanner
import io.github.sandeshyele2000.popkit.components.PopKitBanner

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var incomingLink by mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingLink = intent.dataString
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) incomingLink = intent.dataString
        enableEdgeToEdge()
        setContent {
            val signInViewModel: SignInViewModel = viewModel()

            val connected by remember {
                connectivity(applicationContext)
            }
                .collectAsStateWithLifecycle(initialValue = true)
            SplitEasyTheme {
                CompositionLocalProvider(
                    LocalPopKitScreenBanner provides
                        {
                            if (!connected) PopKitBanner(stringResource(R.string.offline_banner))
                        }
                ) {
                    AppNavigation(
                        signInViewModel = signInViewModel,
                        incomingLink = incomingLink,
                        onIncomingConsumed = { incomingLink = null },
                    )
                }
            }
        }
    }
}
