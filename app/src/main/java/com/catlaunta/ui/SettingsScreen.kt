package com.catlaunta.ui

import android.content.Intent
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.BuildConfig
import com.catlaunta.R
import com.catlaunta.data.FontRepository
import com.catlaunta.model.FontPreset
import com.catlaunta.model.LauncherColorPreset
import com.catlaunta.ui.theme.LocalLauncherPalette
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    viewModel: LauncherViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalLauncherPalette.current
    val settings by viewModel.settings.collectAsState()
    val apps by viewModel.apps.collectAsState()
    val iconPacks by viewModel.iconPacks.collectAsState()
    val notificationAccess by viewModel.notificationAccessEnabled.collectAsState()
    val hiddenNames by viewModel.hiddenPackageNames.collectAsState()
    val hiddenApps = remember(apps, hiddenNames) {
        apps.filter { it.packageName in hiddenNames }
    }
    val use24Hour = settings.clock24h ?: DateFormat.is24HourFormat(context)
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 28.dp
    val scope = rememberCoroutineScope()
    val fontRepository = remember(context) { FontRepository(context) }

    val importFont = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                fontRepository.import(uri)
                    .onSuccess { imported ->
                        viewModel.updateSettings {
                            it.copy(
                                fontPreset = FontPreset.CUSTOM,
                                customFontFileName = imported.fileName,
                                customFontDisplayName = imported.displayName,
                            )
                        }
                        Toast.makeText(
                            context,
                            context.getString(R.string.font_import_success),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    .onFailure {
                        Toast.makeText(
                            context,
                            context.getString(R.string.font_import_failed),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
            }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_close),
                        tint = palette.secondary,
                    )
                }
                Text(
                    text = stringResource(R.string.settings_title),
                    color = palette.text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
            ) {
                item(key = "clock-header") { SectionLabel(stringResource(R.string.settings_clock)) }
                item(key = "show-clock") {
                    SettingSwitch(
                        title = stringResource(R.string.settings_show_clock),
                        checked = settings.showClock,
                        onToggle = {
                            viewModel.updateSettings { it.copy(showClock = !it.showClock) }
                        },
                    )
                }
                item(key = "show-date") {
                    SettingSwitch(
                        title = stringResource(R.string.settings_show_date),
                        checked = settings.showDate,
                        onToggle = {
                            viewModel.updateSettings { it.copy(showDate = !it.showDate) }
                        },
                    )
                }
                item(key = "show-battery") {
                    SettingSwitch(
                        title = stringResource(R.string.settings_show_battery),
                        checked = settings.showBattery,
                        onToggle = {
                            viewModel.updateSettings { it.copy(showBattery = !it.showBattery) }
                        },
                    )
                }
                item(key = "clock-24h") {
                    SettingSwitch(
                        title = stringResource(R.string.settings_24h),
                        checked = use24Hour,
                        onToggle = {
                            viewModel.updateSettings { it.copy(clock24h = !use24Hour) }
                        },
                    )
                }

                item(key = "colors-header") {
                    SectionLabel(stringResource(R.string.settings_colors))
                }
                item(key = "color-presets") {
                    ColorPresetList(
                        selected = settings.textColorPreset,
                        onSelect = { preset ->
                            viewModel.updateSettings { it.copy(textColorPreset = preset) }
                        },
                    )
                }
                item(key = "dim") {
                    DimSlider(
                        value = settings.dim,
                        onChangeFinished = { newValue ->
                            viewModel.updateSettings { it.copy(dim = newValue) }
                        },
                    )
                }

                item(key = "font-header") {
                    SectionLabel(stringResource(R.string.settings_font))
                }
                item(key = "font-pixelify") {
                    FontChoiceRow(
                        title = stringResource(R.string.font_pixelify),
                        selected = settings.fontPreset == FontPreset.PIXELIFY,
                        onClick = {
                            viewModel.updateSettings { it.copy(fontPreset = FontPreset.PIXELIFY) }
                        },
                    )
                }
                item(key = "font-vt323") {
                    FontChoiceRow(
                        title = stringResource(R.string.font_vt323),
                        selected = settings.fontPreset == FontPreset.VT323,
                        onClick = {
                            viewModel.updateSettings { it.copy(fontPreset = FontPreset.VT323) }
                        },
                    )
                }
                if (settings.customFontFileName != null) {
                    item(key = "font-custom") {
                        FontChoiceRow(
                            title = stringResource(
                                R.string.font_custom_name,
                                settings.customFontDisplayName
                                    ?: settings.customFontFileName
                                    ?: "custom.ttf",
                            ),
                            selected = settings.fontPreset == FontPreset.CUSTOM,
                            onClick = {
                                viewModel.updateSettings { it.copy(fontPreset = FontPreset.CUSTOM) }
                            },
                        )
                    }
                }
                item(key = "font-import") {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { importFont.launch(arrayOf("*/*")) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.sheet,
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.font_import),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (settings.customFontFileName != null) {
                            TextButton(
                                onClick = {
                                    viewModel.updateSettings {
                                        it.copy(fontPreset = FontPreset.PIXELIFY)
                                    }
                                },
                            ) {
                                Text(
                                    text = stringResource(R.string.font_restore),
                                    color = palette.secondary,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    }
                }

                item(key = "icon-packs-header") {
                    SectionLabel(stringResource(R.string.settings_icon_packs))
                }
                item(key = "icon-pack-none") {
                    IconPackRow(
                        title = stringResource(R.string.icon_pack_none),
                        selected = settings.iconPackPackage == null,
                        onClick = {
                            viewModel.updateSettings { it.copy(iconPackPackage = null) }
                        },
                    )
                }
                items(iconPacks, key = { "pack:${it.packageName}" }) { pack ->
                    IconPackRow(
                        title = pack.label,
                        selected = settings.iconPackPackage == pack.packageName,
                        onClick = {
                            viewModel.updateSettings { it.copy(iconPackPackage = pack.packageName) }
                        },
                    )
                }
                if (iconPacks.isEmpty()) {
                    item(key = "icon-packs-empty") {
                        Text(
                            text = stringResource(R.string.icon_packs_empty),
                            color = palette.tertiary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(vertical = 6.dp),
                        )
                    }
                }
                item(key = "tint-icon-pack") {
                    SettingSwitch(
                        title = stringResource(R.string.settings_tint_icon_pack),
                        checked = settings.tintIconPack,
                        onToggle = {
                            viewModel.updateSettings {
                                it.copy(tintIconPack = !it.tintIconPack)
                            }
                        },
                    )
                }

                item(key = "now-playing-header") {
                    SectionLabel(stringResource(R.string.settings_now_playing))
                }
                item(key = "notification-access-status") {
                    Row(
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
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

                item(key = "home-header") {
                    SectionLabel(stringResource(R.string.settings_behavior))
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
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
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
                        modifier = Modifier.padding(top = 18.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_default_launcher),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                item(key = "divider") {
                    HorizontalDivider(
                        color = palette.sheetBorder,
                        modifier = Modifier.padding(top = 28.dp, bottom = 16.dp),
                    )
                }
                item(key = "about") {
                    Column {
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
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalLauncherPalette.current
    Text(
        text = text.uppercase(),
        color = palette.accent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
    )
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

@Composable
private fun ColorPresetList(
    selected: LauncherColorPreset,
    onSelect: (LauncherColorPreset) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Column {
        LauncherColorPreset.entries.forEach { preset ->
            val isSelected = preset == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(preset) }
                    .padding(horizontal = 2.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(Color(preset.argb), CircleShape),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = colorPresetLabel(preset),
                    color = palette.text,
                    fontSize = 15.5.sp,
                    modifier = Modifier.weight(1f),
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun colorPresetLabel(preset: LauncherColorPreset): String = stringResource(
    when (preset) {
        LauncherColorPreset.CREAM -> R.string.color_cream
        LauncherColorPreset.PURE_WHITE -> R.string.color_pure_white
        LauncherColorPreset.AMBER -> R.string.color_amber
        LauncherColorPreset.RETRO_GREEN -> R.string.color_retro_green
    },
)

@Composable
private fun FontChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = palette.text,
            fontSize = 15.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
private fun IconPackRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = palette.text,
            fontSize = 15.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
private fun DimSlider(
    value: Float,
    onChangeFinished: (Float) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.settings_dim),
                color = palette.text,
                fontSize = 15.5.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(local * 100).roundToInt()}%",
                color = palette.tertiary,
                fontSize = 13.sp,
            )
        }
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { onChangeFinished(local) },
            colors = SliderDefaults.colors(
                thumbColor = palette.text,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.glass,
            ),
        )
    }
}
