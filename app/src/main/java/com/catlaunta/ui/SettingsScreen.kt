package com.catlaunta.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.catlaunta.BuildConfig
import com.catlaunta.CatLauntaApp
import com.catlaunta.model.GestureAction
import com.catlaunta.model.SideRailMode
import java.io.File
import com.catlaunta.R
import com.catlaunta.ui.components.MoreDotsGlyphIcon
import com.catlaunta.ui.components.PaletteGlyphIcon
import com.catlaunta.ui.components.GestureGlyphIcon
import com.catlaunta.ui.components.MountainGlyphIcon
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette
import com.catlaunta.ui.theme.LocalLauncherShadow
import kotlinx.coroutines.launch

private enum class SettingsDestination {
    HUB,
    THEMES,
    FAVORITES,
    NOTIFICATIONS,
    GESTURES,
    ADVANCED,
}

private val SettingsCardColor = Color(0xFF1B1E33)

/**
 * Settings is a hub: a centered header and four clean categories. Themes
 * opens the live visual editor; the other categories open internal
 * sub-screens with a circular back button, so the design stays close to the
 * reference captures while every existing control keeps its home.
 */
@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalLauncherPalette.current
    val settings by viewModel.settings.collectAsState()
    val apps by viewModel.apps.collectAsState()
    val favoriteApps by viewModel.favoriteApps.collectAsState()
    val notificationAccess by viewModel.notificationAccessEnabled.collectAsState()
    val accessibilityAccess by viewModel.accessibilityEnabled.collectAsState()
    val hiddenNames by viewModel.hiddenPackageNames.collectAsState()
    val searchCounts by viewModel.searchCounts.collectAsState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val exportBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = viewModel.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                        ?: error("no stream")
                    true
                }.getOrDefault(false)
                Toast.makeText(
                    context,
                    context.getString(
                        if (ok) R.string.settings_backup_done else R.string.settings_backup_failed,
                    ),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
    val importBackupLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                }.getOrNull()
                if (json == null) {
                    Toast.makeText(context, R.string.settings_restore_failed, Toast.LENGTH_SHORT).show()
                } else {
                    viewModel.importBackupJson(json) { ok ->
                        Toast.makeText(
                            context,
                            context.getString(
                                if (ok) R.string.settings_restore_done else R.string.settings_restore_failed,
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        }
    }
    val hiddenApps = remember(apps, hiddenNames) {
        apps.filter { it.packageName in hiddenNames }
    }
    val visibleApps = remember(apps, hiddenNames) {
        apps.filterNot { it.packageName in hiddenNames }
    }
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 28.dp

    var destination by remember { mutableStateOf(SettingsDestination.HUB) }
    var editingFavorites by remember { mutableStateOf(false) }
    var showCrash by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

    BackHandler(enabled = destination != SettingsDestination.HUB || editingFavorites) {
        when {
            editingFavorites -> editingFavorites = false
            destination != SettingsDestination.HUB -> destination = SettingsDestination.HUB
        }
    }

    LaunchedEffect(Unit) { viewModel.refreshIconPacks() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationAccess()
                viewModel.refreshAccessibilityAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.Black),
    ) {
        when {
            editingFavorites -> FavoritesEditorScreen(
                apps = visibleApps,
                favoriteApps = favoriteApps,
                searchCounts = searchCounts,
                onSortByUsage = viewModel::sortFavoritesByUsage,
                onClose = { editingFavorites = false },
                onToggleFavorite = { app -> viewModel.toggleFavorite(app.packageName) },
                onMove = { app, direction -> viewModel.moveFavorite(app.packageName, direction) },
            )

            destination == SettingsDestination.THEMES -> ThemeEditorScreen(
                viewModel = viewModel,
                initialTab = EditorTab.ICONS,
                onClose = { destination = SettingsDestination.HUB },
            )

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars),
            ) {
                if (destination == SettingsDestination.HUB) {
                    HubHeader()
                } else if (destination == SettingsDestination.ADVANCED) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .padding(horizontal = 14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SettingsCardColor)
                                .clickable { destination = SettingsDestination.HUB },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_close),
                                tint = palette.text,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_advanced),
                            color = palette.text,
                            fontFamily = LocalLauncherFonts.current.clock,
                            fontSize = 16.sp,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                } else {
                    SubHeader(
                        title = when (destination) {
                            SettingsDestination.FAVORITES ->
                                stringResource(R.string.settings_favorites_apps)
                            SettingsDestination.NOTIFICATIONS ->
                                stringResource(R.string.settings_notifications_media)
                            SettingsDestination.GESTURES ->
                                stringResource(R.string.settings_gestures)
                            SettingsDestination.ADVANCED ->
                                stringResource(R.string.settings_advanced)
                            else -> ""
                        },
                        onBack = { destination = SettingsDestination.HUB },
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
                ) {
                    when (destination) {
                        SettingsDestination.HUB -> {
                            item(key = "cat-themes") {
                                CategoryRow(
                                    leading = { tint -> PaletteGlyphIcon(tint) },
                                    title = stringResource(R.string.settings_themes),
                                    subtitle = stringResource(R.string.settings_themes_subtitle),
                                    onClick = { destination = SettingsDestination.THEMES },
                                )
                            }
                            item(key = "cat-favorites") {
                                CategoryRow(
                                    leading = { tint -> Icon(Icons.Filled.Star, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp)) },
                                    title = stringResource(R.string.settings_favorites_apps),
                                    subtitle = stringResource(R.string.settings_favorites_apps_subtitle),
                                    onClick = { destination = SettingsDestination.FAVORITES },
                                )
                            }
                            item(key = "cat-notifications") {
                                CategoryRow(
                                    leading = { tint -> Icon(Icons.Filled.Notifications, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp)) },
                                    title = stringResource(R.string.settings_notifications_media),
                                    subtitle = stringResource(R.string.settings_notifications_media_subtitle),
                                    onClick = { destination = SettingsDestination.NOTIFICATIONS },
                                )
                            }
                            item(key = "cat-gestures") {
                                CategoryRow(
                                    leading = { tint -> GestureGlyphIcon(tint) },
                                    title = stringResource(R.string.settings_gestures),
                                    subtitle = stringResource(R.string.settings_gestures_subtitle),
                                    onClick = { destination = SettingsDestination.GESTURES },
                                )
                            }
                            item(key = "cat-advanced") {
                                CategoryRow(
                                    leading = { tint -> MoreDotsGlyphIcon(tint) },
                                    title = stringResource(R.string.settings_advanced),
                                    subtitle = stringResource(R.string.settings_advanced_subtitle),
                                    onClick = { destination = SettingsDestination.ADVANCED },
                                )
                            }
                        }

                        SettingsDestination.FAVORITES -> {
                            item(key = "edit-favorites") {
                                Button(
                                    onClick = { editingFavorites = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.sheet,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.menu_favorites),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            if (hiddenApps.isEmpty()) {
                                item(key = "hidden-empty") {
                                    Text(
                                        text = stringResource(R.string.hidden_apps_empty),
                                        color = palette.tertiary,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            } else {
                                item(key = "hidden-title") {
                                    Text(
                                        text = stringResource(R.string.settings_hidden_apps),
                                        color = palette.secondary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                                    )
                                }
                                items(hiddenApps, key = { "hidden:${it.key}" }) { app ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(30.dp),
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Text(
                                            text = app.label,
                                            color = palette.text,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(onClick = { viewModel.unhideApp(app.packageName) }) {
                                            Text(
                                                text = stringResource(R.string.action_restore),
                                                color = palette.accent,
                                                fontSize = 14.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsDestination.NOTIFICATIONS -> {
                            item(key = "show-media-widget") {
                                SettingSwitch(
                                    title = stringResource(R.string.widget_show_media),
                                    checked = settings.showMediaWidget,
                                    onToggle = {
                                        viewModel.updateSettings {
                                            it.copy(showMediaWidget = !it.showMediaWidget)
                                        }
                                    },
                                )
                            }
                            item(key = "notification-access-status") {
                                Row(
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(
                                                if (notificationAccess) palette.accent else palette.tertiary,
                                                CircleShape,
                                            ),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(
                                            if (notificationAccess) {
                                                R.string.settings_notification_access_on
                                            } else {
                                                R.string.settings_notification_access_off
                                            },
                                        ),
                                        color = palette.text,
                                        fontSize = 15.5.sp,
                                    )
                                }
                            }
                            item(key = "notification-access-button") {
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                "Notification settings unavailable",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.sheet,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_notification_access_button),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            item(key = "notification-access-hint") {
                                Text(
                                    text = stringResource(R.string.settings_notification_access_hint),
                                    color = palette.tertiary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }

                        SettingsDestination.GESTURES -> {
                            item(key = "gestures-side-header") {
                                SettingsSectionTitle(stringResource(R.string.settings_side_navigation))
                            }
                            item(key = "gestures-side-wave") {
                                RadioChoiceRow(
                                    title = stringResource(R.string.settings_side_wave),
                                    selected = settings.sideRailMode == SideRailMode.WAVE,
                                    onClick = {
                                        viewModel.updateSettings { it.copy(sideRailMode = SideRailMode.WAVE) }
                                    },
                                )
                            }
                            item(key = "gestures-side-categories") {
                                RadioChoiceRow(
                                    title = stringResource(R.string.settings_side_categories),
                                    selected = settings.sideRailMode == SideRailMode.CATEGORIES,
                                    onClick = {
                                        viewModel.updateSettings { it.copy(sideRailMode = SideRailMode.CATEGORIES) }
                                    },
                                )
                            }
                            item(key = "gestures-swipe-up-header") {
                                SettingsSectionTitle(stringResource(R.string.gesture_swipe_up))
                            }
                            GestureAction.entries.forEach { action ->
                                item(key = "gesture-up-$action") {
                                    RadioChoiceRow(
                                        title = gestureLabel(action),
                                        selected = settings.swipeUpAction == action,
                                        onClick = {
                                            viewModel.updateSettings { it.copy(swipeUpAction = action) }
                                        },
                                    )
                                }
                            }
                            item(key = "gestures-swipe-down-header") {
                                SettingsSectionTitle(stringResource(R.string.gesture_swipe_down))
                            }
                            GestureAction.entries.forEach { action ->
                                item(key = "gesture-down-$action") {
                                    RadioChoiceRow(
                                        title = gestureLabel(action),
                                        selected = settings.swipeDownAction == action,
                                        onClick = {
                                            viewModel.updateSettings { it.copy(swipeDownAction = action) }
                                        },
                                    )
                                }
                            }
                            item(key = "gestures-double-tap-header") {
                                SettingsSectionTitle(stringResource(R.string.gesture_double_tap))
                            }
                            GestureAction.entries.forEach { action ->
                                item(key = "gesture-double-$action") {
                                    RadioChoiceRow(
                                        title = gestureLabel(action),
                                        selected = settings.doubleTapAction == action,
                                        onClick = {
                                            viewModel.updateSettings { it.copy(doubleTapAction = action) }
                                        },
                                    )
                                }
                            }
                            item(key = "gestures-accessibility-status") {
                                Row(
                                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(
                                                if (accessibilityAccess) palette.accent else palette.tertiary,
                                                CircleShape,
                                            ),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(
                                            if (accessibilityAccess) {
                                                R.string.lock_access_on
                                            } else {
                                                R.string.lock_access_off
                                            },
                                        ),
                                        color = palette.text,
                                        fontSize = 15.5.sp,
                                    )
                                }
                            }
                            item(key = "gestures-accessibility-button") {
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }.onFailure {
                                            Toast.makeText(context, "Accessibility settings unavailable", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.sheet,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.lock_access_button),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            item(key = "gestures-accessibility-hint") {
                                Text(
                                    text = stringResource(R.string.lock_access_hint),
                                    color = palette.tertiary,
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }

                        SettingsDestination.ADVANCED -> {
                            item(key = "adv-apply-miku") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_apply_miku),
                                    subtitle = stringResource(R.string.settings_apply_miku_sub),
                                    leading = { tint -> MountainGlyphIcon(tint) },
                                    onClick = {
                                        val applied = viewModel.applyMikuWallpaper()
                                        Toast.makeText(
                                            context,
                                            if (applied) "Miku wallpaper applied" else "Could not apply the wallpaper",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    },
                                )
                            }
                            item(key = "adv-app-info") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_app_info_row),
                                    subtitle = stringResource(
                                        R.string.settings_version,
                                        BuildConfig.VERSION_NAME,
                                    ),
                                    leading = { tint ->
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    },
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    android.net.Uri.parse("package:${context.packageName}"),
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    },
                                )
                            }
                            item(key = "adv-default-launcher") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_change_default_launcher),
                                    leading = { tint ->
                                        Icon(
                                            imageVector = Icons.Filled.Home,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    },
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_HOME_SETTINGS)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }.onFailure {
                                            Toast.makeText(context, "Home settings unavailable", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                )
                            }
                            item(key = "adv-change-wallpaper") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_change_system_wallpaper),
                                    leading = { tint -> MountainGlyphIcon(tint) },
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_SET_WALLPAPER)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }.onFailure {
                                            Toast.makeText(context, "No wallpaper app found", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                )
                            }
                            item(key = "adv-backup-export") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_backup_export),
                                    subtitle = stringResource(R.string.settings_backup_export_sub),
                                    leading = { tint ->
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    },
                                    onClick = {
                                        exportBackupLauncher.launch("catlaunta-backup.json")
                                    },
                                )
                            }
                            item(key = "adv-backup-import") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_backup_import),
                                    subtitle = stringResource(R.string.settings_backup_import_sub),
                                    leading = { tint ->
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    },
                                    onClick = {
                                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                                    },
                                )
                            }
                            item(key = "adv-restart") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_restart_launcher),
                                    subtitle = stringResource(R.string.settings_restart_sub),
                                    leading = { tint ->
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    },
                                    onClick = {
                                        runCatching {
                                            val intent = context.packageManager
                                                .getLaunchIntentForPackage(context.packageName)
                                                ?.apply {
                                                    addFlags(
                                                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                                            Intent.FLAG_ACTIVITY_CLEAR_TASK,
                                                    )
                                                }
                                            intent?.let { context.startActivity(it) }
                                            Runtime.getRuntime().exit(0)
                                        }
                                    },
                                )
                            }
                            item(key = "adv-last-error") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_last_error),
                                    leading = { tint ->
                                        Box(
                                            Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .border(1.5.dp, tint, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = "!",
                                                color = tint,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    },
                                    onClick = { showCrash = true },
                                )
                                if (showCrash) {
                                    val crashText = remember {
                                        runCatching {
                                            File(context.filesDir, CatLauntaApp.CRASH_FILE).readText()
                                        }.getOrDefault("")
                                    }
                                    AlertDialog(
                                        onDismissRequest = { showCrash = false },
                                        containerColor = palette.sheet,
                                        shape = RoundedCornerShape(6.dp),
                                        title = {
                                            Text(
                                                text = stringResource(R.string.settings_last_error),
                                                color = palette.text,
                                            )
                                        },
                                        text = {
                                            Column(
                                                modifier = Modifier
                                                    .heightIn(max = 320.dp)
                                                    .verticalScroll(rememberScrollState()),
                                            ) {
                                                Text(
                                                    text = crashText.ifBlank {
                                                        context.getString(R.string.settings_last_error_none)
                                                    },
                                                    color = palette.secondary,
                                                    fontSize = 12.sp,
                                                    lineHeight = 17.sp,
                                                )
                                            }
                                        },
                                        confirmButton = {
                                            TextButton(onClick = { showCrash = false }) {
                                                Text(
                                                    text = stringResource(R.string.action_close),
                                                    color = palette.accent,
                                                )
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(
                                                onClick = {
                                                    runCatching {
                                                        File(context.filesDir, CatLauntaApp.CRASH_FILE).delete()
                                                    }
                                                    showCrash = false
                                                },
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.settings_clear_error),
                                                    color = palette.accent,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                            item(key = "adv-licenses") {
                                AdvancedRow(
                                    title = stringResource(R.string.settings_open_source),
                                    leading = { tint ->
                                        Text(
                                            text = "§",
                                            color = tint,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    },
                                    onClick = { showLicenses = true },
                                )
                                if (showLicenses) {
                                    AlertDialog(
                                        onDismissRequest = { showLicenses = false },
                                        containerColor = palette.sheet,
                                        shape = RoundedCornerShape(6.dp),
                                        title = {
                                            Text(
                                                text = stringResource(R.string.settings_open_source),
                                                color = palette.text,
                                            )
                                        },
                                        text = {
                                            Column(
                                                modifier = Modifier
                                                    .heightIn(max = 320.dp)
                                                    .verticalScroll(rememberScrollState()),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.settings_licenses_body),
                                                    color = palette.secondary,
                                                    fontSize = 12.5.sp,
                                                    lineHeight = 18.sp,
                                                )
                                            }
                                        },
                                        confirmButton = {
                                            TextButton(onClick = { showLicenses = false }) {
                                                Text(
                                                    text = stringResource(R.string.action_close),
                                                    color = palette.accent,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                            item(key = "adv-about") {
                                Text(
                                    text = stringResource(R.string.settings_about),
                                    color = palette.tertiary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(top = 26.dp),
                                )
                            }
                        }

                        SettingsDestination.THEMES -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun HubHeader() {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 26.dp, bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_miku),
            contentDescription = null,
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp)),
        )
        Text(
            text = stringResource(R.string.settings_title),
            color = palette.text,
            fontFamily = fonts.clock,
            fontSize = 16.sp,
            modifier = Modifier.padding(top = 14.dp),
        )
    }
}

@Composable
private fun SubHeader(
    title: String,
    onBack: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(SettingsCardColor)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_close),
                tint = palette.text,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = title,
            color = palette.text,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun CategoryRow(
    leading: @Composable (Color) -> Unit,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) { leading(palette.text) }
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                color = palette.tertiary,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 2.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = palette.text,
            fontSize = 15.5.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.sheet,
                checkedTrackColor = palette.pinkAccent,
                uncheckedThumbColor = palette.tertiary,
                uncheckedTrackColor = palette.glass,
                uncheckedBorderColor = palette.sheetBorder,
            ),
        )
    }
}


@Composable
private fun SettingsSectionTitle(text: String) {
    val palette = LocalLauncherPalette.current
    Text(
        text = text.uppercase(),
        color = palette.accent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.3.sp,
        modifier = Modifier.padding(top = 18.dp, bottom = 4.dp),
    )
}

@Composable
private fun RadioChoiceRow(title: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = palette.text,
            fontSize = 15.5.sp,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun gestureLabel(action: GestureAction): String = stringResource(
    when (action) {
        GestureAction.NONE -> R.string.gesture_none
        GestureAction.EXPAND_NOTIFICATIONS -> R.string.gesture_notifications
        GestureAction.OPEN_SEARCH -> R.string.gesture_search
        GestureAction.LOCK_SCREEN -> R.string.gesture_lock
    },
)


@Composable
private fun AdvancedRow(
    title: String,
    subtitle: String? = null,
    leading: @Composable (Color) -> Unit,
    onClick: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            leading(palette.text)
        }
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 15.5.sp,
                lineHeight = 19.sp,
                style = TextStyle(shadow = LocalLauncherShadow.current),
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = palette.tertiary,
                    fontFamily = fonts.body,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
