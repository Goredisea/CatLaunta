package com.catlaunta.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.model.AppCategory
import com.catlaunta.model.SideRailMode
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette
import com.catlaunta.ui.theme.LocalLauncherShadow
import kotlinx.coroutines.launch
import kotlin.math.exp

/** Top entry that scrolls back to favorites (home). */
const val RAIL_HOME = "★"

/** Proportional scrub index over the full touch height (backup-v3 formula). */
internal fun alphabetIndexAt(y: Float, height: Float, count: Int): Int {
    if (count <= 1 || height <= 0f) return 0
    return ((y.coerceIn(0f, height) / height) * count).toInt().coerceIn(0, count - 1)
}

/**
 * Floating-joystick drift: keep the previous drift within reach of the
 * finger so scrubbing past either end keeps moving the selection.
 */
internal fun alphabetDriftAt(y: Float, height: Float, previous: Float, enabled: Boolean): Float =
    if (!enabled || height <= 0f) 0f else previous.coerceIn(y - height, y)

/**
 * Dual side rail. WAVE is the Niagara-style alphabet scrubber adapted from
 * the backup-v3 Grace implementation (full-height touch strip, drift,
 * gaussian wave pull, pink bubble); CATEGORIES shows the six category
 * glyphs. The touch surface stays alive while the rail is faded out by
 * the caller (auto-hide), so touching the edge revives it instantly.
 */
@Composable
fun SideRail(
    mode: SideRailMode,
    letters: List<String>,
    selectedLetter: String?,
    selectedCategory: AppCategory?,
    onSelectLetter: (String) -> Unit,
    onSelectCategory: (AppCategory) -> Unit,
    modifier: Modifier = Modifier,
    onScrubbingChanged: (Boolean) -> Unit = {},
    onScrubFinished: () -> Unit = {},
) {
    when (mode) {
        SideRailMode.WAVE -> WaveRail(
            letters = letters,
            selectedLetter = selectedLetter,
            onSelect = onSelectLetter,
            modifier = modifier,
            onScrubbingChanged = onScrubbingChanged,
            onScrubFinished = onScrubFinished,
        )
        SideRailMode.CATEGORIES -> CategoryRail(
            selectedCategory = selectedCategory,
            onSelectCategory = onSelectCategory,
            onHomeClick = { onSelectLetter(RAIL_HOME) },
            modifier = modifier,
        )
    }
}

