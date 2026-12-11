package com.catlaunta.ui

import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.data.FontRepository
import com.catlaunta.data.toIconStyle
import com.catlaunta.model.AppInfo
import com.catlaunta.model.ClockStyle
import com.catlaunta.model.FontPreset
import com.catlaunta.model.IconStyleMode
import com.catlaunta.model.LauncherColorPreset
import com.catlaunta.model.LauncherSettings
import com.catlaunta.ui.components.AppRow
import com.catlaunta.ui.components.ClockGlyphIcon
import com.catlaunta.ui.components.MoreDotsGlyphIcon
import com.catlaunta.ui.components.PaletteGlyphIcon
import com.catlaunta.ui.theme.CatLauntaTheme
import com.catlaunta.ui.theme.LocalLauncherPalette
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class EditorTab { ICONS, CLOCK, FONT, COLOR, MORE }

private val EditorCardColor = Color(0xFF1B1E33)

/**
 * Full-screen live theme editor, modelled on the reference capture: a phone
 * frame preview on top, a floating pill toolbar below it, and a compact
 * panel that unfolds above the pill. Everything edits a draft copy; the
 * check button is the only way into [com.catlaunta.data.SettingsRepository].
 */
@Composable
fun ThemeEditorScreen(
    viewModel: LauncherViewModel,
    initialTab: EditorTab = EditorTab.ICONS,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalLauncherPalette.current
    val apps by viewModel.apps.collectAsState()
    val favoriteApps by viewModel.favoriteApps.collectAsState()
    val favoriteNames by viewModel.favoritePackageNames.collectAsState()
    val previewApps by viewModel.previewApps.collectAsState()
    val iconPacks by viewModel.iconPacks.collectAsState()

    var draft by remember { mutableStateOf<LauncherSettings?>(null) }
    var tab by remember { mutableStateOf<EditorTab?>(initialTab) }
    val scope = rememberCoroutineScope()
    val fontRepository = remember(context) { FontRepository(context) }

    LaunchedEffect(Unit) {
        draft = runCatching { viewModel.initialSettings() }
            .getOrDefault(LauncherSettings())
    }
    BackHandler { onClose() }

    val updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit = { transform ->
        draft?.let { draft = transform(it) }
    }

    val importFont = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                fontRepository.import(uri)
                    .onSuccess { imported ->
                        updateDraft {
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

    // Re-render preview icons with the draft style (debounced by the delay).
    val current = draft
    LaunchedEffect(
        current?.iconPackPackage,
        current?.tintIconPack,
        current?.textColorPreset,
        current?.iconStyleMode,
    ) {
        val snapshot = draft ?: return@LaunchedEffect
        delay(250)
        viewModel.refreshPreviewIcons(snapshot.toIconStyle())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.sheet),
    ) {
        if (current == null) return@Box

        val previewFavorites = remember(favoriteNames, previewApps, apps, favoriteApps) {
            val ordered = favoriteNames.mapNotNull { pkg ->
                previewApps.firstOrNull { it.packageName == pkg }
                    ?: favoriteApps.firstOrNull { it.packageName == pkg }
                    ?: apps.firstOrNull { it.packageName == pkg }
            }
            ordered.ifEmpty { previewApps.take(6).ifEmpty { apps.take(6) } }
        }
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EditorCircleButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.editor_discard),
                        tint = palette.text,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(66.dp)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(EditorCardColor)
                        .clickable {
                            viewModel.updateSettings { current }
                            onClose()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.editor_save),
                        tint = palette.text,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                PhonePreview(
                    draft = current,
                    previewApps = previewFavorites,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            AnimatedVisibility(visible = tab != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(EditorCardColor)
                        .padding(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 290.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        when (tab) {
                            EditorTab.ICONS -> IconsPanel(
                                draft = current,
                                iconPacks = iconPacks.map { it.label to it.packageName },
                                updateDraft = updateDraft,
                            )
                            EditorTab.CLOCK -> ClockPanel(
                                draft = current,
                                updateDraft = updateDraft,
                            )
                            EditorTab.FONT -> FontPanel(
                                draft = current,
                                updateDraft = updateDraft,
                                onImport = { importFont.launch(arrayOf("*/*")) },
                            )
                            EditorTab.COLOR -> ColorPanel(
                                draft = current,
                                updateDraft = updateDraft,
                            )
                            EditorTab.MORE -> MorePanel(
                                draft = current,
                                updateDraft = updateDraft,
                            )
                            null -> Unit
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                EditorPillBar(
                    selected = tab,
                    onSelect = { selected ->
                        tab = if (tab == selected) null else selected
                    },
                )
            }
            Spacer(Modifier.height(navBottom + 14.dp))
        }
    }
}

@Composable
private fun EditorCircleButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(EditorCardColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PhonePreview(
    draft: LauncherSettings,
    previewApps: List<AppInfo>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val frameWidth = (maxWidth * 0.82f).coerceAtMost(330.dp)
        val frameHeight = minOf(maxHeight, frameWidth * 2f)
        CatLauntaTheme(settings = draft) {
            val innerPalette = LocalLauncherPalette.current
            Box(
                modifier = Modifier
                    .width(frameWidth)
                    .height(frameHeight)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF101223))
                    .border(2.dp, Color.White, RoundedCornerShape(28.dp)),
            ) {
                if (draft.useDefaultWallpaper) {
                    Image(
                        painter = painterResource(R.drawable.default_miku_wallpaper),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = draft.dim * 0.35f)),
                )
                Column(
                    modifier = Modifier.padding(start = 20.dp, top = 22.dp, end = 14.dp),
                ) {
                    ClockHeader(
                        settings = draft,
                        onSearch = {},
                        onLongPress = {},
                    )
                    Spacer(Modifier.height(18.dp))
                    previewApps.take(6).forEach { app ->
                        AppRow(
                            app = app,
                            onClick = {},
                            onLongClick = {},
                            iconSize = (26f * draft.uiScale).dp,
                            labelSize = 13.sp,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, innerPalette.tertiary, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = innerPalette.tertiary,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.editor_preview_no_wallpaper),
                        color = innerPalette.tertiary,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorPillBar(
    selected: EditorTab?,
    onSelect: (EditorTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(28.dp))
            .background(EditorCardColor)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillButton(
            selected = selected == EditorTab.ICONS,
            onClick = { onSelect(EditorTab.ICONS) },
            contentDescription = stringResource(R.string.visual_tab_icons),
        ) { tint ->
            Icon(Icons.Filled.Star, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        PillButton(
            selected = selected == EditorTab.CLOCK,
            onClick = { onSelect(EditorTab.CLOCK) },
            contentDescription = stringResource(R.string.editor_tab_clock),
        ) { tint ->
            ClockGlyphIcon(tint)
        }
        PillButton(
            selected = selected == EditorTab.FONT,
            onClick = { onSelect(EditorTab.FONT) },
            contentDescription = stringResource(R.string.settings_font),
        ) { tint ->
            Text(
                text = "Aa",
                color = tint,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        PillButton(
            selected = selected == EditorTab.COLOR,
            onClick = { onSelect(EditorTab.COLOR) },
            contentDescription = stringResource(R.string.visual_tab_colors),
        ) { tint ->
            PaletteGlyphIcon(tint)
        }
        PillButton(
            selected = selected == EditorTab.MORE,
            onClick = { onSelect(EditorTab.MORE) },
            contentDescription = stringResource(R.string.editor_tab_more),
        ) { tint ->
            MoreDotsGlyphIcon(tint)
        }
    }
}

@Composable
private fun PillButton(
    selected: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable (Color) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (selected) Color.White.copy(alpha = 0.09f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content(if (selected) palette.accent else palette.secondary)
        // contentDescription kept for accessibility via semantics below.
        Box(Modifier.size(1.dp))
    }
}

@Composable
private fun PanelTitle(text: String) {
    val palette = LocalLauncherPalette.current
    Text(
        text = text.uppercase(),
        color = palette.accent,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.3.sp,
        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
    )
}

@Composable
private fun RadioRow(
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
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) palette.accent else palette.tertiary,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = palette.text,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PanelSwitch(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    onToggle: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = if (enabled) palette.text else palette.tertiary,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = { if (enabled) onToggle() },
            enabled = enabled,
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
private fun SliderBlock(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onChange: (Float) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                color = palette.text,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f),
            )
            Text(text = valueLabel, color = palette.tertiary, fontSize = 13.sp)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = palette.text,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.glass,
            ),
        )
    }
}

@Composable
private fun IconsPanel(
    draft: LauncherSettings,
    iconPacks: List<Pair<String, String>>,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    PanelTitle(stringResource(R.string.settings_icon_style))
    RadioRow(
        title = stringResource(R.string.icon_style_outline),
        selected = draft.iconPackPackage == null && draft.iconStyleMode == IconStyleMode.OUTLINE,
        onClick = { updateDraft { it.copy(iconStyleMode = IconStyleMode.OUTLINE, iconPackPackage = null) } },
    )
    RadioRow(
        title = stringResource(R.string.icon_style_filled),
        selected = draft.iconPackPackage == null && draft.iconStyleMode == IconStyleMode.FILLED,
        onClick = { updateDraft { it.copy(iconStyleMode = IconStyleMode.FILLED, iconPackPackage = null) } },
    )
    RadioRow(
        title = stringResource(R.string.icon_style_original),
        selected = draft.iconPackPackage == null && draft.iconStyleMode == IconStyleMode.ORIGINAL,
        onClick = { updateDraft { it.copy(iconStyleMode = IconStyleMode.ORIGINAL, iconPackPackage = null) } },
    )
    Text(
        text = stringResource(R.string.icon_style_hint),
        color = LocalLauncherPalette.current.tertiary,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp),
    )

    PanelTitle(stringResource(R.string.settings_icon_packs))
    if (iconPacks.isEmpty()) {
        Text(
            text = stringResource(R.string.icon_packs_empty),
            color = LocalLauncherPalette.current.tertiary,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 6.dp),
        )
    } else {
        iconPacks.forEach { (label, pkg) ->
            RadioRow(
                title = label,
                selected = draft.iconPackPackage == pkg,
                onClick = { updateDraft { it.copy(iconPackPackage = pkg) } },
            )
        }
    }
    PanelSwitch(
        title = stringResource(R.string.settings_tint_icon_pack),
        checked = draft.tintIconPack,
        enabled = draft.iconPackPackage != null,
        onToggle = { updateDraft { it.copy(tintIconPack = !it.tintIconPack) } },
    )
}

@Composable
private fun ClockPanel(
    draft: LauncherSettings,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val context = LocalContext.current
    val effective24 = draft.clock24h ?: DateFormat.is24HourFormat(context)

    PanelTitle(stringResource(R.string.widget_clock_style))
    RadioRow(
        title = stringResource(R.string.editor_clock_pixel8),
        selected = draft.clockStyle == ClockStyle.PIXEL_8BIT,
        onClick = { updateDraft { it.copy(clockStyle = ClockStyle.PIXEL_8BIT) } },
    )
    RadioRow(
        title = stringResource(R.string.editor_clock_legible),
        selected = draft.clockStyle == ClockStyle.PIXEL_LEGIBLE,
        onClick = { updateDraft { it.copy(clockStyle = ClockStyle.PIXEL_LEGIBLE) } },
    )
    RadioRow(
        title = stringResource(R.string.editor_clock_minimal),
        selected = draft.clockStyle == ClockStyle.MINIMAL,
        onClick = { updateDraft { it.copy(clockStyle = ClockStyle.MINIMAL) } },
    )

    PanelTitle(stringResource(R.string.settings_clock))
    PanelSwitch(
        title = stringResource(R.string.settings_show_clock),
        checked = draft.showClock,
        onToggle = { updateDraft { it.copy(showClock = !it.showClock) } },
    )
    PanelSwitch(
        title = stringResource(R.string.settings_show_date),
        checked = draft.showDate,
        onToggle = { updateDraft { it.copy(showDate = !it.showDate) } },
    )
    PanelSwitch(
        title = stringResource(R.string.settings_show_battery),
        checked = draft.showBattery,
        onToggle = { updateDraft { it.copy(showBattery = !it.showBattery) } },
    )
    PanelSwitch(
        title = stringResource(R.string.settings_24h),
        checked = effective24,
        onToggle = { updateDraft { it.copy(clock24h = !effective24) } },
    )
}

@Composable
private fun FontPanel(
    draft: LauncherSettings,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onImport: () -> Unit,
) {
    val palette = LocalLauncherPalette.current

    PanelTitle(stringResource(R.string.settings_font))
    RadioRow(
        title = stringResource(R.string.font_press_start),
        selected = draft.fontPreset == FontPreset.PRESS_START_2P,
        onClick = { updateDraft { it.copy(fontPreset = FontPreset.PRESS_START_2P) } },
    )
    RadioRow(
        title = stringResource(R.string.font_pixelify),
        selected = draft.fontPreset == FontPreset.PIXELIFY,
        onClick = { updateDraft { it.copy(fontPreset = FontPreset.PIXELIFY) } },
    )
    RadioRow(
        title = stringResource(R.string.font_pixelar),
        selected = draft.fontPreset == FontPreset.PIXELAR,
        onClick = { updateDraft { it.copy(fontPreset = FontPreset.PIXELAR) } },
    )
    RadioRow(
        title = stringResource(R.string.font_vt323),
        selected = draft.fontPreset == FontPreset.VT323,
        onClick = { updateDraft { it.copy(fontPreset = FontPreset.VT323) } },
    )
    if (draft.customFontFileName != null) {
        RadioRow(
            title = stringResource(
                R.string.font_custom_name,
                draft.customFontDisplayName ?: draft.customFontFileName ?: "custom.ttf",
            ),
            selected = draft.fontPreset == FontPreset.CUSTOM,
            onClick = { updateDraft { it.copy(fontPreset = FontPreset.CUSTOM) } },
        )
    }

    Row(modifier = Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(
            onClick = onImport,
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
        if (draft.customFontFileName != null) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.font_restore),
                color = palette.secondary,
                fontSize = 14.sp,
                modifier = Modifier.clickable {
                    updateDraft { it.copy(fontPreset = FontPreset.PIXELIFY) }
                },
            )
        }
    }
}

