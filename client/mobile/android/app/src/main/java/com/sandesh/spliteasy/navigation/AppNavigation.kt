package com.sandesh.spliteasy.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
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
import com.sandesh.spliteasy.feature.account.AddFriendScreen
import com.sandesh.spliteasy.feature.account.AvatarEditorScreen
import com.sandesh.spliteasy.feature.account.AvatarEditorViewModel
import com.sandesh.spliteasy.feature.analytics.AnalyticsScreen
import com.sandesh.spliteasy.feature.analytics.AnalyticsViewModel
import com.sandesh.spliteasy.feature.auth.RegisterScreen
import com.sandesh.spliteasy.feature.auth.RegisterViewModel
import com.sandesh.spliteasy.feature.auth.SessionStartupScreen
import com.sandesh.spliteasy.feature.auth.SignInScreen
import com.sandesh.spliteasy.feature.auth.SignInViewModel
import com.sandesh.spliteasy.feature.groups.CreateGroupScreen
import com.sandesh.spliteasy.feature.groups.CreateGroupViewModel
import com.sandesh.spliteasy.feature.groups.GroupsScreen
import com.sandesh.spliteasy.feature.groups.GroupsViewModel
import com.sandesh.spliteasy.feature.guidance.FirstUseGuide
import com.sandesh.spliteasy.feature.guidance.FirstUseState
import com.sandesh.spliteasy.feature.guidance.FirstUseViewModel
import com.sandesh.spliteasy.feature.history.ActivityScreen
import com.sandesh.spliteasy.feature.history.HistoryViewModel
import com.sandesh.spliteasy.feature.home.HomeScreen
import com.sandesh.spliteasy.feature.home.HomeViewModel
import com.sandesh.spliteasy.feature.ledger.ExpenseEditorScreen
import com.sandesh.spliteasy.feature.ledger.ExpenseEditorViewModel
import com.sandesh.spliteasy.feature.ledger.GroupLedgerScreen
import com.sandesh.spliteasy.feature.ledger.GroupLedgerViewModel
import com.sandesh.spliteasy.feature.ledger.LocalMemberProfile
import com.sandesh.spliteasy.feature.ledger.LocalViewerId
import com.sandesh.spliteasy.feature.social.*
import com.sandesh.spliteasy.feature.welcome.LaunchSplashScreen
import io.github.sandeshyele2000.popkit.components.PopKitBottomBar
import io.github.sandeshyele2000.popkit.components.PopKitFab
import io.github.sandeshyele2000.popkit.components.PopKitFabAction
import io.github.sandeshyele2000.popkit.components.PopKitNavigationIcon
import io.github.sandeshyele2000.popkit.components.PopKitNavigationItem
import io.github.sandeshyele2000.popkit.components.PopKitScaffold
import io.github.sandeshyele2000.popkit.components.PopKitSnackbarDuration
import io.github.sandeshyele2000.popkit.components.PopKitSnackbarHost
import io.github.sandeshyele2000.popkit.components.PopKitSnackbarTone
import io.github.sandeshyele2000.popkit.components.popKitNavigationIcon
import io.github.sandeshyele2000.popkit.components.rememberPopKitSnackbarState
import io.github.sandeshyele2000.popkit.theme.PopKitMotion
import io.github.sandeshyele2000.popkit.theme.PopKitTheme
import kotlinx.coroutines.launch

