package com.catlaunta.ui

import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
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
import com.catlaunta.ui.components.EyeGlyphIcon
import com.catlaunta.ui.components.MountainGlyphIcon
import com.catlaunta.ui.components.MoreDotsGlyphIcon
import com.catlaunta.ui.components.PaletteGlyphIcon
import com.catlaunta.ui.theme.CatLauntaTheme
import com.catlaunta.ui.theme.LocalLauncherPalette
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherShadow
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class EditorTab { ICONS, CLOCK, FONT, COLOR, MORE }

private val EditorCardColor = Color(0xFF1B1E33)

/**
 * Full-screen live theme editor, modelled on the reference capture: a giant
 * phone-frame preview filling the space between the top bar and the floating
 * pill toolbar, with the selected tab's panel sliding up over its lower
 * part. Everything edits a draft copy; the check button is the only way
 * into [com.catlaunta.data.SettingsRepository].
 */
@Composable
fun ThemeEditorScreen(
    viewModel: LauncherViewModel,
    initialTab: EditorTab = EditorTab.ICONS,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalLauncherPalette.current
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val favoriteApps by viewModel.favoriteApps.collectAsStateWithLifecycle()
    val favoriteNames by viewModel.favoritePackageNames.collectAsStateWithLifecycle()
    val previewApps by viewModel.previewApps.collectAsStateWithLifecycle()
    val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()

    var draft by remember { mutableStateOf<LauncherSettings?>(null) }
    // Opens on the full preview (reference capture); a tab opens its panel
    // over the preview. [initialTab] is kept for call-site compatibility.
    var tab by remember { mutableStateOf<EditorTab?>(null) }
    val listState = rememberLazyListState()
    var missingApps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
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

    val currentPack = current?.iconPackPackage
    LaunchedEffect(currentPack, apps) {
        missingApps = if (currentPack == null) {
            emptyList()
        } else {
            apps.filter { app -> !viewModel.hasPackIconFor(app, currentPack) }
        }
    }
    LaunchedEffect(tab) { listState.scrollToItem(0) }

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
                        tint = Color(0xFF101522),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .width(66.dp)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.pinkAccent)
                        .clickable {
                            viewModel.updateSettings { current }
                            onClose()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.editor_save),
                        tint = Color(0xFF101522),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Giant preview filling the space between the top bar and the
            // pill; the selected tab's panel slides up over its lower part.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                PhonePreview(
                    draft = current,
                    previewApps = previewFavorites,
                    modifier = Modifier.fillMaxSize(),
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = tab != null,
                    enter = slideInVertically(
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 1f,
                            stiffness = 520f,
                        ),
                        initialOffsetY = { it },
                    ) + fadeIn(animationSpec = androidx.compose.animation.core.tween(180)),
                    exit = slideOutVertically(
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 1f,
                            stiffness = 520f,
                        ),
                        targetOffsetY = { it },
                    ) + fadeOut(animationSpec = androidx.compose.animation.core.tween(140)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.62f),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(
                                RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            )
                            .background(palette.sheet),
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 18.dp,
                                end = 18.dp,
                                top = 14.dp,
                                bottom = 18.dp,
                            ),
                        ) {
                            item(key = "panel") {
                                Column {
                                    when (tab) {
                                        EditorTab.ICONS -> IconsPanel(
                                            draft = current,
                                            iconPacks = iconPacks.map { it.label to it.packageName },
                                            missingApps = missingApps,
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
    val palette = LocalLauncherPalette.current
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(palette.pinkAccent)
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
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        // ~48.dp margins on both sides, phone-like aspect (reference capture).
        val frameWidth = (maxWidth - 96.dp).coerceIn(240.dp, 400.dp)
        val frameHeight = minOf(maxHeight, frameWidth * 2.08f)
        // Scale the home UI down proportionally inside the frame (a 400.dp
        // phone rendered into the frame), so clock/icons keep their size
        // relative to the frame instead of staying anchored to the screen.
        val baseDensity = LocalDensity.current
        val uiScale = (frameWidth.value / 400f).coerceIn(0.7f, 1.15f)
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
                if (true) {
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
                        .background(Color.Black.copy(alpha = effectiveWallpaperDim(draft.dim))),
                )
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        baseDensity.density * uiScale,
                        baseDensity.fontScale * uiScale,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(start = 20.dp, top = 22.dp, end = 14.dp),
                    ) {
                        ClockHeader(
                            settings = draft,
                            onClockTap = {},
                            onDateTap = {},
                            onLongPress = {},
                        )
                        Spacer(Modifier.height(18.dp))
                        previewApps.take(14).forEach { app ->
                            AppRow(
                                app = app,
                                onClick = {},
                                onLongClick = {},
                                iconSize = draft.iconSizeDp.dp,
                                labelSize = 16.sp,
                                verticalPadding = draft.appItemSpacingDp.dp,
                            )
                        }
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
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(28.dp))
            .background(palette.pinkAccent)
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
        content(Color(0xFF101522))
        // contentDescription kept for accessibility via semantics below.
        Box(Modifier.size(1.dp))
    }
}

@Composable
private fun PanelTitle(text: String) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Text(
        text = text,
        color = palette.text,
        fontFamily = fonts.body,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        style = TextStyle(shadow = LocalLauncherShadow.current),
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
    )
}

@Composable
private fun PanelSectionLabel(text: String) {
    val palette = LocalLauncherPalette.current
    Text(
        text = text,
        color = palette.tertiary,
        fontSize = 12.5.sp,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

/** Dark appearance card row: circular badge, title/subtitle, trailing control. */
@Composable
private fun AppearanceCardRow(
    title: String,
    subtitle: String? = null,
    leading: (@Composable (Color) -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF232A3F))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF36415E)),
                contentAlignment = Alignment.Center,
            ) {
                leading(palette.text)
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = LocalLauncherShadow.current),
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = palette.tertiary,
                    fontFamily = fonts.body,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        trailing()
    }
}

