package com.choisto.player.ui.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.choisto.player.AppContainer
import com.choisto.player.data.repository.PlaylistDetail
import com.choisto.player.data.repository.PlaylistRepository
import com.choisto.player.playback.PlayerController
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.AlbumArt
import com.choisto.player.ui.common.ErrorBox
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.LoadingBox
import com.choisto.player.ui.common.SongRow
import com.choisto.player.ui.common.clickableRow
import com.choisto.player.ui.common.formatDuration
import com.choisto.player.ui.common.toLoadState
import com.choisto.player.ui.library.CircleGhostButton
import com.choisto.player.ui.library.PlayFab
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import kotlinx.coroutines.launch

class PlaylistDetailViewModel(
    private val playlistRepository: PlaylistRepository,
    private val playlistId: String,
) : ViewModel() {

    var state by mutableStateOf<LoadState<PlaylistDetail>>(LoadState.Loading)
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = LoadState.Loading
            state = playlistRepository.getPlaylist(playlistId).toLoadState()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlistId)
            onDeleted()
        }
    }

    fun removeSongAt(index: Int) {
        viewModelScope.launch {
            playlistRepository.removeFromPlaylist(playlistId, listOf(index))
            load()
        }
    }

    companion object {
        fun factory(container: AppContainer, playlistId: String) = viewModelFactory {
            initializer { PlaylistDetailViewModel(container.playlistRepository, playlistId) }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: PlaylistDetailViewModel =
        viewModel(factory = PlaylistDetailViewModel.factory(container, playlistId))
    val state = viewModel.state

    Scaffold(
        containerColor = ScreenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        when (val s = state) {
            is LoadState.Loading -> LoadingBox(Modifier.padding(padding))
            is LoadState.Error -> ErrorBox(s.message, Modifier.padding(padding), onRetry = viewModel::load)
            is LoadState.Success -> PlaylistContent(
                detail = s.data,
                playerController = container.playerController,
                onBack = onBack,
                onDelete = { viewModel.delete(onDeleted = onBack) },
                onRemoveSongAt = viewModel::removeSongAt,
                bottomInset = padding.calculateBottomPadding(),
            )
        }
    }
}

@Composable
private fun PlaylistContent(
    detail: PlaylistDetail,
    playerController: PlayerController,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onRemoveSongAt: (Int) -> Unit,
    bottomInset: androidx.compose.ui.unit.Dp,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            PlaylistHero(
                detail = detail,
                onBack = onBack,
                onDelete = onDelete,
                onPlayAll = { playerController.playSongs(detail.songs, 0) },
                onShuffle = { playerController.playSongs(detail.songs.shuffled(), 0) },
            )
        }
        itemsIndexed(detail.songs, key = { index, song -> "$index-${song.id}" }) { index, song ->
            SongRow(
                title = song.title,
                subtitle = song.artist,
                coverArtId = song.coverArt,
                durationSeconds = song.durationSeconds,
                modifier = Modifier.clickableRow { playerController.playSongs(detail.songs, index) },
                trailing = {
                    IconButton(onClick = { onRemoveSongAt(index) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Retirer", tint = TextFaint)
                    }
                },
            )
        }
        item { Spacer(Modifier.height(bottomInset + 24.dp)) }
    }
}

/** En-tête immersif façon album : mosaïque de la playlist plein cadre, dégradé, actions. */
@Composable
private fun PlaylistHero(
    detail: PlaylistDetail,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
    ) {
        AlbumArt(
            coverArtId = detail.playlist.coverArt,
            modifier = Modifier.fillMaxSize(),
            sizePx = 900,
            shape = RoundedCornerShape(0.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.45f),
                        0.25f to Color.Transparent,
                        0.55f to Color.Transparent,
                        0.80f to VioletDeep.copy(alpha = 0.35f),
                        1.0f to ScreenBg,
                    ),
                ),
        )

        // Barre supérieure transparente : retour + suppression.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            CircleGhostButton(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onClick = onBack)
            Spacer(Modifier.weight(1f))
            CircleGhostButton(Icons.Filled.Delete, "Supprimer la playlist", tint = TextMuted, onClick = onDelete)
        }

        // Bloc titre + actions en bas.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, bottom = 20.dp),
        ) {
            Text(
                detail.playlist.name,
                color = TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                lineHeight = 38.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            val meta = buildString {
                append(if (detail.songs.size > 1) "${detail.songs.size} titres" else "${detail.songs.size} titre")
                val total = detail.songs.sumOf { it.durationSeconds }
                if (total > 0) append(" · ").append(formatDuration(total))
            }
            Text(
                meta,
                color = TextMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            if (detail.songs.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PlayFab(onPlayAll)
                    Spacer(Modifier.width(12.dp))
                    CircleGhostButton(Icons.Filled.Shuffle, "Aléatoire", onClick = onShuffle)
                }
            }
        }
    }
}
