package com.catlaunta.model

import android.app.PendingIntent
import androidx.compose.ui.graphics.ImageBitmap

/**
 * Immutable snapshot of the media session shown in the home player block.
 * Playback modes reuse the MediaSessionCompat values (see MediaModeCycle):
 * shuffle NONE=0/ALL=1/GROUP=2, repeat NONE=0/ONE=1/ALL=2/GROUP=3.
 */
data class MediaState(
    val title: String,
    val subtitle: String,
    val packageName: String,
    val isPlaying: Boolean,
    val shuffleMode: Int,
    val repeatMode: Int,
    val canShuffle: Boolean,
    val canRepeat: Boolean,
    val canPlayPause: Boolean,
    val canSkipNext: Boolean,
    val canSkipPrevious: Boolean,
    val sessionActivity: PendingIntent?,
    val albumArt: ImageBitmap? = null,
)
