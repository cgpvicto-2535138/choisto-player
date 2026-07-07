package com.choisto.player.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.choisto.player.data.model.Song
import com.choisto.player.data.network.SubsonicUrlBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val isConnected: Boolean = false,
    val mediaId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val artworkUri: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    /** The audio format ExoPlayer is actually decoding right now — reflects any server-side
     * transcoding, unlike the library metadata which only describes the source file. */
    val audioCodec: String? = null,
    val audioBitrateKbps: Int? = null,
    val audioSampleRateHz: Int? = null,
    val audioChannels: Int? = null,
) {
    val hasCurrent: Boolean get() = mediaId != null
}

/** Short, human label for a Media3 audio [Format.sampleMimeType], e.g. "audio/flac" -> "FLAC". */
private fun audioCodecLabel(mimeType: String?): String? = when (mimeType) {
    null -> null
    MimeTypes.AUDIO_FLAC -> "FLAC"
    MimeTypes.AUDIO_MPEG, MimeTypes.AUDIO_MPEG_L1, MimeTypes.AUDIO_MPEG_L2 -> "MP3"
    MimeTypes.AUDIO_AAC -> "AAC"
    MimeTypes.AUDIO_OPUS -> "Opus"
    MimeTypes.AUDIO_VORBIS -> "Vorbis"
    MimeTypes.AUDIO_ALAC -> "ALAC"
    MimeTypes.AUDIO_TRUEHD -> "TrueHD"
    MimeTypes.AUDIO_AC3, MimeTypes.AUDIO_E_AC3, MimeTypes.AUDIO_E_AC3_JOC -> "AC3"
    else -> mimeType.substringAfterLast('/').uppercase()
}

/**
 * App-scoped bridge between the Compose UI and the [PlaybackService]'s MediaSession. Connects a
 * [MediaController], mirrors player state into [state], and exposes simple transport controls.
 */
class PlayerController(
    private val context: Context,
    private val urlBuilder: SubsonicUrlBuilder,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controller: MediaController? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncState()
        }
    }

    fun connect() {
        if (controller != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            controller = future.get().apply { addListener(listener) }
            syncState()
            startPositionTicker()
        }, ContextCompat.getMainExecutor(context))
    }

    fun playSongs(songs: List<Song>, startIndex: Int = 0) {
        val c = controller ?: return
        if (songs.isEmpty()) return
        val items = songs.map { it.toMediaItem(urlBuilder) }
        c.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
        c.prepare()
        c.play()
    }

    fun playSong(song: Song) = playSongs(listOf(song), 0)

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun stop() {
        controller?.stop()
        controller?.clearMediaItems()
    }

    fun release() {
        controller?.removeListener(listener)
        controller?.release()
        controller = null
    }

    private fun startPositionTicker() {
        scope.launch {
            while (true) {
                val c = controller
                if (c != null && c.isPlaying) {
                    _state.update {
                        it.copy(
                            positionMs = c.currentPosition.coerceAtLeast(0L),
                            durationMs = c.duration.takeIf { d -> d != C.TIME_UNSET } ?: 0L,
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun syncState() {
        val c = controller
        val item = c?.currentMediaItem
        val audioFormat = c?.currentTracks?.groups
            ?.firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
            ?.let { group -> (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { group.getTrackFormat(it) } }
        _state.update {
            it.copy(
                isConnected = c != null,
                mediaId = item?.mediaId,
                title = item?.mediaMetadata?.title?.toString(),
                artist = item?.mediaMetadata?.artist?.toString(),
                artworkUri = item?.mediaMetadata?.artworkUri?.toString(),
                isPlaying = c?.isPlaying ?: false,
                positionMs = c?.currentPosition?.coerceAtLeast(0L) ?: 0L,
                durationMs = c?.duration?.takeIf { d -> d != C.TIME_UNSET } ?: 0L,
                hasNext = c?.hasNextMediaItem() ?: false,
                hasPrevious = c?.hasPreviousMediaItem() ?: false,
                audioCodec = audioFormat?.let { f -> audioCodecLabel(f.sampleMimeType) },
                audioBitrateKbps = audioFormat?.bitrate?.takeIf { b -> b != Format.NO_VALUE }?.let { b -> b / 1000 },
                audioSampleRateHz = audioFormat?.sampleRate?.takeIf { r -> r != Format.NO_VALUE },
                audioChannels = audioFormat?.channelCount?.takeIf { ch -> ch != Format.NO_VALUE },
            )
        }
    }
}
