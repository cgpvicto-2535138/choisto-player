package com.choisto.player.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.choisto.player.data.model.Song

/**
 * Metadata mirror for songs the user has downloaded. Media3's DownloadManager owns the bytes
 * and download state; this table just keeps enough metadata to render the Downloads screen and
 * build playable items offline (when the network/library API is unreachable).
 */
@Entity(tableName = "downloaded_songs")
data class DownloadedSongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val album: String?,
    val albumId: String?,
    val artist: String?,
    val artistId: String?,
    val coverArt: String?,
    val durationSeconds: Int,
    val track: Int?,
    val discNumber: Int?,
    val year: Int?,
    val suffix: String?,
    val contentType: String?,
)

fun Song.toEntity() = DownloadedSongEntity(
    id = id,
    title = title,
    album = album,
    albumId = albumId,
    artist = artist,
    artistId = artistId,
    coverArt = coverArt,
    durationSeconds = durationSeconds,
    track = track,
    discNumber = discNumber,
    year = year,
    suffix = suffix,
    contentType = contentType,
)

fun DownloadedSongEntity.toDomain() = Song(
    id = id,
    title = title,
    album = album,
    albumId = albumId,
    artist = artist,
    artistId = artistId,
    coverArt = coverArt,
    durationSeconds = durationSeconds,
    track = track,
    discNumber = discNumber,
    year = year,
    suffix = suffix,
    contentType = contentType,
)
