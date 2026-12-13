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
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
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

/** Final rail point past the last letter: gear → end-of-list section. */
const val RAIL_END = "end"

// Measured Niagara geometry (reference device 411x900 dp). See brief §3.
private const val RAIL_CELL_DP = 19.5f
private const val GLYPH_EXTRA_LEFT_SHIFT_DP = 10f
private const val GLYPH_CENTER_FROM_STRIP_END_DP = 25f
private const val WAVE_FINGER_TO_APEX_DP = 86f
private const val WAVE_APEX_TO_BUBBLE_DP = 38f
private const val WAVE_RADIUS_DP = 80f
private const val BUBBLE_MIN_CENTER_X_DP = 32f
private const val BUBBLE_SIZE_DP = 46f
private val RailBubbleColor = Color(0xFF0A508F)

/** Slot under the finger. Slot i covers [top + i*cell, top + (i+1)*cell). */
internal fun railSlotAt(y: Float, top: Float, cell: Float, count: Int): Int {
    if (count <= 1 || cell <= 0f) return 0
    return Math.floor(((y - top) / cell).toDouble()).toInt().coerceIn(0, count - 1)
}

/**
 * Index drag: past the first/last slot the whole column follows the finger
 * and stays displaced until release. Returns the new shift.
 */
internal fun railShiftAt(y: Float, top: Float, cell: Float, count: Int, previous: Float): Float {
    val first = top + previous
    val last = first + count * cell
    return when {
        y < first -> previous + (y - first)
        y > last -> previous + (y - last)
        else -> previous
    }
}

/** Curve amplitude (px): how far the apex shifts left from the rest X. */
internal fun railBendAmplitude(fingerX: Float, restX: Float, apexOffset: Float, apexMinX: Float): Float =
    (restX - maxOf(fingerX - apexOffset, apexMinX)).coerceAtLeast(0f)

/** Leftward shift of a glyph at vertical [distanceY] from the finger. */
internal fun railWavePull(distanceY: Float, amplitude: Float, radius: Float): Float {
    if (amplitude < 0.5f) return 0f
    val sigma2 = radius * amplitude
    return amplitude * exp(-(distanceY * distanceY) / (2f * sigma2))
}

