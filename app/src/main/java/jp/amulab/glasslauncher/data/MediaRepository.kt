package jp.amulab.glasslauncher.data

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import jp.amulab.glasslauncher.NotifyService

data class MediaState(
    val hasSession: Boolean = false,
    /** 通知アクセス未許可でセッションを読めない状態 */
    val permissionDenied: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val art: Bitmap? = null,
    val isPlaying: Boolean = false,
    val packageName: String = "",
)

/** 再生中メディアの取得と操作。通知アクセス許可が必要。 */
object MediaRepository {

    private fun controller(context: Context): MediaController? {
        val manager = context.getSystemService(MediaSessionManager::class.java) ?: return null
        val component = ComponentName(context, NotifyService::class.java)
        val sessions = try {
            manager.getActiveSessions(component)
        } catch (e: SecurityException) {
            throw e
        }
        // 再生中のものを優先し、なければ先頭
        return sessions.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: sessions.firstOrNull()
    }

    fun current(context: Context): MediaState {
        val controller = try {
            controller(context)
        } catch (e: SecurityException) {
            return MediaState(permissionDenied = true)
        } catch (e: Exception) {
            return MediaState()
        } ?: return MediaState()

        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: ""
        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        return MediaState(
            hasSession = true,
            title = title,
            artist = artist,
            art = art,
            isPlaying = playing,
            packageName = controller.packageName ?: "",
        )
    }

    fun playPause(context: Context) {
        try {
            val controller = controller(context) ?: return
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (playing) controller.transportControls.pause()
            else controller.transportControls.play()
        } catch (e: Exception) {
            // 許可が無い・セッションが消えた場合は何もしない
        }
    }

    fun next(context: Context) {
        try {
            controller(context)?.transportControls?.skipToNext()
        } catch (e: Exception) {
            // ignore
        }
    }

    fun previous(context: Context) {
        try {
            controller(context)?.transportControls?.skipToPrevious()
        } catch (e: Exception) {
            // ignore
        }
    }
}
