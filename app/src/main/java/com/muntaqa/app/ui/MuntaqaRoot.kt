package com.muntaqa.app.ui

import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.muntaqa.app.R
import com.muntaqa.app.data.media.MediaAccess
import com.muntaqa.app.data.media.MediaPermissions
import com.muntaqa.app.MainActivity
import com.muntaqa.app.data.preferences.AppLanguage
import com.muntaqa.app.data.preferences.AppPreferences
import com.muntaqa.app.data.preferences.AppTheme
import com.muntaqa.app.data.repository.RefreshResult
import com.muntaqa.app.di.AppContainer
import com.muntaqa.app.ui.feed.PermissionGate
import com.muntaqa.app.ui.feed.PlayerViewModel
import com.muntaqa.app.ui.feed.VideoFeedScreen
import com.muntaqa.app.ui.library.FavoritesScreen
import com.muntaqa.app.ui.library.LibraryScreen
import com.muntaqa.app.ui.settings.AboutScreen
import com.muntaqa.app.ui.settings.ManageLibraryScreen
import com.muntaqa.app.ui.settings.SettingsScreen
import com.muntaqa.app.ui.theme.MuntaqaTheme
import com.muntaqa.app.util.findActivity
import kotlinx.coroutines.launch

internal object Routes {
    const val HOME = "home"
    const val LIBRARY = "library"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val MANAGE = "manage"
    const val ABOUT = "about"
    const val PLAYER = "player/{videoId}?source={source}&token={token}"

    fun player(videoId: Long, source: String, token: String?): String {
        val encodedSource = Uri.encode(source)
        val encodedToken = token?.let { Uri.encode(it) } ?: ""
        return "player/$videoId?source=$encodedSource&token=$encodedToken"
    }
}

private enum class MainTab(
    val route: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val labelRes: Int,
) {
    HOME(Routes.HOME, Icons.Rounded.Home, Icons.Rounded.Home, R.string.nav_home),
    LIBRARY(Routes.LIBRARY, Icons.Rounded.VideoLibrary, Icons.Rounded.VideoLibrary, R.string.nav_library),
    FAVORITES(Routes.FAVORITES, Icons.Rounded.FavoriteBorder, Icons.Rounded.Favorite, R.string.nav_favorites),
    SETTINGS(Routes.SETTINGS, Icons.Rounded.Settings, Icons.Rounded.Settings, R.string.nav_settings),
}

private val MAIN_ROUTES = MainTab.entries.mapTo(HashSet()) { it.route }

/**
 * Application root: applies the persisted language, layout direction and theme
 * to the whole tree, then hosts the four tabs plus the full-screen destinations.
 */
@Composable
fun MuntaqaRoot(container: AppContainer) {
    val initialPreferences = remember {
        AppPreferences(language = container.preferences.bootLanguage())
    }
    val prefs by container.preferences.preferences.collectAsStateWithLifecycle(
        initialValue = initialPreferences,
    )
    val language = prefs.language
    val layoutDirection = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val darkTheme = when (prefs.theme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }

    MuntaqaTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(
            LocalAppLanguage provides language,
            LocalThumbnailRepository provides container.thumbnails,
            LocalLayoutDirection provides layoutDirection,
        ) {
            MuntaqaApp(container = container, darkTheme = darkTheme)
        }
    }
}

