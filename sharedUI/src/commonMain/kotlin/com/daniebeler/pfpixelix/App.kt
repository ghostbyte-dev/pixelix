package com.daniebeler.pfpixelix

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import co.touchlab.kermit.Logger
import coil3.compose.AsyncImage
import com.daniebeler.pfpixelix.di.AppComponent
import com.daniebeler.pfpixelix.di.LocalAppComponent
import com.daniebeler.pfpixelix.ui.composables.profile.own_profile.AccountSwitchBottomSheet
import com.daniebeler.pfpixelix.ui.composables.settings.preferences.prefs.PreferencesComposable
import com.daniebeler.pfpixelix.ui.composables.widgets.LocalServerPlatforms
import com.daniebeler.pfpixelix.ui.composables.widgets.ReverseModalNavigationDrawer
import com.daniebeler.pfpixelix.ui.events.GlobalNavigationEvent
import com.daniebeler.pfpixelix.ui.navigation.AppNavigator
import com.daniebeler.pfpixelix.ui.navigation.Destination
import com.daniebeler.pfpixelix.ui.navigation.appEntryProvider
import com.daniebeler.pfpixelix.ui.navigation.rememberAppNavigationState
import com.daniebeler.pfpixelix.ui.theme.PixelixTheme
import com.daniebeler.pfpixelix.utils.end
import com.daniebeler.pfpixelix.utils.registerPushNotificationsForSessions
import dev.zacsweers.metrox.viewmodel.LocalMetroViewModelFactory
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import pixelix.app.generated.resources.Res
import pixelix.app.generated.resources.add_circle
import pixelix.app.generated.resources.bookmark
import pixelix.app.generated.resources.default_avatar
import pixelix.app.generated.resources.home
import pixelix.app.generated.resources.house
import pixelix.app.generated.resources.house_strong
import pixelix.app.generated.resources.new_post
import pixelix.app.generated.resources.notifications
import pixelix.app.generated.resources.notifications_strong
import pixelix.app.generated.resources.profile
import pixelix.app.generated.resources.search
import pixelix.app.generated.resources.search_strong

val LocalSnackbarPresenter = compositionLocalOf<(String) -> Unit> {
    error("No LocalSnackbarPresenter provided")
}

