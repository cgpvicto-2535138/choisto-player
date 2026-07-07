package com.choisto.player.playback

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheKeyFactory

/**
 * Keys every cached chunk on the stable Subsonic song id (the `id` query param of the stream
 * URL) rather than the full URL. The full URL embeds the rotating salt/token, so URL-based keys
 * would make a downloaded track invisible to playback after a re-login. This single factory is
 * shared by the streaming cache, the download cache and the DownloadManager so a downloaded
 * track is always served from disk instead of being re-streamed.
 *
 * The `maxBitRate` param (set by [com.choisto.player.data.settings.QualitySettingsStore]) is
 * folded into the streaming key so switching quality can't serve cached bytes from a different
 * transcode for the same song. Explicit keys (set on downloads via `setCustomCacheKey`) bypass
 * this and stay keyed on song id alone, since a download is a deliberate one-time choice.
 */
@OptIn(markerClass = [UnstableApi::class])
object SongCacheKeyFactory : CacheKeyFactory {
    override fun buildCacheKey(dataSpec: DataSpec): String {
        dataSpec.key?.let { return it }
        val id = dataSpec.uri.getQueryParameter("id") ?: return dataSpec.uri.toString()
        val maxBitRate = dataSpec.uri.getQueryParameter("maxBitRate")
        return if (maxBitRate != null) "$id@$maxBitRate" else id
    }
}
