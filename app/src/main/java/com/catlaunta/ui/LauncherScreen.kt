package com.catlaunta.ui

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.catlaunta.model.AppInfo
import com.catlaunta.model.LauncherSettings
import com.catlaunta.ui.components.AppActionSheet
import com.catlaunta.ui.components.WidgetMenuSheet
import com.catlaunta.ui.theme.LocalLauncherPalette

/**
 * Root of the launcher. Home, search, favorites editor and the two bottom
 * sheets all live here; the ViewModel owns persistence and the app list.
 */
@Composable
fun LauncherScreen(viewModel: LauncherViewModel) {
    val context = LocalContext.current

    val apps by viewModel.apps.collectAsState()
    val favoriteApps by viewModel.favoriteApps.collectAsState()
    val favoriteNames by viewModel.favoritePackageNames.collectAsState()
    val hiddenNames by viewModel.hiddenPackageNames.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val homeResetTick by viewModel.homeResetTick.collectAsState()
    val mediaState by viewModel.mediaState.collectAsState()
    val notificationPreviews by viewModel.notificationPreviews.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationAccess()
                viewModel.refreshMedia()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val visibleApps = remember(apps, hiddenNames) {
        apps.filterNot { it.packageName in hiddenNames }
    }

    var searchOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var favoritesEditorOpen by remember { mutableStateOf(false) }
    var themeEditorOpen by remember { mutableStateOf(false) }
    var themeEditorTab by remember { mutableStateOf(EditorTab.CLOCK) }
    var actionApp by remember { mutableStateOf<AppInfo?>(null) }

    LaunchedEffect(homeResetTick) {
        if (homeResetTick > 0) {
            searchOpen = false
            menuOpen = false
            favoritesEditorOpen = false
            themeEditorOpen = false
            actionApp = null
        }
    }

    fun launchApp(app: AppInfo) {
        searchOpen = false
        actionApp = null
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            Toast.makeText(context, app.label, Toast.LENGTH_SHORT).show()
        }
    }

    fun openAppInfo(app: AppInfo) {
        actionApp = null
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${app.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun uninstallApp(app: AppInfo) {
        actionApp = null
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun openSettings() {
        menuOpen = false
        context.startActivity(Intent(context, SettingsActivity::class.java))
    }

    BackHandler(enabled = searchOpen || favoritesEditorOpen || themeEditorOpen) {
        when {
            themeEditorOpen -> themeEditorOpen = false
            searchOpen -> searchOpen = false
            favoritesEditorOpen -> favoritesEditorOpen = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ScrimBackground(settings)

        if (themeEditorOpen) {
            ThemeEditorScreen(
                viewModel = viewModel,
                initialTab = themeEditorTab,
                onClose = { themeEditorOpen = false },
            )
        } else if (favoritesEditorOpen) {
            FavoritesEditorScreen(
                apps = visibleApps,
                favoriteApps = favoriteApps,
                onClose = { favoritesEditorOpen = false },
                onToggleFavorite = { app -> viewModel.toggleFavorite(app.packageName) },
                onMove = { app, direction -> viewModel.moveFavorite(app.packageName, direction) },
            )
        } else {
            HomeScreen(
                apps = visibleApps,
                favoriteApps = favoriteApps,
                settings = settings,
                mediaState = mediaState,
                notificationPreviews = notificationPreviews,
                isLoading = isLoading,
                onLaunch = ::launchApp,
                onLongPress = { app -> actionApp = app },
                onOpenSearch = { searchOpen = true },
                onLongPressClock = { menuOpen = true },
                onMediaPlayPause = viewModel::togglePlayPause,
                onMediaSkipPrevious = viewModel::skipToPrevious,
                onMediaSkipNext = viewModel::skipToNext,
                onMediaCycleMode = viewModel::cyclePlaybackMode,
                onMediaOpenPlayer = viewModel::openMediaPlayer,
            )
        }

        if (searchOpen) {
            SearchOverlay(
                apps = visibleApps,
                favoriteApps = favoriteApps,
                uiScale = settings.uiScale,
                onClose = { searchOpen = false },
                onLaunch = ::launchApp,
                onLongPress = { app ->
                    searchOpen = false
                    actionApp = app
                },
            )
        }

        val sheetApp = actionApp
        if (sheetApp != null) {
            AppActionSheet(
                app = sheetApp,
                isFavorite = sheetApp.packageName in favoriteNames,
                onDismiss = { actionApp = null },
                onOpen = { launchApp(sheetApp) },
                onToggleFavorite = { viewModel.toggleFavorite(sheetApp.packageName) },
                onAppInfo = { openAppInfo(sheetApp) },
                onUninstall = { uninstallApp(sheetApp) },
                onHide = {
                    viewModel.hideApp(sheetApp.packageName)
                    actionApp = null
                },
            )
        }

        if (menuOpen) {
            WidgetMenuSheet(
                settings = settings,
                onDismiss = { menuOpen = false },
                onClockStyle = {
                    menuOpen = false
                    themeEditorTab = EditorTab.CLOCK
                    themeEditorOpen = true
                },
                onMediaWidgetChange = { enabled ->
                    viewModel.updateSettings { it.copy(showMediaWidget = enabled) }
                },
                onBatteryChange = { enabled ->
                    viewModel.updateSettings { it.copy(showBattery = enabled) }
                },
                onDimChangeFinished = { newDim ->
                    viewModel.updateSettings { it.copy(dim = newDim) }
                },
                onFavorites = {
                    menuOpen = false
                    favoritesEditorOpen = true
                },
                onSettings = ::openSettings,
            )
        }
    }
}

/**
 * The wallpaper stays visible: a soft full-screen tint plus a stronger gradient
 * behind the clock and above the navigation bar keeps text readable on any
 * wallpaper. The dim slider scales both.
 */
@Composable
private fun ScrimBackground(settings: LauncherSettings) {
    val palette = LocalLauncherPalette.current
    val dim = settings.dim.coerceIn(0f, 1f)
    val base = 0.08f + dim * 0.16f
    val top = (0.12f + dim * 0.58f).coerceAtMost(0.86f)
    val bottom = (0.04f + dim * 0.22f).coerceAtMost(0.4f)

    Box(Modifier.fillMaxSize().background(palette.scrim.copy(alpha = base)))
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to palette.scrim.copy(alpha = top),
                    0.24f to palette.scrim.copy(alpha = top * 0.32f),
                    0.5f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1f to palette.scrim.copy(alpha = bottom),
                ),
            ),
    )
}
