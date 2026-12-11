package com.catlaunta.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catlaunta.R
import com.catlaunta.data.MediaModeCycle
import com.catlaunta.model.MediaState
import com.catlaunta.ui.theme.LocalLauncherShadow
import com.catlaunta.ui.theme.LocalLauncherFonts
import com.catlaunta.ui.theme.LocalLauncherPalette

private enum class PixelGlyph { SHUFFLE, REPEAT, REPEAT_ONE, PREVIOUS, PLAY, PAUSE, NEXT, QUEUE }

/**
 * The card-less now-playing block from the reference: scrolling title/artist
 * over five pixel controls. Renders nothing when there is no session.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaPlayerBlock(
    state: MediaState,
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleMode: () -> Unit,
    onOpenPlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLauncherPalette.current
    val fonts = LocalLauncherFonts.current

    val modeGlyph = when {
        state.shuffleMode == MediaModeCycle.SHUFFLE_ALL -> PixelGlyph.SHUFFLE
        state.repeatMode == MediaModeCycle.REPEAT_ONE || state.repeatMode == 3 -> PixelGlyph.REPEAT_ONE
        state.repeatMode == MediaModeCycle.REPEAT_ALL -> PixelGlyph.REPEAT
        else -> PixelGlyph.SHUFFLE
    }
    val modeActive = state.shuffleMode == MediaModeCycle.SHUFFLE_ALL ||
        state.repeatMode == MediaModeCycle.REPEAT_ALL ||
        state.repeatMode == MediaModeCycle.REPEAT_ONE ||
        state.repeatMode == 3
    val modeDescription = when {
        state.shuffleMode == MediaModeCycle.SHUFFLE_ALL -> stringResource(R.string.media_shuffle)
        state.repeatMode == MediaModeCycle.REPEAT_ONE || state.repeatMode == 3 ->
            stringResource(R.string.media_repeat_one)
        state.repeatMode == MediaModeCycle.REPEAT_ALL -> stringResource(R.string.media_repeat)
        else -> stringResource(R.string.media_mode)
    }

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .background(palette.glass)
                    .clickable { onOpenPlayer() },
                contentAlignment = Alignment.Center,
            ) {
                if (state.albumArt != null) {
                    Image(
                        bitmap = state.albumArt,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CategoryGlyphIcon(
                        category = com.catlaunta.model.AppCategory.AUDIO,
                        tint = palette.text,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.title,
                    color = Color(0xFFDCE5C8),
                    fontFamily = fonts.body,
                    fontSize = 15.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    style = TextStyle(shadow = LocalLauncherShadow.current),
                    modifier = Modifier.basicMarquee(),
                )
                if (state.subtitle.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = state.subtitle,
                        color = palette.text.copy(alpha = 0.75f),
                        fontFamily = fonts.body,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        style = TextStyle(shadow = LocalLauncherShadow.current),
                        modifier = Modifier.basicMarquee(),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PixelControl(
                glyph = modeGlyph,
                contentDescription = modeDescription,
                color = palette.text.copy(alpha = if (modeActive) 1f else 0.5f),
                enabled = state.canShuffle || state.canRepeat,
                onClick = onCycleMode,
            )
            PixelControl(
                glyph = PixelGlyph.PREVIOUS,
                contentDescription = stringResource(R.string.media_previous),
                color = palette.text,
                enabled = state.canSkipPrevious,
                onClick = onSkipPrevious,
            )
            PixelControl(
                glyph = if (state.isPlaying) PixelGlyph.PAUSE else PixelGlyph.PLAY,
                contentDescription = stringResource(
                    if (state.isPlaying) R.string.media_pause else R.string.media_play,
                ),
                color = palette.text,
                enabled = state.canPlayPause,
                onClick = onPlayPause,
            )
            PixelControl(
                glyph = PixelGlyph.NEXT,
                contentDescription = stringResource(R.string.media_next),
                color = palette.text,
                enabled = state.canSkipNext,
                onClick = onSkipNext,
            )
            PixelControl(
                glyph = PixelGlyph.QUEUE,
                contentDescription = stringResource(R.string.media_open_player),
                color = palette.text,
                enabled = true,
                onClick = onOpenPlayer,
            )
        }
    }
}

@Composable
private fun PixelControl(
    glyph: PixelGlyph,
    contentDescription: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val tint = color.copy(alpha = color.alpha * if (enabled) 1f else 0.35f)
    Box(
        modifier = Modifier
            .size(36.dp)
            .semantics { this.contentDescription = contentDescription }
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(18.dp)) {
            drawPixelGlyph(glyph, tint)
        }
    }
}

/** Draws one glyph on a 16x12 pixel grid, centered in the canvas. */
private fun DrawScope.drawPixelGlyph(glyph: PixelGlyph, color: Color) {
    val unit = minOf(size.width / 16f, size.height / 12f)
    val originX = (size.width - unit * 16f) / 2f
    val originY = (size.height - unit * 12f) / 2f

    fun px(x: Int, y: Int, w: Int = 1, h: Int = 1) {
        drawRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(originX + x * unit, originY + y * unit),
            size = androidx.compose.ui.geometry.Size(unit * w, unit * h),
        )
    }

    val triangleWidths = intArrayOf(1, 2, 3, 5, 7, 9, 11, 9, 7, 5, 3, 1)

    when (glyph) {
        PixelGlyph.PLAY -> {
            triangleWidths.forEachIndexed { y, width -> px(2, y, width, 1) }
        }
        PixelGlyph.PAUSE -> {
            px(3, 0, 3, 12)
            px(10, 0, 3, 12)
        }
        PixelGlyph.PREVIOUS -> {
            px(1, 0, 2, 12)
            triangleWidths.forEachIndexed { y, width -> px(14 - width, y, width, 1) }
        }
        PixelGlyph.NEXT -> {
            triangleWidths.forEachIndexed { y, width -> px(2, y, width, 1) }
            px(13, 0, 2, 12)
        }
        PixelGlyph.QUEUE -> {
            px(1, 1, 14, 1)
            px(1, 10, 14, 1)
            px(1, 1, 1, 10)
            px(14, 1, 1, 10)
            px(4, 4, 8, 1)
            px(4, 7, 8, 1)
        }
        PixelGlyph.SHUFFLE -> {
            val rows = listOf(
                "##............##",
                ".##..........##.",
                "..##........##..",
                "...##......##...",
                "....##....##....",
                ".....##..##.....",
                "......####......",
                ".....##..##.....",
                "....##....##....",
                "...##......##...",
                "..##........##..",
                ".##..........##.",
            )
            rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, cell -> if (cell == '#') px(x, y) }
            }
            // Arrowheads at the right-hand ends of both crossing paths.
            px(14, 1); px(15, 2)
            px(14, 10); px(15, 9)
        }
        PixelGlyph.REPEAT, PixelGlyph.REPEAT_ONE -> {
            // Rectangular cycle: top shaft with right arrowhead, diagonal
            // return, bottom shaft with left arrowhead, left connector.
            px(2, 2, 10, 1)
            px(13, 0); px(12, 1, 2, 1); px(12, 2, 3, 1); px(12, 3, 2, 1); px(13, 4)
            px(11, 4); px(10, 5); px(9, 6); px(8, 7)
            px(4, 9, 10, 1)
            px(2, 7); px(2, 8, 2, 1); px(1, 9, 3, 1); px(2, 10, 2, 1); px(2, 11)
            px(2, 3, 1, 4)
            px(3, 7); px(3, 8)
            if (glyph == PixelGlyph.REPEAT_ONE) {
                px(6, 4)
                px(7, 5, 1, 4)
                px(6, 8, 3, 1)
            }
        }
    }
}
