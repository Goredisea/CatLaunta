package com.catlaunta.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import kotlin.math.exp

/** Top entry that scrolls back to favorites (home). */
const val RAIL_HOME = "★"

/** Final rail point past the last letter: gear → end-of-list section. */
const val RAIL_END = "end"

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
    includeEnd: Boolean = false,
    onScrubProgress: (Float) -> Unit = {},
) {
    when (mode) {
        SideRailMode.WAVE -> WaveRail(
            letters = letters,
            selectedLetter = selectedLetter,
            onSelect = onSelectLetter,
            modifier = modifier,
            onScrubbingChanged = onScrubbingChanged,
            onScrubFinished = onScrubFinished,
            includeEnd = includeEnd,
            onScrubProgress = onScrubProgress,
        )
        SideRailMode.CATEGORIES -> CategoryRail(
            selectedCategory = selectedCategory,
            onSelectCategory = onSelectCategory,
            onHomeClick = { onSelectLetter(RAIL_HOME) },
            modifier = modifier,
        )
    }
}

/**
 * Scrub tracking state (Grace AlphabetRail model): pointer coordinates are
 * written here by the gesture handler and read back inside graphicsLayer
 * lambdas (draw phase), so fast finger movement never recomposes the rail.
 */
@Stable
private class ScrubState {
    var active by mutableStateOf(false)
    var fingerY by mutableFloatStateOf(0f)
    var inwardDistance by mutableFloatStateOf(0f)
    var selectedIndex by mutableIntStateOf(0)
    var drift by mutableFloatStateOf(0f)
}

