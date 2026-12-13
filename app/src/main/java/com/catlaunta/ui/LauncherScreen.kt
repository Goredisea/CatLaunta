package com.catlaunta.ui

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.catlaunta.model.AppCategoryMapper
import com.catlaunta.R
import com.catlaunta.model.AppInfo
import com.catlaunta.model.LauncherSettings
import com.catlaunta.ui.components.AppPopupOverlay
import com.catlaunta.ui.components.PopupTarget
import com.catlaunta.data.ShortcutUi
import com.catlaunta.ui.components.WidgetMenuSheet
import com.catlaunta.ui.theme.LocalLauncherPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Root of the launcher. Home, search, favorites editor and the two bottom
 * sheets all live here; the ViewModel owns persistence and the app list.
 */
@Composable
fun LauncherScreen(viewModel: LauncherViewModel) {
    val context = LocalContext.current

    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favoriteApps by viewModel.favoriteApps.collectAsStateWithLifecycle()
    val favoriteNames by viewModel.favoritePackageNames.collectAsStateWithLifecycle()
    val hiddenNames by viewModel.hiddenPackageNames.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val homeResetTick by viewModel.homeResetTick.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaState.collectAsStateWithLifecycle()
    val notificationPreviews by viewModel.notificationPreviews.collectAsStateWithLifecycle()
    val notificationDetails by viewModel.notificationDetails.collectAsStateWithLifecycle()
    val folders by viewModel.appFolders.collectAsStateWithLifecycle()
    val aliases by viewModel.appAliases.collectAsStateWithLifecycle()
    val categoryOverrides by viewModel.appCategoryOverrides.collectAsStateWithLifecycle()
    val musicApps by viewModel.musicApps.collectAsStateWithLifecycle()
    val popupHiddenRows by viewModel.popupHiddenRows.collectAsStateWithLifecycle()
    val appIconOverrides by viewModel.appIconOverrides.collectAsStateWithLifecycle()
    val searchRecent by viewModel.searchRecent.collectAsStateWithLifecycle()
    val searchCounts by viewModel.searchCounts.collectAsStateWithLifecycle()
    val drawerScroll by viewModel.drawerScroll.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationAccess()
                viewModel.refreshMedia()
                viewModel.refreshAccessibilityAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Renamed apps show their alias everywhere (Home, search, editors).
    val displayApps = remember(apps, aliases) {
        apps.map { app -> aliases[app.packageName]?.let { app.copy(label = it) } ?: app }
    }
    val visibleApps = remember(displayApps, hiddenNames) {
        displayApps.filterNot { it.packageName in hiddenNames }
    }

    var searchOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var favoritesEditorOpen by remember { mutableStateOf(false) }
    var themeEditorOpen by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    var themeEditorTab by remember { mutableStateOf(EditorTab.CLOCK) }
    var popupTarget by remember { mutableStateOf<PopupTarget?>(null) }
    var popupShortcuts by remember { mutableStateOf<List<ShortcutUi>>(emptyList()) }

    LaunchedEffect(homeResetTick) {
        if (homeResetTick > 0) {
            searchOpen = false
            menuOpen = false
            favoritesEditorOpen = false
            themeEditorOpen = false
            drawerOpen = false
            popupTarget = null
        }
    }

    fun launchApp(app: AppInfo) {
        searchOpen = false
        popupTarget = null
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        val options = runCatching {
            val activity = context.findActivity() ?: return@runCatching null
            val decor = activity.window.decorView
            android.app.ActivityOptions.makeClipRevealAnimation(
                decor,
                decor.left,
                decor.top,
                decor.width.coerceAtLeast(1),
                decor.height.coerceAtLeast(1),
            )
        }.getOrNull()
        runCatching { context.startActivity(intent, options?.toBundle()) }.onFailure {
            Toast.makeText(context, app.label, Toast.LENGTH_SHORT).show()
        }
    }

    fun openClockApp() {
        runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage("com.google.android.clock")
                ?: Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CLOCK")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun openCalendarApp() {
        runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage("com.google.android.calendar")
                ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun openAppInfo(app: AppInfo) {
        popupTarget = null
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
        popupTarget = null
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

    // Always intercept back: overlays close first, and at the root the
    // press is consumed instead of finishing the activity — finishing made
    // the system relaunch the launcher and reload the whole app catalog.
    BackHandler(enabled = true) {
        when {
            popupTarget != null -> popupTarget = null
            drawerOpen -> drawerOpen = false
            themeEditorOpen -> themeEditorOpen = false
            searchOpen -> searchOpen = false
            favoritesEditorOpen -> favoritesEditorOpen = false
            else -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Optional fixed wallpaper: drawn by the app itself (upright on
        // screen in any orientation) instead of the rotating system layer.
        if (settings.lockWallpaperOrientation) {
            LockedWallpaper()
        }
        ScrimBackground(settings)

        // Home stays mounted underneath the editors so returning (back
        // button or ✓) never rebuilds the lists or loses scroll position;
        // the editors draw on top of it below.
        HomeScreen(
                apps = visibleApps,
                favoriteApps = favoriteApps,
                folders = folders,
                categoryOverrides = categoryOverrides,
                settings = settings,
                mediaState = mediaState,
                notificationPreviews = notificationPreviews,
                notificationDetails = notificationDetails,
                onOpenNotification = viewModel::openNotification,
                onDismissNotification = viewModel::dismissNotification,
                onOpenClockApp = { openClockApp() },
                onOpenCalendarApp = { openCalendarApp() },
                drawerOpen = drawerOpen,
                onDrawerOpenChange = { drawerOpen = it },
                isLoading = isLoading,
                onLaunch = ::launchApp,
                onLongPress = { app -> popupTarget = PopupTarget.App(app.packageName) },
                onSwipeApp = { app -> popupTarget = PopupTarget.App(app.packageName) },
                onOpenFolder = { folder -> popupTarget = PopupTarget.Folder(folder.id) },
                onOpenSearch = { searchOpen = true },
                onLongPressClock = { menuOpen = true },
                onMediaPlayPause = viewModel::togglePlayPause,
                onMediaSkipPrevious = viewModel::skipToPrevious,
                onMediaSkipNext = viewModel::skipToNext,
                onMediaCycleMode = viewModel::cyclePlaybackMode,
                onMediaOpenPlayer = viewModel::openMediaPlayer,
                savedDrawerScroll = drawerScroll,
                onSaveDrawerScroll = viewModel::saveDrawerScroll,
                onExpandNotifications = { viewModel.expandNotifications() },
                onLockScreen = { viewModel.lockScreen() },
                onOpenSettings = { openSettings() },
            )

        if (themeEditorOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {},
            ) {
                ThemeEditorScreen(
                    viewModel = viewModel,
                    initialTab = themeEditorTab,
                    onClose = { themeEditorOpen = false },
                )
            }
        } else if (favoritesEditorOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {},
            ) {
                FavoritesEditorScreen(
                    apps = visibleApps,
                    favoriteApps = favoriteApps,
                    searchCounts = searchCounts,
                    onSortByUsage = viewModel::sortFavoritesByUsage,
                    onClose = { favoritesEditorOpen = false },
                    onToggleFavorite = { app -> viewModel.toggleFavorite(app.packageName) },
                    onMove = { app, direction -> viewModel.moveFavorite(app.packageName, direction) },
                )
            }
        }

        if (searchOpen) {
            SearchOverlay(
                apps = visibleApps,
                favoriteApps = favoriteApps,
                iconSizeDp = settings.iconSizeDp,
                settings = settings,
                recentPackages = searchRecent,
                searchCounts = searchCounts,
                notificationPreviews = notificationPreviews,
                onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                onClose = { searchOpen = false },
                onLaunch = { app ->
                    viewModel.recordSearchLaunch(app.packageName)
                    launchApp(app)
                },
                onLongPress = { app ->
                    searchOpen = false
                    popupTarget = PopupTarget.App(app.packageName)
                },
            )
        }

        val target = popupTarget
        if (target != null) {
            val rawApp = (target as? PopupTarget.App)?.let { pkg ->
                apps.firstOrNull { it.packageName == pkg.packageName }
            }
            val folder = (target as? PopupTarget.Folder)?.let { folderTarget ->
                folders.firstOrNull { it.id == folderTarget.folderId }
            }
            val folderApps = remember(folder, visibleApps) {
                folder?.packageNames?.mapNotNull { pkg ->
                    visibleApps.firstOrNull { it.packageName == pkg }
                }.orEmpty()
            }
            LaunchedEffect(target) {
                popupShortcuts = when (target) {
                    is PopupTarget.App -> runCatching {
                        viewModel.loadShortcuts(target.packageName)
                    }.getOrDefault(emptyList())
                    is PopupTarget.Folder -> emptyList()
                }
            }
            AppPopupOverlay(
                target = target,
                app = rawApp,
                alias = rawApp?.let { aliases[it.packageName] },
                folder = folder,
                folderApps = folderApps,
                folders = folders,
                isFavorite = rawApp?.packageName in favoriteNames,
                notificationDetail = rawApp?.let { notificationDetails[it.packageName] },
                shortcuts = popupShortcuts,
                onDismiss = { popupTarget = null },
                onLaunchApp = { launched -> launchApp(launched) },
                onToggleFavorite = {
                    rawApp?.let { viewModel.toggleFavorite(it.packageName) }
                },
                onAppInfo = { rawApp?.let { openAppInfo(it) } },
                onHide = {
                    rawApp?.let { viewModel.hideApp(it.packageName) }
                    popupTarget = null
                },
                onUninstall = { rawApp?.let { uninstallApp(it) } },
                onDismissNotification = viewModel::dismissNotification,
                onReplyNotification = viewModel::replyToNotification,
                onStartShortcut = { shortcut ->
                    if (viewModel.startShortcut(shortcut)) popupTarget = null
                },
                onRenameApp = { alias ->
                    rawApp?.let { viewModel.setAppAlias(it.packageName, alias) }
                },
                onToggleFolderMembership = { folderId ->
                    rawApp?.let { viewModel.toggleAppInFolder(folderId, it.packageName) }
                },
                onCreateFolderWithApp = { name ->
                    rawApp?.let { viewModel.createFolder(name, it.packageName) }
                },
                categoryOverride = rawApp?.let { categoryOverrides[it.packageName] },
                effectiveCategory = rawApp?.let {
                    AppCategoryMapper.resolve(it.category, categoryOverrides[it.packageName])
                } ?: com.catlaunta.model.AppCategory.SYSTEM,
                onSetAppCategory = { category ->
                    rawApp?.let { viewModel.setAppCategory(it.packageName, category) }
                },
                onRenameFolder = { name ->
                    folder?.let { viewModel.renameFolder(it.id, name) }
                },
                onRemoveAppFromFolder = { pkg ->
                    folder?.let { viewModel.removeAppFromFolder(it.id, pkg) }
                },
                onDeleteFolder = {
                    folder?.let { viewModel.deleteFolder(it.id) }
                },
                onOpenSettings = {
                    popupTarget = null
                    openSettings()
                },
                isMusicApp = rawApp?.packageName in musicApps,
                onSetMusicApp = { enabled ->
                    rawApp?.let { viewModel.setMusicApp(it.packageName, enabled) }
                },
                hiddenRows = popupHiddenRows,
                onSetPopupRowVisible = viewModel::setPopupRowVisible,
                iconOverride = rawApp?.let { appIconOverrides[it.packageName] },
                onSetIconOverride = { override ->
                    rawApp?.let { viewModel.setAppIconOverride(it.packageName, override) }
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

/** Process-wide cache: the wallpaper bitmap is loaded once (in whatever
 * orientation the system hands it first) and reused across rotations, so
 * the system never swaps in a landscape variant mid-rotation. */
private object LockedWallpaperCache {
    var bitmap: androidx.compose.ui.graphics.ImageBitmap? = null
}

/**
 * Optional fixed wallpaper: the system wallpaper drawn by the app inside a
 * portrait-aspect layer counter-rotated by the display rotation. The image
 * therefore keeps its fixed vertical position relative to the device when
 * the phone is rotated to 90° instead of being re-cropped/rotated by the
 * system layer. Only the wallpaper is locked; the launcher UI still rotates.
 */
@Composable
private fun LockedWallpaper() {
    val context = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    var bitmap by remember { mutableStateOf(LockedWallpaperCache.bitmap) }
    LaunchedEffect(Unit) {
        if (LockedWallpaperCache.bitmap == null) {
            LockedWallpaperCache.bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val drawable = WallpaperManager.getInstance(context).drawable ?: return@runCatching null
                    val width = drawable.intrinsicWidth.coerceAtLeast(1)
                    val height = drawable.intrinsicHeight.coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, width, height)
                    drawable.draw(canvas)
                    bmp.asImageBitmap()
                }.getOrNull()
            }
            bitmap = LockedWallpaperCache.bitmap
        }
    }
    val image = bitmap ?: return
    val rotationDeg = when (view.display?.rotation) {
        android.view.Surface.ROTATION_90 -> 90f
        android.view.Surface.ROTATION_180 -> 180f
        android.view.Surface.ROTATION_270 -> 270f
        else -> 0f
    }
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val longSide = maxOf(maxWidth, maxHeight)
        val shortSide = minOf(maxWidth, maxHeight)
        Box(
            modifier = Modifier
                .width(shortSide)
                .height(longSide)
                .graphicsLayer { rotationZ = -rotationDeg },
        ) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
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
    val homeDim = settings.dim.coerceIn(0f, 0.08f)
    val base = homeDim
    val top = (0.04f + homeDim * 0.8f).coerceAtMost(0.20f)
    val bottom = (homeDim * 0.6f).coerceAtMost(0.12f)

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


private fun android.content.Context.findActivity(): android.app.Activity? {
    var current: android.content.Context = this
    while (current is android.content.ContextWrapper) {
        if (current is android.app.Activity) return current
        current = current.baseContext
    }
    return current as? android.app.Activity
}
