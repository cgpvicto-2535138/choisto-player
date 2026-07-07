package com.choisto.player.data.auth

import kotlinx.serialization.Serializable

/**
 * Everything needed to talk to the server, persisted (encrypted) after a successful login.
 * The plaintext password is never stored — only the salt and the derived token.
 */
@Serializable
data class SubsonicCredentials(
    val serverUrl: String,
    val username: String,
    val salt: String,
    val token: String,
)