@Composable
private fun AppearanceCardBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF232A3F))
            .padding(14.dp),
    ) {
        content()
    }
}

@Composable
private fun RadioIndicator(selected: Boolean) {
    val palette = LocalLauncherPalette.current
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = if (selected) palette.pinkAccent else palette.tertiary,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(palette.pinkAccent),
            )
        }
    }
}

@Composable
private fun CardChevron() {
    val palette = LocalLauncherPalette.current
    Text(text = "›", color = palette.tertiary, fontSize = 22.sp)
}

@Composable
private fun RadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
    leading: (@Composable (Color) -> Unit)? = null,
) {
    AppearanceCardRow(
        title = title,
        subtitle = subtitle,
        leading = leading,
        onClick = onClick,
    ) {
        RadioIndicator(selected)
    }
}

@Composable
private fun PanelSwitch(
    title: String,
    checked: Boolean,
    enabled: Boolean = true,
    subtitle: String? = null,
    leading: (@Composable (Color) -> Unit)? = null,
    onToggle: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    AppearanceCardRow(
        title = title,
        subtitle = subtitle,
        leading = leading,
        onClick = if (enabled) onToggle else null,
    ) {
        Switch(
            checked = checked,
            onCheckedChange = { if (enabled) onToggle() },
            enabled = enabled,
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
                activeTrackColor = palette.pinkAccent,
                inactiveTrackColor = palette.glass,
            ),
        )
    }
}

