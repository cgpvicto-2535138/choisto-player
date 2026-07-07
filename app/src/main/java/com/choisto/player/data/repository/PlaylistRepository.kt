package com.choisto.player.data.repository

import com.choisto.player.data.model.Playlist
import com.choisto.player.data.model.Song
import com.choisto.player.data.network.SubsonicApi
import com.choisto.player.data.network.dto.toDomain
import com.choisto.player.data.network.subsonicCall

data class PlaylistDetail(val playlist: Playlist, val songs: List<Song>)

class PlaylistRepository(
    private val api: SubsonicApi,
) {
    suspend fun getPlaylists(): Result<List<Playlist>> =
        subsonicCall({ api.getPlaylists() }) { response ->
            response.playlists?.playlist?.map { it.toDomain() } ?: emptyList()
        }

    suspend fun getPlaylist(id: String): Result<PlaylistDetail> =
        subsonicCall({ api.getPlaylist(id) }) { response ->
            val dto = response.playlist ?: error("Missing playlist in response")
            PlaylistDetail(dto.toDomain(), dto.entry.map { it.toDomain() })
        }

    suspend fun createPlaylist(name: String, songIds: List<String> = emptyList()): Result<Unit> =
        subsonicCall({ api.createPlaylist(name = name, songIds = songIds) }) { }

    suspend fun addToPlaylist(playlistId: String, songIds: List<String>): Result<Unit> =
        subsonicCall({ api.updatePlaylist(playlistId = playlistId, songIdsToAdd = songIds) }) { }

    suspend fun removeFromPlaylist(playlistId: String, songIndices: List<Int>): Result<Unit> =
        subsonicCall(
            { api.updatePlaylist(playlistId = playlistId, songIndicesToRemove = songIndices) },
        ) { }

    suspend fun renamePlaylist(playlistId: String, name: String): Result<Unit> =
        subsonicCall({ api.updatePlaylist(playlistId = playlistId, name = name) }) { }

    suspend fun deletePlaylist(id: String): Result<Unit> =
        subsonicCall({ api.deletePlaylist(id) }) { }
}
