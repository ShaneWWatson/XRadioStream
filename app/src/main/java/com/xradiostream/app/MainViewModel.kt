package com.xradiostream.app

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.CancellationException

/**
 * ViewModel for [MainActivity].
 *
 * Owns the connection between the UI and [PlaybackService]. It builds a [MediaController]
 * asynchronously, exposes it as Compose state through [mediaController], and releases it when
 * the UI stops or the ViewModel is cleared.
 *
 * Typical use from the activity:
 * - call [connectToService] in `onStart`
 * - call [releaseController] in `onStop`
 */
class MainViewModel : ViewModel() {

    companion object {
        private const val TAG = "MainViewModel"
    }

    private var controllerFuture: ListenableFuture<MediaController>? = null

    /**
     * The [MediaController] used to send commands (play, pause, stop) to [PlaybackService] and to
     * read its playback state.
     *
     * Backed by Compose state, so composables that read it recompose when it changes.
     * It is `null` until [connectToService] completes, after a failed connection, and after
     * [releaseController].
     */
    var mediaController by mutableStateOf<MediaController?>(null)
        private set

    /**
     * Starts an asynchronous connection to [PlaybackService].
     *
     * When the connection completes, [mediaController] is set on the main thread. If it fails,
     * the error is logged, the pending connection is cleaned up, and [mediaController] stays
     * `null` so a later call can retry.
     *
     * Calling this while a connection is pending or already established does nothing.
     *
     * @param context Context used to build the [SessionToken] and controller. An application or
     * activity context both work; it is not stored by this ViewModel.
     */
    fun connectToService(context: Context) {
        if (controllerFuture != null) return

        val appContext = context.applicationContext
        val sessionToken =
            SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()

        controllerFuture = future
        future.addListener(
            {
                if (controllerFuture !== future || future.isCancelled) return@addListener
                try {
                    mediaController = future.get()
                } catch (_: CancellationException) {
                    // Connection was cancelled before completion
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to connect to PlaybackService", e)
                    // Clean up the future on failure to allow for retry attempts
                    MediaController.releaseFuture(future)
                    if (controllerFuture === future) {
                        controllerFuture = null
                    }
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    /**
     * Disconnects from [PlaybackService] and releases the [MediaController].
     *
     * This cancels a pending connection or releases an established one, then resets
     * [mediaController] to `null`. Playback itself keeps running in the service, so audio
     * continues in the background. Safe to call when not connected.
     */
    fun releaseController() {
        controllerFuture?.let { future ->
            MediaController.releaseFuture(future)
            controllerFuture = null
            mediaController = null
        }
    }

    /**
     * Releases the controller as a fallback when the ViewModel is destroyed, in case the
     * activity did not already call [releaseController].
     */
    override fun onCleared() {
        // Although the controller is usually released in Activity.onStop,
        // we release it here as a fallback.
        releaseController()
    }
}
