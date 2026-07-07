package com.choisto.player.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.choisto.player.AppContainer
import com.choisto.player.data.repository.AlbumDetail
import com.choisto.player.data.repository.LibraryRepository
import com.choisto.player.download.DownloadStatus
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.AlbumArt
import com.choisto.player.ui.common.ErrorBox
import com.choisto.player.ui.common.LikeCircleButton
import com.choisto.player.ui.common.LikeHeartIcon
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.LoadingBox
import com.choisto.player.ui.common.formatDuration
import com.choisto.player.ui.common.toLoadState
import com.choisto.player.ui.playlist.AddToPlaylistDialog
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import kotlinx.coroutines.launch

class AlbumViewModel(
    private val libraryRepository: LibraryRepository,
    private val albumId: String,
) : ViewModel() {

    var state by mutableStateOf<LoadState<AlbumDetail>>(LoadState.Loading)
        private set

    var starred by mutableStateOf(false)
        private set

    var starredSongIds by mutableStateOf<Set<String>>(emptySet())
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = LoadState.Loading
            val result = libraryRepository.getAlbum(albumId).toLoadState()
            state = result
            val detail = (result as? LoadState.Success)?.data
            starred = detail?.album?.starred ?: false
            starredSongIds = detail?.songs?.filter { it.starred }?.map { it.id }?.toSet() ?: emptySet()
        }
    }

    fun toggleStar() {
        val newStarred = !starred
        starred = newStarred
        viewModelScope.launch {
            if (newStarred) libraryRepository.starAlbum(albumId)
            else libraryRepository.unstarAlbum(albumId)
        }
    }

    fun toggleSongStar(songId: String) {
        val nowStarred = songId !in starredSongIds
        starredSongIds = if (nowStarred) starredSongIds + songId else starredSongIds - songId
        viewModelScope.launch {
            if (nowStarred) libraryRepository.starSong(songId)
            else libraryRepository.unstarSong(songId)
        }
    }

    companion object {
        fun factory(container: AppContainer, albumId: String) = viewModelFactory {
            initializer { AlbumViewModel(container.libraryRepository, albumId) }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    albumId: String,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: AlbumViewModel =
        viewModel(factory = AlbumViewModel.factory(container, albumId))
    val state = viewModel.state
    val statuses by container.downloadTracker.statuses.collectAsStateWithLifecycle()
    var addToPlaylistSongs by remember { mutableStateOf<List<String>?>(null) }

    Scaffold(
        containerColor = ScreenBg,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
    ) { padding ->
        when (val s = state) {
            is LoadState.Loading -> LoadingBox(Modifier.padding(padding).background(ScreenBg))
            is LoadState.Error -> ErrorBox(s.message, Modifier.padding(padding).background(ScreenBg), onRetry = viewModel::load)
            is LoadState.Success -> {
                val detail = s.data
                LazyColumn(modifier = Modifier.fillMaxSize().background(ScreenBg)) {
                    item {
                        AlbumHero(
                            detail = detail,
                            starred = viewModel.starred,
                            onBack = onBack,
                            onPlayAll = { container.playerController.playSongs(detail.songs, 0) },
                            onDownloadAll = { container.downloadTracker.downloadAll(detail.songs) },
                            onToggleStar = viewModel::toggleStar,
                        )
                    }
                    itemsIndexed(detail.songs, key = { _, song -> song.id }) { index, song ->
                        AlbumSongRow(
                            trackNumber = index + 1,
                            title = song.title,
                            subtitle = song.artist,
                            durationSeconds = song.durationSeconds,
                            onClick = { container.playerController.playSongs(detail.songs, index) },
                            trailing = {
                                SongActions(
                                    status = statuses[song.id] ?: DownloadStatus.NONE,
                                    starred = song.id in viewModel.starredSongIds,
                                    onDownload = { container.downloadTracker.download(song) },
                                    onRemoveDownload = { container.downloadTracker.remove(song.id) },
                                    onAddToPlaylist = { addToPlaylistSongs = listOf(song.id) },
                                    onToggleStar = { viewModel.toggleSongStar(song.id) },
                                )
                            },
                        )
                    }
                    item { Spacer(Modifier.height(padding.calculateBottomPadding() + 24.dp)) }
                }
            }
        }
    }

    addToPlaylistSongs?.let { songIds ->
        AddToPlaylistDialog(songIds = songIds, onDismiss = { addToPlaylistSongs = null })
    }
}

/** En-tête immersif : pochette plein cadre, dégradé, titre en surimpression, actions. */
@Composable
private fun AlbumHero(
    detail: AlbumDetail,
    starred: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onDownloadAll: () -> Unit,
    onToggleStar: () -> Unit,
) {
    val album = detail.album
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(420.dp),
    ) {
        AlbumArt(
            coverArtId = album.coverArt,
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

        // Barre supérieure transparente : retour + menu.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            CircleGhostButton(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onClick = onBack)
        }

        // Bloc titre + actions en bas.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, bottom = 20.dp),
        ) {
            Text(
                album.name,
                color = TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                lineHeight = 38.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!album.artist.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    album.artist,
                    color = TextPrimary.copy(alpha = 0.9f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            val meta = buildString {
                album.year?.let { append(it).append(" · ") }
                append("${detail.songs.size} titres")
                val total = detail.songs.sumOf { it.durationSeconds }
                if (total > 0) append(" · ").append(formatDuration(total))
            }
            Text(
                meta,
                color = TextMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayFab(onPlayAll)
                Spacer(Modifier.width(12.dp))
                LikeCircleButton(liked = starred, onToggle = onToggleStar)
                Spacer(Modifier.width(12.dp))
                CircleGhostButton(Icons.Filled.Download, "Télécharger", onClick = onDownloadAll)
            }
        }
    }
}

/** Ligne de titre façon Spotify : numéro de piste au lieu d'une vignette. */
@Composable
private fun AlbumSongRow(
    trackNumber: Int,
    title: String,
    subtitle: String?,
    durationSeconds: Int?,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$trackNumber",
            color = TextFaint,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(26.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (durationSeconds != null && durationSeconds > 0) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = formatDuration(durationSeconds),
                color = TextFaint,
                fontSize = 12.sp,
            )
        }
        trailing()
    }
}

@Composable
fun SongActions(
    status: DownloadStatus,
    starred: Boolean,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleStar: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        when (status) {
            DownloadStatus.COMPLETED ->
                Icon(Icons.Filled.DownloadDone, contentDescription = "Téléchargé", tint = TextMuted, modifier = Modifier.size(18.dp))
            DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED ->
                Icon(Icons.Filled.Downloading, contentDescription = "En cours", tint = TextMuted, modifier = Modifier.size(18.dp))
            else -> {}
        }
        Spacer(Modifier.width(4.dp))
        LikeHeartIcon(
            liked = starred,
            onToggle = onToggleStar,
            modifier = Modifier.size(20.dp),
            iconSize = 20.dp,
            unlikedTint = TextMuted,
        )
        Spacer(Modifier.width(10.dp))
        Box {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = "Plus",
                tint = TextMuted,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { menuOpen = true },
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Ajouter à une playlist") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null) },
                    onClick = { menuOpen = false; onAddToPlaylist() },
                )
                if (status == DownloadStatus.COMPLETED) {
                    DropdownMenuItem(
                        text = { Text("Supprimer le téléchargement") },
                        onClick = { menuOpen = false; onRemoveDownload() },
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("Télécharger") },
                        onClick = { menuOpen = false; onDownload() },
                    )
                }
            }
        }
    }
}