@Composable
fun AppNavigation(
    signInViewModel: SignInViewModel,
    modifier: Modifier = Modifier,
    incomingLink: String? = null,
    onIncomingConsumed: () -> Unit = {},
) {
    val state by signInViewModel.uiState.collectAsStateWithLifecycle()
    val inbox: IncomingInviteViewModel = hiltViewModel()
    val incoming by inbox.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.user?.id) { inbox.sessionChanged(state.user?.id) }
    LaunchedEffect(incomingLink) {
        incomingLink?.let {
            inbox.receive(it)
            onIncomingConsumed()
        }
    }
    val snackbar = rememberPopKitSnackbarState()
    val scope = rememberCoroutineScope()
    val registrationSuccess = stringResource(R.string.register_success)
    val expiredMessage = stringResource(R.string.session_expired)
    LaunchedEffect(signInViewModel, expiredMessage) {
        signInViewModel.sessionExpired.collect {
            snackbar.show(
                expiredMessage,
                PopKitSnackbarTone.Error,
                duration = PopKitSnackbarDuration.Long,
                dismissible = true,
            )
        }
    }

    if (state.isRestoring || state.restoreFailed) {
        PopKitScaffold(modifier = modifier, snackbarHost = { PopKitSnackbarHost(snackbar) }) {
            innerPadding ->
            val startupModifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
            if (state.restoreFailed) {
                SessionStartupScreen(
                    hasError = true,
                    isRestoring = state.isRestoring,
                    onRefresh = signInViewModel::restoreSession,
                    modifier = startupModifier,
                )
            } else {
                LaunchSplashScreen(startupModifier)
            }
        }
        return
    }

    val isSignedIn = state.signedInName != null
    val slideDirection = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val motion = PopKitMotion
    val slideAnimation = tween<IntOffset>(motion.navigationSlideMillis, easing = motion.easing)

    key(isSignedIn, state.user?.id) {
        val sessionOwner = if (isSignedIn) rememberViewModelStoreOwner() else null
        val tabStateHolder = rememberSaveableStateHolder()
        var ledgerRevision by rememberSaveable { mutableIntStateOf(0) }
        var membershipRevision by rememberSaveable { mutableIntStateOf(0) }
        var friendsRevision by rememberSaveable { mutableIntStateOf(0) }
        val backStack = rememberNavBackStack(if (isSignedIn) Home else Signin)
        val current = backStack.lastOrNull()
        val social: SocialViewModel? =
            if (isSignedIn) hiltViewModel(checkNotNull(sessionOwner)) else null
        val socialState = social?.state?.collectAsStateWithLifecycle()?.value ?: SocialState()
        var pasteOpen by rememberSaveable { mutableStateOf(false) }
        val firstUse: FirstUseViewModel? =
            if (isSignedIn) hiltViewModel(checkNotNull(sessionOwner)) else null
        val firstUseState = firstUse?.state?.collectAsStateWithLifecycle()?.value ?: FirstUseState()
        LaunchedEffect(firstUse, state.user?.id) {
            state.user?.id?.let { firstUse?.load(it) }
        }
        val tipsEnabled =
            isSignedIn &&
                firstUseState.owner == state.user?.id &&
                !pasteOpen &&
                !socialState.sharing &&
                incoming.link == null &&
                incomingLink == null
        LaunchedEffect(incoming.accepted) {
            incoming.accepted?.let { accepted ->
                if (isSignedIn && incoming.acceptedForUser == state.user?.id) {
                    if (accepted.kind == "group") {
                        membershipRevision++
                        selectTab(backStack, Groups)
                        accepted.groupId?.let { backStack.add(GroupDetails(it)) }
                    } else {
                        friendsRevision++
                        social?.friendsChanged()
                        if (backStack.lastOrNull() != Friends) backStack.add(Friends)
                    }
                    inbox.dismiss()
                }
            }
        }

        PopKitScaffold(
            modifier = modifier,
            snackbarHost = { PopKitSnackbarHost(snackbar) },
            bottomBar = {
                if (
                    isSignedIn &&
                        (current == Home ||
                            current == Groups ||
                            current == History ||
                            current == Account)
                ) {
                    AppBottomBar(
                        selected = current,
                        enabled = !state.isLoading,
                        onSelect = { destination -> selectTab(backStack, destination) },
                    )
                }
            },
        ) { innerPadding ->
            CompositionLocalProvider(
                LocalViewerId provides state.user?.id,
                LocalMemberProfile provides
                    (if (isSignedIn)
                        { userId: Long ->
                            val target = MemberProfile(userId)
                            if (backStack.lastOrNull() != target) backStack.add(target)
                        }
                    else null),
            ) {
                NavDisplay(
                    backStack = backStack,
                    transitionSpec = { screenSlide(slideDirection, slideAnimation) },
                    popTransitionSpec = { screenSlide(-slideDirection, slideAnimation) },
                    predictivePopTransitionSpec = { screenSlide(-slideDirection, slideAnimation) },
                    onBack = {
                        if (backStack.size > 1) {
                            backStack.removeLastOrNull()
                        }
                    },
                    modifier =
                        Modifier.padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .clipToBounds(),
                    entryDecorators =
                        listOf(
                            rememberSaveableStateHolderNavEntryDecorator(),
                            rememberViewModelStoreNavEntryDecorator(),
                            rememberResultEventBusNavEntryDecorator(),
                        ),
                    entryProvider =
                        entryProvider {
                            // Redirect a restored stack from the former welcome route.
                            entry<Welcome> {
                                LaunchedEffect(Unit) {
                                    backStack.clear()
                                    backStack.add(Signin)
                                }
                            }

                            entry<Signin> {
                                SignInScreen(
                                    viewModel = signInViewModel,
                                    onRegister = {
                                        if (backStack.lastOrNull() == Signin)
                                            backStack.add(Register)
                                    },
                                )
                            }

                            entry<Register> {
                                val viewModel: RegisterViewModel = hiltViewModel()
                                val registration by viewModel.state.collectAsStateWithLifecycle()
                                LaunchedEffect(registration.email) {
                                    registration.email?.let { email ->
                                        signInViewModel.onEmailChange(email)
                                        signInViewModel.onPasswordChange("")
                                        scope.launch {
                                            snackbar.show(
                                                registrationSuccess,
                                                PopKitSnackbarTone.Success,
                                            )
                                        }
                                        if (backStack.lastOrNull() == Register)
                                            backStack.removeLastOrNull()
                                    }
                                }
                                RegisterScreen(
                                    registration,
                                    viewModel::register,
                                    onBack = {
                                        if (backStack.lastOrNull() == Register)
                                            backStack.removeLastOrNull()
                                    },
                                    onEdit = viewModel::clearError,
                                )
                            }

                            entry<Home> {
                                val viewModel: HomeViewModel =
                                    hiltViewModel(checkNotNull(sessionOwner))
                                val homeState by viewModel.uiState.collectAsStateWithLifecycle()
                                ForegroundPolling(current == Home, poll = viewModel::poll)
                                LaunchedEffect(ledgerRevision, membershipRevision) {
                                    viewModel.refreshIfLedgerChanged(
                                        ledgerRevision,
                                        membershipRevision,
                                    )
                                }
                                HomeScreen(
                                    state = homeState,
                                    onRefresh = viewModel::refresh,
                                    onHistory = { selectTab(backStack, History) },
                                    onAnalytics = {
                                        if (backStack.lastOrNull() == Home) backStack.add(Analytics)
                                    },
                                    showFirstUse =
                                        tipsEnabled &&
                                            current == Home &&
                                            firstUseState.shouldShow(FirstUseGuide.Home),
                                    onDismissFirstUse = { firstUse?.dismiss(FirstUseGuide.Home) },
                                    floatingActionButton = {
                                        LedgerActionFab(
                                            onGroup = {
                                                if (backStack.lastOrNull() == Home) {
                                                    selectTab(backStack, Groups)
                                                    backStack.add(CreateGroup)
                                                }
                                            },
                                            onExpense = {
                                                if (backStack.lastOrNull() == Home)
                                                    backStack.add(ExpenseEditor())
                                            },
                                        )
                                    },
                                )
                            }

                            entry<Groups> {
                                val groupsViewModel: GroupsViewModel =
                                    hiltViewModel(checkNotNull(sessionOwner))
                                val groupsState by
                                    groupsViewModel.uiState.collectAsStateWithLifecycle()
                                ForegroundPolling(current == Groups, poll = groupsViewModel::poll)
                                LaunchedEffect(membershipRevision) {
                                    groupsViewModel.refreshIfMembershipChanged(membershipRevision)
                                }
                                ResultEffect<GroupCreationResult> { result ->
                                    val group = result.group
                                    if (group != null) {
                                        ledgerRevision++
                                        groupsViewModel.onGroupCreated(group)
                                    } else groupsViewModel.loadGroups()
                                }
                                ResultEffect<GroupsChanged> { groupsViewModel.loadGroups() }
                                tabStateHolder.SaveableStateProvider("groups") {
                                    GroupsScreen(
                                        state = groupsState,
                                        onJoinInvite = { pasteOpen = true },
                                        onRefresh = groupsViewModel::refresh,
                                        onLoadMore = groupsViewModel::loadMore,
                                        onDismissConfirmation =
                                            groupsViewModel::dismissConfirmation,
                                        onOpenGroup = {
                                            if (backStack.lastOrNull() == Groups)
                                                backStack.add(GroupDetails(it))
                                        },
                                        showFirstUse =
                                            tipsEnabled &&
                                                current == Groups &&
                                                firstUseState.shouldShow(FirstUseGuide.Groups),
                                        onDismissFirstUse = {
                                            firstUse?.dismiss(FirstUseGuide.Groups)
                                        },
                                        floatingActionButton = {
                                            LedgerActionFab(
                                                onGroup = {
                                                    if (backStack.lastOrNull() == Groups)
                                                        backStack.add(CreateGroup)
                                                },
                                                onExpense = {
                                                    if (backStack.lastOrNull() == Groups)
                                                        backStack.add(ExpenseEditor())
                                                },
                                            )
                                        },
                                    )
                                }
                            }

                            entry<GroupDetails> { destination ->
                                val viewModel: GroupLedgerViewModel = hiltViewModel()
                                val ledger by viewModel.state.collectAsStateWithLifecycle()
                                ForegroundPolling(current == destination) {
                                    viewModel.poll(destination.groupId)
                                }
                                val results = LocalResultEventBus.current
                                LaunchedEffect(destination.groupId) {
                                    viewModel.ensureLoaded(destination.groupId)
                                }
                                ResultEffect<ExpenseSaved> {
                                    viewModel.refreshAfterChange(destination.groupId)
                                }
                                ResultEffect<MembersChanged> {
                                    membershipRevision++
                                    viewModel.refreshAfterChange(destination.groupId)
                                }
                                LaunchedEffect(
                                    ledger.revision,
                                    ledger.metadataRevision,
                                    ledger.deleted,
                                ) {
                                    if (viewModel.consumeLedgerChange()) ledgerRevision++
                                    if (viewModel.consumeMetadataChange())
                                        results.sendResult(result = GroupsChanged)
                                    if (ledger.deleted && backStack.lastOrNull() == destination)
                                        backStack.removeLastOrNull()
                                }
                                GroupLedgerScreen(
                                    id = destination.groupId,
                                    showFirstUse =
                                        tipsEnabled &&
                                            current == destination &&
                                            firstUseState.shouldShow(FirstUseGuide.Ledger),
                                    onDismissFirstUse = { firstUse?.dismiss(FirstUseGuide.Ledger) },
                                    viewer = state.user?.id ?: 0,
                                    state = ledger,
                                    viewModel = viewModel,
                                    onBack = {
                                        if (backStack.lastOrNull() == destination)
                                            backStack.removeLastOrNull()
                                    },
                                    onInvite = { social?.manage(destination.groupId) },
                                    onAddFriends = {
                                        backStack.add(FriendPicker(destination.groupId))
                                    },
                                    onAddExpense = {
                                        if (backStack.lastOrNull() == destination)
                                            backStack.add(ExpenseEditor(destination.groupId))
                                    },
                                    onEditExpense = {
                                        if (backStack.lastOrNull() == destination)
                                            backStack.add(ExpenseEditor(destination.groupId, it))
                                    },
                                )
                            }

                            entry<ExpenseEditor> { destination ->
                                val viewModel: ExpenseEditorViewModel = hiltViewModel()
                                val editor by viewModel.state.collectAsStateWithLifecycle()
                                val results = LocalResultEventBus.current
                                LaunchedEffect(destination) {
                                    viewModel.ensureLoaded(
                                        destination.groupId,
                                        destination.expenseId,
                                    )
                                }
                                LaunchedEffect(editor.done) {
                                    if (editor.done && backStack.lastOrNull() == destination) {
                                        ledgerRevision++
                                        results.sendResult(result = ExpenseSaved)
                                        backStack.removeLastOrNull()
                                    }
                                }
                                ExpenseEditorScreen(
                                    state = editor,
                                    editing = destination.expenseId != null,
                                    viewerId = state.user?.id ?: 0,
                                    onBack = {
                                        if (backStack.lastOrNull() == destination)
                                            backStack.removeLastOrNull()
                                    },
                                    onGroup = {
                                        if (editor.group?.id != it) viewModel.selectGroup(it)
                                    },
                                    onLoadMore = { viewModel.loadGroups() },
                                    onReload = {
                                        viewModel.load(
                                            destination.groupId,
                                            destination.expenseId,
                                            refreshing = true,
                                        )
                                    },
                                    onSave = viewModel::save,
                                    onPhoto = viewModel::uploadPhoto,
                                    loadPhoto = viewModel::photo,
                                )
                            }

                            entry<CreateGroup> {
                                val viewModel: CreateGroupViewModel = hiltViewModel()
                                val createState by viewModel.uiState.collectAsStateWithLifecycle()
                                val resultBus = LocalResultEventBus.current
                                LaunchedEffect(createState.createdGroup) {
                                    createState.createdGroup?.let { group ->
                                        resultBus.sendResult(result = GroupCreationResult(group))
                                        if (backStack.lastOrNull() == CreateGroup)
                                            backStack.removeLastOrNull()
                                    }
                                }
                                LaunchedEffect(friendsRevision) {
                                    viewModel.ensureFriendsLoaded(friendsRevision)
                                }
                                CreateGroupScreen(
                                    state = createState,
                                    onFriendToggle = viewModel::toggleFriend,
                                    onLoadFriends = { viewModel.loadFriends() },
                                    onMoreFriends = { viewModel.loadFriends(true) },
                                    onNameChange = viewModel::onNameChange,
                                    onCurrencyChange = viewModel::onCurrencyChange,
                                    onCreate = viewModel::createGroup,
                                    onCancel = {
                                        val currentCreateState = viewModel.uiState.value
                                        if (
                                            backStack.lastOrNull() == CreateGroup &&
                                                !currentCreateState.isSaving &&
                                                currentCreateState.createdGroup == null
                                        ) {
                                            if (currentCreateState.createRequested) {
                                                resultBus.sendResult(
                                                    result = GroupCreationResult(null)
                                                )
                                            }
                                            backStack.removeLastOrNull()
                                        }
                                    },
                                )
                            }

                            entry<Analytics> {
                                val viewModel: AnalyticsViewModel = hiltViewModel()
                                val analyticsState by
                                    viewModel.uiState.collectAsStateWithLifecycle()
                                LaunchedEffect(ledgerRevision, membershipRevision) {
                                    viewModel.refreshIfLedgerChanged(
                                        ledgerRevision,
                                        membershipRevision,
                                    )
                                }
                                AnalyticsScreen(
                                    analyticsState,
                                    viewModel::applyRange,
                                    viewModel::refresh,
                                    onBack = {
                                        if (backStack.lastOrNull() == Analytics)
                                            backStack.removeLastOrNull()
                                    },
                                )
                            }

                            entry<History> {
                                val viewModel: HistoryViewModel =
                                    hiltViewModel(checkNotNull(sessionOwner))
                                val historyState by viewModel.uiState.collectAsStateWithLifecycle()
                                ForegroundPolling(current == History, poll = viewModel::poll)
                                LaunchedEffect(ledgerRevision) {
                                    viewModel.refreshIfLedgerChanged(ledgerRevision)
                                }
                                tabStateHolder.SaveableStateProvider("history") {
                                    ActivityScreen(
                                        state = historyState,
                                        onDateSelected = viewModel::onDateSelected,
                                        onApplyFilters = viewModel::applyFilters,
                                        onRefresh = viewModel::refresh,
                                        onLoadMore = viewModel::loadMore,
                                    )
                                }
                            }

                            entry<AvatarEditor> {
                                val viewModel: AvatarEditorViewModel = hiltViewModel()
                                val editorState by viewModel.uiState.collectAsStateWithLifecycle()
                                state.user?.let { user ->
                                    AvatarEditorScreen(
                                        user,
                                        editorState,
                                        viewModel::save,
                                        onBack = {
                                            if (backStack.lastOrNull() == AvatarEditor)
                                                backStack.removeLastOrNull()
                                        },
                                    )
                                }
                            }

                            entry<AddFriend> {
                                AddFriendScreen(
                                    onBack = {
                                        if (backStack.lastOrNull() == AddFriend)
                                            backStack.removeLastOrNull()
                                    },
                                    onInvite = { social?.manage(null) },
                                    onPaste = { pasteOpen = true },
                                )
                            }
                            entry<Friends> {
                                val model = checkNotNull(social)
                                LaunchedEffect(Unit) { model.ensureFriendsLoaded() }
                                FriendsScreen(
                                    socialState,
                                    { backStack.removeLastOrNull() },
                                    model::refreshFriends,
                                    { model.loadFriends(true) },
                                    { model.manage(null) },
                                    { backStack.add(MemberProfile(it)) },
                                    { pasteOpen = true },
                                )
                            }
                            entry<FriendPicker> { destination ->
                                val model = checkNotNull(social)
                                val results = LocalResultEventBus.current
                                LaunchedEffect(destination.groupId) {
                                    model.resetSelection()
                                    model.ensureFriendsLoaded()
                                }
                                LaunchedEffect(socialState.addedGroup) {
                                    if (socialState.addedGroup == destination.groupId) {
                                        results.sendResult(result = MembersChanged)
                                        model.resetSelection()
                                        backStack.removeLastOrNull()
                                    }
                                }
                                FriendsScreen(
                                    socialState,
                                    { backStack.removeLastOrNull() },
                                    model::refreshFriends,
                                    { model.loadFriends(true) },
                                    {},
                                    {},
                                    {},
                                    destination.groupId,
                                    socialState.selected,
                                    model::toggle,
                                    { model.addToGroup(destination.groupId) },
                                )
                            }
                            entry<MemberProfile> { destination ->
                                val model: ProfileViewModel = hiltViewModel()
                                val profile by model.state.collectAsStateWithLifecycle()
                                LaunchedEffect(destination.userId) {
                                    model.ensureLoaded(destination.userId)
                                }
                                LaunchedEffect(profile.friendAdded, profile.friendRemoved) {
                                    if (profile.friendAdded || profile.friendRemoved) {
                                        friendsRevision++
                                        social?.friendsChanged()
                                        model.friendChangeHandled()
                                    }
                                }
                                MemberProfileScreen(
                                    profile,
                                    state.user?.id ?: 0,
                                    { backStack.removeLastOrNull() },
                                    { model.load(destination.userId) },
                                    model::addFriend,
                                    model::removeFriend,
                                    onOpenGroup = {
                                        if (backStack.lastOrNull() == destination)
                                            backStack.add(GroupDetails(it))
                                    },
                                )
                            }

                            entry<Account> {
                                state.user?.let { user ->
                                    LaunchedEffect(user.id) {
                                        signInViewModel.loadProfile()
                                        social?.ensureFriendsLoaded()
                                    }
                                    AccountScreen(
                                        user = user,
                                        isSigningOut = state.isLoading,
                                        isRefreshing = state.isRefreshingProfile,
                                        isLoadingProfile = state.isLoadingProfile,
                                        profileRefreshFailed = state.profileRefreshFailed,
                                        logoutFailed = state.logoutFailed,
                                        onRefresh = {
                                            signInViewModel.refreshProfile()
                                            social?.refreshFriends()
                                        },
                                        onSignOut = signInViewModel::logout,
                                        onEditAvatar = { backStack.add(AvatarEditor) },
                                        friends = socialState.friends,
                                        friendsLoading = socialState.busy,
                                        friendsFailed = socialState.friendsFailed,
                                        onRetryFriends = { social?.refreshFriends() },
                                        onOpenFriend = { backStack.add(MemberProfile(it)) },
                                        onViewFriends = {
                                            if (backStack.lastOrNull() == Account)
                                                backStack.add(Friends)
                                        },
                                        onAddFriend = {
                                            if (backStack.lastOrNull() == Account)
                                                backStack.add(AddFriend)
                                        },
                                    )
                                }
                            }
                        },
                )
            }
            if (pasteOpen)
                PasteInviteSheet(
                    { pasteOpen = false },
                    {
                        pasteOpen = false
                        inbox.receive(it)
                    },
                )
            if (socialState.sharing)
                ShareInviteSheet(
                    socialState,
                    { social?.closeSharing() },
                    { social?.issue() },
                    { social?.revoke() },
                    { social?.manage(socialState.group) },
                )
            if (
                incoming.link != null &&
                    incoming.accepted == null &&
                    (isSignedIn || current !in listOf(Signin, Register))
            ) {
                IncomingInviteSheet(
                    incoming,
                    isSignedIn,
                    inbox::dismiss,
                    { if (backStack.lastOrNull() != Signin) backStack.add(Signin) },
                    inbox::accept,
                    inbox::retry,
                )
            }
        }
    }
}

