package com.choisto.player.download

import android.content.Context
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import com.choisto.player.data.local.DownloadedSongDao
import com.choisto.player.data.local.toDomain
import com.choisto.player.data.local.toEntity
import com.choisto.player.data.model.Song
import kotlinx.coroutines.flow.Flow
import com.choisto.player.data.network.SubsonicUrlBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Thin wrapper over Media3's [DownloadManager] that exposes per-song download state as a
 * [StateFlow] for the UI and mirrors song metadata into Room so downloads survive offline.
 * DownloadManager remains the source of truth for the bytes and the download lifecycle.
 */
@OptIn(markerClass = [UnstableApi::class])
class DownloadTracker(
    context: Context,
    private val downloadManager: DownloadManager,
    private val dao: DownloadedSongDao,
    private val urlBuilder: SubsonicUrlBuilder,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext

    // Raw Media3 download state — kept private so the unstable Download type doesn't leak to UI.
    private val _downloads = MutableStateFlow<Map<String, Download>>(emptyMap())

    /** Stable per-song status map for the UI (keyed by song id). */
    val statuses: StateFlow<Map<String, DownloadStatus>> = _downloads
        .map { map -> map.mapValues { (_, download) -> download.toStatus() } }
        .stateIn(scope, SharingStarted.Eagerly, emptyMap())

    /** Songs the user has requested to download (metadata mirror), for the Downloads screen. */
    val downloadedSongs: Flow<List<Song>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    init {
        scope.launch(Dispatchers.IO) {
            val initial = HashMap<String, Download>()
            downloadManager.downloadIndex.getDownloads().use { cursor ->
                while (cursor.moveToNext()) {
                    val download = cursor.download
                    initial[download.request.id] = download
                }
            }
            _downloads.value = initial
        }

        downloadManager.addListener(object : DownloadManager.Listener {
            override fun onDownloadChanged(
                downloadManager: DownloadManager,
                download: Download,
                finalException: Exception?,
            ) {
                _downloads.update { it + (download.request.id to download) }
            }

            override fun onDownloadRemoved(downloadManager: DownloadManager, download: Download) {
                _downloads.update { it - download.request.id }
            }
        })
    }

    fun stateOf(songId: String): Int? = _downloads.value[songId]?.state

    fun isDownloaded(songId: String): Boolean =
        _downloads.value[songId]?.state == Download.STATE_COMPLETED

    fun download(song: Song) {
        scope.launch(Dispatchers.IO) { dao.upsert(song.toEntity()) }
        val uri = urlBuilder.streamUrl(song.id)?.toUri() ?: return
        val request = DownloadRequest.Builder(song.id, uri)
            .setCustomCacheKey(song.id)
            .build()
        DownloadService.sendAddDownload(appContext, ChoistoDownloadService::class.java, request, false)
    }

    fun downloadAll(songs: List<Song>) = songs.forEach(::download)

    fun remove(songId: String) {
        DownloadService.sendRemoveDownload(appContext, ChoistoDownloadService::class.java, songId, false)
        scope.launch(Dispatchers.IO) { dao.deleteById(songId) }
    }

    private fun Download.toStatus(): DownloadStatus = when (state) {
        Download.STATE_COMPLETED -> DownloadStatus.COMPLETED
        Download.STATE_DOWNLOADING, Download.STATE_RESTARTING -> DownloadStatus.DOWNLOADING
        Download.STATE_QUEUED, Download.STATE_STOPPED -> DownloadStatus.QUEUED
        Download.STATE_FAILED -> DownloadStatus.FAILED
        else -> DownloadStatus.NONE
    }
}
