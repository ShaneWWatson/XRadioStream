package com.xradiostream.app

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.xradiostream.app.data.StreamConfigStore
import com.xradiostream.app.ui.main.MainScreen
import com.xradiostream.app.ui.setup.SetupScreen
import kotlinx.coroutines.launch

/**
 * Manages the navigation between the Setup and Main playback screens.
 *
 * Shows nothing until the saved [com.xradiostream.app.data.StreamConfig] has loaded. It then
 * starts on [Main] if a complete configuration exists, or on [Setup] otherwise.
 *
 * @param mediaController The controller used to interact with the playback service.
 * @param onServiceConnect Callback to trigger the initial connection to the playback service.
 */
@Composable
fun MainNavigation(mediaController: MediaController?, onServiceConnect: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configState by remember { StreamConfigStore.load(context) }.collectAsStateWithLifecycle(initialValue = null)

    // Wait for the initial configuration to load from DataStore
    val config = configState ?: return

    val startDest: NavKey = remember {
        if (config.isComplete) Main else Setup(isInitialSetup = true)
    }
    val backStack = rememberNavBackStack(startDest)

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Setup> { setup ->
                val isInitial = setup.isInitialSetup
                SetupScreen(
                    initial = config,
                    onSave = { newConfig ->
                        scope.launch {
                            StreamConfigStore.save(context, newConfig)
                            if (isInitial) {
                                backStack.removeLastOrNull()
                                backStack.add(Main)
                                onServiceConnect()
                            } else {
                                val newItem = MediaItem.Builder()
                                    .setUri(newConfig.url)
                                    .setMediaId("xradio_stream")
                                    .build()
                                mediaController?.stop()
                                mediaController?.setMediaItem(newItem)
                                mediaController?.prepare()
                                backStack.removeLastOrNull()
                            }
                        }
                    },
                )
            }
            entry<Main> {
                MainScreen(
                    mediaController = mediaController,
                    onOpenSetup = { backStack.add(Setup(isInitialSetup = false)) },
                    modifier = Modifier.safeDrawingPadding().padding(16.dp),
                )
            }
        },
    )
}
