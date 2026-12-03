package com.xradiostream.app

import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.xradiostream.app.data.StreamConfigStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * A [MediaSessionService] responsible for background audio playback.
 *
 * Creates an [ExoPlayer] (with audio focus handling) wrapped in a [MediaSession]. Media3 uses
 * the session to run the foreground media notification and lock screen controls. On creation
 * it loads the saved [com.xradiostream.app.data.StreamConfig] and, if complete, prepares the
 * stream URL so the UI can start playback.
 */
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    /** Builds the player and media session, then prepares the saved stream if there is one. */
    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .build()

        mediaSession = MediaSession.Builder(this, player).build()

        // Load configuration and prepare player
        serviceScope.launch {
            val config = StreamConfigStore.load(this@PlaybackService).first()
            if (config.isComplete) {
                val mediaItem = MediaItem.Builder()
                    .setUri(config.url)
                    .setMediaId("xradio_stream")
                    // Use static metadata as a fallback or initial display
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(getString(R.string.stream_title))
                            .setArtist(getString(R.string.stream_artist))
                            .build()
                    )
                    .build()
                player.setMediaItem(mediaItem)
                player.prepare()
            }
        }
    }

    /** Returns the single [MediaSession] to every controller, including system UI. */
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    /**
     * Stops the service when the app is swiped away from recents, unless audio is playing.
     * While playing, the service stays alive so the stream continues in the background.
     */
    @OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.playbackState == Player.STATE_IDLE) {
            stopSelf()
        }
    }

    /** Releases the player and session. */
    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}