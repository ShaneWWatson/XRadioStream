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
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Configuration for an audio stream.
 *
 * Values are stored as entered. [port] is a string because it comes straight from a text field;
 * [StreamConfigValidator] checks that host, port, and mount path are valid before saving.
 *
 * @property useHttps Whether to use SSL/TLS for the connection. Defaults to `true`.
 * @property host The domain name or IP address of the stream server.
 * @property port The network port to connect to.
 * @property mountPath The path or mount point on the server (e.g., "stream"). A leading "/" is
 * optional; [url] removes it.
 */
data class StreamConfig(
    val useHttps: Boolean = true,
    val host: String = "",
    val port: String = "",
    val mountPath: String = "stream",
) {
    /**
     * The fully constructed URL for the stream, in the form `scheme://host:port/path`.
     */
    val url: String
        get() {
            val scheme = if (useHttps) "https" else "http"
            val cleanHost = host.trim()
            val cleanPort = port.trim()
            val cleanPath = StreamConfigValidator.normalizeMountPath(mountPath)
            return "$scheme://$cleanHost:$cleanPort/$cleanPath"
        }

    /**
     * Whether the configuration contains enough data to attempt a connection.
     * Prefer [isValid] when full format and range validation is required.
     */
    val isComplete: Boolean get() = host.isNotBlank() && port.isNotBlank() && mountPath.isNotBlank()

    /**
     * Whether all fields of this configuration pass [StreamConfigValidator].
     */
    val isValid: Boolean get() = StreamConfigValidator.isValid(this)
}

private val KEY_MIGRATED = booleanPreferencesKey("migrated_from_encrypted")
private val KEY_USE_HTTPS = booleanPreferencesKey("use_https")
private val KEY_HOST = stringPreferencesKey("host")
private val KEY_PORT = stringPreferencesKey("port")
private val KEY_MOUNT_PATH = stringPreferencesKey("mount_path")

private const val LEGACY_PREFS_NAME = "stream_config_secure"

/**
 * The app's single Preferences [DataStore], stored in the file `stream_config`.
 *
 * On first access it runs a one-time [DataMigration] that copies host, port, mount path and
 * protocol from the legacy `stream_config_secure` [EncryptedSharedPreferences] file, if present,
 * and deletes the legacy file afterward. The `migrated_from_encrypted` flag stops the migration
 * from running again.
 *
 * Note: `androidx.security:security-crypto` is deprecated, but retained solely for this one-time
 * migration path for legacy installs.
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stream_config",
    produceMigrations = { context ->
        listOf(
            object : DataMigration<Preferences> {
                private fun legacyPrefsFile(): File =
                    File(context.applicationInfo.dataDir, "shared_prefs/$LEGACY_PREFS_NAME.xml")

                override suspend fun shouldMigrate(currentData: Preferences): Boolean =
                    currentData[KEY_MIGRATED] != true

                override suspend fun migrate(currentData: Preferences): Preferences {
                    val mutablePrefs = currentData.toMutablePreferences()
                    mutablePrefs[KEY_MIGRATED] = true

                    if (!legacyPrefsFile().exists()) {
                        return mutablePrefs
                    }

                    try {
                        val prefs = getLegacyPrefs(context)
                        if (prefs.contains("host")) {
                            mutablePrefs[KEY_USE_HTTPS] = prefs.getBoolean("use_https", true)
                            mutablePrefs[KEY_HOST] = prefs.getString("host", "") ?: ""
                            mutablePrefs[KEY_PORT] = prefs.getString("port", "") ?: ""
                            mutablePrefs[KEY_MOUNT_PATH] = prefs.getString("mount_path", "stream") ?: "stream"
                        }
                    } catch (_: Exception) {
                        // If legacy prefs are corrupted or unreadable, continue with defaults
                    }

                    return mutablePrefs
                }

                override suspend fun cleanUp() {
                    try {
                        if (legacyPrefsFile().exists()) {
                            context.deleteSharedPreferences(LEGACY_PREFS_NAME)
                        }
                    } catch (_: Exception) {
                        // Best-effort cleanup of legacy encrypted preferences
                    }
                }

                @Suppress("DEPRECATION")
                private fun getLegacyPrefs(context: Context): SharedPreferences {
                    val masterKey = MasterKey.Builder(context)
                        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                        .build()

                    return EncryptedSharedPreferences.create(
                        context,
                        LEGACY_PREFS_NAME,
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
    fun load(context: Context): Flow<StreamConfig> = load(context.dataStore)

    /**
     * Saves [config] to [DataStore], replacing the previous values.
     *
     * @param context Any context; the application DataStore is used.
     * @param config The configuration to store.
     */
    suspend fun save(context: Context, config: StreamConfig) {
        save(context.dataStore, config)
    }

    /**
     * Returns `true` if the saved configuration passes [StreamConfigValidator]
     * (see [StreamConfig.isValid]).
     *
     * @param context Any context; the application DataStore is used.
     */
    suspend fun isConfigured(context: Context): Boolean = isConfigured(context.dataStore)

    internal fun load(dataStore: DataStore<Preferences>): Flow<StreamConfig> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            StreamConfig(
                useHttps = preferences[KEY_USE_HTTPS] ?: true,
                host = preferences[KEY_HOST] ?: "",
                port = preferences[KEY_PORT] ?: "",
                mountPath = preferences[KEY_MOUNT_PATH] ?: "stream",
            )
        }

    internal suspend fun save(dataStore: DataStore<Preferences>, config: StreamConfig) {
        dataStore.edit { preferences ->
            preferences[KEY_USE_HTTPS] = config.useHttps
            preferences[KEY_HOST] = config.host.trim()
            preferences[KEY_PORT] = config.port.trim()
            preferences[KEY_MOUNT_PATH] = config.mountPath.trim()
            preferences[KEY_MIGRATED] = true
        }
    }

    internal suspend fun isConfigured(dataStore: DataStore<Preferences>): Boolean =
        load(dataStore).map { it.isValid }.first()
}
