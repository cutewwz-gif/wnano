package com.wai.wnano.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.wai.wnano.SessionViewModel
import com.wai.wnano.ui.components.LocalWearBackAction
import com.wai.wnano.ui.screens.AlbumScreen
import com.wai.wnano.ui.screens.BrowseScreen
import com.wai.wnano.ui.screens.HomeScreen
import com.wai.wnano.ui.screens.LogScreen
import com.wai.wnano.ui.screens.SettingsScreen
import com.wai.wnano.ui.screens.TransferScreen
import com.watch.osmo.core.OsmoClient

private object Routes {
    const val HOME = "home"
    const val BROWSE = "browse"
    const val TRANSFER = "transfer"
    const val ALBUM = "album"
    const val SETTINGS = "settings"
    const val LOG = "log"
}

@Composable
fun AppNavigation(session: SessionViewModel) {
    val navController = rememberSwipeDismissableNavController()
    val ui by session.ui.collectAsStateWithLifecycle()
    val canGoBack = navController.previousBackStackEntry != null
    BackHandler(enabled = canGoBack && SwipeBackGuard.isBlocked) {
        navController.popBackStack()
    }
    LaunchedEffect(ui.state) {
        when (ui.state) {
            OsmoClient.State.READY -> {
                if (navController.currentDestination?.route != Routes.BROWSE) {
                    navController.navigate(Routes.BROWSE) {
                        launchSingleTop = true
                    }
                }
            }
            OsmoClient.State.TRANSFERRING -> {
                if (navController.currentDestination?.route != Routes.TRANSFER) {
                    navController.navigate(Routes.TRANSFER) {
                        launchSingleTop = true
                    }
                }
            }
            else -> Unit
        }
    }
    CompositionLocalProvider(
            LocalWearBackAction provides {
                if (!navController.popBackStack()) {
                    session.disconnect()
                }
            }
        ) {
            SwipeDismissableNavHost(
                navController = navController,
                startDestination = Routes.HOME,
                userSwipeEnabled = !SwipeBackGuard.isBlocked
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        ui = ui,
                        onScan = { session.scan(true) },
                        onCancel = { session.scan(false) },
                        onConnect = { session.connect(it) },
                        onOpenAlbum = { navController.navigate(Routes.ALBUM) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                    )
                }
                composable(Routes.BROWSE) {
                    BrowseScreen(
                        ui = ui,
                        thumbs = session.thumbs,
                        onToggle = session::toggleSelect,
                        onSelectAll = session::selectAll,
                        onDownload = session::downloadSelected,
                        onLoadMore = session::loadMore,
                        onRefresh = session::refreshMedia,
                        onDisconnect = {
                            session.disconnect()
                            navController.popBackStack(Routes.HOME, inclusive = false)
                        }
                    )
                }
                composable(Routes.TRANSFER) {
                    TransferScreen(
                        ui = ui,
                        onCancel = session::cancelTransfers,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.ALBUM) { AlbumScreen() }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        ui = ui,
                        onKeepScreenOn = session::setKeepScreenOn,
                        onVibrate = session::setVibrate,
                        onOpenLog = { navController.navigate(Routes.LOG) }
                    )
                }
                composable(Routes.LOG) {
                    LogScreen(
                        logText = ui.logText,
                        onRefresh = session::refreshLog,
                        onCleanup = session::cleanup
                    )
                }
            }
        }
}