@Composable
private fun MuntaqaApp(container: AppContainer, darkTheme: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Set when the activity is restarted after a language change, so the user
    // lands back on the tab they switched languages from.
    val startRoute = remember(activity) {
        activity?.intent?.getStringExtra(MainActivity.EXTRA_START_ROUTE)
            ?.takeIf { it in MAIN_ROUTES }
            ?: Routes.HOME
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val selectedTabRoute = currentRoute ?: Routes.HOME

    var access by remember { mutableStateOf(MediaPermissions.accessLevel(context)) }
    var permissionRequested by rememberSaveable { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var pausedOnce by remember { mutableStateOf(false) }
    var lastAutoRefreshAt by remember { mutableLongStateOf(0L) }

    // The onboarding gate is full-screen and cinematic, so the tabs stay hidden there.
    val onGate = (currentRoute == null || currentRoute == Routes.HOME) && access == MediaAccess.NONE
    val showBottomBar = (currentRoute == null || currentRoute in MAIN_ROUTES) && !onGate

    val showSnackbar: ShowSnackbar = remember(snackbarHostState, scope) {
        { message, actionLabel, onAction ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = actionLabel,
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) onAction?.invoke()
            }
            Unit
        }
    }

    fun refreshLibrary(announce: Boolean) {
        if (isRefreshing) return
        if (access == MediaAccess.NONE) {
            if (announce) showSnackbar(context.resources.getString(R.string.refresh_no_access), null, null)
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (!announce && now - lastAutoRefreshAt < AUTO_REFRESH_DEBOUNCE_MS) return
        lastAutoRefreshAt = now
        isRefreshing = true
        scope.launch {
            val result = container.repository.refreshLibrary()
            isRefreshing = false
            if (announce) {
                val message = when (result) {
                    is RefreshResult.Success -> {
                        val resId = if (result.partial) R.plurals.refresh_partial else R.plurals.refresh_done
                        context.resources.getQuantityString(resId, result.total, result.total)
                    }
                    RefreshResult.NoAccess -> context.resources.getString(R.string.refresh_no_access)
                    is RefreshResult.Error -> context.resources.getString(R.string.refresh_failed)
                }
                showSnackbar(message, null, null)
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        permissionRequested = true
        access = MediaPermissions.accessLevel(context)
    }
    val requestPermission = {
        permissionLauncher.launch(MediaPermissions.requiredPermissions())
    }
    val openSettings = {
        MediaPermissions.openAppSettings(context)
    }

    // Refresh when access is first granted or changes, and re-check on resume.
    LaunchedEffect(access) {
        if (access != MediaAccess.NONE) refreshLibrary(announce = false)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> pausedOnce = true
                Lifecycle.Event.ON_RESUME -> {
                    val newAccess = MediaPermissions.accessLevel(context)
                    if (newAccess != access) {
                        access = newAccess
                    } else if (pausedOnce && newAccess != MediaAccess.NONE) {
                        refreshLibrary(announce = false)
                    }
                    pausedOnce = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Status/navigation bar icon contrast: the feed is always dark; other
    // screens follow the app theme.
    val onFeed = currentRoute == Routes.HOME || currentRoute == Routes.PLAYER
    DisposableEffect(onFeed, darkTheme, activity, view) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !onFeed && !darkTheme
            controller.isAppearanceLightNavigationBars = !onFeed && !darkTheme
        }
        onDispose { }
    }

    // After a language restart the Settings tab is the only entry on the back
    // stack, so back should lead to Home instead of closing the app.
    BackHandler(
        enabled = startRoute == Routes.SETTINGS &&
            currentRoute == Routes.SETTINGS &&
            navController.previousBackStackEntry == null,
    ) {
        navigateToTab(navController, Routes.HOME)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                MuntaqaSnackbar(data)
            }
        },
        bottomBar = {
            if (showBottomBar) {
                MuntaqaBottomBar(
                    selectedRoute = selectedTabRoute,
                    onSelect = { route -> navigateToTab(navController, route) },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            composable(Routes.HOME) {
                if (access == MediaAccess.NONE) {
                    val rationale = activity?.let { MediaPermissions.shouldShowRationale(it) } ?: false
                    PermissionGate(
                        denied = permissionRequested && !rationale,
                        onRequest = requestPermission,
                        onOpenSettings = openSettings,
                    )
                } else {
                    val viewModel: PlayerViewModel = viewModel(
                        key = "home_feed",
                        factory = viewModelFactory {
                            initializer {
                                PlayerViewModel(
                                    repository = container.repository,
                                    prefs = container.preferences,
                                    isHome = true,
                                )
                            }
                        },
                    )
                    VideoFeedScreen(
                        controller = viewModel,
                        isDirect = false,
                        onBack = null,
                        onOpenManage = { navController.navigate(Routes.MANAGE) },
                        onNavigateLibrary = { navigateToTab(navController, Routes.LIBRARY) },
                        onRefreshLibrary = { refreshLibrary(announce = true) },
                        onShowSnackbar = showSnackbar,
                    )
                }
            }

            composable(Routes.LIBRARY) {
                LibraryScreen(
                    container = container,
                    access = access,
                    isRefreshing = isRefreshing,
                    permissionRequested = permissionRequested,
                    onRequestPermission = requestPermission,
                    onOpenSettings = openSettings,
                    onOpenManage = { navController.navigate(Routes.MANAGE) },
                    onRefreshLibrary = { refreshLibrary(announce = true) },
                    onPlay = { videoId, source, token ->
                        navController.navigate(Routes.player(videoId, source, token))
                    },
                    onShowSnackbar = showSnackbar,
                )
            }

            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    container = container,
                    access = access,
                    isRefreshing = isRefreshing,
                    permissionRequested = permissionRequested,
                    onRequestPermission = requestPermission,
                    onOpenSettings = openSettings,
                    onOpenManage = { navController.navigate(Routes.MANAGE) },
                    onRefreshLibrary = { refreshLibrary(announce = true) },
                    onBrowseLibrary = { navigateToTab(navController, Routes.LIBRARY) },
                    onPlay = { videoId, source, token ->
                        navController.navigate(Routes.player(videoId, source, token))
                    },
                    onShowSnackbar = showSnackbar,
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    container = container,
                    access = access,
                    isRefreshing = isRefreshing,
                    permissionRequested = permissionRequested,
                    onRequestPermission = requestPermission,
                    onOpenSettings = openSettings,
                    onRefreshLibrary = { refreshLibrary(announce = true) },
                    onOpenManage = { navController.navigate(Routes.MANAGE) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onShowSnackbar = showSnackbar,
                )
            }

            composable(Routes.MANAGE) {
                ManageLibraryScreen(
                    container = container,
                    access = access,
                    onBack = { navController.popBackStack() },
                    onRequestPermission = requestPermission,
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }

            composable(
                route = Routes.PLAYER,
                arguments = listOf(
                    navArgument("videoId") { type = NavType.LongType },
                    navArgument("source") {
                        type = NavType.StringType
                        defaultValue = "library"
                    },
                    navArgument("token") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val videoId = entry.arguments?.getLong("videoId") ?: -1L
                val source = entry.arguments?.getString("source") ?: "library"
                val token = entry.arguments?.getString("token")?.takeIf { it.isNotEmpty() }
                val viewModel: PlayerViewModel = viewModel(
                    key = "direct_$videoId",
                    factory = viewModelFactory {
                        initializer {
                            PlayerViewModel(
                                repository = container.repository,
                                prefs = container.preferences,
                                isHome = false,
                                startId = videoId,
                                source = source,
                                queueToken = token,
                            )
                        }
                    },
                )
                VideoFeedScreen(
                    controller = viewModel,
                    isDirect = true,
                    onBack = { navController.popBackStack() },
                    onOpenManage = { navController.navigate(Routes.MANAGE) },
                    onNavigateLibrary = null,
                    onRefreshLibrary = { refreshLibrary(announce = true) },
                    onShowSnackbar = showSnackbar,
                )
            }
        }
    }
}

private const val AUTO_REFRESH_DEBOUNCE_MS = 1_200L

private fun navigateToTab(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun MuntaqaBottomBar(
    selectedRoute: String,
    onSelect: (String) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                modifier = Modifier.height(72.dp),
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = selectedRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelect(tab.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(23.dp),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(tab.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun MuntaqaSnackbar(data: SnackbarData) {
    Snackbar(
        snackbarData = data,
        shape = RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        actionColor = MaterialTheme.colorScheme.inversePrimary,
        dismissActionContentColor = MaterialTheme.colorScheme.inverseOnSurface,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
