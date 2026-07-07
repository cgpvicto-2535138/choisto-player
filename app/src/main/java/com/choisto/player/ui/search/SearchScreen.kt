package com.choisto.player.ui.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.choisto.player.AppContainer
import com.choisto.player.data.repository.SearchRepository
import com.choisto.player.data.repository.SearchResults
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.EmptyBox
import com.choisto.player.ui.common.ErrorBox
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.LoadingBox
import com.choisto.player.ui.common.SongRow
import com.choisto.player.ui.common.clickableRow
import com.choisto.player.ui.common.toLoadState
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneViolet as Violet
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchViewModel(
    private val searchRepository: SearchRepository,
) : ViewModel() {

    var query by mutableStateOf("")
        private set

    /** null = idle (no query yet). */
    var results by mutableStateOf<LoadState<SearchResults>?>(null)
        private set

    // Pagination par catégorie : le serveur ne renvoie qu'une page à la fois par type
    // (artistCount/albumCount/songCount + offset), donc chaque section a son propre état
    // pour ne pas mélanger les compteurs quand une seule catégorie charge sa page suivante.
    private var artistOffset = 0
    private var albumOffset = 0
    private var songOffset = 0
    var canLoadMoreArtists by mutableStateOf(false)
        private set
    var canLoadMoreAlbums by mutableStateOf(false)
        private set
    var canLoadMoreSongs by mutableStateOf(false)
        private set
    var isLoadingMoreArtists by mutableStateOf(false)
        private set
    var isLoadingMoreAlbums by mutableStateOf(false)
        private set
    var isLoadingMoreSongs by mutableStateOf(false)
        private set

    private var searchJob: Job? = null

    fun onQueryChange(value: String) {
        query = value
        searchJob?.cancel()
        if (value.isBlank()) {
            results = null
            return
        }
        searchJob = viewModelScope.launch {
            delay(350) // debounce
            results = LoadState.Loading
            val result = searchRepository.search(value)
            results = result.toLoadState()
            val data = result.getOrNull()
            artistOffset = data?.artists?.size ?: 0
            albumOffset = data?.albums?.size ?: 0
            songOffset = data?.songs?.size ?: 0
            canLoadMoreArtists = data != null && data.artists.size == SearchRepository.ARTISTS_PAGE_SIZE
            canLoadMoreAlbums = data != null && data.albums.size == SearchRepository.ALBUMS_PAGE_SIZE
            canLoadMoreSongs = data != null && data.songs.size == SearchRepository.SONGS_PAGE_SIZE
        }
    }

    fun loadMoreArtists() = loadMoreCategory(
        isLoading = isLoadingMoreArtists,
        canLoadMore = canLoadMoreArtists,
        setLoading = { isLoadingMoreArtists = it },
        fetch = { searchRepository.search(query, artistCount = SearchRepository.ARTISTS_PAGE_SIZE, artistOffset = artistOffset, albumCount = 0, songCount = 0) },
        merge = { current, page -> current.copy(artists = current.artists + page.artists) },
        onPageSize = { size ->
            artistOffset += size
            canLoadMoreArtists = size == SearchRepository.ARTISTS_PAGE_SIZE
        },
    )

    fun loadMoreAlbums() = loadMoreCategory(
        isLoading = isLoadingMoreAlbums,
        canLoadMore = canLoadMoreAlbums,
        setLoading = { isLoadingMoreAlbums = it },
        fetch = { searchRepository.search(query, artistCount = 0, albumCount = SearchRepository.ALBUMS_PAGE_SIZE, albumOffset = albumOffset, songCount = 0) },
        merge = { current, page -> current.copy(albums = current.albums + page.albums) },
        onPageSize = { size ->
            albumOffset += size
            canLoadMoreAlbums = size == SearchRepository.ALBUMS_PAGE_SIZE
        },
    )

    fun loadMoreSongs() = loadMoreCategory(
        isLoading = isLoadingMoreSongs,
        canLoadMore = canLoadMoreSongs,
        setLoading = { isLoadingMoreSongs = it },
        fetch = { searchRepository.search(query, artistCount = 0, albumCount = 0, songCount = SearchRepository.SONGS_PAGE_SIZE, songOffset = songOffset) },
        merge = { current, page -> current.copy(songs = current.songs + page.songs) },
        onPageSize = { size ->
            songOffset += size
            canLoadMoreSongs = size == SearchRepository.SONGS_PAGE_SIZE
        },
    )

    /** Récupère la page suivante d'une seule catégorie et l'annexe aux résultats déjà affichés. */
    private inline fun loadMoreCategory(
        isLoading: Boolean,
        canLoadMore: Boolean,
        crossinline setLoading: (Boolean) -> Unit,
        crossinline fetch: suspend () -> Result<SearchResults>,
        crossinline merge: (SearchResults, SearchResults) -> SearchResults,
        crossinline onPageSize: (Int) -> Unit,
    ) {
        val current = (results as? LoadState.Success)?.data ?: return
        if (isLoading || !canLoadMore) return
        viewModelScope.launch {
            setLoading(true)
            fetch().onSuccess { page ->
                results = LoadState.Success(merge(current, page))
                val pageSize = page.artists.size + page.albums.size + page.songs.size
                onPageSize(pageSize)
            }
            setLoading(false)
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { SearchViewModel(container.searchRepository) }
        }
    }
}

