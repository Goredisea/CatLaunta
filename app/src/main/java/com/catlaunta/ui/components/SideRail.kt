package com.catlaunta.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.ui.theme.LocalLauncherShadow
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.model.AppCategory
import com.catlaunta.model.SideRailMode
import com.catlaunta.ui.theme.LocalLauncherPalette
import kotlin.math.exp

/** Top entry that scrolls back to the favorites. */
const val RAIL_HOME = "★"

/**
 * Niagara's wave alphabet. Letters sit on the right edge; while a finger is on
 * them they bend inward around the touch point and a round preview shows the
 * active section. The strip is wide enough to grab without hiding app labels.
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
    onScrubFinished: () -> Unit = {},
) {
    when (mode) {
        SideRailMode.WAVE -> WaveRail(
            letters = letters,
            selectedLetter = selectedLetter,
            onSelect = onSelectLetter,
            modifier = modifier,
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
    onScrubFinished: () -> Unit = {},
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current
    val entries = remember(letters) {
        listOf(RAIL_HOME) + letters.distinct().sortedWith(compareBy({ it == "#" }, { it }))
    }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnScrubFinished by rememberUpdatedState(onScrubFinished)
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(46.dp),
    ) {
        val available: Dp = if (maxHeight.value.isFinite() && maxHeight > 1.dp) {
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

        val wave by animateFloatAsState(
            targetValue = if (active) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 750f),
            label = "waveAlphabet",
        )

        val cellPx = with(density) { cell.toPx() }
        val railHeightPx = with(density) { railHeight.toPx() }
        val pullPx = with(density) { 30.dp.toPx() }
        val waveRadiusPx = with(density) { 64.dp.toPx() }

        fun indexAt(y: Float): Int {
            if (entries.size <= 1) return 0
            return ((y.coerceIn(0f, railHeightPx - 0.01f) / cellPx).toInt())
                .coerceIn(0, entries.lastIndex)
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(y = top)
                .width(30.dp),
        ) {
            entries.forEachIndexed { index, entry ->
                val highlighted = if (active) {
                    activeIndex == index
                } else {
                    entry == (selectedLetter ?: RAIL_HOME)
                }
                val distance = (index + 0.5f) * cellPx - fingerY
                val gaussian = if (active) {
                    exp(-(distance * distance) / (2f * waveRadiusPx * waveRadiusPx))
                } else {
                    0f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cell)
                        .graphicsLayer {
                            translationX = -pullPx * gaussian * wave
                            val scale = if (highlighted) 1.16f else 1f
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = entry,
                        color = palette.text.copy(
                            alpha = when {
                                highlighted -> 1f
                                active -> 0.5f
                                else -> 0.62f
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

        if (active) {
            val bubbleY = top + cell * activeIndex + cell / 2 - 19.dp
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = (-38).dp, y = bubbleY)
                    .size(38.dp)
                    .graphicsLayer {
                        alpha = wave
                        val scale = 0.86f + 0.14f * wave
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(palette.sheet.copy(alpha = 0.94f), CircleShape)
                    .border(1.dp, palette.sheetBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = entries[activeIndex],
                    color = palette.text,
                    fontFamily = fonts.body,
                    fontSize = if (entries[activeIndex] == RAIL_HOME) 16.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(y = top)
                .width(44.dp)
                .height(railHeight)
                .systemGestureExclusion()
                .pointerInput(entries, cellPx, railHeightPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastIndex = -1
                        active = true

                        fun selectAt(y: Float) {
                            fingerY = y.coerceIn(0f, railHeightPx)
                            val index = indexAt(fingerY)
                            if (index != lastIndex) {
                                lastIndex = index
                                activeIndex = index
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnSelect(entries[index])
                            }
                        }

                        selectAt(down.position.y)
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            selectAt(change.position.y)
                            change.consume()
                        }

                        active = false
                        currentOnScrubFinished()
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
