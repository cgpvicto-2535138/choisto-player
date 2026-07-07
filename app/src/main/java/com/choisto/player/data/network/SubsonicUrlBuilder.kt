package com.choisto.player.data.network

import com.choisto.player.data.auth.CredentialStore
import com.choisto.player.data.settings.QualitySettingsStore

/**
 * Builds absolute URLs for binary endpoints (stream, cover art) used by ExoPlayer, the
 * download manager and Coil. Auth params are NOT included here — they are added uniformly by
 * [SubsonicAuthInterceptor] when the shared OkHttp client sends the request.
 */
class SubsonicUrlBuilder(
    private val credentialStore: CredentialStore,
    private val qualitySettingsStore: QualitySettingsStore,
) {
    private fun base(): String? = credentialStore.current()?.serverUrl?.trimEnd('/')

    /** Audio stream URL for a song id, transcoded to the user's chosen [StreamQuality]. */
    fun streamUrl(songId: String): String? {
        val base = base() ?: return null
        val maxBitRate = qualitySettingsStore.current().maxBitRateKbps
        val bitRateParam = if (maxBitRate != null) "&maxBitRate=$maxBitRate" else ""
        return "$base/rest/stream.view?id=$songId$bitRateParam"
    }

    /** Cover art URL for a coverArt id, optionally constrained to a square [size] in px. */
    fun coverArtUrl(coverArtId: String?, size: Int? = null): String? {
        if (coverArtId.isNullOrBlank()) return null
        val base = base() ?: return null
        val sizeParam = if (size != null) "&size=$size" else ""
        return "$base/rest/getCoverArt.view?id=$coverArtId$sizeParam"
    }
}
