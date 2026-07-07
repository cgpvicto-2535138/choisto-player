package com.choisto.player.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.choisto.player.AppContainer
import com.choisto.player.data.model.Song
import com.choisto.player.data.repository.ArtistDetail
import com.choisto.player.data.repository.LibraryRepository
import com.choisto.player.playback.PlayerController
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.AlbumArt
import com.choisto.player.ui.common.ErrorBox
import com.choisto.player.ui.common.LikeCircleButton
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.LoadingBox
import com.choisto.player.ui.common.formatDuration
import com.choisto.player.ui.common.toLoadState
import com.choisto.player.ui.theme.NocturneElevSurface as ElevSurface
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneViolet as Violet
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

class ArtistViewModel(
    private val libraryRepository: LibraryRepository,
    private val playerController: PlayerController,
    private val artistId: String,
) : ViewModel() {

    var state by mutableStateOf<LoadState<ArtistDetail>>(LoadState.Loading)
        private set

    /** Biographie de l'artiste : `null` tant qu'elle charge ou si le serveur n'en a pas. */
    var biography by mutableStateOf<String?>(null)
        private set

    /** Titres populaires (Last.fm) : vide tant qu'ils chargent ou si l'artiste est inconnu. */
    var topSongs by mutableStateOf<List<Song>>(emptyList())
        private set

    var isPreparingPlayback by mutableStateOf(false)
        private set

    var starred by mutableStateOf(false)
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = LoadState.Loading
            biography = null
            topSongs = emptyList()
            val result = libraryRepository.getArtist(artistId).toLoadState()
            state = result
            starred = (result as? LoadState.Success)?.data?.artist?.starred ?: false
            // getTopSongs prend le nom de l'artiste : on enchaîne après la résolution,
            // dans la même coroutine (un seul écrivain pour topSongs).
            (result as? LoadState.Success)?.data?.artist?.name?.let { name ->
                topSongs = libraryRepository.getTopSongs(name).getOrNull().orEmpty()
            }
        }
        // Requête séparée : une bio manquante ou une erreur Last.fm ne doit jamais
        // faire échouer le chargement des albums.
        viewModelScope.launch {
            biography = libraryRepository.getArtistBiography(artistId).getOrNull()
        }
    }

    /** Lance la lecture des titres populaires à partir de celui touché. */
    fun playTopSong(index: Int) {
        if (index in topSongs.indices) playerController.playSongs(topSongs, index)
    }

    fun toggleStar() {
        val newStarred = !starred
        starred = newStarred
        viewModelScope.launch {
            if (newStarred) libraryRepository.starArtist(artistId)
            else libraryRepository.unstarArtist(artistId)
        }
    }

    /** Charge les titres de tous les albums de l'artiste puis lance la lecture. */
    fun playAll(shuffle: Boolean = false) {
        val detail = (state as? LoadState.Success)?.data ?: return
        if (detail.albums.isEmpty() || isPreparingPlayback) return
        viewModelScope.launch {
            isPreparingPlayback = true
            val songs: List<Song> = detail.albums
                .map { album -> viewModelScope.async { libraryRepository.getAlbum(album.id).getOrNull()?.songs.orEmpty() } }
                .awaitAll()
                .flatten()
                .let { if (shuffle) it.shuffled() else it }
            isPreparingPlayback = false
            if (songs.isNotEmpty()) playerController.playSongs(songs, 0)
        }
    }

    companion object {
        fun factory(container: AppContainer, artistId: String) = viewModelFactory {
            initializer { ArtistViewModel(container.libraryRepository, container.playerController, artistId) }
        }
    }
}

@Composable
fun ArtistDetailScreen(
    artistId: String,
    onAlbumClick: (String) -> Unit,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: ArtistViewModel =
        viewModel(factory = ArtistViewModel.factory(container, artistId))
    val state = viewModel.state

    Box(modifier = Modifier.fillMaxSize().background(ScreenBg)) {
        when (val s = state) {
            is LoadState.Loading -> LoadingBox()
            is LoadState.Error -> ErrorBox(s.message, onRetry = viewModel::load)
            is LoadState.Success -> ArtistContent(
                detail = s.data,
                biography = viewModel.biography,
                topSongs = viewModel.topSongs,
                isPreparingPlayback = viewModel.isPreparingPlayback,
                starred = viewModel.starred,
                onAlbumClick = onAlbumClick,
                onPlay = { viewModel.playAll(shuffle = false) },
                onShuffle = { viewModel.playAll(shuffle = true) },
                onToggleStar = viewModel::toggleStar,
                onTopSongClick = viewModel::playTopSong,
            )
        }

        // Bouton retour flottant, superposé à la photo comme sur Spotify.
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 12.dp, top = 8.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = TextPrimary)
        }
    }
}

