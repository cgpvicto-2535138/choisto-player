package com.choisto.player.data.auth

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.credentialDataStore by preferencesDataStore(name = "choisto_credentials")

/**
 * Persists [SubsonicCredentials] as a single Keystore-encrypted JSON blob in DataStore, and
 * exposes the current credentials as an in-memory [StateFlow] so the auth interceptor can read
 * them synchronously on every request. The flow is hydrated once at construction.
 */
class CredentialStore(
    context: Context,
    private val json: Json,
) {
    private val dataStore = context.applicationContext.credentialDataStore
    private val blobKey = stringPreferencesKey("credentials_blob")

    private val _credentials = MutableStateFlow<SubsonicCredentials?>(null)
    val credentials: StateFlow<SubsonicCredentials?> = _credentials.asStateFlow()

    init {
        // One small synchronous read at startup so the interceptor is ready before any request.
        runBlocking { _credentials.value = readFromDisk() }
    }

    fun current(): SubsonicCredentials? = _credentials.value

    val isLoggedIn: Boolean get() = _credentials.value != null

    suspend fun save(credentials: SubsonicCredentials) {
        val blob = KeystoreCrypto.encrypt(json.encodeToString(credentials))
        dataStore.edit { it[blobKey] = blob }
        _credentials.value = credentials
    }

    suspend fun clear() {
        dataStore.edit { it.remove(blobKey) }
        _credentials.value = null
    }

    private suspend fun readFromDisk(): SubsonicCredentials? {
        val blob = dataStore.data.first()[blobKey] ?: return null
        val plain = KeystoreCrypto.decrypt(blob) ?: return null
        return runCatching { json.decodeFromString<SubsonicCredentials>(plain) }.getOrNull()
    }
}