private data class PendingNotificationNavigation(
    val sessionKey: String?,
    val nonce: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(
    appComponent: AppComponent, exitApp: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    DisposableEffect(uriHandler) {
        val systemUrlHandler = appComponent.systemUrlHandler
        systemUrlHandler.uriHandler = uriHandler
        onDispose {
            systemUrlHandler.uriHandler = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (appComponent.authService.getCurrentSession() != null) {
                    appComponent.notificationBadgeRefresher.refresh()
                    appComponent.directMessagesBadgeRefresher.refresh()
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        appComponent.serverPlatformService.load()
    }
    val serverPlatforms by appComponent.serverPlatformService.platforms.collectAsState()

    CompositionLocalProvider(
        LocalAppComponent provides appComponent,
        LocalServerPlatforms provides serverPlatforms,
        LocalMetroViewModelFactory provides appComponent.metroViewModelFactory
    ) {
        PixelixTheme {
            var activeUser by remember { mutableStateOf<String?>("unknown") }
            var activeUserName by remember { mutableStateOf<String?>(null) }
            var activeSessionKey by remember { mutableStateOf<String?>(null) }
            var pendingNotificationNavigation by remember {
                mutableStateOf<PendingNotificationNavigation?>(null)
            }
            var notificationNavNonce by remember { mutableStateOf(0L) }
            LaunchedEffect(Unit) {
                appComponent.preferences.preload()
                val authService = appComponent.authService
                authService.openSessionIfExist()

                appComponent.notificationBadgeRefresher.start()
                appComponent.directMessagesBadgeRefresher.start()

                launch {
                    authService.activeUser.collect {
                        activeSessionKey = authService.getCurrentSession()?.key()
                        activeUser = it
                    }
                }
                launch {
                    authService.activeUserName.collect {
                        activeUserName = it
                    }
                }
            }
            if (activeUser == "unknown") return@PixelixTheme

            // navigation3-browser permits a single binding for the lifetime of the page.
            // Keep it outside the session key so login/logout does not dispose the active binding.
            BrowserIntegration()

            LaunchedEffect(Unit) {
                appComponent.pushNotificationIntentHandler.pendingNotifications.collect { targetAccountId ->
                    Logger.d(tag = "pushNotification") {
                        "navigate to notifications for account: $targetAccountId, activeUser=$activeUser, activeSessionKey=$activeSessionKey"
                    }
                    val currentKey = appComponent.authService.getCurrentSession()?.key()
                    if (!targetAccountId.isNullOrEmpty() && targetAccountId != currentKey) {
                        val sessions = appComponent.authService.getAvailableSessions()
                        val targetCreds = sessions.sessions[targetAccountId]
                            ?: sessions.sessions.values.firstOrNull {
                                it.key() == targetAccountId || it.accountId == targetAccountId
                            }
                        val targetKey = targetCreds?.key()

                        if (targetKey != null && targetKey != currentKey) {
                            appComponent.authService.openSessionIfExist(targetKey)
                        }
                    }
                    val resolvedKey = appComponent.authService.getCurrentSession()?.key()
                    notificationNavNonce += 1L
                    pendingNotificationNavigation = PendingNotificationNavigation(
                        sessionKey = resolvedKey,
                        nonce = notificationNavNonce
                    )
                }
            }

            key(activeSessionKey, activeUser, activeUserName) {
                val scope = rememberCoroutineScope()
                val drawerState = rememberDrawerState(DrawerValue.Closed)
                val sheetState = rememberBottomSheetState(
                    initialValue = SheetValue.Hidden,
                    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
                )
                var showAccountSwitchBottomSheet by remember { mutableStateOf(false) }
                val startDestination =
                    if (activeUser == null) Destination.FirstLogin else Destination.HomeTabFeeds
                val navigationState = rememberAppNavigationState(startDestination)
                val navController = remember(navigationState, exitApp) {
                    AppNavigator(navigationState, exitApp, activeUser, activeUserName)
                }

                val snackbarHostState = remember { SnackbarHostState() }
                val snackBarPresenter: (String) -> Unit = { msg ->
                    scope.launch {
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                LaunchedEffect(pendingNotificationNavigation) {
                    val pending = pendingNotificationNavigation ?: return@LaunchedEffect
                    if (pending.sessionKey == activeSessionKey) {
                        pendingNotificationNavigation = null
                        if (activeUser != null) {
                            navController.navigate(Destination.HomeTabNotifications(refresh = true)) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(navController.graph.findStartDestination().id) {
                                    inclusive = false
                                    saveState = true
                                }
                            }
                        }
                    }
                }

                //Note that wrapping something in key
                // won't actually clean up any ViewModel instances associated with destinations -
                // they'll continue to exist and run for the entire lifetime of the containing
                // Activity/Fragment because you didn't actually destroy them properly,
                // you just dropped any access to them
                LaunchedEffect(activeSessionKey, activeUser, activeUserName) {
                    navController.clearBackStack(Destination.HomeTabFeeds)
                    navController.clearBackStack(Destination.HomeTabSearch)
                    navController.clearBackStack(Destination.HomeTabNewPost())
                    navController.clearBackStack(Destination.HomeTabNotifications(refresh = false))
                    navController.clearBackStack(Destination.HomeTabNotifications(refresh = true))
                    navController.clearBackStack(Destination.HomeTabOwnProfile)

                    val availableSessions = appComponent.authService.getAvailableSessions()
                    registerPushNotificationsForSessions(
                        context = appComponent.context,
                        pushSubscriptionService = appComponent.pushSubscriptionService,
                        sessions = availableSessions.sessions.values,
                        distributorPreference = appComponent.preferences.pushDistributor,
                        setDistributorPreference = { distributor ->
                            appComponent.preferences.pushDistributor = distributor
                        }
                    )
                }

                LaunchedEffect(appComponent.globalNavigator) {
                    appComponent.globalNavigator.navigationEvents.collect { event ->
                        when (event) {
                            is GlobalNavigationEvent.NavigateToLogin -> {
                                navController.clearAndNavigate(Destination.FirstLogin)
                            }
                        }
                    }
                }

                CompositionLocalProvider(
                    LocalSnackbarPresenter provides snackBarPresenter
                ) {
                    ReverseModalNavigationDrawer(
                        gesturesEnabled = drawerState.isOpen,
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerState = drawerState,
                                drawerShape = shapes.extraLarge.end(0.dp),
                            ) {
                                PreferencesComposable(navController, drawerState, {
                                    scope.launch {
                                        drawerState.close()
                                    }
                                })
                            }
                        }) {
                        val scrollBehaviorBottom =
                            FloatingToolbarDefaults.exitAlwaysScrollBehavior(exitDirection = FloatingToolbarExitDirection.Bottom)

                        val currentDestination = navigationState.currentDestination
                        val showBottomBar = currentDestination == Destination.Feeds ||
                                currentDestination is Destination.Search ||
                                currentDestination == Destination.Notifications ||
                                currentDestination == Destination.OwnProfile ||
                                currentDestination in HomeTab.entries.map { it.destination }

                        Scaffold(
                            contentWindowInsets = WindowInsets(0),
                            snackbarHost = {
                                val extraBottomPadding = if (showBottomBar) 80.dp else 16.dp
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier
                                        .navigationBarsPadding()
                                        .padding(bottom = extraBottomPadding)
                                )
                            },
                            modifier = Modifier.nestedScroll(scrollBehaviorBottom)
                        ) { paddingValues ->
                            Box(Modifier.fillMaxSize().padding(paddingValues)) {
                                val popEnter = slideInHorizontally(tween(300)) { -it / 3 } + fadeIn(tween(300))
                                val popExit = slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(300))

                                NavDisplay(
                                    entries = navigationState.decoratedEntries(
                                        appEntryProvider(
                                            navController,
                                            { scope.launch { drawerState.open() } },
                                            exitApp
                                        )
                                    ),
                                    onBack = navController::popBackStack,
                                    sceneStrategies = listOf(
                                        remember { DialogSceneStrategy() },
                                        remember { SinglePaneSceneStrategy() },
                                    ),
                                    transitionSpec = {
                                        slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(300)) togetherWith
                                            slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(300))
                                    },
                                    popTransitionSpec = {
                                        popEnter togetherWith popExit
                                    },
                                    predictivePopTransitionSpec = {
                                        popEnter togetherWith popExit
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )

                                if (showBottomBar) {
                                    Box(
                                        modifier = Modifier.align(Alignment.BottomCenter)
                                    ) {
                                        BottomBarFloating(
                                            navController,
                                            navigationState.currentDestination,
                                            navigationState.currentTopLevel,
                                            scrollBehaviorBottom
                                        )

                                    }
                                }
                            }
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    appComponent.systemFileShare.shareFilesRequests.collect { uris ->
                        if (activeUser != null) {
                            navController.navigate(Destination.HomeTabNewPost(uris.map { it.toString() })) {
                                launchSingleTop = true
                                restoreState = false
                                popUpTo(navController.graph.findStartDestination().id) {
                                    inclusive = false
                                    saveState = true
                                }
                            }
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    appComponent.accountIntentHandler.pendingAccount.collect { accountPair ->
                        if (accountPair.first.isNotEmpty() && accountPair.second.isNotEmpty()) {
                            navController.navigate(
                                Destination.Profile(accountPair.first, accountPair.second)
                            )
                        }
                    }
                }

                if (showAccountSwitchBottomSheet) {
                    ModalBottomSheet(
                        onDismissRequest = {
                            showAccountSwitchBottomSheet = false
                        }, sheetState = sheetState
                    ) {
                        AccountSwitchBottomSheet(
                            navController = navController,
                            closeBottomSheet = { showAccountSwitchBottomSheet = false },
                            null
                        )
                    }
                }
            }
        }
    }
}

private enum class HomeTab(
    val destination: Destination,
    val icon: DrawableResource,
    val activeIcon: DrawableResource,
    val label: StringResource
) {
    Feeds(
        Destination.HomeTabFeeds, Res.drawable.house, Res.drawable.house_strong, Res.string.home
    ),
    Search(
        Destination.HomeTabSearch,
        Res.drawable.search,
        Res.drawable.search_strong,
        Res.string.search
    ),
    Notifications(
        Destination.HomeTabNotifications(refresh = false),
        Res.drawable.notifications,
        Res.drawable.notifications_strong,
        Res.string.notifications
    ),
    OwnProfile(
        Destination.HomeTabOwnProfile,
        Res.drawable.bookmark,
        Res.drawable.bookmark,
        Res.string.profile
    )
}

@Composable
private fun BottomBarFloating(
    navController: AppNavigator,
    currentDestination: Destination,
    currentTopLevel: Destination,
    scrollBehavior: FloatingToolbarScrollBehavior
) {
    var avatar by remember { mutableStateOf<String?>(null) }
    val appComponent = LocalAppComponent.current
    val unreadCount by appComponent.notificationBadgeState.count.collectAsState()
    val showNewPostButton by appComponent.preferences.showNewPostButtonInNavBarFlow.collectAsState(
        appComponent.preferences.showNewPostButtonInNavBar
    )
    LaunchedEffect(Unit) {
        val authService = appComponent.authService
        authService.activeUser.map { authService.getCurrentSession() }.collect {
            avatar = it?.avatar
        }
    }

    val systemNavigationBarHeight =
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    HorizontalFloatingToolbar(
        expanded = true,
        scrollBehavior = if (currentDestination is Destination.NewPost) null else scrollBehavior,
        modifier = Modifier.padding(bottom = systemNavigationBarHeight + 4.dp),
        colors = FloatingToolbarColors(
            toolbarContentColor = MaterialTheme.colorScheme.onSurface,
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            fabContentColor = MaterialTheme.colorScheme.primary,
            fabContainerColor = MaterialTheme.colorScheme.error
        )
    ) {
        HomeTab.entries.forEach { tab ->
            // Not a tab: opens the editor on top of the current screen
            if (tab == HomeTab.Notifications && showNewPostButton) {
                IconButton(onClick = {
                    navController.navigate(Destination.NewPost()) { launchSingleTop = true }
                }) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.add_circle),
                        modifier = Modifier.size(28.dp),
                        contentDescription = stringResource(Res.string.new_post)
                    )
                }
            }

            val isSelected = currentDestination == tab.destination


            val containerColor =
                if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
            val contentColor =
                if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            Box {
                IconButton(
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = containerColor, contentColor = contentColor
                    ), onClick = {
                        if (!isSelected) {
                            navController.navigate(tab.destination) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(navController.graph.findStartDestination().id) {
                                    inclusive = false
                                    saveState = true
                                }
                            }
                        } else {
                            if (currentDestination is Destination.Search || currentTopLevel == Destination.HomeTabSearch) {
                                appComponent.searchFieldFocus.focus()
                            } else if (currentDestination == Destination.Feeds || currentTopLevel == Destination.HomeTabFeeds) {
                                appComponent.backToTopTrigger.scrollToTop()
                            }
                        }
                    }) {
                    if (tab == HomeTab.OwnProfile && avatar != null) {
                        AsyncImage(
                            model = avatar,
                            error = painterResource(Res.drawable.default_avatar),
                            contentDescription = "",
                            modifier = Modifier.height(30.dp).width(30.dp).clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = vectorResource(
                                if (isSelected) tab.activeIcon else tab.icon
                            ),
                            modifier = Modifier.size(28.dp),
                            contentDescription = stringResource(tab.label)
                        )
                    }
                }
                if (tab == HomeTab.Notifications && unreadCount > 0) {
                    // Inverted on the selected tab, whose button already has the primary color
                    Badge(
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = (-4).dp, y = 4.dp),
                        containerColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                    }
                }
            }
        }
    }
}

expect fun EdgeToEdgeDialogProperties(
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = false,
    usePlatformDefaultWidth: Boolean = false
): DialogProperties
