package com.choisto.player.data.model

/**
 * Domain models used by repositories, view models and UI.
 *
 * Kept deliberately flat and separate from the network DTOs so the UI never
 * depends on Subsonic's JSON quirks. All ids are [String] because Navidrome
 * uses hash/UUID-style ids, never integers.
 */

data class Artist(
    val id: String,
    val name: String,
    val albumCount: Int = 0,
    val coverArt: String? = null,
    val starred: Boolean = false,
)

data class Album(
    val id: String,
    val name: String,
    val artist: String? = null,
    val artistId: String? = null,
    val coverArt: String? = null,
    val songCount: Int = 0,
    val durationSeconds: Int = 0,
    val year: Int? = null,
    val genre: String? = null,
    val starred: Boolean = false,
)

data class Song(
    val id: String,
    val title: String,
    val album: String? = null,
    val albumId: String? = null,
    val artist: String? = null,
    val artistId: String? = null,
    val coverArt: String? = null,
    val durationSeconds: Int = 0,
    val track: Int? = null,
    val discNumber: Int? = null,
    val year: Int? = null,
    val suffix: String? = null,
    val contentType: String? = null,
    val comment: String? = null,
    val starred: Boolean = false,
) {
    /** Navidrome carries the file's COMMENT tag verbatim; rippers stamp it with "AccurateRip". */
    val isAccurateRip: Boolean get() = comment?.contains("AccurateRip", ignoreCase = true) == true
}

data class Playlist(
    val id: String,
    val name: String,
    val owner: String? = null,
    val comment: String? = null,
    val isPublic: Boolean = false,
    val songCount: Int = 0,
    val durationSeconds: Int = 0,
    val coverArt: String? = null,
)
