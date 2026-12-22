package com.sandesh.spliteasy.navigation

import com.spliteasy.designsystem.components.SEBottomBar
import com.spliteasy.designsystem.components.SENavigationItem
import com.spliteasy.designsystem.components.SEScaffold

import androidx.compose.runtime.LaunchedEffect
import com.sandesh.spliteasy.feature.groups.GroupsScreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.feature.account.AccountScreen
import com.sandesh.spliteasy.feature.auth.SessionStartupScreen
import com.sandesh.spliteasy.feature.auth.SignInScreen
import com.sandesh.spliteasy.feature.auth.SignInUIState
import com.sandesh.spliteasy.feature.auth.SignInViewModel
import com.sandesh.spliteasy.feature.groups.GroupsViewModel
import com.sandesh.spliteasy.feature.welcome.WelcomeScreen

@Composable
fun AppNavigation(
    signInViewModel: SignInViewModel,
    modifier: Modifier = Modifier,
) {
    val state by signInViewModel.uiState.collectAsStateWithLifecycle()

    if (state.isRestoring || state.restoreFailed) {
        SEScaffold(modifier = modifier) { innerPadding ->
            SessionStartupScreen(
                hasError = state.restoreFailed,
                onRetry = signInViewModel::restoreSession,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            )
        }
        return
    }

    val isSignedIn = state.signedInName != null

    key(isSignedIn) {
        val backStack = rememberNavBackStack(
            if (isSignedIn) Groups else Welcome,
        )
        val current = backStack.lastOrNull()

        SEScaffold(
            modifier = modifier,
            bottomBar = {
                if (
                    isSignedIn &&
                    (current == Groups || current == Account)
                ) {
                    AppBottomBar(
                        selected = current,
                        enabled = !state.isLoading,
                        onGroups = {
                            while (backStack.size > 1) {
                                backStack.removeLastOrNull()
                            }
                        },
                        onAccount = {
                            if (backStack.lastOrNull() != Account) {
                                backStack.add(Account)
                            }
                        },
                    )
                }
            },
        ) { innerPadding ->
            NavDisplay(
                backStack = backStack,
                onBack = {
                    if (backStack.size > 1) {
                        backStack.removeLastOrNull()
                    }
                },
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<Welcome> {
                        WelcomeScreen(
                            onGetStarted = {
                                if (backStack.lastOrNull() != Signin) {
                                    backStack.add(Signin)
                                }
                            },
                        )
                    }

                    entry<Signin> {
                        SignInScreen(viewModel = signInViewModel)
                    }

                    entry<Groups> {
                        AuthenticatedGroups()
                    }

                    entry<Account> {
                        AccountScreen(
                            name = state.signedInName.orEmpty(),
                            isSigningOut = state.isLoading,
                            logoutFailed = state.logoutFailed,
                            onSignOut = signInViewModel::logout,
                        )
                    }
                },
            )
        }
    }
}
@Composable
private fun AuthenticatedGroups() {
    val groupsViewModel: GroupsViewModel = hiltViewModel()
    val state by groupsViewModel.uiState.collectAsStateWithLifecycle()

    GroupsScreen(
        state = state,
        onRetry = groupsViewModel::loadGroups,
    )
}

@Composable
private fun AppBottomBar(
    selected: NavKey?,
    enabled: Boolean,
    onGroups: () -> Unit,
    onAccount: () -> Unit,
) {
    SEBottomBar(
        items = listOf(
            SENavigationItem<NavKey>(Groups, stringResource(R.string.groups_title), painterResource(R.drawable.ic_groups)),
            SENavigationItem<NavKey>(Account, stringResource(R.string.account_title), painterResource(R.drawable.ic_account)),
        ),
        selected = selected,
        enabled = enabled,
        onSelect = { destination ->
            when (destination) {
                Groups -> onGroups()
                Account -> onAccount()
            }
        },
    )
}
