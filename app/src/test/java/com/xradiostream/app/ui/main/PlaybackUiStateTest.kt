package com.xradiostream.app.ui.main

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Test

/** Unit tests for [resolveStreamStatus]. */
class PlaybackUiStateTest {

    @Test
    fun disconnected_takesPrecedenceOverAllOtherStates() {
        assertEquals(
            StreamStatus.DISCONNECTED,
            resolveStreamStatus(
                isConnected = false,
                isPlaying = true,
                playbackState = Player.STATE_READY,
                hasError = true,
            ),
        )
    }

    @Test
    fun error_takesPrecedenceWhenConnected() {
        assertEquals(
            StreamStatus.ERROR,
            resolveStreamStatus(
                isConnected = true,
                isPlaying = false,
                playbackState = Player.STATE_IDLE,
                hasError = true,
            ),
        )
    }

    @Test
    fun buffering_returnsBuffering() {
        assertEquals(
            StreamStatus.BUFFERING,
            resolveStreamStatus(
                isConnected = true,
                isPlaying = false,
                playbackState = Player.STATE_BUFFERING,
                hasError = false,
            ),
        )
    }

    @Test
    fun readyAndPlaying_returnsPlaying() {
        assertEquals(
            StreamStatus.PLAYING,
            resolveStreamStatus(
                isConnected = true,
                isPlaying = true,
                playbackState = Player.STATE_READY,
                hasError = false,
            ),
        )
    }

    @Test
    fun readyAndNotPlaying_returnsPaused() {
        assertEquals(
            StreamStatus.PAUSED,
            resolveStreamStatus(
                isConnected = true,
                isPlaying = false,
                playbackState = Player.STATE_READY,
                hasError = false,
            ),
        )
    }

    @Test
    fun ended_returnsEnded() {
        assertEquals(
            StreamStatus.ENDED,
            resolveStreamStatus(
                isConnected = true,
                isPlaying = false,
                playbackState = Player.STATE_ENDED,
                hasError = false,
            ),
        )
    }

    @Test
    fun idle_returnsReady() {
        assertEquals(
            StreamStatus.READY,
            resolveStreamStatus(
                isConnected = true,
                isPlaying = false,
                playbackState = Player.STATE_IDLE,
                hasError = false,
            ),
        )
    }
}
