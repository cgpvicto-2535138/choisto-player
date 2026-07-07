package com.choisto.player.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

private val Context.cacheDataStore by preferencesDataStore(name = "choisto_cache_settings")

/**
 * Persists the cap of the transient streaming LRU cache as a free byte count (set via a slider
 * in Settings), hydrated once at construction like [com.choisto.player.data.auth.CredentialStore].
 * Downloads are unaffected — they use a separate, uncapped cache (see
 * [com.choisto.player.AppContainer]).
 *
 * Media3 has no API to resize a live `LeastRecentlyUsedCacheEvictor`, so
 * [com.choisto.player.AppContainer] only reads this value when it builds the streaming cache at
 * startup — a change here takes effect on next app launch.
 */
class CacheSettingsStore(context: Context) {
    private val dataStore = context.applicationContext.cacheDataStore
    private val sizeKey = longPreferencesKey("stream_cache_bytes")

    private val _sizeBytes = MutableStateFlow(DEFAULT_BYTES)
    val sizeBytes: StateFlow<Long> = _sizeBytes.asStateFlow()

    init {
        runBlocking { _sizeBytes.value = readFromDisk() }
    }

    fun current(): Long = _sizeBytes.value

    suspend fun set(bytes: Long) {
        val clamped = bytes.coerceIn(MIN_BYTES, MAX_BYTES)
        dataStore.edit { it[sizeKey] = clamped }
        _sizeBytes.value = clamped
    }

    private suspend fun readFromDisk(): Long =
        (dataStore.data.first()[sizeKey] ?: DEFAULT_BYTES).coerceIn(MIN_BYTES, MAX_BYTES)

    companion object {
        const val MIN_BYTES = 100L * 1024 * 1024
        const val MAX_BYTES = 50L * 1024 * 1024 * 1024
        const val DEFAULT_BYTES = 500L * 1024 * 1024
    }
}
