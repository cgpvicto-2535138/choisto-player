package com.choisto.player.data.network

import com.choisto.player.data.network.dto.SubsonicEnvelope
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit interface for the JSON Subsonic endpoints. Auth params and the real host are added
 * by [SubsonicAuthInterceptor], so methods use a relative `rest/...` path and only declare
 * their own query parameters.
 */
interface SubsonicApi {

    @GET("rest/ping.view")
    suspend fun ping(): SubsonicEnvelope

    @GET("rest/getArtists.view")
    suspend fun getArtists(): SubsonicEnvelope

    @GET("rest/getArtist.view")
    suspend fun getArtist(@Query("id") id: String): SubsonicEnvelope

    /** Biographie + liens (souvent récupérés depuis Last.fm par Navidrome). */
    @GET("rest/getArtistInfo2.view")
    suspend fun getArtistInfo2(@Query("id") id: String): SubsonicEnvelope

    /** Titres les plus écoutés d'un artiste (classement Last.fm). Prend le *nom*, pas l'id. */
    @GET("rest/getTopSongs.view")
    suspend fun getTopSongs(
        @Query("artist") artist: String,
        @Query("count") count: Int = 5,
    ): SubsonicEnvelope

    @GET("rest/getAlbum.view")
    suspend fun getAlbum(@Query("id") id: String): SubsonicEnvelope

    /**
     * @param type one of: newest, recent, frequent, random, alphabeticalByName, alphabeticalByArtist, starred
     */
    @GET("rest/getAlbumList2.view")
    suspend fun getAlbumList2(
        @Query("type") type: String,
        @Query("size") size: Int = 50,
        @Query("offset") offset: Int = 0,
    ): SubsonicEnvelope

    @GET("rest/search3.view")
    suspend fun search3(
        @Query("query") query: String,
        @Query("artistCount") artistCount: Int = 20,
        @Query("artistOffset") artistOffset: Int = 0,
        @Query("albumCount") albumCount: Int = 20,
        @Query("albumOffset") albumOffset: Int = 0,
        @Query("songCount") songCount: Int = 50,
        @Query("songOffset") songOffset: Int = 0,
    ): SubsonicEnvelope

    @GET("rest/getPlaylists.view")
    suspend fun getPlaylists(): SubsonicEnvelope

    @GET("rest/getPlaylist.view")
    suspend fun getPlaylist(@Query("id") id: String): SubsonicEnvelope

    @GET("rest/createPlaylist.view")
    suspend fun createPlaylist(
        @Query("name") name: String,
        @Query("songId") songIds: List<String> = emptyList(),
    ): SubsonicEnvelope

    /** Add songs to / rename an existing playlist. */
    @GET("rest/updatePlaylist.view")
    suspend fun updatePlaylist(
        @Query("playlistId") playlistId: String,
        @Query("name") name: String? = null,
        @Query("songIdToAdd") songIdsToAdd: List<String> = emptyList(),
        @Query("songIndexToRemove") songIndicesToRemove: List<Int> = emptyList(),
    ): SubsonicEnvelope

    @GET("rest/deletePlaylist.view")
    suspend fun deletePlaylist(@Query("id") id: String): SubsonicEnvelope

    @GET("rest/star.view")
    suspend fun starAlbum(@Query("albumId") albumId: String): SubsonicEnvelope

    @GET("rest/unstar.view")
    suspend fun unstarAlbum(@Query("albumId") albumId: String): SubsonicEnvelope

    @GET("rest/star.view")
    suspend fun starArtist(@Query("artistId") artistId: String): SubsonicEnvelope

    @GET("rest/unstar.view")
    suspend fun unstarArtist(@Query("artistId") artistId: String): SubsonicEnvelope

    @GET("rest/star.view")
    suspend fun starSong(@Query("id") id: String): SubsonicEnvelope

    @GET("rest/unstar.view")
    suspend fun unstarSong(@Query("id") id: String): SubsonicEnvelope

    @GET("rest/getSong.view")
    suspend fun getSong(@Query("id") id: String): SubsonicEnvelope

    /** Everything starred at once (artists, albums, songs) — backs the Liked Songs screen. */
    @GET("rest/getStarred2.view")
    suspend fun getStarred2(): SubsonicEnvelope
}
