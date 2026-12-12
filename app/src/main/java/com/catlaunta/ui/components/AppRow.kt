package com.catlaunta.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.model.AppFolder
import com.catlaunta.model.AppInfo
import com.catlaunta.ui.theme.LocalLauncherShadow
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette

/**
 * One Niagara-style row: icon, single-line name, generous touch target. The
 * pressed state is a soft translucent surface instead of a ripple.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppInfo,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 38.dp,
    labelSize: TextUnit = 18.sp,
    /** Vertical padding inside the row; smaller = apps sit closer together. */
    verticalPadding: Dp = 7.dp,
    notificationPreview: String? = null,
    onNotificationTap: (() -> Unit)? = null,
    onNotificationDismiss: (() -> Unit)? = null,
    hideLabel: Boolean = false,
    swipeEnabled: Boolean = false,
    onSwipeOpen: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (pressed) palette.rowPressed else Color.Transparent,
        label = "rowPress",
    )

    SwipeRightRow(
        enabled = swipeEnabled && onSwipeOpen != null,
        onOpen = { onSwipeOpen?.invoke() },
        modifier = modifier,
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = iconSize + verticalPadding * 2)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(iconSize),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = app.icon,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (!hideLabel) {
        Spacer(Modifier.width(20.dp))
        if (notificationPreview == null) {
            Text(
                text = app.label,
                color = palette.text,
                fontFamily = fonts.body,
                fontSize = labelSize,
                lineHeight = labelSize * 1.25f,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = LocalLauncherShadow.current),
                modifier = Modifier.weight(1f),
            )
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    color = palette.text,
                    fontFamily = fonts.body,
                    fontSize = labelSize,
                    lineHeight = labelSize * 1.25f,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Text(
                        text = notificationPreview,
                        color = palette.text.copy(alpha = 0.78f),
                        fontFamily = fonts.body,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(shadow = LocalLauncherShadow.current),
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (onNotificationTap != null) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onNotificationTap,
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                    )
                    if (onNotificationDismiss != null) {
                        IconButton(
                            onClick = onNotificationDismiss,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.popup_dismiss),
                                tint = palette.tertiary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
        }
        trailing?.invoke(this)
    }
    }
}

/**
 * Rightward drag that slides the row aside up to 72.dp; crossing 48.dp ticks
 * the haptic motor, and releasing beyond it fires [onOpen] while the row
 * springs back. Vertical scrolling and taps/long-presses are untouched
 * because the drag detector only engages after horizontal slop.
 */
@Composable
fun SwipeRightRow(
    enabled: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        // The caller modifier (padding, animateItem, scrub alpha, ...)
        // must still apply — dropping it here left drawer rows unfaded.
        Box(modifier = modifier) { content() }
        return
    }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val maxPx = with(density) { 72.dp.toPx() }
    val thresholdPx = with(density) { 48.dp.toPx() }
    var triggered by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .graphicsLayer { translationX = offset.value }
            .pointerInput(maxPx, thresholdPx) {
                var rawDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { triggered = false; rawDrag = 0f },
                    onDragEnd = {
                        val shouldOpen = offset.value >= thresholdPx
                        scope.launch { offset.animateTo(0f, spring()) }
                        if (shouldOpen) onOpen()
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f, spring()) } },
                    onHorizontalDrag = { change, dragAmount ->
                        // Elastic resistance past the 48.dp threshold so the
                        // row trails the finger softly instead of hard-stopping.
                        val raw = rawDrag + dragAmount
                        rawDrag = raw
                        val resisted = if (raw <= thresholdPx) {
                            raw
                        } else {
                            thresholdPx + (raw - thresholdPx) * 0.45f
                        }
                        val newValue = resisted.coerceIn(0f, maxPx)
                        if (newValue > 0f || offset.value > 0f) change.consume()
                        scope.launch { offset.snapTo(newValue) }
                        if (newValue >= thresholdPx && !triggered) {
                            triggered = true
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (newValue < thresholdPx) {
                            triggered = false
                        }
                    },
                )
            },
    ) {
        content()
    }
}

/** Folder row: same anatomy as [AppRow], folder glyph instead of app icon. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderRow(
    folder: AppFolder,
    appCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 38.dp,
    labelSize: TextUnit = 18.sp,
    hideLabel: Boolean = false,
    swipeEnabled: Boolean = false,
    onSwipeOpen: (() -> Unit)? = null,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val background by animateColorAsState(
        targetValue = if (pressed) palette.rowPressed else Color.Transparent,
        label = "folderPress",
    )

    SwipeRightRow(
        enabled = swipeEnabled && onSwipeOpen != null,
        onOpen = { onSwipeOpen?.invoke() },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(background)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(iconSize),
                contentAlignment = Alignment.Center,
            ) {
                FolderGlyphIcon(
                    tint = palette.text,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (!hideLabel) {
            Spacer(Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    color = palette.text,
                    fontFamily = fonts.body,
                    fontSize = labelSize,
                    lineHeight = labelSize * 1.25f,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                )
                Text(
                    text = stringResource(R.string.folder_apps_count, appCount),
                    color = palette.text.copy(alpha = 0.75f),
                    fontFamily = fonts.body,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    maxLines = 1,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            }
        }
    }
}

/** Small, quiet section label used between alphabetical groups. */
@Composable
fun LetterHeader(
    letter: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Text(
        text = letter,
        color = palette.tertiary,
        fontFamily = fonts.body,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.2.sp,
        style = TextStyle(shadow = LocalLauncherShadow.current),
        modifier = modifier.padding(top = 20.dp, bottom = 4.dp),
    )
}

/** Section label before the full alphabetical list. */
@Composable
fun AllAppsHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 30.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text.uppercase(),
            color = palette.tertiary,
            fontFamily = fonts.body,
            fontSize = 12.sp,
            letterSpacing = 1.4.sp,
            style = TextStyle(shadow = LocalLauncherShadow.current),
        )
    }
}

/** Empty-state hint shown where favorites would be. */
@Composable
fun FavoritesHint(
    text: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
    ) {
        Text(
            text = text,
            color = palette.tertiary,
            fontFamily = fonts.body,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            style = TextStyle(shadow = LocalLauncherShadow.current),
        )
    }
}
