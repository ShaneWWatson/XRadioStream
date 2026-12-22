package com.xradiostream.app

import android.content.Context
import android.content.Intent
import android.os.Process
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.xradiostream.app.data.StreamConfig
import com.xradiostream.app.data.StreamConfigStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * A [MediaSessionService] responsible for background audio playback.
 *
 * Creates an [ExoPlayer] (with audio focus handling and an HTTP/HTTPS-only data source) wrapped in
 * a [MediaSession]. Media3 uses the session to run the foreground media notification and lock
 * screen controls. External controllers (such as system UI, Bluetooth, or third-party apps) are
 * restricted from replacing or modifying the active media item.
 *
 * On creation it loads the saved [StreamConfig] and, if valid, prepares the stream URL so the UI
 * can start playback.
 */
class PlaybackService : MediaSessionService() {

    companion object {
        private const val STREAM_MEDIA_ID = "xradio_stream"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val USER_AGENT = "XRadioStream"

        /**
         * Builds a [MediaItem] for [config] with the shared media ID and fallback [MediaMetadata]
         * used until the stream provides ICY metadata.
         *
         * @param context Context used to resolve fallback title and artist strings.
         * @param config Validated stream configuration whose URL will be played.
         */
        fun createMediaItem(context: Context, config: StreamConfig): MediaItem = MediaItem.Builder()
            .setUri(config.url)
            .setMediaId(STREAM_MEDIA_ID)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(context.getString(R.string.stream_title))
                    .setArtist(context.getString(R.string.stream_artist))
                    .build(),
            )
            .build()
    }

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val sessionCallback = object : MediaSession.Callback {
        @OptIn(UnstableApi::class)
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            if (controller.uid == Process.myUid()) {
                return super.onConnect(session, controller)
            }
            val externalCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                .remove(Player.COMMAND_SET_MEDIA_ITEM)
                .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS)
                .remove(Player.COMMAND_SET_PLAYLIST_METADATA)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailablePlayerCommands(externalCommands)
                .build()
        }

        @OptIn(UnstableApi::class)
        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            if (controller.uid != Process.myUid()) {
                return Futures.immediateFailedFuture(
                    SecurityException("External controllers cannot modify media items"),
                )
            }
            return super.onSetMediaItems(mediaSession, controller, mediaItems, startIndex, startPositionMs)
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> {
            if (controller.uid != Process.myUid()) {
                return Futures.immediateFailedFuture(
                    SecurityException("External controllers cannot add media items"),
                )
            }
            return super.onAddMediaItems(mediaSession, controller, mediaItems)
        }
    }

    /** Builds the player and media session, then prepares the saved stream if there is one. */
    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        // Use DefaultHttpDataSource.Factory directly so only http:// and https:// schemes are
        // permitted, and block cross-protocol redirects to prevent HTTPS -> HTTP downgrades.
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(false)
            .setConnectTimeoutMs(CONNECT_TIMEOUT_MS)
            .setReadTimeoutMs(READ_TIMEOUT_MS)
            .setUserAgent(USER_AGENT)

        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(httpDataSourceFactory)

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()

        mediaSession = MediaSession.Builder(this, player)
            .setCallback(sessionCallback)
            .build()

        // Load configuration and prepare player
        serviceScope.launch {
            val config = StreamConfigStore.load(this@PlaybackService).first()
            if (isActive && mediaSession != null && config.isValid) {
                player.setMediaItem(createMediaItem(this@PlaybackService, config))
                player.prepare()
            }
        }
    }

    /** Returns the single [MediaSession] to every controller, including system UI. */
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    /**
     * Stops the service when the app is swiped away from recents, unless audio is playing.
     * While playing, the service stays alive so the stream continues in the background.
     */
    @OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null ||
            !player.playWhenReady ||
            player.playbackState == Player.STATE_IDLE ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    /** Cancels pending initialization and releases the player and session. */
    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
