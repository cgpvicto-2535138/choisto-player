package com.choisto.player.ui.library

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.choisto.player.AppContainer
import com.choisto.player.data.model.Song
import com.choisto.player.data.repository.LibraryRepository
import com.choisto.player.playback.PlayerController
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.ErrorBox
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.LoadingBox
import com.choisto.player.ui.common.SongRow
import com.choisto.player.ui.common.clickableRow
import com.choisto.player.ui.common.formatDuration
import com.choisto.player.ui.common.toLoadState
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import com.choisto.player.ui.theme.NocturneVioletMid as VioletMid
import kotlinx.coroutines.launch

class LikedSongsViewModel(
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    var state by mutableStateOf<LoadState<List<Song>>>(LoadState.Loading)
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = LoadState.Loading
            state = libraryRepository.getStarredSongs().toLoadState()
        }
    }

    /** Unliking here removes the row immediately, like Spotify's Liked Songs list. */
    fun unlike(songId: String) {
        val current = (state as? LoadState.Success)?.data ?: return
        state = LoadState.Success(current.filterNot { it.id == songId })
        viewModelScope.launch {
            libraryRepository.unstarSong(songId)
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { LikedSongsViewModel(container.libraryRepository) }
        }
    }
}

@Composable
fun LikedSongsScreen(onBack: () -> Unit) {
    val container = LocalAppContainer.current
    val viewModel: LikedSongsViewModel = viewModel(factory = LikedSongsViewModel.factory(container))
    val state = viewModel.state

    Scaffold(
        containerColor = ScreenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        when (val s = state) {
            is LoadState.Loading -> LoadingBox(Modifier.padding(padding))
            is LoadState.Error -> ErrorBox(s.message, Modifier.padding(padding), onRetry = viewModel::load)
            is LoadState.Success -> LikedSongsContent(
                songs = s.data,
                playerController = container.playerController,
                onBack = onBack,
                onToggleLike = viewModel::unlike,
                bottomInset = padding.calculateBottomPadding(),
            )
        }
    }
}

@Composable
private fun LikedSongsContent(
    songs: List<Song>,
    playerController: PlayerController,
    onBack: () -> Unit,
    onToggleLike: (String) -> Unit,
    bottomInset: Dp,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            LikedSongsHero(
                count = songs.size,
                totalDurationSeconds = songs.sumOf { it.durationSeconds },
                onBack = onBack,
                onPlayAll = { playerController.playSongs(songs, 0) },
                onShuffle = { playerController.playSongs(songs.shuffled(), 0) },
            )
        }
        if (songs.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    Text("Aucun titre aimé pour l'instant.", color = TextMuted, fontSize = 14.sp)
                }
            }
        } else {
            itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                SongRow(
                    title = song.title,
                    subtitle = song.artist,
                    coverArtId = song.coverArt,
                    durationSeconds = song.durationSeconds,
                    liked = true,
                    onToggleLike = { onToggleLike(song.id) },
                    modifier = Modifier.clickableRow { playerController.playSongs(songs, index) },
                )
            }
        }
        item { Spacer(Modifier.height(bottomInset + 24.dp)) }
    }
}

/** En-tête façon Spotify « Titres likés » : dégradé violet + gros cœur au lieu d'une mosaïque de pochettes. */
@Composable
private fun LikedSongsHero(
    count: Int,
    totalDurationSeconds: Int,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to VioletDeep,
                        0.6f to VioletMid.copy(alpha = 0.55f),
                        1.0f to ScreenBg,
                    ),
                ),
        )
        androidx.compose.material3.Icon(
            Icons.Filled.Favorite,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.16f),
            modifier = Modifier
                .align(Alignment.Center)
                .width(140.dp)
                .height(140.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            CircleGhostButton(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onClick = onBack)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, bottom = 20.dp),
        ) {
            Text(
                "Titres aimés",
                color = TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
            )
            Spacer(Modifier.height(6.dp))
            val meta = buildString {
                append(if (count > 1) "$count titres" else "$count titre")
                if (totalDurationSeconds > 0) append(" · ").append(formatDuration(totalDurationSeconds))
            }
            Text(meta, color = TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (count > 0) {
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