@Composable
private fun WaveRail(
    letters: List<String>,
    selectedLetter: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    onScrubbingChanged: (Boolean) -> Unit = {},
    onScrubFinished: () -> Unit = {},
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val entries = remember(letters) {
        listOf(RAIL_HOME, "#") + letters.filter { it != "#" }.distinct().sorted()
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnScrubbingChanged by rememberUpdatedState(onScrubbingChanged)
    val currentOnScrubFinished by rememberUpdatedState(onScrubFinished)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(48.dp),
    ) {
        val touchHeightPx = with(density) { maxHeight.toPx() }
        val available = if (maxHeight.value.isFinite() && maxHeight > 1.dp) {
            maxHeight - 12.dp
        } else {
            480.dp
        }
        val cell = (available / entries.size).coerceAtMost(26.dp).coerceAtLeast(13.dp)
        val railHeight = cell * entries.size
        val top = (maxHeight - railHeight) / 2

        var active by remember { mutableStateOf(false) }
        var activeIndex by remember { mutableIntStateOf(0) }
        var fingerY by remember { mutableFloatStateOf(0f) }
        var inwardPx by remember { mutableFloatStateOf(0f) }

        // Horizontal pull: springy while scrubbing, but on release it must
        // settle straight back to exactly 0 with a plain 120 ms tween — no
        // spring overshoot/rebound, no residual offset when idle.
        val pullAnim = remember { Animatable(0f) }
        LaunchedEffect(active) {
            if (active) {
                pullAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 550f),
                )
            } else {
                pullAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 120),
                )
            }
        }
        // Same settle for the vertical joystick drift: tween back to 0.
        val driftAnim = remember { Animatable(0f) }
        val driftScope = rememberCoroutineScope()
        LaunchedEffect(active) {
            if (!active) {
                driftAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 120),
                )
            }
        }
        val bubbleAnim by animateFloatAsState(
            targetValue = if (active) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 600f),
            label = "waveBubble",
        )

        val cellPx = with(density) { cell.toPx() }
        val railHeightPx = with(density) { railHeight.toPx() }
        val topPx = with(density) { top.toPx() }
        val waveRadiusPx = with(density) { 76.dp.toPx() }
        val basePullPx = with(density) { 26.dp.toPx() }
        val stripWidthPx = with(density) { 48.dp.toPx() }
        val extraPullPx = (inwardPx * 0.35f).coerceIn(0f, with(density) { 14.dp.toPx() })

        // Glyphs (visuals only; the touch strip below stays fixed).
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = top)
                .width(30.dp)
                .graphicsLayer { translationY = driftAnim.value },
        ) {
            entries.forEachIndexed { index, entry ->
                val highlighted = if (active) {
                    activeIndex == index
                } else {
                    entry == (selectedLetter ?: RAIL_HOME)
                }
                val glyphCenter = topPx + driftAnim.value + (index + 0.5f) * cellPx
                val distance = glyphCenter - (fingerY + driftAnim.value)
                // Always evaluated (against the last finger position) so the
                // 120 ms settle tween can glide the pull back to exactly 0
                // on release instead of snapping; pullAnim is 0 when idle.
                val gaussian = exp(-(distance * distance) / (2f * waveRadiusPx * waveRadiusPx))
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = cell)
                        .graphicsLayer {
                            translationX = if (pullAnim.value == 0f) 0f else
                                -(basePullPx + extraPullPx) * gaussian * pullAnim.value
                            val scale = if (highlighted) 1.25f else 1f
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (entry == RAIL_HOME) {
                        StarOutlineGlyph(
                            tint = palette.text.copy(
                                alpha = when {
                                    highlighted -> 1f
                                    active -> 0.5f
                                    else -> 0.72f
                                },
                            ),
                            modifier = Modifier.size(15.dp),
                        )
                    } else Text(
                        text = entry,
                        color = palette.text.copy(
                            alpha = when {
                                highlighted -> 1f
                                active -> (0.72f + 0.28f * gaussian * pullAnim.value).coerceIn(0.72f, 1f)
                                else -> 0.72f
                            },
                        ),
                        fontFamily = fonts.body,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                        style = TextStyle(shadow = LocalLauncherShadow.current),
                    )
                }
            }
        }

        // Stay composed while the exit spring runs so the bubble fades and
        // shrinks out on release instead of vanishing in the same frame the
        // drawer switches back to the full catalog.
        if (bubbleAnim > 0.001f) {
            val bubbleCenter = (topPx + driftAnim.value + (activeIndex + 0.5f) * cellPx)
                .coerceIn(
                    topPx + driftAnim.value + cellPx / 2f,
                    topPx + driftAnim.value + railHeightPx - cellPx / 2f,
                )
            val bubbleYDp = with(density) { (bubbleCenter - 22.dp.toPx()).toDp() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-38).dp, y = bubbleYDp)
                    .size(44.dp)
                    .graphicsLayer {
                        alpha = bubbleAnim.coerceIn(0f, 1f)
                        val scale = 0.6f + bubbleAnim.coerceIn(0f, 1f) * 0.4f
                        scaleX = scale
                        scaleY = scale
                        translationX = -(basePullPx + extraPullPx) * pullAnim.value
                    }
                    .background(
                        if (entries[activeIndex] == RAIL_HOME) {
                            androidx.compose.ui.graphics.Color(0xFFA89CE6)
                        } else {
                            palette.pinkAccent
                        },
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (entries[activeIndex] == RAIL_HOME) {
                    StarOutlineGlyph(
                        tint = androidx.compose.ui.graphics.Color(0xFF1A1B26),
                        modifier = Modifier.size(22.dp),
                    )
                } else Text(
                    text = entries[activeIndex],
                    color = androidx.compose.ui.graphics.Color.White,
                    fontFamily = fonts.body,
                    fontSize = if (entries[activeIndex] == RAIL_HOME) 16.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                )
            }
        }

        // Latest values for the gesture handler. The pointerInput key must
        // stay stable for the whole gesture: height/entries change the
        // moment the first letter opens the drawer (FAB separation shrinks
        // the rail), and a key change cancels the in-flight scrub — the
        // "stops on the first try" bug. Read current values instead.
        val currentEntries by rememberUpdatedState(entries)
        val currentTouchHeightPx by rememberUpdatedState(touchHeightPx)

        // Full-height touch strip: scrubbing anywhere along the right edge
        // drives the selection proportionally, independent of glyph layout.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(48.dp)
                .systemGestureExclusion()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastIndex = -1
                        var driftState = driftAnim.value
                        var scrubbingNotified = false
                        active = true
                        try {
                            var change = down
                            while (true) {
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val rawY = change.position.y
                                val touchHeight = currentTouchHeightPx
                                driftState = alphabetDriftAt(rawY, touchHeight, driftState, enabled = true)
                                // snapTo is a restricted-suspend call inside
                                // the gesture scope; hop via the composition
                                // scope (main dispatcher preserves order).
                                driftScope.launch { driftAnim.snapTo(driftState) }
                                val effectiveY = (rawY - driftState).coerceIn(0f, touchHeight)
                                fingerY = effectiveY
                                inwardPx = (stripWidthPx - change.position.x).coerceAtLeast(0f)
                                val index = alphabetIndexAt(effectiveY, touchHeight, currentEntries.size)
                                if (index != lastIndex) {
                                    lastIndex = index
                                    activeIndex = index
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelect(currentEntries[index])
                                    // Notify scrubbing only after the first
                                    // selection so the caller isolates that
                                    // letter in the same frame (no flash of
                                    // the full catalog on touch-down).
                                    if (!scrubbingNotified) {
                                        scrubbingNotified = true
                                        currentOnScrubbingChanged(true)
                                    }
                                }
                                change.consume()
                                val next = awaitPointerEvent().changes
                                    .firstOrNull { it.id == down.id } ?: break
                                change = next
                            }
                        } finally {
                            // Pull and drift settle back to 0 via the
                            // LaunchedEffect(active) tweens above. inwardPx
                            // is intentionally kept: resetting it here would
                            // snap the extra pull mid-settle; the next touch
                            // overwrites it and it is inert while pull is 0.
                            active = false
                            currentOnScrubbingChanged(false)
                            currentOnScrubFinished()
                        }
                    }
                },
        )
    }
}