@Composable
fun SearchScreen(
    onArtistClick: (String) -> Unit,
    onAlbumClick: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.factory(container))

    // Champ calé sur les couleurs du formulaire de connexion, pour que les deux
    // seules saisies de texte de l'app aient exactement la même voix.
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = Violet,
        focusedBorderColor = Violet,
        unfocusedBorderColor = Violet.copy(alpha = 0.35f),
        focusedLabelColor = Violet,
        unfocusedLabelColor = TextMuted,
        focusedPlaceholderColor = TextFaint,
        unfocusedPlaceholderColor = TextFaint,
        focusedLeadingIconColor = Violet,
        unfocusedLeadingIconColor = TextMuted,
    )

    Scaffold(
        containerColor = ScreenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            Text(
                "Recherche",
                color = TextPrimary,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 22.dp, end = 22.dp, top = 10.dp),
            )
            OutlinedTextField(
                value = viewModel.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Artiste, album ou titre") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            )
            when (val r = viewModel.results) {
                null -> EmptyBox("Recherche par artiste, album ou titre.")
                is LoadState.Loading -> LoadingBox()
                is LoadState.Error -> ErrorBox(r.message)
                is LoadState.Success -> {
                    if (r.data.isEmpty) {
                        EmptyBox("Aucun résultat.")
                    } else {
                        SearchResultsList(
                            results = r.data,
                            canLoadMoreArtists = viewModel.canLoadMoreArtists,
                            canLoadMoreAlbums = viewModel.canLoadMoreAlbums,
                            canLoadMoreSongs = viewModel.canLoadMoreSongs,
                            isLoadingMoreArtists = viewModel.isLoadingMoreArtists,
                            isLoadingMoreAlbums = viewModel.isLoadingMoreAlbums,
                            isLoadingMoreSongs = viewModel.isLoadingMoreSongs,
                            onLoadMoreArtists = viewModel::loadMoreArtists,
                            onLoadMoreAlbums = viewModel::loadMoreAlbums,
                            onLoadMoreSongs = viewModel::loadMoreSongs,
                            onArtistClick = onArtistClick,
                            onAlbumClick = onAlbumClick,
                            onSongClick = { song -> container.playerController.playSong(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultsList(
    results: SearchResults,
    canLoadMoreArtists: Boolean,
    canLoadMoreAlbums: Boolean,
    canLoadMoreSongs: Boolean,
    isLoadingMoreArtists: Boolean,
    isLoadingMoreAlbums: Boolean,
    isLoadingMoreSongs: Boolean,
    onLoadMoreArtists: () -> Unit,
    onLoadMoreAlbums: () -> Unit,
    onLoadMoreSongs: () -> Unit,
    onArtistClick: (String) -> Unit,
    onAlbumClick: (String) -> Unit,
    onSongClick: (com.choisto.player.data.model.Song) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (results.artists.isNotEmpty()) {
            item { SectionHeader("Artistes") }
            items(results.artists, key = { "ar-${it.id}" }) { artist ->
                SongRow(
                    title = artist.name,
                    subtitle = null,
                    coverArtId = artist.coverArt,
                    modifier = Modifier.clickableRow { onArtistClick(artist.id) },
                )
            }
            if (canLoadMoreArtists) {
                item { LoadMoreRow(isLoadingMoreArtists, onLoadMoreArtists) }
            }
        }
        if (results.albums.isNotEmpty()) {
            item { SectionHeader("Albums") }
            items(results.albums, key = { "al-${it.id}" }) { album ->
                SongRow(
                    title = album.name,
                    subtitle = album.artist,
                    coverArtId = album.coverArt,
                    modifier = Modifier.clickableRow { onAlbumClick(album.id) },
                )
            }
            if (canLoadMoreAlbums) {
                item { LoadMoreRow(isLoadingMoreAlbums, onLoadMoreAlbums) }
            }
        }
        if (results.songs.isNotEmpty()) {
            item { SectionHeader("Titres") }
            items(results.songs, key = { "so-${it.id}" }) { song ->
                SongRow(
                    title = song.title,
                    subtitle = song.artist,
                    coverArtId = song.coverArt,
                    durationSeconds = song.durationSeconds,
                    modifier = Modifier.clickableRow { onSongClick(song) },
                )
            }
            if (canLoadMoreSongs) {
                item { LoadMoreRow(isLoadingMoreSongs, onLoadMoreSongs) }
            }
        }
    }
}

/** Petites capitales violettes, mêmes réglages que les intitulés de section des Réglages. */
@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        color = Violet,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 6.dp),
    )
}

/** Ligne de fin de section : « Charger plus » ou un petit spinner pendant la requête. */
@Composable
private fun LoadMoreRow(isLoading: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (!isLoading) Modifier.clickableRow(onClick) else Modifier)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = Violet,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
            )
        } else {
            Text(
                "Charger plus",
                color = Violet,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
