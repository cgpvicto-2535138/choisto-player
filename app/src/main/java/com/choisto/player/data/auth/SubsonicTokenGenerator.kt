package com.choisto.player.data.auth

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Subsonic salted-token authentication (API >= 1.13.0, implemented by Navidrome).
 *
 *   salt  = random string (>= 6 chars)
 *   token = md5(password + salt)   // lowercase hex
 *
 * The token is sent on every request together with the salt; the plaintext password
 * is never transmitted or stored.
 */
object SubsonicTokenGenerator {

    private val secureRandom = SecureRandom()

    /** Generates a random hex salt (default 16 hex chars = 8 bytes). */
    fun generateSalt(byteCount: Int = 8): String {
        val bytes = ByteArray(byteCount)
        secureRandom.nextBytes(bytes)
        return bytes.toHex()
    }

    /** token = md5(password + salt), lowercase hex. */
    fun token(password: String, salt: String): String {
        val md5 = MessageDigest.getInstance("MD5")
        val digest = md5.digest((password + salt).toByteArray(Charsets.UTF_8))
        return digest.toHex()
    }

    private fun ByteArray.toHex(): String {
        val sb = StringBuilder(size * 2)
        for (b in this) {
            val v = b.toInt() and 0xFF
            sb.append(HEX[v ushr 4])
            sb.append(HEX[v and 0x0F])
        }
        return sb.toString()
    }

    private val HEX = "0123456789abcdef".toCharArray()
}
