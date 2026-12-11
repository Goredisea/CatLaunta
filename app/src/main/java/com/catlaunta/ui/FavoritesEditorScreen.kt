package com.catlaunta.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.catlaunta.R
import com.catlaunta.model.AppInfo
import com.catlaunta.model.SideRailMode
import com.catlaunta.ui.components.DragDotsGlyphIcon
import com.catlaunta.ui.components.LetterHeader
import com.catlaunta.ui.components.SideRail
import com.catlaunta.ui.components.SwapGlyphIcon
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette
import com.catlaunta.ui.theme.LocalLauncherShadow
import kotlinx.coroutines.launch

private sealed interface EditorRow {
    data class Selected(val app: AppInfo) : EditorRow
    data object SortByUsage : EditorRow
    data object SuggestionsHeader : EditorRow
    data class Section(val letter: String) : EditorRow
    data class Suggestion(val app: AppInfo) : EditorRow
}

/**
 * "Your favorites" editor modelled on the reference captures: big pixel
 * title, info rows, checkbox selection with drag handles, usage subtitles,
 * a Suggestions section, the alphabet rail on the right edge, and a
 * periwinkle Done pill. Long-press drag reorders (arrows removed).
 */
@Composable
fun FavoritesEditorScreen(
    apps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    searchCounts: Map<String, Int> = emptyMap(),
    onSortByUsage: () -> Unit = {},
    onClose: () -> Unit,
    onToggleFavorite: (AppInfo) -> Unit,
    onMove: (AppInfo, Int) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val itemHeightPx = with(density) { 56.dp.toPx() }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var editorScrubbing by remember { mutableStateOf(false) }
    var selectedLetter by remember { mutableStateOf<String?>(null) }

    val rows = remember(favoriteApps, apps) {
        val favoriteKeys = favoriteApps.map { it.packageName }.toSet()
        buildList {
            favoriteApps.forEach { add(EditorRow.Selected(it)) }
            add(EditorRow.SortByUsage)
            add(EditorRow.SuggestionsHeader)
            var lastSection: String? = null
            apps.filter { it.packageName !in favoriteKeys }.forEach { app ->
                if (app.section != lastSection) {
                    add(EditorRow.Section(app.section))
                    lastSection = app.section
                }
                add(EditorRow.Suggestion(app))
            }
        }
    }
    val sectionStarts = remember(rows) {
        buildMap {
            rows.forEachIndexed { index, row ->
                if (row is EditorRow.Section) put(row.letter, index)
            }
            put("★", 0)
        }
    }
    val letters = remember(rows) {
        rows.filterIsInstance<EditorRow.Section>().map { it.letter }
    }

    fun jumpToSection(sectionKey: String) {
        if (sectionKey == "★") {
            scope.launch { listState.scrollToItem(0) }
            return
        }
        val target = sectionStarts[sectionKey] ?: return
        selectedLetter = sectionKey
        scope.launch { listState.scrollToItem(target) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0D1322).copy(alpha = 0.72f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Column(modifier = Modifier.padding(start = 28.dp, top = 18.dp, end = 76.dp)) {
                Text(
                    text = stringResource(R.string.editor_favorites_title),
                    color = palette.text,
                    fontFamily = fonts.clock,
                    fontSize = 34.sp,
                    lineHeight = 42.sp,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                )
                Spacer(Modifier.height(18.dp))
                EditorInfoRow(
                    icon = { tint ->
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    text = stringResource(R.string.editor_fav_info1),
                )
                Spacer(Modifier.height(10.dp))
                EditorInfoRow(
                    icon = { tint ->
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    text = stringResource(R.string.editor_fav_info2),
                )
            }

            LazyColumn(
                state = listState,
                userScrollEnabled = !editorScrubbing,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 28.dp,
                    end = 76.dp,
                    top = 18.dp,
                    bottom = navBottom + 110.dp,
                ),
            ) {
                item(key = "selected-label") {
                    EditorSectionLabel(stringResource(R.string.editor_selected))
                }
                items(
                    count = rows.size,
                    key = { index ->
                        when (val row = rows[index]) {
                            is EditorRow.Selected -> "sel:${row.app.key}"
                            EditorRow.SortByUsage -> "sort-usage"
                            EditorRow.SuggestionsHeader -> "suggestions"
                            is EditorRow.Section -> "section:${row.letter}"
                            is EditorRow.Suggestion -> "sug:${row.app.key}"
                        }
                    },
                ) { index ->
                    when (val row = rows[index]) {
                        is EditorRow.Selected -> {
                            val app = row.app
                            val isDragging = draggingKey == app.key
                            FavoriteEditRow(
                                app = app,
                                checked = true,
                                usageSubtitle = if ((searchCounts[app.packageName] ?: 0) == 0) {
                                    stringResource(R.string.editor_rarely_used)
                                } else {
                                    null
                                },
                                isDragging = isDragging,
                                dragOffsetY = if (isDragging) dragOffsetY else 0f,
                                onToggle = { onToggleFavorite(app) },
                                onDragStart = {
                                    draggingKey = app.key
                                    dragOffsetY = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDragDelta = { delta ->
                                    dragOffsetY += delta
                                    var idx = favoriteApps.indexOf(app)
                                    while (dragOffsetY > itemHeightPx / 2f) {
                                        if (idx < favoriteApps.lastIndex) {
                                            onMove(app, 1)
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dragOffsetY -= itemHeightPx
                                            idx++
                                        } else {
                                            dragOffsetY = itemHeightPx / 2f
                                            break
                                        }
                                    }
                                    while (dragOffsetY < -itemHeightPx / 2f) {
                                        if (idx > 0) {
                                            onMove(app, -1)
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dragOffsetY += itemHeightPx
                                            idx--
                                        } else {
                                            dragOffsetY = -itemHeightPx / 2f
                                            break
                                        }
                                    }
                                },
                                onDragEnd = {
                                    draggingKey = null
                                    dragOffsetY = 0f
                                },
                            )
                        }

                        EditorRow.SortByUsage -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onSortByUsage)
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.pinkAccent),
                                contentAlignment = Alignment.Center,
                            ) {
                                SwapGlyphIcon(Color(0xFF101522), Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = stringResource(R.string.editor_sort_by_usage),
                                color = palette.text,
                                fontFamily = fonts.body,
                                fontSize = 15.sp,
                                style = TextStyle(shadow = LocalLauncherShadow.current),
                            )
                        }

                        EditorRow.SuggestionsHeader -> EditorSectionLabel(
                            stringResource(R.string.editor_suggestions),
                        )

                        is EditorRow.Section -> LetterHeader(letter = row.letter)

                        is EditorRow.Suggestion -> FavoriteEditRow(
                            app = row.app,
                            checked = false,
                            usageSubtitle = if ((searchCounts[row.app.packageName] ?: 0) > 0) {
                                stringResource(R.string.editor_often_used)
                            } else {
                                null
                            },
                            isDragging = false,
                            dragOffsetY = 0f,
                            onToggle = { onToggleFavorite(row.app) },
                            onDragStart = {},
                            onDragDelta = {},
                            onDragEnd = {},
                        )
                    }
                }
            }
        }

        SideRail(
            mode = SideRailMode.WAVE,
            letters = letters,
            selectedLetter = selectedLetter,
            selectedCategory = null,
            onSelectLetter = { jumpToSection(it) },
            onSelectCategory = {},
            onScrubbingChanged = { editorScrubbing = it },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 24.dp, bottom = navBottom + 24.dp),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = navBottom + 22.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.pinkAccent)
                .clickable(onClick = onClose)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = Color(0xFF101522),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_done),
                color = Color(0xFF101522),
                fontFamily = fonts.body,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun EditorInfoRow(
    icon: @Composable (Color) -> Unit,
    text: String,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(palette.pinkAccent),
            contentAlignment = Alignment.Center,
        ) {
            icon(Color(0xFF101522))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = text,
            color = palette.secondary,
            fontFamily = fonts.body,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            style = TextStyle(shadow = LocalLauncherShadow.current),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EditorSectionLabel(text: String) {
    val palette = LocalLauncherPalette.current
    Text(
        text = text,
        color = palette.tertiary,
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun FavoriteEditRow(
    app: AppInfo,
    checked: Boolean,
    usageSubtitle: String?,
    isDragging: Boolean,
    dragOffsetY: Float,
    onToggle: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val draggable = checked
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer { translationY = dragOffsetY }
            .background(
                if (isDragging) palette.rowPressed else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .then(
                if (draggable) {
                    Modifier.pointerInput(app.key) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { onDragStart() },
                            onDragEnd = onDragEnd,
                            onDragCancel = onDragEnd,
                            onDrag = { change, amount ->
                                change.consume()
                                onDragDelta(amount.y)
                            },
                        )
                    }
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onToggle)
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (checked) Color.White else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (checked) Color.White else palette.tertiary,
                    shape = RoundedCornerShape(4.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = Color(0xFF101522),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Image(
            bitmap = app.icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(36.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = 15.sp,
                lineHeight = 19.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = LocalLauncherShadow.current),
            )
            if (usageSubtitle != null) {
                Text(
                    text = usageSubtitle,
                    color = palette.tertiary,
                    fontFamily = fonts.body,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (checked) {
            DragDotsGlyphIcon(
                tint = palette.tertiary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
