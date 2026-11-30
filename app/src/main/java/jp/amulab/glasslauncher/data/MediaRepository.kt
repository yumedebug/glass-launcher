package jp.amulab.glasslauncher.data

import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import jp.amulab.glasslauncher.model.MediaData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Reads the active media session using the public MediaSessionManager API.
 *
 * Android only allows the active session list to be read by notification listeners or apps
 * holding the privileged MEDIA_CONTENT_CONTROL permission. Glass Launcher deliberately does
 * not implement a NotificationListenerService. On devices where the default launcher is
 * allow-listed, metadata is shown; elsewhere the widget still exposes transport controls and
 * degrades gracefully.
 */
class MediaRepository(private val context: Context) {
    private val _state = MutableStateFlow(MediaData())
    val state: StateFlow<MediaData> = _state.asStateFlow()

    private val handler = Handler(Looper.getMainLooper())
    private var controller: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() {
            releaseController()
            _state.value = MediaData(hasAccess = true)
        }
    }

    fun refresh() {
        val manager = context.getSystemService(MediaSessionManager::class.java)
        if (manager == null) {
            _state.value = MediaData(hasAccess = false)
            return
        }
        try {
            val sessions = manager.getActiveSessions(null)
            val next = sessions.lastOrNull()
            if (next == null) {
                releaseController()
                _state.value = MediaData(hasAccess = true)
                return
            }
            if (controller?.sessionToken != next.sessionToken) {
                releaseController()
                controller = next
                next.registerCallback(callback, handler)
            }
            publish()
        } catch (_: SecurityException) {
            releaseController()
            _state.value = MediaData(hasAccess = false)
        } catch (_: Throwable) {
            releaseController()
            _state.value = MediaData(hasAccess = false)
        }
    }

    private fun publish() {
        val current = controller
        if (current == null) {
            _state.value = MediaData(hasAccess = true)
            return
        }
        val metadata = runCatching { current.metadata }.getOrNull()
        val playback = runCatching { current.playbackState }.getOrNull()
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val artwork = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        _state.value = MediaData(
            hasSession = title.isNotBlank() || playback != null,
            hasAccess = true,
            title = title,
            artist = artist,
            artwork = artwork,
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            packageName = current.packageName
        )
    }

    fun togglePlayPause() {
        val current = controller
        val playing = _state.value.isPlaying
        val handled = runCatching {
            if (current != null && current.playbackState != null) {
                if (playing) current.transportControls.pause() else current.transportControls.play()
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!handled) {
            runCatching {
                val audioManager = context.getSystemService(AudioManager::class.java)
                audioManager?.dispatchMediaKeyEvent(
                    KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                )
                audioManager?.dispatchMediaKeyEvent(
                    KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                )
            }
        }
        handler.postDelayed({ refresh() }, 350)
    }

    private fun releaseController() {
        runCatching {
            controller?.unregisterCallback(callback)
        }
        controller = null
    }

    fun release() {
        releaseController()
    }
}
