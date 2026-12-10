package com.catlaunta.model

/**
 * UI state for the music widget (Paso 6).
 *
 * [shuffleMode] / [repeatMode] use the androidx.media values
 * (`PlaybackStateCompat.SHUFFLE_MODE_*` / `REPEAT_MODE_*`); 0 means NONE.
 * When the player does not support or report a mode it stays at NONE and the
 * UI simply dims those buttons instead of failing.
 */
data class MusicState(
    val isVisible: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val isPlaying: Boolean = false,
    val shuffleMode: Int = 0,
    val repeatMode: Int = 0,
)
