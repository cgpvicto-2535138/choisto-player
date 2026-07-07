package com.choisto.player.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.choisto.player.data.model.Song
import com.choisto.player.data.network.SubsonicUrlBuilder

/**
 * Builds a playable [MediaItem] for a [Song]. The URI is the (auth-free) stream URL — auth is
 * added by the shared OkHttp client — and the mediaId is the song id so the player and cache can
 * identify the track. Cover art is referenced by its authenticated URL for the notification.
 */
fun Song.toMediaItem(urlBuilder: SubsonicUrlBuilder): MediaItem {
    val streamUrl = urlBuilder.streamUrl(id)
    val artworkUrl = urlBuilder.coverArtUrl(coverArt, size = 512)

    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setIsBrowsable(false)
        .setIsPlayable(true)
        .apply { artworkUrl?.let { setArtworkUri(Uri.parse(it)) } }
        .build()

    return MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(metadata)
        .apply { streamUrl?.let { setUri(it) } }
        .build()
}
