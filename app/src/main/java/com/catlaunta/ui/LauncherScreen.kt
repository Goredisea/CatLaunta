package com.catlaunta.ui

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Root launcher screen: home, full app list, edit mode and widget picker.
 *
 * - Swipe left on home opens the full list; Back closes list/edit/picker.
 * - Long-press on home opens edit mode (favourites, widgets, permissions).
 * - Widget bind/configure flow (Paso 7): allocate id -> bindAppWidgetIdIfAllowed
 *   -> if false, ACTION_APPWIDGET_BIND -> provider configure activity if any
 *   -> only then persist the id. Failed/cancelled binds delete the allocated id.
 *   BIND_APPWIDGET permission is never requested (not grantable to normal apps).
 */
@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    widgetHost: AppWidgetHost,
) {
    val context = LocalContext.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favouriteApps by viewModel.favouriteApps.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val widgetIds by viewModel.widgetIds.collectAsStateWithLifecycle()

    var showAllApps by remember { mutableStateOf(false) }
    var editHome by remember { mutableStateOf(false) }
    var showWidgetPicker by remember { mutableStateOf(false) }

    var pendingWidgetId by remember { mutableStateOf<Int?>(null) }
    var pendingWidgetProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    val widgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    val widgetProviders = remember(showWidgetPicker) {
        if (showWidgetPicker) {
            widgetManager.installedProviders.sortedBy { it.loadLabel(context.packageManager) }
        } else {
            emptyList()
        }
    }

    val configureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetId = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && widgetId != null) {
            viewModel.addWidgetId(widgetId)
        } else if (widgetId != null) {
            widgetHost.deleteAppWidgetId(widgetId)
        }
        pendingWidgetId = null
        pendingWidgetProvider = null
    }

    val bindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetId = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && widgetId != null) {
            val configure = pendingWidgetProvider?.configure
            if (configure != null) {
                val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .setComponent(configure)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                runCatching { configureLauncher.launch(configureIntent) }
                    .onFailure {
                        widgetHost.deleteAppWidgetId(widgetId)
                        pendingWidgetId = null
                        pendingWidgetProvider = null
                    }
            } else {
                viewModel.addWidgetId(widgetId)
                pendingWidgetId = null
                pendingWidgetProvider = null
            }
        } else if (widgetId != null) {
            widgetHost.deleteAppWidgetId(widgetId)
            pendingWidgetId = null
            pendingWidgetProvider = null
        }
    }

    fun startWidgetBind(providerInfo: AppWidgetProviderInfo) {
        val widgetId = widgetHost.allocateAppWidgetId()
        pendingWidgetId = widgetId
        pendingWidgetProvider = providerInfo

        val allowed = widgetManager.bindAppWidgetIdIfAllowed(widgetId, providerInfo.provider)
        if (allowed) {
            val configure = providerInfo.configure
            if (configure != null) {
                val configureIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                    .setComponent(configure)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                runCatching { configureLauncher.launch(configureIntent) }
                    .onFailure {
                        widgetHost.deleteAppWidgetId(widgetId)
                        pendingWidgetId = null
                        pendingWidgetProvider = null
                    }
            } else {
                viewModel.addWidgetId(widgetId)
                pendingWidgetId = null
                pendingWidgetProvider = null
            }
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, providerInfo.provider)
            runCatching { bindLauncher.launch(bindIntent) }
                .onFailure {
                    widgetHost.deleteAppWidgetId(widgetId)
                    pendingWidgetId = null
                    pendingWidgetProvider = null
                }
        }
    }

    BackHandler(enabled = showWidgetPicker || editHome || showAllApps) {
        when {
            showWidgetPicker -> showWidgetPicker = false
            editHome -> editHome = false
            else -> showAllApps = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(showAllApps, editHome, showWidgetPicker) {
                if (!showAllApps && !editHome && !showWidgetPicker) {
                    var totalDragX = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDragX = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            totalDragX += dragAmount
                            change.consume()
                        },
                        onDragEnd = {
                            // Swipe from the right edge area towards the left opens the list.
                            if (totalDragX < -120f) {
                                showAllApps = true
                            }
                            totalDragX = 0f
                        },
                        onDragCancel = { totalDragX = 0f },
                    )
                }
            },
    ) {
        when {
            editHome -> EditHomeScreen(
                favouriteApps = favouriteApps,
                allApps = apps,
                widgetIds = widgetIds,
                onToggleFavourite = { app -> viewModel.toggleFavourite(app.packageName) },
                onMoveFavourite = { app, direction ->
                    viewModel.moveFavourite(app.packageName, direction)
                },
                onRemoveWidget = { widgetId ->
                    widgetHost.deleteAppWidgetId(widgetId)
                    viewModel.removeWidgetId(widgetId)
                },
                onAddWidget = { showWidgetPicker = true },
                onNotificationAccess = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                },
                onDone = { editHome = false },
            )

            showAllApps -> AppListScreen(
                apps = apps,
                onAppClick = { app -> launchApp(context, app) },
                onCategorySelected = { app, category ->
                    viewModel.setCategoryOverride(app, category)
                },
            )

            else -> HomeScreen(
                favouriteApps = favouriteApps,
                musicState = musicState,
                onPlayPause = viewModel::playPauseMusic,
                onSkipToPrevious = viewModel::skipMusicToPrevious,
                onSkipToNext = viewModel::skipMusicToNext,
                onToggleShuffle = viewModel::toggleMusicShuffle,
                onCycleRepeat = viewModel::cycleMusicRepeat,
                widgetIds = widgetIds,
                widgetHost = widgetHost,
                onFavouriteClick = { app -> launchApp(context, app) },
                onLongPressHome = { editHome = true },
            )
        }

        if (showWidgetPicker) {
            WidgetPicker(
                providers = widgetProviders,
                onPick = { provider ->
                    showWidgetPicker = false
                    startWidgetBind(provider)
                },
                onDismiss = { showWidgetPicker = false },
            )
        }
    }
}
