package com.xradiostream.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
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
import kotlinx.coroutines.launch

/**
 * The main entry point for the application.
 * Manages the UI lifecycle, permissions, and the connection to [PlaybackService].
 */
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { permissions ->
        val notificationsGranted = permissions[Manifest.permission.POST_NOTIFICATIONS] ?: true
        val localNetworkGranted = if (Build.VERSION.SDK_INT >= 37) {
            permissions["android.permission.ACCESS_LOCAL_NETWORK"] ?: true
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

        enableEdgeToEdge()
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
            val localNetworkPermission = "android.permission.ACCESS_LOCAL_NETWORK"
            if (ContextCompat.checkSelfPermission(this, localNetworkPermission) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(localNetworkPermission)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            permissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    override fun onStart() {
        super.onStart()
        // Connect only if the stream is already configured
        lifecycleScope.launch {
            if (StreamConfigStore.isConfigured(this@MainActivity)) {
                viewModel.connectToService(this@MainActivity)
            }
        }
    }

    override fun onStop() {
        viewModel.releaseController()
        super.onStop()
    }
}
