package com.sandesh.spliteasy.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import androidx.navigation3.runtime.result.rememberResultEventBusNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.sandesh.spliteasy.R
import com.sandesh.spliteasy.data.remote.dto.GroupDTO
import com.sandesh.spliteasy.feature.account.AccountScreen
import com.sandesh.spliteasy.feature.auth.SessionStartupScreen
import com.sandesh.spliteasy.feature.auth.SignInScreen
import com.sandesh.spliteasy.feature.auth.SignInViewModel
import com.sandesh.spliteasy.feature.groups.CreateGroupScreen
import com.sandesh.spliteasy.feature.groups.CreateGroupViewModel
import com.sandesh.spliteasy.feature.groups.GroupsScreen
import com.sandesh.spliteasy.feature.groups.GroupsViewModel
import com.sandesh.spliteasy.feature.history.HistoryScreen
import com.sandesh.spliteasy.feature.history.HistoryViewModel
import com.sandesh.spliteasy.feature.welcome.WelcomeScreen
import com.spliteasy.designsystem.components.SEBottomBar
import com.spliteasy.designsystem.components.SENavigationItem
import com.spliteasy.designsystem.components.SEScaffold
import com.spliteasy.designsystem.components.SESnackbarDuration
import com.spliteasy.designsystem.components.SESnackbarHost
import com.spliteasy.designsystem.components.SESnackbarTone
import com.spliteasy.designsystem.components.rememberSESnackbarState

@Composable
fun AppNavigation(
    signInViewModel: SignInViewModel,
    modifier: Modifier = Modifier,
) {
    val state by signInViewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = rememberSESnackbarState()
    val expiredMessage = stringResource(R.string.session_expired)
    LaunchedEffect(signInViewModel, expiredMessage) {
        signInViewModel.sessionExpired.collect {
            snackbar.show(expiredMessage, SESnackbarTone.Error, duration = SESnackbarDuration.Long, dismissible = true)
        }
    }

    if (state.isRestoring || state.restoreFailed) {
        SEScaffold(modifier = modifier, snackbarHost = { SESnackbarHost(snackbar) }) { innerPadding ->
            SessionStartupScreen(
                hasError = state.restoreFailed,
                isRestoring = state.isRestoring,
                onRefresh = signInViewModel::restoreSession,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            )
        }
        return
    }

    val isSignedIn = state.signedInName != null

    key(isSignedIn, state.user?.id) {
        val historyOwner = if (isSignedIn) rememberViewModelStoreOwner() else null
        val historyStateHolder = rememberSaveableStateHolder()
        val backStack = rememberNavBackStack(
            if (isSignedIn) Groups else Welcome,
        )
        val current = backStack.lastOrNull()

        SEScaffold(
            modifier = modifier,
            snackbarHost = { SESnackbarHost(snackbar) },
            bottomBar = {
                if (
                    isSignedIn &&
                    (current == Groups || current == History || current == Account)
                ) {
                    AppBottomBar(
                        selected = current,
                        enabled = !state.isLoading,
                        onSelect = { destination -> selectTab(backStack, destination) },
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
                    rememberResultEventBusNavEntryDecorator(),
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
                        SignInScreen(viewModel = signInViewModel, onBack = { backStack.removeLastOrNull() })
                    }

                    entry<Groups> {
                        val groupsViewModel: GroupsViewModel = hiltViewModel()
                        val groupsState by groupsViewModel.uiState.collectAsStateWithLifecycle()
                        ResultEffect<GroupCreationResult> { result ->
                            val group = result.group
                            if (group != null) groupsViewModel.onGroupCreated(group)
                            else groupsViewModel.loadGroups()
                        }
                        GroupsScreen(
                            state = groupsState,
                            onRefresh = groupsViewModel::loadGroups,
                            onLoadMore = groupsViewModel::loadMore,
                            onDismissConfirmation = groupsViewModel::dismissConfirmation,
                            onCreateGroup = {
                                if (backStack.lastOrNull() == Groups) backStack.add(CreateGroup)
                            },
                        )
                    }

                    entry<CreateGroup> {
                        val viewModel: CreateGroupViewModel = hiltViewModel()
                        val createState by viewModel.uiState.collectAsStateWithLifecycle()
                        val resultBus = LocalResultEventBus.current
                        LaunchedEffect(createState.createdGroup) {
                            createState.createdGroup?.let { group ->
                                resultBus.sendResult(result = GroupCreationResult(group))
                                if (backStack.lastOrNull() == CreateGroup) backStack.removeLastOrNull()
                            }
                        }
                        CreateGroupScreen(
                            state = createState,
                            onNameChange = viewModel::onNameChange,
                            onCurrencyChange = viewModel::onCurrencyChange,
                            onCreate = viewModel::createGroup,
                            onCancel = {
                                val currentCreateState = viewModel.uiState.value
                                if (
                                    backStack.lastOrNull() == CreateGroup &&
                                    !currentCreateState.isSaving && currentCreateState.createdGroup == null
                                ) {
                                    if (currentCreateState.createRequested) {
                                        resultBus.sendResult(result = GroupCreationResult(null))
                                    }
                                    backStack.removeLastOrNull()
                                }
                            },
                        )
                    }

                    entry<History> {
                        val viewModel: HistoryViewModel = hiltViewModel(checkNotNull(historyOwner))
                        val historyState by viewModel.uiState.collectAsStateWithLifecycle()
                        historyStateHolder.SaveableStateProvider("history") {
                            HistoryScreen(
                                state = historyState,
                                onFilterChange = viewModel::onFilterChange,
                                onRefresh = viewModel::refresh,
                                onLoadMore = viewModel::loadMore,
                            )
                        }
                    }

                    entry<Account> {
                        state.user?.let { user ->
                            LaunchedEffect(user.id) { signInViewModel.loadProfile() }
                            AccountScreen(
                                user = user,
                                isSigningOut = state.isLoading,
                                isRefreshing = state.isRefreshingProfile,
                                profileRefreshFailed = state.profileRefreshFailed,
                                logoutFailed = state.logoutFailed,
                                onRefresh = signInViewModel::refreshProfile,
                                onSignOut = signInViewModel::logout,
                            )
                        }
                    }
                },
            )
        }
    }
}

private data class GroupCreationResult(val group: GroupDTO?)

internal fun selectTab(backStack: MutableList<NavKey>, destination: NavKey) {
    if (backStack.lastOrNull() == destination) return
    val existing = backStack.indexOf(destination)
    if (existing >= 0) {
        while (backStack.lastOrNull() != destination) backStack.removeLastOrNull()
    } else {
        backStack.add(destination)
    }
}

@Composable
private fun AppBottomBar(
    selected: NavKey?,
    enabled: Boolean,
    onSelect: (NavKey) -> Unit,
) {
    SEBottomBar(
        items = listOf(
            SENavigationItem<NavKey>(Groups, stringResource(R.string.groups_title), painterResource(R.drawable.ic_groups)),
            SENavigationItem<NavKey>(History, stringResource(R.string.history_title), painterResource(R.drawable.ic_history)),
            SENavigationItem<NavKey>(Account, stringResource(R.string.account_title), painterResource(R.drawable.ic_account)),
        ),
        selected = selected,
        enabled = enabled,
        onSelect = onSelect,
    )
}