private fun screenSlide(
    direction: Int,
    animation: FiniteAnimationSpec<IntOffset>,
): ContentTransform =
    slideInHorizontally(animationSpec = animation) { width -> direction * width } togetherWith
        slideOutHorizontally(animationSpec = animation) { width -> -direction * width }

private data object ExpenseSaved

private data object MembersChanged

private data object GroupsChanged

@Composable
private fun LedgerActionFab(onGroup: () -> Unit, onExpense: () -> Unit) {
    PopKitFab(
        label = stringResource(R.string.ledger_add_action),
        actions =
            listOf(
                PopKitFabAction(stringResource(R.string.create_group), onGroup),
                PopKitFabAction(stringResource(R.string.add_expense), onExpense),
            ),
    )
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
    PopKitBottomBar(
        items =
            listOf(
                PopKitNavigationItem<NavKey>(
                    Home,
                    stringResource(R.string.home_title),
                    popKitNavigationIcon(PopKitNavigationIcon.Home),
                    preserveIconColors = true,
                ),
                PopKitNavigationItem<NavKey>(
                    Groups,
                    stringResource(R.string.groups_title),
                    popKitNavigationIcon(PopKitNavigationIcon.Groups),
                    preserveIconColors = true,
                ),
                PopKitNavigationItem<NavKey>(
                    History,
                    stringResource(R.string.history_title),
                    popKitNavigationIcon(PopKitNavigationIcon.Activity),
                    preserveIconColors = true,
                ),
                PopKitNavigationItem<NavKey>(
                    Account,
                    stringResource(R.string.account_title),
                    popKitNavigationIcon(PopKitNavigationIcon.Account),
                    preserveIconColors = true,
                ),
            ),
        selected = selected,
        enabled = enabled,
        showLabels = true,
        selectionColor = PopKitTheme.colors.primaryContainer,
        onSelect = onSelect,
    )
}
