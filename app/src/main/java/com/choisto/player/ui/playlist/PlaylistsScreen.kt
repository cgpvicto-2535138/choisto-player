package com.choisto.player.ui.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.choisto.player.AppContainer
import com.choisto.player.data.model.Playlist
import com.choisto.player.data.repository.PlaylistRepository
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.ErrorBox
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.LoadingBox
import com.choisto.player.ui.common.SongRow
import com.choisto.player.ui.common.clickableRow
import com.choisto.player.ui.common.toLoadState
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import com.choisto.player.ui.theme.NocturneVioletMid as VioletMid
import kotlinx.coroutines.launch

class PlaylistsViewModel(
    private val playlistRepository: PlaylistRepository,
) : ViewModel() {

    var state by mutableStateOf<LoadState<List<Playlist>>>(LoadState.Loading)
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = LoadState.Loading
            state = playlistRepository.getPlaylists().toLoadState()
        }
    }

    fun create(name: String) {
        viewModelScope.launch {
            playlistRepository.createPlaylist(name)
            load()
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { PlaylistsViewModel(container.playlistRepository) }
        }
    }
}

@Composable
fun PlaylistsScreen(
    onPlaylistClick: (String) -> Unit,
    onLikedSongsClick: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: PlaylistsViewModel = viewModel(factory = PlaylistsViewModel.factory(container))
    val state = viewModel.state
    var showCreate by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ScreenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 22.dp, end = 16.dp, top = 10.dp, bottom = 12.dp),
            ) {
                Text(
                    "Playlists",
                    color = TextPrimary,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { showCreate = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Nouvelle playlist", tint = TextPrimary, modifier = Modifier.size(22.dp))
                }
            }
            when (val s = state) {
                is LoadState.Loading -> LoadingBox()
                is LoadState.Error -> ErrorBox(s.message, onRetry = viewModel::load)
                is LoadState.Success -> {
                    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                        item { LikedSongsRow(onClick = onLikedSongsClick) }
                        if (s.data.isEmpty()) {
                            item {
                                Text(
                                    "Aucune playlist.",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        } else {
                            items(s.data, key = { it.id }) { playlist ->
                                SongRow(
                                    title = playlist.name,
                                    subtitle = if (playlist.songCount > 1) "${playlist.songCount} titres" else "${playlist.songCount} titre",
                                    coverArtId = playlist.coverArt,
                                    modifier = Modifier.clickableRow { onPlaylistClick(playlist.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreatePlaylistDialog(
            onDismiss = { showCreate = false },
            onCreate = { name -> viewModel.create(name); showCreate = false },
        )
    }
}

/** Entrée épinglée façon Spotify : une tuile dégradée à cœur plutôt qu'une pochette. */
@Composable
private fun LikedSongsRow(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickableRow(onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(VioletDeep, VioletMid))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text("Titres aimés", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
