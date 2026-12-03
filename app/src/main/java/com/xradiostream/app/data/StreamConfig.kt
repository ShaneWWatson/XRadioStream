package com.xradiostream.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Configuration for an audio stream.
 *
 * Values are stored as entered. [port] is a string because it comes straight from a text field;
 * the setup screen checks it is a number from 1 to 65535 before saving.
 *
 * @property useHttps Whether to use SSL/TLS for the connection.
 * @property host The domain name or IP address of the stream server.
 * @property port The network port to connect to.
 * @property mountPath The path or mount point on the server (e.g., "stream"). A leading "/" is
 * optional; [url] removes it.
 */
data class StreamConfig(
    val useHttps: Boolean = false,
    val host: String = "",
    val port: String = "",
    val mountPath: String = "stream",
) {
    /**
     * The fully constructed URL for the stream, in the form `scheme://host:port/path`.
     */
    val url: String get() {
        val scheme = if (useHttps) "https" else "http"
        val path = mountPath.removePrefix("/")
        return "$scheme://$host:$port/$path"
    }

    /**
     * Whether the configuration contains enough data to attempt a connection.
     */
    val isComplete: Boolean get() = host.isNotBlank() && port.isNotBlank() && mountPath.isNotBlank()
}

private val KEY_MIGRATED = booleanPreferencesKey("migrated_from_encrypted")
private val KEY_USE_HTTPS = booleanPreferencesKey("use_https")
private val KEY_HOST = stringPreferencesKey("host")
private val KEY_PORT = stringPreferencesKey("port")
private val KEY_MOUNT_PATH = stringPreferencesKey("mount_path")

/**
 * The app's single Preferences [DataStore], stored in the file `stream_config`.
 *
 * On first access it runs a one-time [DataMigration] that copies host, port, mount path and
 * protocol from the legacy `stream_config_secure` [EncryptedSharedPreferences] file, if present.
 * The `migrated_from_encrypted` flag stops the migration from running again.
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stream_config",
    produceMigrations = { context ->
        listOf(
            object : DataMigration<Preferences> {
                override suspend fun shouldMigrate(currentData: Preferences): Boolean =
                    currentData[KEY_MIGRATED] != true

                override suspend fun migrate(currentData: Preferences): Preferences {
                    val mutablePrefs = currentData.toMutablePreferences()
                    mutablePrefs[KEY_MIGRATED] = true

                    try {
                        val prefs = getLegacyPrefs(context)
                        if (prefs.contains("host")) {
                            mutablePrefs[KEY_USE_HTTPS] = prefs.getBoolean("use_https", false)
                            mutablePrefs[KEY_HOST] = prefs.getString("host", "") ?: ""
                            mutablePrefs[KEY_PORT] = prefs.getString("port", "") ?: ""
                            mutablePrefs[KEY_MOUNT_PATH] = prefs.getString("mount_path", "stream") ?: "stream"
                        }
                    } catch (_: Exception) {
                        // If legacy prefs are corrupted or missing, we just move on
                    }

                    return mutablePrefs
                }

                override suspend fun cleanUp() {
                    // Optional: clear legacy prefs
                }

                @Suppress("DEPRECATION")
                private fun getLegacyPrefs(context: Context): SharedPreferences {
                    val masterKey = MasterKey.Builder(context)
                        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                        .build()

                    return EncryptedSharedPreferences.create(
                        context,
                        "stream_config_secure",
                        masterKey,
                        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                    )
                }
            },
        )
    },
)

/**
 * Persistence layer for [StreamConfig] using [DataStore].
 * Includes migration logic from legacy [EncryptedSharedPreferences].
 */
object StreamConfigStore {

    /**
     * Returns a [Flow] that emits the saved [StreamConfig] and again on every change.
     *
     * Read errors ([IOException]) emit an empty (default) configuration instead of failing.
     *
     * @param context Any context; the application DataStore is used.
     */
    fun load(context: Context): Flow<StreamConfig> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            StreamConfig(
                useHttps = preferences[KEY_USE_HTTPS] ?: false,
                host = preferences[KEY_HOST] ?: "",
                port = preferences[KEY_PORT] ?: "",
                mountPath = preferences[KEY_MOUNT_PATH] ?: "stream",
            )
        }

    /**
     * Saves [config] to [DataStore], replacing the previous values.
     *
     * @param context Any context; the application DataStore is used.
     * @param config The configuration to store.
     */
    suspend fun save(context: Context, config: StreamConfig) {
        context.dataStore.edit { preferences ->
            preferences[KEY_USE_HTTPS] = config.useHttps
            preferences[KEY_HOST] = config.host
            preferences[KEY_PORT] = config.port
            preferences[KEY_MOUNT_PATH] = config.mountPath
            preferences[KEY_MIGRATED] = true
        }
    }

    /**
     * Returns `true` if the saved configuration has a host, port and mount path
     * (see [StreamConfig.isComplete]).
     *
     * @param context Any context; the application DataStore is used.
     */
    suspend fun isConfigured(context: Context): Boolean = load(context).map { it.isComplete }.first()
}