/**
 * Category rail: home star plus the six category glyphs. Tapping one jumps
 * to its section in the grouped-by-category list. Protected from the system
 * back gesture like the wave rail.
 */
@Composable
private fun CategoryRail(
    selectedCategory: AppCategory?,
    onSelectCategory: (AppCategory) -> Unit,
    onHomeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    val entries = AppCategory.entries
    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(46.dp)
            .systemGestureExclusion(),
    ) {
        val available: androidx.compose.ui.unit.Dp =
            if (maxHeight.value.isFinite() && maxHeight > 1.dp) {
                maxHeight - 12.dp
            } else {
                480.dp
            }
        val cell = (available / (entries.size + 1)).coerceAtMost(44.dp).coerceAtLeast(34.dp)
        val railHeight = cell * (entries.size + 1)
        val top = (maxHeight - railHeight) / 2

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(y = top)
                .width(44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val homeSelected = selectedCategory == null
            Box(
                modifier = Modifier
                    .size(width = 44.dp, height = cell)
                    .clickable(onClick = onHomeClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = RAIL_HOME,
                    color = palette.text.copy(alpha = if (homeSelected) 1f else 0.62f),
                    fontSize = 15.sp,
                )
            }
            entries.forEach { category ->
                val selected = category == selectedCategory
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = cell)
                        .clickable { onSelectCategory(category) },
                    contentAlignment = Alignment.Center,
                ) {
                    CategoryGlyphIcon(
                        category = category,
                        tint = palette.text.copy(alpha = if (selected) 1f else 0.62f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}
