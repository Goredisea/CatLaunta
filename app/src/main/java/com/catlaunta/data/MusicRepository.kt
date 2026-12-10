package com.catlaunta.data

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.catlaunta.model.MusicState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Active media session handling (Paso 6).
 *
 * Framework `MediaSessionManager.getActiveSessions(ourListener)` returns the
 * current `MediaController`s. We keep the first playing one (or the first) and
 * wrap its token with androidx.media `MediaControllerCompat`, because the
 * framework `TransportControls` has no shuffle/repeat API (verified against
 * SDK 35: neither exists there; the compat ones are in the 1.7.0 jar).
 * Shuffle/repeat are best-effort: if the player ignores them the state simply
 * stays at NONE and the UI dims those buttons.
 */
class MusicRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val sessionManager: MediaSessionManager? =
        appContext.getSystemService(MediaSessionManager::class.java)

    private val _state = MutableStateFlow(MusicState())
    val state: StateFlow<MusicState> = _state.asStateFlow()

    private var controller: MediaControllerCompat? = null

    private val callback = object : MediaControllerCompat.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadataCompat?) = updateFromController()
        override fun onPlaybackStateChanged(state: PlaybackStateCompat?) = updateFromController()
        override fun onShuffleModeChanged(shuffleMode: Int) = updateFromController()
        override fun onRepeatModeChanged(repeatMode: Int) = updateFromController()
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            selectController(controllers)
        }

    private var sessionsListenerRegistered = false

    init {
        refreshSessions()
    }

    fun close() {
        if (sessionsListenerRegistered) {
            runCatching {
                sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
            }
            sessionsListenerRegistered = false
        }
        controller?.unregisterCallback(callback)
        controller = null
    }

    fun refreshSessions() {
        ensureSessionsListenerRegistered()
        val controllers = runCatching {
            sessionManager?.getActiveSessions(listenerComponent())
        }.getOrNull().orEmpty()
        selectController(controllers)
    }

    /**
     * Registers the sessions-changed listener once access is available. Before
     * the user grants notification access this call may fail, so it is retried
     * on every refresh (e.g. after returning from the settings screen) and any
     * failure is swallowed: a missing listener only delays widget updates.
     */
    private fun ensureSessionsListenerRegistered() {
        if (sessionsListenerRegistered) return
        sessionsListenerRegistered = runCatching {
            sessionManager?.addOnActiveSessionsChangedListener(
                sessionsListener,
                listenerComponent(),
                handler,
            )
            true
        }.getOrDefault(false)
    }

    fun playPause() {
        val controls = controller?.transportControls ?: return
        if (_state.value.isPlaying) controls.pause() else controls.play()
    }

    fun skipToNext() = controller?.transportControls?.skipToNext()

    fun skipToPrevious() = controller?.transportControls?.skipToPrevious()

    fun toggleShuffle() {
        val controls = controller?.transportControls ?: return
        val nextMode = if (controller?.shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_NONE) {
            PlaybackStateCompat.SHUFFLE_MODE_ALL
        } else {
            PlaybackStateCompat.SHUFFLE_MODE_NONE
        }
        runCatching { controls.setShuffleMode(nextMode) }
        updateFromController()
    }

    fun cycleRepeat() {
        val controls = controller?.transportControls ?: return
        val nextMode = when (controller?.repeatMode) {
            PlaybackStateCompat.REPEAT_MODE_NONE -> PlaybackStateCompat.REPEAT_MODE_ALL
            PlaybackStateCompat.REPEAT_MODE_ALL -> PlaybackStateCompat.REPEAT_MODE_ONE
            else -> PlaybackStateCompat.REPEAT_MODE_NONE
        }
        runCatching { controls.setRepeatMode(nextMode) }
        updateFromController()
    }

    private fun selectController(frameworkControllers: List<MediaController?>?) {
        controller?.unregisterCallback(callback)
        controller = null

        val controllers = frameworkControllers.orEmpty().filterNotNull()
        val chosen = controllers.firstOrNull { candidate ->
            candidate.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers.firstOrNull()

        if (chosen == null) {
            _state.value = MusicState()
            return
        }

        val compat = runCatching {
            MediaControllerCompat(appContext, MediaSessionCompat.Token.fromToken(chosen.sessionToken))
        }.getOrNull()

        if (compat == null) {
            _state.value = MusicState()
            return
        }

        controller = compat
        compat.registerCallback(callback, handler)
        updateFromController()
    }

    private fun updateFromController() {
        val current = controller
        if (current == null) {
            _state.value = MusicState()
            return
        }
        val metadata = current.metadata
        _state.value = MusicState(
            isVisible = true,
            title = metadata?.getString(MediaMetadataCompat.METADATA_KEY_TITLE).orEmpty(),
            artist = metadata?.getString(MediaMetadataCompat.METADATA_KEY_ARTIST).orEmpty(),
            album = metadata?.getString(MediaMetadataCompat.METADATA_KEY_ALBUM).orEmpty(),
            isPlaying = current.playbackState?.state == PlaybackStateCompat.STATE_PLAYING,
            shuffleMode = runCatching { current.shuffleMode }.getOrDefault(0),
            repeatMode = runCatching { current.repeatMode }.getOrDefault(0),
        )
    }

    private fun listenerComponent(): ComponentName =
        ComponentName(appContext, MusicNotificationListenerService::class.java)
}
