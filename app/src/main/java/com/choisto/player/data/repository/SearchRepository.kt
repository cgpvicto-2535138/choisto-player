package com.choisto.player.data.repository

import com.choisto.player.data.model.Album
import com.choisto.player.data.model.Artist
import com.choisto.player.data.model.Song
import com.choisto.player.data.network.SubsonicApi
import com.choisto.player.data.network.dto.toDomain
import com.choisto.player.data.network.subsonicCall

data class SearchResults(
    val artists: List<Artist>,
    val albums: List<Album>,
    val songs: List<Song>,
) {
    val isEmpty: Boolean get() = artists.isEmpty() && albums.isEmpty() && songs.isEmpty()
}

class SearchRepository(
    private val api: SubsonicApi,
) {
    suspend fun search(
        query: String,
        artistCount: Int = 20,
        artistOffset: Int = 0,
        albumCount: Int = 20,
        albumOffset: Int = 0,
        songCount: Int = 50,
        songOffset: Int = 0,
    ): Result<SearchResults> =
        subsonicCall({
            api.search3(
                query = query,
                artistCount = artistCount,
                artistOffset = artistOffset,
                albumCount = albumCount,
                albumOffset = albumOffset,
                songCount = songCount,
                songOffset = songOffset,
            )
        }) { response ->
            val result = response.searchResult3
            SearchResults(
                artists = result?.artist?.map { it.toDomain() } ?: emptyList(),
                albums = result?.album?.map { it.toDomain() } ?: emptyList(),
                songs = result?.song?.map { it.toDomain() } ?: emptyList(),
            )
        }

    companion object {
        const val ARTISTS_PAGE_SIZE = 20
        const val ALBUMS_PAGE_SIZE = 20
        const val SONGS_PAGE_SIZE = 50
    }
}