@Composable
private fun WaveRail(
    letters: List<String>,
    selectedLetter: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    onScrubbingChanged: (Boolean) -> Unit = {},
    onScrubFinished: () -> Unit = {},
    includeEnd: Boolean = false,
    onScrubProgress: (Float) -> Unit = {},
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val entries = remember(letters, includeEnd) {
        buildList {
            addAll(listOf(RAIL_HOME, "#") + letters.filter { it != "#" }.distinct().sorted())
            if (includeEnd) add(RAIL_END)
        }
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnScrubbingChanged by rememberUpdatedState(onScrubbingChanged)
    val currentOnScrubFinished by rememberUpdatedState(onScrubFinished)
    val currentOnScrubProgress by rememberUpdatedState(onScrubProgress)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(48.dp),
    ) {
        // Grace mapping: glyphs span the FULL touch height, so the index
        // proportional to finger Y, the glyph centers and the bubble clamp
        // all share one coordinate system — the bubble sits exactly on its
        // letter at every height (no offset mismatch at the extremes).
        val railSpan = if (maxHeight.value.isFinite() && maxHeight > 1.dp) {
            maxHeight
        } else {
            480.dp
        }
        val touchHeightPx = with(density) { railSpan.toPx() }
        val cell = railSpan / entries.size
        val railHeight = railSpan
        val top = 0.dp

        val scrub = remember { ScrubState() }

        // Horizontal pull: springy while scrubbing, but on release it must
        // settle straight back to exactly 0 with a plain 120 ms tween — no
        // spring overshoot/rebound, no residual offset when idle.
        val pullAnim = remember { Animatable(0f) }
        LaunchedEffect(scrub.active) {
            if (scrub.active) {
                pullAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 700f),
                )
            } else {
                pullAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 120),
                )
            }
        }
        // Vertical drift (floating joystick): follows the finger instantly
        // while scrubbing (snap), springs back to 0 on release.
        val drift by animateFloatAsState(
            targetValue = if (scrub.active) scrub.drift else 0f,
            animationSpec = if (scrub.active) snap() else spring(dampingRatio = 0.8f, stiffness = 500f),
            label = "alphabetDrift",
        )

        val cellPx = with(density) { cell.toPx() }
        val railHeightPx = with(density) { railHeight.toPx() }
        val topPx = with(density) { top.toPx() }
        // Free elastic wave (Grace/Niagara): base pull 50.dp plus extra pull
        // proportional to how far the finger drags in from the edge (x0.35,
        // capped at another 50.dp), gaussian radius 82.dp. Letters stretch
        // left following the finger without ever losing tracking.
        val waveRadiusPx = with(density) { 82.dp.toPx() }
        val basePullPx = with(density) { 50.dp.toPx() }
        val stripWidthPx = with(density) { 48.dp.toPx() }
        val extraCapPx = basePullPx

        // Glyphs (visuals only; the touch strip below stays fixed). Finger
        // position is read inside graphicsLayer (draw phase), so scrubbing
        // never recomposes the rail — only selection changes do.
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = top)
                .width(30.dp)
                .graphicsLayer { translationY = drift },
        ) {
            entries.forEachIndexed { index, entry ->
                val highlighted = if (scrub.active) {
                    scrub.selectedIndex == index
                } else {
                    entry == (selectedLetter ?: RAIL_HOME)
                }
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = cell)
                        .graphicsLayer {
                            val distance = topPx + (index + 0.5f) * cellPx - scrub.fingerY
                            val gaussian = exp(-(distance * distance) / (2f * waveRadiusPx * waveRadiusPx))
                            val extraPull = (scrub.inwardDistance * 0.35f).coerceIn(0f, extraCapPx)
                            translationX = if (pullAnim.value == 0f) 0f else
                                -(basePullPx + extraPull) * gaussian * pullAnim.value
                            val scale = if (highlighted) 1.25f else 1f
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (entry == RAIL_END) {
                        GearGlyphIcon(
                            tint = palette.text.copy(
                                alpha = when {
                                    highlighted -> 1f
                                    scrub.active -> 0.85f
                                    else -> 0.72f
                                },
                            ),
                            modifier = Modifier.size(15.dp),
                        )
                    } else if (entry == RAIL_HOME) {
                        StarOutlineGlyph(
                            tint = palette.text.copy(
                                alpha = when {
                                    highlighted -> 1f
                                    scrub.active -> 0.85f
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
                                scrub.active -> 0.85f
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

        // Bubble always composed (Grace model): alpha/scale ride the wave
        // pull, Y is the finger's clamped position read in the draw phase —
        // 1:1 tracking with zero lag, fading out with the pull on release.
        run {
            val bubbleHalfPx = with(density) { 22.dp.toPx() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-38).dp)
                    .size(44.dp)
                    .graphicsLayer {
                        val extraPull = (scrub.inwardDistance * 0.35f).coerceIn(0f, extraCapPx)
                        translationX = -(basePullPx + extraPull) * pullAnim.value
                        val centerY = scrub.fingerY.coerceIn(cellPx / 2f, railHeightPx - cellPx / 2f)
                        translationY = topPx + drift + centerY - bubbleHalfPx
                        alpha = pullAnim.value.coerceIn(0f, 1f)
                        val scale = 0.85f + pullAnim.value.coerceIn(0f, 1f) * 0.15f
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(
                        if (entries[scrub.selectedIndex] == RAIL_HOME) {
                            androidx.compose.ui.graphics.Color(0xFFA89CE6)
                        } else {
                            palette.pinkAccent
                        },
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (entries[scrub.selectedIndex] == RAIL_END) {
                    GearGlyphIcon(
                        tint = androidx.compose.ui.graphics.Color(0xFF1A1B26),
                        modifier = Modifier.size(22.dp),
                    )
                } else if (entries[scrub.selectedIndex] == RAIL_HOME) {
                    StarOutlineGlyph(
                        tint = androidx.compose.ui.graphics.Color(0xFF1A1B26),
                        modifier = Modifier.size(22.dp),
                    )
                } else Text(
                    text = entries[scrub.selectedIndex],
                    color = androidx.compose.ui.graphics.Color.White,
                    fontFamily = fonts.body,
                    fontSize = if (entries[scrub.selectedIndex] == RAIL_HOME) 16.sp else 15.sp,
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
                        var scrubbingNotified = false
                        scrub.drift = drift
                        scrub.active = true
                        try {
                            var change = down
                            while (true) {
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                // 1:1 tracking: drift follows the finger
                                // instantly (snap in the drift animation),
                                // index/bubble read the drift-corrected Y
                                // directly, wherever the finger wanders
                                // horizontally once the scrub has started.
                                val rawY = change.position.y
                                val touchHeight = currentTouchHeightPx
                                scrub.drift = alphabetDriftAt(rawY, touchHeight, scrub.drift, enabled = true)
                                scrub.fingerY = (rawY - scrub.drift).coerceIn(0f, touchHeight)
                                currentOnScrubProgress(
                                    if (touchHeight > 0f) (scrub.fingerY / touchHeight).coerceIn(0f, 1f) else 0f,
                                )
                                scrub.inwardDistance = (stripWidthPx - change.position.x).coerceAtLeast(0f)
                                val index = alphabetIndexAt(scrub.fingerY, touchHeight, currentEntries.size)
                                if (index != lastIndex) {
                                    lastIndex = index
                                    scrub.selectedIndex = index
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
                            // The horizontal pull settles back to 0 via the
                            // LaunchedEffect(scrub.active) tween above. scrub.inwardDistance is
                            // intentionally kept: resetting it here would snap
                            // the extra pull mid-settle; the next touch
                            // overwrites it and it is inert while pull is 0.
                            scrub.active = false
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
