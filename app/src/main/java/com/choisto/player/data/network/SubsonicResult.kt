package com.choisto.player.data.network

import com.choisto.player.data.network.dto.SubsonicEnvelope
import com.choisto.player.data.network.dto.SubsonicResponse
import kotlinx.coroutines.CancellationException

/** Thrown when the server returns `status == "failed"` with a Subsonic error code. */
class SubsonicException(
    val code: Int,
    message: String,
) : Exception(message) {

    /** code 40 = wrong username or password (token rejected). */
    val isAuthError: Boolean get() = code == 40 || code == 41 || code == 44
}

/**
 * Runs a Subsonic API call, maps a successful response through [extract], and converts both
 * transport failures and Subsonic error envelopes into a failed [Result].
 */
suspend fun <T> subsonicCall(
    call: suspend () -> SubsonicEnvelope,
    extract: (SubsonicResponse) -> T,
): Result<T> = try {
    val response = call().response
    if (response.isOk) {
        Result.success(extract(response))
    } else {
        Result.failure(
            SubsonicException(
                code = response.error?.code ?: -1,
                message = response.error?.message ?: "Request failed",
            ),
        )
    }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
