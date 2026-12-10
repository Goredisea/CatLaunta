package com.catlaunta.ui

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.catlaunta.BuildConfig
import com.catlaunta.R
import com.catlaunta.ui.components.MoreDotsGlyphIcon
import com.catlaunta.ui.components.PaletteGlyphIcon
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette

private enum class SettingsDestination {
    HUB,
    THEMES,
    FAVORITES,
    NOTIFICATIONS,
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
    val hiddenNames by viewModel.hiddenPackageNames.collectAsState()
    val hiddenApps = remember(apps, hiddenNames) {
        apps.filter { it.packageName in hiddenNames }
    }
    val visibleApps = remember(apps, hiddenNames) {
        apps.filterNot { it.packageName in hiddenNames }
    }
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 28.dp

    var destination by remember { mutableStateOf(SettingsDestination.HUB) }
    var editingFavorites by remember { mutableStateOf(false) }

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
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.sheet),
    ) {
        when {
            editingFavorites -> FavoritesEditorScreen(
                apps = visibleApps,
                favoriteApps = favoriteApps,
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
                } else {
                    SubHeader(
                        title = when (destination) {
                            SettingsDestination.FAVORITES ->
                                stringResource(R.string.settings_favorites_apps)
                            SettingsDestination.NOTIFICATIONS ->
                                stringResource(R.string.settings_notifications_media)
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

                        SettingsDestination.ADVANCED -> {
                            item(key = "default-launcher") {
                                Button(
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
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.sheet,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.padding(top = 10.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_default_launcher),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            item(key = "change-wallpaper") {
                                Button(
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
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.sheet,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.padding(top = 12.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_change_wallpaper),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            item(key = "about") {
                                Column(modifier = Modifier.padding(top = 22.dp)) {
                                    Text(
                                        text = stringResource(R.string.settings_about),
                                        color = palette.tertiary,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                                        color = palette.tertiary,
                                        fontSize = 12.sp,
                                    )
                                }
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
            painter = painterResource(R.mipmap.ic_launcher),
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
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.tertiary,
                uncheckedTrackColor = palette.glass,
                uncheckedBorderColor = palette.sheetBorder,
            ),
        )
    }
}