/**
 * Dual side rail. WAVE is the Niagara-style alphabet scrubber adapted from
 * the backup-v3 Grace implementation (full-height touch strip, drift,
 * gaussian wave pull, blue bubble); CATEGORIES shows the six category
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
    var amp by mutableFloatStateOf(0f)
    var selectedIndex by mutableIntStateOf(0)
    var drift by mutableFloatStateOf(0f)
    var frozenHeight = 0f
    var stripLeftPx = 0f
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
    val currentOnScrubProgress by rememberUpdatedState(onScrubProgress)
    val currentOnScrubbingChanged by rememberUpdatedState(onScrubbingChanged)
    val currentOnScrubFinished by rememberUpdatedState(onScrubFinished)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scrub = remember { ScrubState() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(48.dp)
            .onGloballyPositioned { scrub.stripLeftPx = it.positionInWindow().x },
    ) {
        val railSpan = if (maxHeight.value.isFinite() && maxHeight > 1.dp) maxHeight else 480.dp
        val touchHeightPx = with(density) { railSpan.toPx() }
        val cell = minOf(RAIL_CELL_DP.dp, railSpan / entries.size)
        val cellPx = with(density) { cell.toPx() }
        val stripWidthPx = with(density) { 48.dp.toPx() }
        val restXPx = stripWidthPx - with(density) { GLYPH_CENTER_FROM_STRIP_END_DP.dp.toPx() }
        val apexOffsetPx = with(density) { WAVE_FINGER_TO_APEX_DP.dp.toPx() }
        val apexToBubblePx = with(density) { WAVE_APEX_TO_BUBBLE_DP.dp.toPx() }
        val apexMinWindowPx = with(density) { (BUBBLE_MIN_CENTER_X_DP + WAVE_APEX_TO_BUBBLE_DP).dp.toPx() }
        val waveRadiusPx = with(density) { WAVE_RADIUS_DP.dp.toPx() }
        val bubbleHalfPx = with(density) { (BUBBLE_SIZE_DP / 2f).dp.toPx() }

        val pullAnim = remember { Animatable(0f) }
        // Settle offset between the frozen gesture height and the live rail
        // height: on release the column glides by this delta instead of
        // jumping when layoutHeight() switches frozen -> live.
        val settle = remember { Animatable(0f) }
        LaunchedEffect(scrub.active) {
            if (scrub.active) {
                pullAnim.animateTo(1f, spring(dampingRatio = 0.86f, stiffness = 700f))
            } else {
                pullAnim.animateTo(0f, tween(durationMillis = 120))
                if (scrub.frozenHeight > 0f) launch {
                    settle.snapTo(scrub.frozenHeight - touchHeightPx)
                    settle.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 500f))
                }
            }
        }
        val drift by animateFloatAsState(
            targetValue = if (scrub.active) scrub.drift else 0f,
            animationSpec = if (scrub.active) snap() else spring(dampingRatio = 0.8f, stiffness = 500f),
            label = "alphabetDrift",
        )

        // Rail height FREEZES on touch: opening the drawer with the first
        // letter shrinks the rail (FAB separation), and anchoring the column
        // to the live height would jump it under the finger.
        val layoutHeight: () -> Float = { if (scrub.active) scrub.frozenHeight else touchHeightPx }
        val restTop: () -> Float = { layoutHeight() - entries.size * cellPx + settle.value }

        // Glyphs. All finger state is read in graphicsLayer (draw phase):
        // dragging never recomposes WaveRail.
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-GLYPH_EXTRA_LEFT_SHIFT_DP).dp)
                .width(30.dp)
                .graphicsLayer { translationY = restTop() + drift },
        ) {
            entries.forEachIndexed { index, entry ->
                // Highlight only at rest; while dragging all letters are equal (Niagara).
                val highlighted = !scrub.active && entry == (selectedLetter ?: RAIL_HOME)
                Box(
                    modifier = Modifier
                        .size(width = 30.dp, height = cell)
                        .graphicsLayer {
                            val centerY = restTop() + drift + (index + 0.5f) * cellPx
                            translationX = -railWavePull(
                                distanceY = centerY - scrub.fingerY,
                                amplitude = scrub.amp * pullAnim.value,
                                radius = waveRadiusPx,
                            )
                            val scale = if (highlighted) 1.25f else 1f
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when (entry) {
                        RAIL_END -> GearGlyphIcon(tint = palette.text, modifier = Modifier.size(14.dp))
                        RAIL_HOME -> StarOutlineGlyph(tint = palette.text, modifier = Modifier.size(14.dp))
                        else -> Text(
                            text = entry,
                            color = palette.text,
                            fontFamily = fonts.body,
                            fontSize = 13.sp,
                            lineHeight = 14.sp,
                            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                            style = TextStyle(shadow = LocalLauncherShadow.current),
                        )
                    }
                }
            }
        }

        // Bubble: center = apex - 33 dp, Y = finger Y. Fades with the wave pull.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(BUBBLE_SIZE_DP.dp)
                .graphicsLayer {
                    val p = pullAnim.value.coerceIn(0f, 1f)
                    val centerX = restXPx - scrub.amp * p - apexToBubblePx * p
                    translationX = centerX - (stripWidthPx - bubbleHalfPx)
                    translationY = scrub.fingerY - bubbleHalfPx
                    alpha = p
                    val s = 0.85f + p * 0.15f
                    scaleX = s
                    scaleY = s
                }
                .background(RailBubbleColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val key = entries[scrub.selectedIndex.coerceIn(0, entries.lastIndex)]
            when (key) {
                RAIL_END -> GearGlyphIcon(tint = Color.White, modifier = Modifier.size(25.dp))
                RAIL_HOME -> StarOutlineGlyph(tint = Color.White, modifier = Modifier.size(25.dp))
                else -> Text(
                    text = key,
                    color = Color.White,
                    fontFamily = fonts.body,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                )
            }
        }

        // Live values for the gesture. The pointerInput key must stay Unit:
        // changing it mid-gesture (rail shrinks when the drawer opens) would
        // cancel the drag.
        val currentEntries by rememberUpdatedState(entries)
        val currentCellPx by rememberUpdatedState(cellPx)
        val currentTouchHeightPx by rememberUpdatedState(touchHeightPx)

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
                        scrub.frozenHeight = currentTouchHeightPx
                        scrub.drift = drift
                        scrub.active = true
                        try {
                            var change = down
                            while (true) {
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val n = currentEntries.size
                                val cellNow = currentCellPx
                                val h = scrub.frozenHeight
                                val top = h - n * cellNow
                                val y = change.position.y.coerceIn(0f, h)

                                scrub.drift = railShiftAt(y, top, cellNow, n, scrub.drift)
                                scrub.fingerY = y
                                currentOnScrubProgress(if (h > 0f) (y / h).coerceIn(0f, 1f) else 0f)
                                scrub.amp = railBendAmplitude(
                                    fingerX = change.position.x,
                                    restX = restXPx,
                                    apexOffset = apexOffsetPx,
                                    apexMinX = apexMinWindowPx - scrub.stripLeftPx,
                                )
                                val index = railSlotAt(y, top + scrub.drift, cellNow, n)
                                if (index != lastIndex) {
                                    lastIndex = index
                                    scrub.selectedIndex = index
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelect(currentEntries[index])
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