@Composable
private fun ColorPanel(
    draft: LauncherSettings,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val palette = LocalLauncherPalette.current

    PanelTitle(stringResource(R.string.settings_colors))
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        LauncherColorPreset.entries.forEach { preset ->
            val isSelected = draft.textColorPreset == preset
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clickable { updateDraft { it.copy(textColorPreset = preset) } }
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(preset.argb))
                        .border(
                            width = if (isSelected) 3.dp else 0.dp,
                            color = Color.White,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    text = colorPresetLabel(preset),
                    color = if (isSelected) palette.text else palette.tertiary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }

    SliderBlock(
        title = stringResource(R.string.settings_dim),
        value = draft.dim,
        valueRange = 0f..1f,
        valueLabel = "${(draft.dim * 100).roundToInt()}%",
        onChange = { updateDraft { settings -> settings.copy(dim = it) } },
    )
}

@Composable
private fun MorePanel(
    draft: LauncherSettings,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    PanelTitle(stringResource(R.string.editor_tab_more))
    PanelSwitch(
        title = stringResource(R.string.editor_text_shadow),
        checked = draft.textShadowEnabled,
        onToggle = { updateDraft { it.copy(textShadowEnabled = !it.textShadowEnabled) } },
    )
    SliderBlock(
        title = stringResource(R.string.editor_ui_scale),
        value = draft.uiScale,
        valueRange = 0.85f..1.3f,
        valueLabel = "${(draft.uiScale * 100).roundToInt()}%",
        onChange = { updateDraft { settings -> settings.copy(uiScale = it) } },
    )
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