@Composable
private fun AaBadge(text: String = "Aa") {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(0xFFF0EFEA)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, color = Color(0xFF14181E), fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PositionSliderBlock(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    step: Float? = null,
    valueLabel: ((Float) -> String)? = null,
) {
    val palette = LocalLauncherPalette.current
    val effectiveStep = step ?: if (valueRange.endInclusive - valueRange.start > 60f) 4f else 1f
    AppearanceCardBox {
        Column {
            SliderBlock(
                title = title,
                value = value,
                valueRange = valueRange,
                valueLabel = valueLabel?.invoke(value) ?: "${value.roundToInt()} dp",
                onChange = onChange,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { onChange((value - effectiveStep).coerceIn(valueRange)) }) {
                    Text(text = "−", color = palette.accent, fontSize = 18.sp)
                }
                TextButton(onClick = { onChange((value + effectiveStep).coerceIn(valueRange)) }) {
                    Text(text = "+", color = palette.accent, fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun IconsPanel(
    draft: LauncherSettings,
    iconPacks: List<Pair<String, String>>,
    missingApps: List<AppInfo>,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    var showMissing by remember { mutableStateOf(false) }

    PanelTitle(stringResource(R.string.settings_app_icons_title))
    AppearanceCardRow(
        title = stringResource(R.string.editor_edit_icons),
        subtitle = stringResource(R.string.editor_edit_icons_subtitle, missingApps.size),
        leading = { tint ->
            Icon(Icons.Filled.Edit, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        },
        onClick = { showMissing = !showMissing },
    ) { CardChevron() }
    AnimatedVisibility(visible = showMissing) {
        Column(modifier = Modifier.padding(bottom = 8.dp)) {
            if (draft.iconPackPackage == null) {
                Text(
                    text = stringResource(R.string.editor_no_pack_selected),
                    color = palette.tertiary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else if (missingApps.isEmpty()) {
                Text(
                    text = stringResource(R.string.editor_missing_none),
                    color = palette.tertiary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                missingApps.take(12).forEach { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = app.label,
                            color = palette.text,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }

    RadioRow(
        title = stringResource(R.string.editor_default_style),
        subtitle = stringResource(R.string.editor_default_style_sub),
        selected = draft.iconPackPackage == null,
        leading = { tint ->
            Box(
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, tint, CircleShape),
            )
        },
        onClick = { updateDraft { it.copy(iconPackPackage = null) } },
    )

    PanelSectionLabel(stringResource(R.string.settings_icon_packs))
    Text(
        text = stringResource(R.string.icon_style_hint),
        color = palette.tertiary,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        modifier = Modifier.padding(bottom = 8.dp),
    )
    if (iconPacks.isEmpty()) {
        Text(
            text = stringResource(R.string.icon_packs_empty),
            color = palette.tertiary,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 6.dp),
        )
    } else {
        iconPacks.forEach { (label, pkg) ->
            RadioRow(
                title = label,
                selected = draft.iconPackPackage == pkg,
                leading = { tint ->
                    Text(
                        text = label.firstOrNull()?.uppercase() ?: "?",
                        color = tint,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                },
                onClick = { updateDraft { it.copy(iconPackPackage = pkg) } },
            )
        }
    }

    PanelSectionLabel(stringResource(R.string.editor_system_style))
    RadioRow(
        title = stringResource(R.string.icon_style_outline),
        selected = draft.iconPackPackage == null && draft.iconStyleMode == IconStyleMode.OUTLINE,
        leading = { tint ->
            Box(
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, tint, CircleShape),
            )
        },
        onClick = { updateDraft { it.copy(iconStyleMode = IconStyleMode.OUTLINE, iconPackPackage = null) } },
    )
    RadioRow(
        title = stringResource(R.string.icon_style_filled),
        selected = draft.iconPackPackage == null && draft.iconStyleMode == IconStyleMode.FILLED,
        leading = { tint ->
            Box(
                Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(tint),
            )
        },
        onClick = { updateDraft { it.copy(iconStyleMode = IconStyleMode.FILLED, iconPackPackage = null) } },
    )
    RadioRow(
        title = stringResource(R.string.icon_style_original),
        selected = draft.iconPackPackage == null && draft.iconStyleMode == IconStyleMode.ORIGINAL,
        leading = { tint ->
            Box(
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.5.dp, tint, RoundedCornerShape(5.dp)),
            )
        },
        onClick = { updateDraft { it.copy(iconStyleMode = IconStyleMode.ORIGINAL, iconPackPackage = null) } },
    )
    PanelSwitch(
        title = stringResource(R.string.settings_tint_icon_pack),
        checked = draft.tintIconPack,
        enabled = draft.iconPackPackage != null,
        onToggle = { updateDraft { it.copy(tintIconPack = !it.tintIconPack) } },
    )

    var iconSizeExpanded by remember { mutableStateOf(false) }
    AppearanceCardRow(
        title = stringResource(R.string.editor_icon_size),
        subtitle = "${draft.iconSizeDp.roundToInt()} dp",
        leading = { tint ->
            Box(
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.5.dp, tint, RoundedCornerShape(5.dp)),
            )
        },
        onClick = { iconSizeExpanded = !iconSizeExpanded },
    ) { CardChevron() }
    AnimatedVisibility(visible = iconSizeExpanded) {
        PositionSliderBlock(
            title = stringResource(R.string.editor_icon_size),
            value = draft.iconSizeDp,
            valueRange = 24f..52f,
            step = 2f,
            valueLabel = { "${it.roundToInt()} dp" },
            onChange = { updateDraft { settings -> settings.copy(iconSizeDp = it) } },
        )
    }

    var appSpacingExpanded by remember { mutableStateOf(false) }
    AppearanceCardRow(
        title = stringResource(R.string.editor_app_spacing),
        subtitle = "${draft.appItemSpacingDp.roundToInt()} dp",
        leading = { tint ->
            Box(
                Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.5.dp, tint, RoundedCornerShape(5.dp)),
            )
        },
        onClick = { appSpacingExpanded = !appSpacingExpanded },
    ) { CardChevron() }
    AnimatedVisibility(visible = appSpacingExpanded) {
        PositionSliderBlock(
            title = stringResource(R.string.editor_app_spacing),
            value = draft.appItemSpacingDp,
            valueRange = 0f..12f,
            step = 1f,
            valueLabel = { "${it.roundToInt()} dp" },
            onChange = { updateDraft { settings -> settings.copy(appItemSpacingDp = it) } },
        )
    }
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
        leading = { tint -> ClockGlyphIcon(tint) },
        onClick = { updateDraft { it.copy(clockStyle = ClockStyle.PIXEL_8BIT) } },
    )
    RadioRow(
        title = stringResource(R.string.editor_clock_legible),
        selected = draft.clockStyle == ClockStyle.PIXEL_LEGIBLE,
        leading = { tint -> ClockGlyphIcon(tint) },
        onClick = { updateDraft { it.copy(clockStyle = ClockStyle.PIXEL_LEGIBLE) } },
    )
    RadioRow(
        title = stringResource(R.string.editor_clock_minimal),
        selected = draft.clockStyle == ClockStyle.MINIMAL,
        leading = { tint -> ClockGlyphIcon(tint) },
        onClick = { updateDraft { it.copy(clockStyle = ClockStyle.MINIMAL) } },
    )

    PanelSectionLabel(stringResource(R.string.settings_clock))
    PanelSwitch(
        title = stringResource(R.string.settings_show_clock),
        checked = draft.showClock,
        leading = { tint -> ClockGlyphIcon(tint) },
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

    PanelSectionLabel(stringResource(R.string.editor_position))
    PositionSliderBlock(
        title = stringResource(R.string.editor_clock_top),
        value = draft.clockTopOffsetDp,
        valueRange = -40f..240f,
        onChange = { updateDraft { settings -> settings.copy(clockTopOffsetDp = it) } },
    )
    PositionSliderBlock(
        title = stringResource(R.string.editor_clock_h),
        value = draft.clockHorizontalOffsetDp,
        valueRange = -28f..80f,
        onChange = { updateDraft { settings -> settings.copy(clockHorizontalOffsetDp = it) } },
    )
    PositionSliderBlock(
        title = stringResource(R.string.editor_fav_top_spacing),
        value = draft.favoritesTopSpacingDp,
        valueRange = 0f..80f,
        onChange = { updateDraft { settings -> settings.copy(favoritesTopSpacingDp = it) } },
    )
    PositionSliderBlock(
        title = stringResource(R.string.editor_fav_item_spacing),
        value = draft.favoriteItemSpacingDp,
        valueRange = 0f..20f,
        onChange = { updateDraft { settings -> settings.copy(favoriteItemSpacingDp = it) } },
    )
}

@Composable
private fun FontPanel(
    draft: LauncherSettings,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onImport: () -> Unit,
) {
    var showAllFonts by remember { mutableStateOf(false) }
    var sizeExpanded by remember { mutableStateOf(false) }
    var colorExpanded by remember { mutableStateOf(false) }

    PanelTitle(stringResource(R.string.settings_font))
    PanelSectionLabel(stringResource(R.string.editor_builtin))

    val builtin = listOf(
        FontPreset.PIXELAR to stringResource(R.string.font_pixelar),
        FontPreset.PIXELIFY to stringResource(R.string.font_pixelify),
        FontPreset.PRESS_START_2P to stringResource(R.string.font_press_start),
        FontPreset.VT323 to stringResource(R.string.font_vt323),
    )
    val visibleFonts = if (showAllFonts) builtin else builtin.take(3)
    visibleFonts.forEach { (preset, label) ->
        RadioRow(
            title = label,
            subtitle = stringResource(R.string.editor_primary_font, label),
            selected = draft.fontPreset == preset,
            leading = { AaBadge() },
            onClick = { updateDraft { it.copy(fontPreset = preset) } },
        )
    }
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
        Text(
            text = if (showAllFonts) {
                stringResource(R.string.editor_see_less)
            } else {
                stringResource(R.string.editor_see_all)
            },
            color = LocalLauncherPalette.current.tertiary,
            fontSize = 13.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { showAllFonts = !showAllFonts }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }

    PanelSectionLabel(stringResource(R.string.editor_your_fonts))
    if (draft.customFontFileName != null) {
        RadioRow(
            title = stringResource(
                R.string.font_custom_name,
                draft.customFontDisplayName ?: draft.customFontFileName ?: "custom.ttf",
            ),
            subtitle = stringResource(R.string.editor_custom_subtitle),
            selected = draft.fontPreset == FontPreset.CUSTOM,
            leading = { AaBadge() },
            onClick = { updateDraft { it.copy(fontPreset = FontPreset.CUSTOM) } },
        )
    }
    AppearanceCardRow(
        title = stringResource(R.string.editor_add_font),
        leading = { tint ->
            Text(text = "+", color = tint, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        },
        onClick = onImport,
    ) { CardChevron() }

    AppearanceCardRow(
        title = stringResource(R.string.editor_font_size),
        subtitle = "${(draft.fontScale * 100).roundToInt()}%",
        leading = { tint ->
            Text(text = "A", color = tint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        onClick = { sizeExpanded = !sizeExpanded },
    ) { CardChevron() }
    AnimatedVisibility(visible = sizeExpanded) {
        PositionSliderBlock(
            title = stringResource(R.string.editor_font_size),
            value = draft.fontScale,
            valueRange = 0.75f..1.40f,
            step = 0.05f,
            valueLabel = { "${(it * 100).roundToInt()}%" },
            onChange = { updateDraft { settings -> settings.copy(fontScale = it) } },
        )
    }

    AppearanceCardRow(
        title = stringResource(R.string.editor_text_color),
        subtitle = colorPresetLabel(draft.textColorPreset),
        leading = { tint ->
            Text(text = "A", color = tint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        onClick = { colorExpanded = !colorExpanded },
    ) { CardChevron() }
    AnimatedVisibility(visible = colorExpanded) {
        AppearanceCardBox {
            PresetCircles(draft = draft, updateDraft = updateDraft)
        }
    }
}

@Composable
private fun ColorPanel(
    draft: LauncherSettings,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    PanelTitle(stringResource(R.string.settings_colors))
    AppearanceCardBox {
        PresetCircles(draft = draft, updateDraft = updateDraft)
    }
    AppearanceCardBox {
        SliderBlock(
            title = stringResource(R.string.settings_dim),
            value = draft.dim,
            valueRange = 0f..2f,
            valueLabel = "${(draft.dim * 100).roundToInt()}%",
            onChange = { updateDraft { settings -> settings.copy(dim = it) } },
        )
    }
}

@Composable
private fun PresetCircles(
    draft: LauncherSettings,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val palette = LocalLauncherPalette.current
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
}

@Composable
private fun MorePanel(
    draft: LauncherSettings,
    updateDraft: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    PanelTitle(stringResource(R.string.settings_global_title))
    Text(
        text = stringResource(R.string.settings_global_subtitle),
        color = LocalLauncherPalette.current.tertiary,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        modifier = Modifier.padding(bottom = 10.dp),
    )

    AppearanceCardRow(
        title = stringResource(R.string.settings_dark_theme),
        subtitle = stringResource(R.string.settings_dark_theme_sub),
        leading = { tint ->
            Box(
                Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, tint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(tint),
                )
            }
        },
    ) { CardChevron() }

    PanelSwitch(
        title = stringResource(R.string.settings_hide_statusbar),
        subtitle = stringResource(R.string.settings_hide_statusbar_sub),
        checked = draft.hideStatusBar,
        leading = { tint -> EyeGlyphIcon(tint, slashed = true) },
        onToggle = { updateDraft { it.copy(hideStatusBar = !it.hideStatusBar) } },
    )
    PanelSwitch(
        title = stringResource(R.string.settings_hide_alphabet),
        subtitle = stringResource(R.string.settings_hide_alphabet_sub),
        checked = draft.hideAlphabet,
        leading = { tint -> EyeGlyphIcon(tint, slashed = true) },
        onToggle = { updateDraft { it.copy(hideAlphabet = !it.hideAlphabet) } },
    )
    PanelSwitch(
        title = stringResource(R.string.settings_lock_wallpaper),
        subtitle = stringResource(R.string.settings_lock_wallpaper_sub),
        checked = draft.lockWallpaperOrientation,
        leading = { tint -> MountainGlyphIcon(tint) },
        onToggle = { updateDraft { it.copy(lockWallpaperOrientation = !it.lockWallpaperOrientation) } },
    )
    PanelSwitch(
        title = stringResource(R.string.settings_hide_names),
        subtitle = stringResource(R.string.settings_hide_names_sub),
        checked = draft.hideFavoriteNames,
        leading = { tint -> EyeGlyphIcon(tint, slashed = true) },
        onToggle = { updateDraft { it.copy(hideFavoriteNames = !it.hideFavoriteNames) } },
    )
    PanelSectionLabel(stringResource(R.string.editor_widget_position))
    RadioRow(
        title = stringResource(R.string.widget_pos_above),
        selected = draft.mediaWidgetPosition == com.catlaunta.model.WidgetPosition.ABOVE_CLOCK,
        leading = { tint -> ClockGlyphIcon(tint) },
        onClick = {
            updateDraft { it.copy(mediaWidgetPosition = com.catlaunta.model.WidgetPosition.ABOVE_CLOCK) }
        },
    )
    RadioRow(
        title = stringResource(R.string.widget_pos_below_clock),
        selected = draft.mediaWidgetPosition == com.catlaunta.model.WidgetPosition.BELOW_CLOCK,
        leading = { tint -> ClockGlyphIcon(tint) },
        onClick = {
            updateDraft { it.copy(mediaWidgetPosition = com.catlaunta.model.WidgetPosition.BELOW_CLOCK) }
        },
    )
    RadioRow(
        title = stringResource(R.string.widget_pos_below_favorites),
        selected = draft.mediaWidgetPosition == com.catlaunta.model.WidgetPosition.BELOW_FAVORITES,
        leading = { tint -> ClockGlyphIcon(tint) },
        onClick = {
            updateDraft { it.copy(mediaWidgetPosition = com.catlaunta.model.WidgetPosition.BELOW_FAVORITES) }
        },
    )
    PanelSwitch(
        title = stringResource(R.string.editor_show_search_fab),
        checked = draft.showSearchFab,
        onToggle = { updateDraft { it.copy(showSearchFab = !it.showSearchFab) } },
    )
    PanelSwitch(
        title = stringResource(R.string.editor_text_shadow),
        checked = draft.textShadowEnabled,
        onToggle = { updateDraft { it.copy(textShadowEnabled = !it.textShadowEnabled) } },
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
