package com.xradiostream.app.ui.main

import androidx.media3.common.Player

/**
 * High-level playback status displayed on [MainScreen].
 */
enum class StreamStatus {
    /** No [androidx.media3.session.MediaController] is currently connected. */
    DISCONNECTED,

    /** The player encountered an error and needs a retry. */
    ERROR,

    /** The player is buffering the stream. */
    BUFFERING,

    /** The stream is actively playing. */
    PLAYING,

    /** The stream is prepared and paused. */
    PAUSED,

    /** The stream ended or the server closed the connection. */
    ENDED,

    /** Connected and idle, ready to start playback. */
    READY,
}

/**
 * Maps raw Media3 player state into a [StreamStatus] for the UI.
 *
 * @param isConnected Whether a [androidx.media3.session.MediaController] is attached.
 * @param isPlaying Current value of `Player.isPlaying`.
 * @param playbackState Current `Player.playbackState` constant.
 * @param hasError Whether `Player.playerError` is non-null.
 */
fun resolveStreamStatus(
    isConnected: Boolean,
    isPlaying: Boolean,
    playbackState: Int,
    hasError: Boolean,
): StreamStatus = when {
    !isConnected -> StreamStatus.DISCONNECTED
    hasError -> StreamStatus.ERROR
    playbackState == Player.STATE_BUFFERING -> StreamStatus.BUFFERING
    playbackState == Player.STATE_READY && isPlaying -> StreamStatus.PLAYING
    playbackState == Player.STATE_READY -> StreamStatus.PAUSED
    playbackState == Player.STATE_ENDED -> StreamStatus.ENDED
    else -> StreamStatus.READY
}