@Composable
private fun ArtistContent(
    detail: ArtistDetail,
    biography: String?,
    topSongs: List<Song>,
    isPreparingPlayback: Boolean,
    starred: Boolean,
    onAlbumClick: (String) -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleStar: () -> Unit,
    onTopSongClick: (Int) -> Unit,
) {
    val artist = detail.artist
    // Les albums récents d'abord : sur une page artiste, la nouveauté prime sur
    // l'ordre serveur (alphabétique).
    val albums = remember(detail.albums) { detail.albums.sortedByDescending { it.year ?: 0 } }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // ── Héro plein cadre : photo de l'artiste, dégradé, nom en grand ──
        item(span = { GridItemSpan(maxLineSpan) }) {
            ArtistHero(
                artist = artist,
                isPreparingPlayback = isPreparingPlayback,
                starred = starred,
                onPlay = onPlay,
                onShuffle = onShuffle,
                onToggleStar = onToggleStar,
            )
        }
        // ── Titres populaires (Last.fm) : l'accès direct aux morceaux connus ──
        if (topSongs.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle("Titres populaires")
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    topSongs.forEachIndexed { index, song ->
                        TopSongRow(rank = index + 1, song = song, onClick = { onTopSongClick(index) })
                    }
                }
            }
        }
        // ── Titre de section « Albums » ──
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionTitle("Albums", count = albums.size)
        }
        if (albums.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "Aucun album.",
                    color = TextMuted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(20.dp),
                )
            }
        } else {
            items(albums, key = { it.id }) { album ->
                // L'année plutôt que l'artiste : répéter son nom sous chaque pochette
                // de sa propre page n'apporte rien.
                AlbumCard(
                    album,
                    onClick = { onAlbumClick(album.id) },
                    Modifier.padding(horizontal = 20.dp),
                    subtitle = album.year?.toString() ?: "",
                )
            }
        }
        // ── Biographie en pied de page : info de référence, pas contenu principal ──
        if (!biography.isNullOrBlank()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle("À propos")
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                ArtistBiography(biography)
            }
        }
    }
}

/** Titre de section commun à la page artiste, avec compteur optionnel. */
@Composable
private fun SectionTitle(title: String, count: Int? = null) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp),
    ) {
        Text(title, color = TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
        if (count != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                "$count",
                color = TextFaint,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
}

/** Rang + pochette + titre/album + durée : une ligne de « Titres populaires ». */
@Composable
private fun TopSongRow(rank: Int, song: Song, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 7.dp),
    ) {
        Text(
            "$rank",
            color = TextFaint,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(22.dp),
        )
        AlbumArt(
            coverArtId = song.coverArt,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp)),
            sizePx = 160,
            shape = RoundedCornerShape(10.dp),
        )
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!song.album.isNullOrBlank()) {
                Text(
                    song.album,
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        if (song.durationSeconds > 0) {
            Spacer(Modifier.width(10.dp))
            Text(formatDuration(song.durationSeconds), color = TextFaint, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

/** Bloc « À propos » : biographie de l'artiste, repliée par défaut si elle dépasse 4 lignes. */
@Composable
private fun ArtistBiography(biography: String) {
    var expanded by remember { mutableStateOf(false) }
    var isOverflowing by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ElevSurface)
            .clickable(enabled = isOverflowing) { expanded = !expanded }
            .padding(16.dp),
    ) {
        Text("À propos", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp)
        Spacer(Modifier.height(8.dp))
        Text(
            biography,
            color = TextMuted,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { result -> if (!expanded) isOverflowing = result.hasVisualOverflow },
        )
        if (isOverflowing) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (expanded) "Voir moins" else "Voir plus",
                color = Violet,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** Héro artiste : photo plein cadre, dégradé vers le fond, nom en grand, lecture + aléatoire. */
@Composable
private fun ArtistHero(
    artist: com.choisto.player.data.model.Artist,
    isPreparingPlayback: Boolean,
    starred: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleStar: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
        AlbumArt(
            coverArtId = artist.coverArt,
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
                        0.30f to Color.Transparent,
                        0.60f to Color.Transparent,
                        0.85f to VioletDeep.copy(alpha = 0.35f),
                        1.0f to ScreenBg,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, bottom = 18.dp),
        ) {
            Text(
                artist.name,
                color = TextPrimary,
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.2).sp,
                lineHeight = 40.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (artist.albumCount > 1) "${artist.albumCount} albums" else "1 album",
                color = TextPrimary.copy(alpha = 0.82f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    PlayFab(onPlay = onPlay)
                    if (isPreparingPlayback) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(100.dp))
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = TextPrimary, strokeWidth = 2.dp)
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                CircleGhostButton(Icons.Filled.Shuffle, "Aléatoire", onClick = onShuffle)
                Spacer(Modifier.width(12.dp))
                LikeCircleButton(liked = starred, onToggle = onToggleStar)
            }
        }
    }
}
