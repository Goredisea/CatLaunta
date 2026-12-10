package com.catlaunta.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.support.v4.media.session.PlaybackStateCompat
import com.catlaunta.R
import com.catlaunta.model.MusicState
import com.catlaunta.ui.theme.CatCream
import com.catlaunta.ui.theme.CatPixelFontFamily

/**
 * Poweramp-style music widget (Paso 6): transparent, no card, no background.
 * Hidden completely when there is no active media session.
 *
 * Shuffle/repeat buttons dim while their mode is NONE: if the player does not
 * support or report the mode, the button simply never lights up instead of
 * failing.
 */
@Composable
fun MusicWidget(
    state: MusicState,
    onPlayPause: () -> Unit,
    onSkipToPrevious: () -> Unit,
    onSkipToNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.isVisible) return

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = state.title.ifBlank { stringResource(R.string.music_unknown_title) },
            style = TextStyle(
                color = CatCream,
                fontFamily = CatPixelFontFamily,
                fontSize = 30.sp,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )

        val subtitle = listOf(state.artist, state.album)
            .filter { it.isNotBlank() }
            .joinToString(" - ")
            .ifBlank { stringResource(R.string.music_unknown) }
        BasicText(
            text = subtitle,
            style = TextStyle(
                color = CatCream,
                fontFamily = CatPixelFontFamily,
                fontSize = 22.sp,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MusicControlButton(
                iconRes = R.drawable.music_shuffle,
                descriptionRes = R.string.music_shuffle,
                active = state.shuffleMode != PlaybackStateCompat.SHUFFLE_MODE_NONE,
                onClick = onToggleShuffle,
            )
            MusicControlButton(
                iconRes = R.drawable.music_prev,
                descriptionRes = R.string.music_previous,
                active = true,
                onClick = onSkipToPrevious,
            )
            MusicControlButton(
                iconRes = if (state.isPlaying) R.drawable.music_pause else R.drawable.music_play,
                descriptionRes = if (state.isPlaying) R.string.music_pause else R.string.music_play,
                active = true,
                onClick = onPlayPause,
            )
            MusicControlButton(
                iconRes = R.drawable.music_next,
                descriptionRes = R.string.music_next,
                active = true,
                onClick = onSkipToNext,
            )
            MusicControlButton(
                iconRes = R.drawable.music_repeat,
                descriptionRes = R.string.music_repeat,
                active = state.repeatMode != PlaybackStateCompat.REPEAT_MODE_NONE,
                onClick = onCycleRepeat,
            )
        }
    }
}

@Composable
private fun MusicControlButton(
    @DrawableRes iconRes: Int,
    @StringRes descriptionRes: Int,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = stringResource(descriptionRes),
            modifier = Modifier
                .size(28.dp)
                .alpha(if (active) 1f else 0.4f),
        )
    }
}
