package com.choisto.player.data.repository

import com.choisto.player.data.model.Album
import com.choisto.player.data.model.Artist
import com.choisto.player.data.model.Song
import com.choisto.player.data.network.SubsonicApi
import com.choisto.player.data.network.dto.toDomain
import com.choisto.player.data.network.subsonicCall

data class ArtistDetail(val artist: Artist, val albums: List<Album>)
data class AlbumDetail(val album: Album, val songs: List<Song>)

class LibraryRepository(
    private val api: SubsonicApi,
) {
    suspend fun getArtists(): Result<List<Artist>> =
        subsonicCall({ api.getArtists() }) { response ->
            response.artists?.index
                ?.flatMap { it.artist }
                ?.map { it.toDomain() }
                ?: emptyList()
        }

    suspend fun getArtist(id: String): Result<ArtistDetail> =
        subsonicCall({ api.getArtist(id) }) { response ->
            val dto = response.artist ?: error("Missing artist in response")
            ArtistDetail(dto.toDomain(), dto.album.map { it.toDomain() })
        }

    /** Biographie brute (HTML de Last.fm compris) ou null si l'artiste n'en a pas. */
    suspend fun getArtistBiography(id: String): Result<String?> =
        subsonicCall({ api.getArtistInfo2(id) }) { response ->
            response.artistInfo2?.biography
                ?.replace(Regex("<a href=\"[^\"]*\">[^<]*</a>"), "")
                ?.replace(Regex("<[^>]+>"), "")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }

    /** Titres populaires (classement Last.fm via Navidrome) ; liste vide si inconnus. */
    suspend fun getTopSongs(artistName: String, count: Int = 5): Result<List<Song>> =
        subsonicCall({ api.getTopSongs(artist = artistName, count = count) }) { response ->
            response.topSongs?.song?.map { it.toDomain() } ?: emptyList()
        }

    suspend fun getAlbum(id: String): Result<AlbumDetail> =
        subsonicCall({ api.getAlbum(id) }) { response ->
            val dto = response.album ?: error("Missing album in response")
            AlbumDetail(dto.toDomain(), dto.song.map { it.toDomain() })
        }

    suspend fun getAlbumList(type: String, size: Int = 100, offset: Int = 0): Result<List<Album>> =
        subsonicCall({ api.getAlbumList2(type = type, size = size, offset = offset) }) { response ->
            response.albumList2?.album?.map { it.toDomain() } ?: emptyList()
        }

    suspend fun getSongs(offset: Int = 0, limit: Int = SONGS_PAGE_SIZE): Result<List<Song>> =
        subsonicCall({
            api.search3(query = "", artistCount = 0, albumCount = 0, songCount = limit, songOffset = offset)
        }) { response ->
            response.searchResult3?.song?.map { it.toDomain() } ?: emptyList()
        }

    suspend fun starAlbum(albumId: String): Result<Unit> =
        subsonicCall({ api.starAlbum(albumId) }) {}

    suspend fun unstarAlbum(albumId: String): Result<Unit> =
        subsonicCall({ api.unstarAlbum(albumId) }) {}

    suspend fun starArtist(artistId: String): Result<Unit> =
        subsonicCall({ api.starArtist(artistId) }) {}

    suspend fun unstarArtist(artistId: String): Result<Unit> =
        subsonicCall({ api.unstarArtist(artistId) }) {}

    suspend fun starSong(songId: String): Result<Unit> =
        subsonicCall({ api.starSong(songId) }) {}

    suspend fun unstarSong(songId: String): Result<Unit> =
        subsonicCall({ api.unstarSong(songId) }) {}

    suspend fun getSong(id: String): Result<Song> =
        subsonicCall({ api.getSong(id) }) { response ->
            val dto = response.song ?: error("Missing song in response")
            dto.toDomain()
        }

    /** Toutes les chansons aimées (starred côté serveur), pour l'écran « Titres aimés ». */
    suspend fun getStarredSongs(): Result<List<Song>> =
        subsonicCall({ api.getStarred2() }) { response ->
            response.starred2?.song?.map { it.toDomain() } ?: emptyList()
        }

    companion object {
        /** Page size for "load more" in the Songs tab — also the initial page loaded on open. */
        const val SONGS_PAGE_SIZE = 200

        /** Page size for "load more" in the Albums grid — also the initial page loaded on open. */
        const val ALBUMS_PAGE_SIZE = 100
    }
}
