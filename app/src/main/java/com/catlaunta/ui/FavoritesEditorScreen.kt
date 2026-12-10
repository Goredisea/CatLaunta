package com.catlaunta.ui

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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.model.AppInfo
import com.catlaunta.ui.components.AllAppsHeader
import com.catlaunta.ui.theme.LocalLauncherPalette

/**
 * Favorites manager: reorder the top rows, then add or remove apps from the
 * full list below. The home list updates live behind this screen.
 */
@Composable
fun FavoritesEditorScreen(
    apps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    onClose: () -> Unit,
    onToggleFavorite: (AppInfo) -> Unit,
    onMove: (AppInfo, Int) -> Unit,
) {
    val palette = LocalLauncherPalette.current
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val itemHeightPx = with(density) { 58.dp.toPx() }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.scrim.copy(alpha = 0.96f)),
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
                IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_close),
                        tint = palette.secondary,
                    )
                }
                Text(
                    text = stringResource(R.string.edit_favorites_title),
                    color = palette.text,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp),
                )
                TextButton(onClick = onClose) {
                    Text(
                        text = stringResource(R.string.action_done),
                        color = palette.accent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                text = stringResource(R.string.edit_favorites_hint),
                color = palette.tertiary,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPadding),
            ) {
                if (favoriteApps.isEmpty()) {
                    item(key = "empty-favorites") {
                        Text(
                            text = stringResource(R.string.favorites_empty),
                            color = palette.tertiary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(start = 6.dp, top = 10.dp, bottom = 6.dp),
                        )
                    }
                } else {
                    item(key = "favorites-header") {
                        AllAppsHeader(text = stringResource(R.string.favorites))
                    }
                    items(favoriteApps, key = { "fav:${it.key}" }) { app ->
                        val isDragging = draggingKey == app.key
                        FavoriteEditRow(
                            app = app,
                            canMoveUp = favoriteApps.indexOf(app) > 0,
                            canMoveDown = favoriteApps.indexOf(app) < favoriteApps.lastIndex,
                            onMoveUp = { onMove(app, -1) },
                            onMoveDown = { onMove(app, 1) },
                            onRemove = { onToggleFavorite(app) },
                            isDragging = isDragging,
                            dragOffsetY = if (isDragging) dragOffsetY else 0f,
                            onDragStart = {
                                draggingKey = app.key
                                dragOffsetY = 0f
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragDelta = { delta ->
                                dragOffsetY += delta
                                var index = favoriteApps.indexOf(app)
                                while (dragOffsetY > itemHeightPx / 2f) {
                                    if (index < favoriteApps.lastIndex) {
                                        onMove(app, 1)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        dragOffsetY -= itemHeightPx
                                        index++
                                    } else {
                                        dragOffsetY = itemHeightPx / 2f
                                        break
                                    }
                                }
                                while (dragOffsetY < -itemHeightPx / 2f) {
                                    if (index > 0) {
                                        onMove(app, -1)
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        dragOffsetY += itemHeightPx
                                        index--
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
                }

                item(key = "all-header") {
                    AllAppsHeader(text = stringResource(R.string.all_apps))
                }
                items(apps, key = { "all:${it.key}" }) { app ->
                    AllAppEditRow(
                        app = app,
                        isFavorite = favoriteApps.any { it.packageName == app.packageName },
                        onToggle = { onToggleFavorite(app) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteEditRow(
    app: AppInfo,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer { translationY = dragOffsetY }
            .background(
                if (isDragging) palette.rowPressed else androidx.compose.ui.graphics.Color.Transparent,
                androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            )
            .pointerInput(app.key) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                    onDrag = { change, amount ->
                        change.consume()
                        onDragDelta(amount.y)
                    },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(38.dp),
        )
        Spacer(Modifier.width(20.dp))
        Text(
            text = app.label,
            color = palette.text,
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(R.string.action_move_up),
                tint = if (canMoveUp) palette.secondary else palette.tertiary.copy(alpha = 0.3f),
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.action_move_down),
                tint = if (canMoveDown) palette.secondary else palette.tertiary.copy(alpha = 0.3f),
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = stringResource(R.string.action_remove_favorite),
                tint = palette.accent,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape),
            )
        }
    }
}

@Composable
private fun AllAppEditRow(
    app: AppInfo,
    isFavorite: Boolean,
    onToggle: () -> Unit,
) {
    val palette = LocalLauncherPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            bitmap = app.icon,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(38.dp),
        )
        Spacer(Modifier.width(20.dp))
        Text(
            text = app.label,
            color = palette.text,
            fontSize = 18.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = stringResource(
                if (isFavorite) R.string.action_remove_favorite else R.string.action_add_favorite,
            ),
            tint = if (isFavorite) palette.accent else palette.tertiary.copy(alpha = 0.5f),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(4.dp))
    }
}
