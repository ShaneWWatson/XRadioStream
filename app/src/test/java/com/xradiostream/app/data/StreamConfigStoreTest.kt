package com.xradiostream.app.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Unit tests for [StreamConfigStore] persistence and error recovery. */
class StreamConfigStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun emptyStore_emitsDefaultConfigAndReportsNotConfigured() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.newFolder(), "empty_stream_config.preferences_pb") },
        )

        val loaded = StreamConfigStore.load(dataStore).first()
        assertEquals(StreamConfig(), loaded)
        assertFalse(StreamConfigStore.isConfigured(dataStore))
    }

    @Test
    fun save_persistsTrimmedValuesAndMarksConfigured() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempFolder.newFolder(), "saved_stream_config.preferences_pb") },
        )

        val input = StreamConfig(
            useHttps = true,
            host = "  radio.example.com  ",
            port = " 8443 ",
            mountPath = " /live ",
        )
        StreamConfigStore.save(dataStore, input)

        val loaded = StreamConfigStore.load(dataStore).first()
        assertEquals(
            StreamConfig(
                useHttps = true,
                host = "radio.example.com",
                port = "8443",
                mountPath = "/live",
            ),
            loaded,
        )
        assertTrue(StreamConfigStore.isConfigured(dataStore))
    }

    @Test
    fun load_fallsBackToDefaultConfigOnIoException() = runTest {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("Disk read failure") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                throw IOException("Disk write failure")
        }

        val loaded = StreamConfigStore.load(failingDataStore).first()
        assertEquals(StreamConfig(), loaded)
    }
}
