package com.xradiostream.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.xradiostream.app.data.StreamConfigStore
import com.xradiostream.app.theme.XRadioStreamTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The main entry point for the application.
 *
 * Hosts the Compose UI ([MainNavigation]), requests runtime permissions (notifications on
 * Android 13+, local network on Android 17+), and ties the [MainViewModel] connection to
 * [PlaybackService] to the activity's start and stop.
 */
class MainActivity : ComponentActivity() {

    companion object {
        private const val PERMISSION_ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
    }

    private val viewModel: MainViewModel by viewModels()
    private var connectJob: Job? = null

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.POST_NOTIFICATIONS] ?: true
        } else {
            true
        }
        val localNetworkGranted = if (Build.VERSION.SDK_INT >= 37) {
            permissions[PERMISSION_ACCESS_LOCAL_NETWORK] ?: true
        } else {
            true
        }

        if (!notificationsGranted) {
            Toast.makeText(this, getString(R.string.perm_notification_needed), Toast.LENGTH_LONG).show()
        }
        if (!localNetworkGranted) {
            Toast.makeText(this, getString(R.string.perm_local_network_needed), Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        checkAndRequestPermissions()

        setContent {
            XRadioStreamTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    MainNavigation(
                        mediaController = viewModel.mediaController,
                        onServiceConnect = { viewModel.connectToService(this) },
                    )
                }
            }
        }
    }

    /**
     * Requests any runtime permissions not yet granted: `POST_NOTIFICATIONS` (API 33+) and
     * `ACCESS_LOCAL_NETWORK` (API 37+). Denials show a toast but do not block the app.
     */
    private fun checkAndRequestPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (Build.VERSION.SDK_INT >= 37) {
            if (ContextCompat.checkSelfPermission(this, PERMISSION_ACCESS_LOCAL_NETWORK) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                permissionsToRequest.add(PERMISSION_ACCESS_LOCAL_NETWORK)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            permissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    /** Connects to [PlaybackService] if a stream has already been configured. */
    override fun onStart() {
        super.onStart()
        // Connect only if the stream is already configured
        connectJob?.cancel()
        connectJob = lifecycleScope.launch {
            if (StreamConfigStore.isConfigured(this@MainActivity)) {
                viewModel.connectToService(this@MainActivity)
            }
        }
    }

    /** Cancels any pending connection check and releases the controller. Playback continues in the service. */
    override fun onStop() {
        connectJob?.cancel()
        connectJob = null
        viewModel.releaseController()
        super.onStop()
    }
}
