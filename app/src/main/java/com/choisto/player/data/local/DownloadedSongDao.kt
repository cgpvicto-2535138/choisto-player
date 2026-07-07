package com.choisto.player.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadedSongDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(song: DownloadedSongEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(songs: List<DownloadedSongEntity>)

    @Query("DELETE FROM downloaded_songs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloaded_songs")
    suspend fun clear()

    @Query("SELECT * FROM downloaded_songs ORDER BY artist, album, discNumber, track")
    fun observeAll(): Flow<List<DownloadedSongEntity>>

    @Query("SELECT id FROM downloaded_songs")
    fun observeAllIds(): Flow<List<String>>

    @Query("SELECT * FROM downloaded_songs WHERE id = :id")
    suspend fun getById(id: String): DownloadedSongEntity?
}
