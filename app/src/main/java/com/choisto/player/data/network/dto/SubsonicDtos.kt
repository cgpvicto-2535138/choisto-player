package com.choisto.player.data.network.dto

import com.choisto.player.data.model.Album
import com.choisto.player.data.model.Artist
import com.choisto.player.data.model.Playlist
import com.choisto.player.data.model.Song
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Subsonic JSON wire format (requested with `f=json`). Every response is wrapped in a
 * top-level `subsonic-response` object. Unknown keys are ignored by the [Json] config,
 * so only the fields we actually use are declared here.
 */
@Serializable
data class SubsonicEnvelope(
    @SerialName("subsonic-response") val response: SubsonicResponse,
)

@Serializable
data class SubsonicResponse(
    val status: String = "failed",
    val version: String? = null,
    val type: String? = null,
    val serverVersion: String? = null,
    val error: SubsonicError? = null,
    // Endpoint-specific payloads (only one is populated per response).
    val artists: ArtistsContainerDto? = null,
    val artist: ArtistDetailDto? = null,
    val artistInfo2: ArtistInfo2Dto? = null,
    val topSongs: TopSongsDto? = null,
    val album: AlbumDetailDto? = null,
    val albumList2: AlbumList2Dto? = null,
    val searchResult3: SearchResult3Dto? = null,
    val playlists: PlaylistsContainerDto? = null,
    val playlist: PlaylistDetailDto? = null,
    val song: SongDto? = null,
    val starred2: Starred2Dto? = null,
) {
    val isOk: Boolean get() = status == "ok"
}

@Serializable
data class SubsonicError(
    val code: Int = -1,
    val message: String? = null,
)

@Serializable
data class ArtistsContainerDto(
    val index: List<ArtistIndexDto> = emptyList(),
)

@Serializable
data class ArtistIndexDto(
    val name: String = "",
    val artist: List<ArtistDto> = emptyList(),
)

@Serializable
data class ArtistDto(
    val id: String,
    val name: String = "",
    val albumCount: Int = 0,
    val coverArt: String? = null,
    val starred: String? = null,
)

@Serializable
data class ArtistDetailDto(
    val id: String,
    val name: String = "",
    val albumCount: Int = 0,
    val coverArt: String? = null,
    val starred: String? = null,
    val album: List<AlbumDto> = emptyList(),
)

@Serializable
data class ArtistInfo2Dto(
    val biography: String? = null,
    val lastFmUrl: String? = null,
    val musicBrainzId: String? = null,
)

@Serializable
data class TopSongsDto(
    val song: List<SongDto> = emptyList(),
)

@Serializable
data class AlbumDto(
    val id: String,
    val name: String = "",
    val artist: String? = null,
    val artistId: String? = null,
    val coverArt: String? = null,
    val songCount: Int = 0,
    val duration: Int = 0,
    val year: Int? = null,
    val genre: String? = null,
    val starred: String? = null,
)

@Serializable
data class AlbumDetailDto(
    val id: String,
    val name: String = "",
    val artist: String? = null,
    val artistId: String? = null,
    val coverArt: String? = null,
    val songCount: Int = 0,
    val duration: Int = 0,
    val year: Int? = null,
    val genre: String? = null,
    val starred: String? = null,
    val song: List<SongDto> = emptyList(),
)

@Serializable
data class AlbumList2Dto(
    val album: List<AlbumDto> = emptyList(),
)

@Serializable
data class SongDto(
    val id: String,
    val title: String = "",
    val album: String? = null,
    val albumId: String? = null,
    val artist: String? = null,
    val artistId: String? = null,
    val coverArt: String? = null,
    val duration: Int = 0,
    val track: Int? = null,
    val discNumber: Int? = null,
    val year: Int? = null,
    val suffix: String? = null,
    val contentType: String? = null,
    val comment: String? = null,
    val starred: String? = null,
)

@Serializable
data class SearchResult3Dto(
    val artist: List<ArtistDto> = emptyList(),
    val album: List<AlbumDto> = emptyList(),
    val song: List<SongDto> = emptyList(),
)

@Serializable
data class Starred2Dto(
    val artist: List<ArtistDto> = emptyList(),
    val album: List<AlbumDto> = emptyList(),
    val song: List<SongDto> = emptyList(),
)

@Serializable
data class PlaylistsContainerDto(
    val playlist: List<PlaylistDto> = emptyList(),
)

@Serializable
data class PlaylistDto(
    val id: String,
    val name: String = "",
    val comment: String? = null,
    val owner: String? = null,
    @SerialName("public") val isPublic: Boolean = false,
    val songCount: Int = 0,
    val duration: Int = 0,
    val coverArt: String? = null,
)

@Serializable
data class PlaylistDetailDto(
    val id: String,
    val name: String = "",
    val comment: String? = null,
    val owner: String? = null,
    @SerialName("public") val isPublic: Boolean = false,
    val songCount: Int = 0,
    val duration: Int = 0,
    val coverArt: String? = null,
    val entry: List<SongDto> = emptyList(),
)

// --- DTO -> domain mappers ------------------------------------------------

fun ArtistDto.toDomain() = Artist(id = id, name = name, albumCount = albumCount, coverArt = coverArt, starred = starred != null)

fun ArtistDetailDto.toDomain() = Artist(id = id, name = name, albumCount = albumCount, coverArt = coverArt, starred = starred != null)

fun AlbumDto.toDomain() = Album(
    id = id,
    name = name,
    artist = artist,
    artistId = artistId,
    coverArt = coverArt,
    songCount = songCount,
    durationSeconds = duration,
    year = year,
    genre = genre,
    starred = starred != null,
)

fun AlbumDetailDto.toDomain() = Album(
    id = id,
    name = name,
    artist = artist,
    artistId = artistId,
    coverArt = coverArt,
    songCount = songCount,
    durationSeconds = duration,
    year = year,
    genre = genre,
    starred = starred != null,
)

fun SongDto.toDomain() = Song(
    id = id,
    title = title,
    album = album,
    albumId = albumId,
    artist = artist,
    artistId = artistId,
    coverArt = coverArt,
    durationSeconds = duration,
    track = track,
    discNumber = discNumber,
    year = year,
    suffix = suffix,
    contentType = contentType,
    comment = comment,
    starred = starred != null,
)

fun PlaylistDto.toDomain() = Playlist(
    id = id,
    name = name,
    owner = owner,
    comment = comment,
    isPublic = isPublic,
    songCount = songCount,
    durationSeconds = duration,
    coverArt = coverArt,
)

fun PlaylistDetailDto.toDomain() = Playlist(
    id = id,
    name = name,
    owner = owner,
    comment = comment,
    isPublic = isPublic,
    songCount = songCount,
    durationSeconds = duration,
    coverArt = coverArt,
)
