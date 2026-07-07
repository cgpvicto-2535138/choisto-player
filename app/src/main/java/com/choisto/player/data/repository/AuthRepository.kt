package com.choisto.player.data.repository

import com.choisto.player.data.auth.CredentialStore
import com.choisto.player.data.auth.SubsonicCredentials
import com.choisto.player.data.auth.SubsonicTokenGenerator
import com.choisto.player.data.network.SubsonicConstants
import com.choisto.player.data.network.SubsonicException
import com.choisto.player.data.network.dto.SubsonicEnvelope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

/**
 * Owns login/logout. Login deliberately bypasses the shared auth interceptor (credentials
 * aren't saved yet) and pings the user-supplied server directly with a freshly derived token.
 */
class AuthRepository(
    private val credentialStore: CredentialStore,
    private val loginClient: OkHttpClient,
    private val json: Json,
) {
    val credentials: StateFlow<SubsonicCredentials?> = credentialStore.credentials

    fun isLoggedIn(): Boolean = credentialStore.isLoggedIn

    suspend fun login(
        serverUrlRaw: String,
        username: String,
        password: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val serverUrl = normalizeServerUrl(serverUrlRaw)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid server URL"))

        val salt = SubsonicTokenGenerator.generateSalt()
        val token = SubsonicTokenGenerator.token(password, salt)

        val pingUrl = serverUrl.toHttpUrlOrNull()
            ?.newBuilder()
            ?.addPathSegment("rest")
            ?.addPathSegment("ping.view")
            ?.addQueryParameter("u", username)
            ?.addQueryParameter("t", token)
            ?.addQueryParameter("s", salt)
            ?.addQueryParameter("v", SubsonicConstants.PROTOCOL_VERSION)
            ?.addQueryParameter("c", SubsonicConstants.CLIENT_NAME)
            ?.addQueryParameter("f", "json")
            ?.build()
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid server URL"))

        try {
            val request = Request.Builder().url(pingUrl).build()
            loginClient.newCall(request).execute().use { resp ->
                val body = resp.body?.string()
                if (!resp.isSuccessful || body == null) {
                    return@withContext Result.failure(IOException("Server returned HTTP ${resp.code}"))
                }
                val envelope = json.decodeFromString<SubsonicEnvelope>(body)
                val response = envelope.response
                if (response.isOk) {
                    credentialStore.save(
                        SubsonicCredentials(serverUrl, username, salt, token),
                    )
                    Result.success(Unit)
                } else {
                    Result.failure(
                        SubsonicException(
                            code = response.error?.code ?: -1,
                            message = response.error?.message ?: "Login failed",
                        ),
                    )
                }
            }
        } catch (e: IOException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout() = credentialStore.clear()

    /** Ensures a scheme and strips a trailing slash. Defaults to http:// when none is given. */
    private fun normalizeServerUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val withScheme = when {
            trimmed.startsWith("http://", ignoreCase = true) -> trimmed
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> "http://$trimmed"
        }
        return if (withScheme.toHttpUrlOrNull() != null) withScheme else null
    }
}
