package com.xradiostream.app

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Navigation key for the playback screen ([com.xradiostream.app.ui.main.MainScreen]). */
@Serializable data object Main : NavKey

/**
 * Navigation key for the stream setup screen ([com.xradiostream.app.ui.setup.SetupScreen]).
 *
 * @property isInitialSetup `true` on first launch, when no server is saved yet. Saving then
 * replaces this screen with [Main] and connects to the playback service. `false` when opened
 * from the settings button, where saving swaps the stream on the existing controller and
 * returns to [Main].
 */
@Serializable data class Setup(val isInitialSetup: Boolean = true) : NavKey
