package com.catlaunta.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationManagerCompat
import androidx.compose.ui.graphics.asImageBitmap
import com.catlaunta.model.MediaState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Framework playback-state ranks used only to rank sessions (pure, testable). */
data class SessionDescriptor(
    val index: Int,
    val stateRank: Int,
    val hasTitle: Boolean,
    val packageName: String = "",
)

object MediaSessionPicker {

    // STATE_PLAYING=3, STATE_BUFFERING=6, STATE_PAUSED=2 in the framework.
    const val RANK_IDLE = 0
    const val RANK_PAUSED = 1
    const val RANK_BUFFERING = 2
    const val RANK_PLAYING = 3

    fun rankOf(playbackState: Int): Int = when (playbackState) {
        PlaybackState.STATE_PLAYING -> RANK_PLAYING
        PlaybackState.STATE_BUFFERING -> RANK_BUFFERING
        PlaybackState.STATE_PAUSED -> RANK_PAUSED
        else -> RANK_IDLE
    }

    /**
     * Prefers a user-marked music app, then the playing session, then
     * buffering/paused, then any titled one.
     */
    fun pickBest(
        descriptors: List<SessionDescriptor>,
        preferredPackages: Set<String> = emptySet(),
    ): Int? =
        descriptors
            .filter { it.hasTitle }
            .sortedWith(
                compareByDescending<SessionDescriptor> { it.packageName in preferredPackages }
                    .thenByDescending { it.stateRank }
                    .thenBy { it.index },
            )
            .firstOrNull()
            ?.index
}

/**
 * Shuffle/repeat mode values follow the MediaSessionCompat protocol
 * (the framework `MediaController` exposes neither mode):
 * shuffle NONE=0/ALL=1/GROUP=2, repeat NONE=0/ONE=1/ALL=2/GROUP=3.
 */
object MediaModeCycle {

    const val SHUFFLE_NONE = 0
    const val SHUFFLE_ALL = 1
    const val SHUFFLE_GROUP = 2
    const val REPEAT_NONE = 0
    const val REPEAT_ONE = 1
    const val REPEAT_ALL = 2
    const val REPEAT_GROUP = 3

    data class Modes(val shuffle: Int, val repeat: Int)

    /**
     * Single-button cycle: Shuffle → Repeat all → Repeat one → Off.
     * Unsupported modes are skipped; returned modes keep the current values
     * for anything the session does not support.
     */
    fun next(
        currentShuffle: Int,
        currentRepeat: Int,
        canShuffle: Boolean,
        canRepeat: Boolean,
    ): Modes? {
        val shuffleOn = currentShuffle == SHUFFLE_ALL || currentShuffle == SHUFFLE_GROUP
        val repeatAll = currentRepeat == REPEAT_ALL || currentRepeat == REPEAT_GROUP
        val repeatOne = currentRepeat == REPEAT_ONE

        val sequence = mutableListOf<Modes>()
        if (canShuffle) sequence += Modes(SHUFFLE_ALL, REPEAT_NONE)
        if (canRepeat) {
            sequence += Modes(SHUFFLE_NONE, REPEAT_ALL)
            sequence += Modes(SHUFFLE_NONE, REPEAT_ONE)
        }
        sequence += Modes(SHUFFLE_NONE, REPEAT_NONE)
        if (sequence.isEmpty()) return null

        val current = when {
            repeatOne -> Modes(SHUFFLE_NONE, REPEAT_ONE)
            repeatAll && !shuffleOn -> Modes(SHUFFLE_NONE, REPEAT_ALL)
            shuffleOn && !repeatAll && !repeatOne -> Modes(SHUFFLE_ALL, REPEAT_NONE)
            else -> null
        }
        val index = sequence.indexOf(current)
        return if (index >= 0) sequence[(index + 1) % sequence.size] else sequence.first()
    }
}

/**
 * Mirrors the best `MediaSessionManager` session into a [StateFlow].
 *
 * Reading other apps' sessions requires our notification listener access, so
 * without it the flow simply stays empty and the player block stays hidden.
 * Shuffle/repeat go through the MediaSessionCompat protocol, which is how
 * players like Poweramp/Spotify expose those modes to controllers.
 */
class MediaRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val sessionManager: MediaSessionManager? =
        appContext.getSystemService(MediaSessionManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val listenerComponent =
        ComponentName(appContext, CatNotificationListener::class.java)

    private val _state = MutableStateFlow<MediaState?>(null)
    val state: StateFlow<MediaState?> = _state.asStateFlow()

    @Volatile
    private var preferredMusicPackages: Set<String> = emptySet()

    fun setPreferredMusicPackages(packages: Set<String>) {
        if (preferredMusicPackages == packages) return
        preferredMusicPackages = packages
        refresh()
    }

    private var controller: MediaController? = null
    private var started = false

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() {
            detach()
            refresh()
        }
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            runCatching { attachBest(controllers.orEmpty()) }
        }

    fun start() {
        if (started) return
        started = true
        runCatching {
            sessionManager?.addOnActiveSessionsChangedListener(
                sessionsListener,
                listenerComponent,
                handler,
            )
        }
        refresh()
    }

    fun close() {
        if (!started) return
        started = false
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        detach()
    }

    fun refresh() {
        attachBest(activeSessions())
    }

    fun isLockAccessibilityEnabled(): Boolean {
        if (CatLockAccessibilityService.isAvailable()) return true
        return runCatching {
            val enabled = android.provider.Settings.Secure.getString(
                appContext.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val component = ComponentName(appContext, CatLockAccessibilityService::class.java)
            enabled.split(':').any { it == component.flattenToString() }
        }.getOrDefault(false)
    }

    fun isNotificationAccessEnabled(): Boolean = runCatching {
        NotificationManagerCompat.getEnabledListenerPackages(appContext)
            .contains(appContext.packageName)
    }.getOrDefault(false)

    fun expandNotifications(): Boolean = SystemBarActions.expandNotifications(appContext)

    fun applyMikuWallpaper(): Boolean = SystemWallpaperActions.applyMikuWallpaper(appContext)

    fun lockScreen(): Boolean = SystemBarActions.lockScreen()

    fun togglePlayPause() {
        val current = controller ?: return
        runCatching {
            val transport = current.transportControls
            if (current.playbackState?.state == PlaybackState.STATE_PLAYING) {
                transport.pause()
            } else {
                transport.play()
            }
        }
    }

    fun skipToNext() {
        runCatching { controller?.transportControls?.skipToNext() }
    }

    fun skipToPrevious() {
        runCatching { controller?.transportControls?.skipToPrevious() }
    }

    fun cycleMode() {
        val current = controller ?: return
        val snapshot = _state.value ?: return
        val next = MediaModeCycle.next(
            currentShuffle = snapshot.shuffleMode,
            currentRepeat = snapshot.repeatMode,
            canShuffle = snapshot.canShuffle,
            canRepeat = snapshot.canRepeat,
        ) ?: return
        val compat = runCatching { compatController(current) }.getOrNull() ?: return
        if (snapshot.canShuffle) {
            runCatching { compat.transportControls.setShuffleMode(next.shuffle) }
        }
        if (snapshot.canRepeat) {
            runCatching { compat.transportControls.setRepeatMode(next.repeat) }
        }
        publish()
    }

    /** Opens the media app via its session activity, falling back to its launcher intent. */
    fun openPlayer() {
        val current = controller ?: return
        val opened = runCatching {
            current.sessionActivity?.send()
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                appContext.packageManager
                    .getLaunchIntentForPackage(current.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?.let { appContext.startActivity(it) }
            }
        }
    }

    private fun compatController(
        mediaController: MediaController,
    ): MediaControllerCompat = MediaControllerCompat(
        appContext,
        MediaSessionCompat.Token.fromToken(mediaController.sessionToken),
    )

    private fun activeSessions(): List<MediaController> = runCatching {
        sessionManager?.getActiveSessions(listenerComponent).orEmpty()
    }.getOrDefault(emptyList())

    private fun attachBest(controllers: List<MediaController>) {
        val descriptors = controllers.mapIndexedNotNull { index, session ->
            runCatching {
                SessionDescriptor(
                    index = index,
                    stateRank = MediaSessionPicker.rankOf(session.playbackState?.state ?: -1),
                    hasTitle = !session.titleText().isNullOrBlank(),
                packageName = runCatching { session.packageName }.getOrNull().orEmpty(),
                )
            }.getOrNull()
        }
        val bestIndex = MediaSessionPicker.pickBest(descriptors, preferredMusicPackages)
        val best = bestIndex?.let { controllers.getOrNull(it) }

        if (best == null) {
            detach()
            _state.value = null
            return
        }
        if (best.sessionToken == controller?.sessionToken) {
            publish()
            return
        }
        detach()
        controller = best
        runCatching { best.registerCallback(callback, handler) }
        publish()
    }

    private fun detach() {
        controller?.let { runCatching { it.unregisterCallback(callback) } }
        controller = null
    }

    private fun publish() {
        runCatching { publishInternal() }.onFailure { _state.value = null }
    }

    private fun publishInternal() {
        val current = controller
        if (current == null) {
            _state.value = null
            return
        }

        val compat = runCatching { compatController(current) }.getOrNull()
        val metadata = compat?.metadata
        val title = metadata.text(MediaMetadataCompat.METADATA_KEY_TITLE)
            ?: metadata.text(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE)
        if (title.isNullOrBlank()) {
            _state.value = null
            return
        }

        val artist = metadata.text(MediaMetadataCompat.METADATA_KEY_ARTIST)
            ?: metadata.text(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE)
        val album = metadata.text(MediaMetadataCompat.METADATA_KEY_ALBUM)
        val subtitle = listOfNotNull(artist, album)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(" - ")

        val playback = current.playbackState
        val actions = playback?.actions ?: 0L
        val compatActions = compat?.playbackState?.actions ?: 0L
        _state.value = MediaState(
            title = title.trim(),
            subtitle = subtitle,
            packageName = current.packageName.orEmpty(),
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            shuffleMode = runCatching { compat?.shuffleMode }
                .getOrNull() ?: MediaModeCycle.SHUFFLE_NONE,
            repeatMode = runCatching { compat?.repeatMode }
                .getOrNull() ?: MediaModeCycle.REPEAT_NONE,
            canShuffle = compatActions and PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE != 0L ||
                compatActions and PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE_ENABLED != 0L,
            canRepeat = compatActions and PlaybackStateCompat.ACTION_SET_REPEAT_MODE != 0L,
            canPlayPause = actions and (PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE) != 0L,
            canSkipNext = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
            canSkipPrevious = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
            sessionActivity = runCatching { current.sessionActivity }.getOrNull(),
            albumArt = runCatching {
                (metadata?.getBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART)
                    ?: metadata?.getBitmap(MediaMetadataCompat.METADATA_KEY_ART))
                    ?.asImageBitmap()
            }.getOrNull(),
        )
    }

    private fun MediaController.titleText(): String? {
        val metadata = metadata ?: return null
        return metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
    }

    private fun MediaMetadataCompat?.text(key: String): String? =
        this?.getString(key)?.takeIf { it.isNotBlank() }
}
