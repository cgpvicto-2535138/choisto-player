package com.choisto.player.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

private val Context.qualityDataStore by preferencesDataStore(name = "choisto_quality_settings")

/** Subsonic `maxBitRate` presets sent to /rest/stream.view. Applies to both playback and
 * downloads, since they share [com.choisto.player.data.network.SubsonicUrlBuilder.streamUrl]. */
enum class StreamQuality(val maxBitRateKbps: Int?, val label: String) {
    ORIGINAL(null, "Originale (sans transcodage)"),
    HIGH(320, "Élevée (320 kbps)"),
    MEDIUM(192, "Moyenne (192 kbps)"),
    LOW(96, "Économique (96 kbps)"),
}

/** Persists the preferred streaming/download quality as an in-memory [StateFlow], hydrated once
 * at construction so [com.choisto.player.data.network.SubsonicUrlBuilder] can read it synchronously. */
class QualitySettingsStore(context: Context) {
    private val dataStore = context.applicationContext.qualityDataStore
    private val qualityKey = stringPreferencesKey("stream_quality")

    private val _quality = MutableStateFlow(StreamQuality.ORIGINAL)
    val quality: StateFlow<StreamQuality> = _quality.asStateFlow()

    init {
        runBlocking { _quality.value = readFromDisk() }
    }

    fun current(): StreamQuality = _quality.value

    suspend fun set(quality: StreamQuality) {
        dataStore.edit { it[qualityKey] = quality.name }
        _quality.value = quality
    }

    private suspend fun readFromDisk(): StreamQuality {
        val name = dataStore.data.first()[qualityKey] ?: return StreamQuality.ORIGINAL
        return runCatching { StreamQuality.valueOf(name) }.getOrDefault(StreamQuality.ORIGINAL)
    }
}
