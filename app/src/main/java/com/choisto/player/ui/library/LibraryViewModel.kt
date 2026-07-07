package com.choisto.player.ui.library

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.choisto.player.AppContainer
import com.choisto.player.data.model.Album
import com.choisto.player.data.model.Artist
import com.choisto.player.data.model.Song
import com.choisto.player.data.repository.LibraryRepository
import com.choisto.player.playback.PlayerController
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.toLoadState
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val libraryRepository: LibraryRepository,
    private val playerController: PlayerController,
) : ViewModel() {

    // Two independent state holders rather than one shared object: each loader writes only its own
    // field. Copying a single combined state from two parallel coroutines is a lost-update race —
    // whichever request resolved last read a stale snapshot and clobbered the other tab back to
    // Loading, leaving it spinning forever depending purely on network timing.
    var albums by mutableStateOf<LoadState<List<Album>>>(LoadState.Loading)
        private set
    var artists by mutableStateOf<LoadState<List<Artist>>>(LoadState.Loading)
        private set
    var songs by mutableStateOf<LoadState<List<Song>>>(LoadState.Loading)
        private set

    // Pagination "Tous les albums" / "Toutes les chansons" : le serveur ne renvoie qu'une page
    // à la fois (offset-based), on annexe les pages suivantes en scrollant en bas de la liste.
    private var albumsOffset = 0
    var canLoadMoreAlbums by mutableStateOf(false)
        private set
    var isLoadingMoreAlbums by mutableStateOf(false)
        private set

    private var songsOffset = 0
    var canLoadMoreSongs by mutableStateOf(false)
        private set
    var isLoadingMoreSongs by mutableStateOf(false)
        private set

    // Album « à la une » : tiré au sort une fois par chargement, pas à chaque recomposition
    // (sinon il changerait à chaque redessin et clignoterait).
    var featuredAlbum by mutableStateOf<Album?>(null)
        private set

    var featuredAlbumStarred by mutableStateOf(false)
        private set

    // Albums aimés (starred côté serveur), pour le rail « Albums aimés ».
    var likedAlbums by mutableStateOf<LoadState<List<Album>>>(LoadState.Loading)
        private set

    // Artiste « en vedette » : même logique que featuredAlbum, tiré au sort une fois par
    // chargement pour donner à l'onglet Artistes un hero immersif au même rythme que Albums.
    var featuredArtist by mutableStateOf<Artist?>(null)
        private set

    // Artistes suivis (starred côté serveur), pour le feedback du bouton cœur du hero.
    var followedArtistIds by mutableStateOf<Set<String>>(emptySet())
        private set

    // Chanson « en vedette » : même rôle que featuredAlbum/featuredArtist pour donner
    // à l'onglet Chansons un héro immersif au même rythme que les deux autres onglets.
    var featuredSong by mutableStateOf<Song?>(null)
        private set

    // Chansons aimées (starred côté serveur), pour le feedback du bouton cœur du hero.
    var likedSongIds by mutableStateOf<Set<String>>(emptySet())
        private set

    init {
        refresh()
    }

    fun refresh() {
        loadAlbums()
        loadArtists()
        loadSongs()
        loadLikedAlbums()
    }

    // Exposé pour que LibraryHomeScreen puisse rafraîchir le rail « Albums aimés » au retour
    // d'un écran de détail (AlbumDetailScreen a son propre ViewModel et son propre état starred,
    // donc un like/unlike là-bas ne met pas à jour ce rail sans appel explicite).
    fun refreshLikedAlbums() {
        loadLikedAlbums()
    }

    private fun loadLikedAlbums() {
        viewModelScope.launch {
            likedAlbums = libraryRepository.getAlbumList("starred", size = 100).toLoadState()
        }
    }

    private fun loadAlbums() {
        viewModelScope.launch {
            albums = LoadState.Loading
            val pageSize = LibraryRepository.ALBUMS_PAGE_SIZE
            val result = libraryRepository.getAlbumList("newest", size = pageSize).toLoadState()
            albums = result
            val data = (result as? LoadState.Success)?.data
            albumsOffset = data?.size ?: 0
            canLoadMoreAlbums = data != null && data.size == pageSize
            // Nouvelle vedette à chaque chargement (donc à chaque refresh / réouverture).
            val picked = data?.randomOrNull()
            featuredAlbum = picked
            featuredAlbumStarred = picked?.starred ?: false
        }
    }

    /** Ajoute la page suivante d'albums en bas de la grille « Tous les albums ». */
    fun loadMoreAlbums() {
        if (isLoadingMoreAlbums || !canLoadMoreAlbums) return
        val current = (albums as? LoadState.Success)?.data ?: return
        viewModelScope.launch {
            isLoadingMoreAlbums = true
            val pageSize = LibraryRepository.ALBUMS_PAGE_SIZE
            libraryRepository.getAlbumList("newest", size = pageSize, offset = albumsOffset)
                .onSuccess { page ->
                    albums = LoadState.Success(current + page)
                    albumsOffset += page.size
                    canLoadMoreAlbums = page.size == pageSize
                }
            isLoadingMoreAlbums = false
        }
    }

    private fun loadArtists() {
        viewModelScope.launch {
            artists = LoadState.Loading
            val result = libraryRepository.getArtists().toLoadState()
            artists = result
            // Nouvelle vedette à chaque chargement, comme pour l'album à la une.
            featuredArtist = (result as? LoadState.Success)?.data?.randomOrNull()
            followedArtistIds = (result as? LoadState.Success)?.data
                ?.filter { it.starred }?.map { it.id }?.toSet() ?: emptySet()
        }
    }

    private fun loadSongs() {
        viewModelScope.launch {
            songs = LoadState.Loading
            val pageSize = LibraryRepository.SONGS_PAGE_SIZE
            val result = libraryRepository.getSongs(limit = pageSize).toLoadState()
            songs = result
            val data = (result as? LoadState.Success)?.data
            songsOffset = data?.size ?: 0
            canLoadMoreSongs = data != null && data.size == pageSize
            // Nouvelle vedette à chaque chargement, comme pour l'album et l'artiste à la une.
            featuredSong = data?.randomOrNull()
            likedSongIds = data?.filter { it.starred }?.map { it.id }?.toSet() ?: emptySet()
        }
    }

    /** Ajoute la page suivante de chansons en bas de la liste « Toutes les chansons ». */
    fun loadMoreSongs() {
        if (isLoadingMoreSongs || !canLoadMoreSongs) return
        val current = (songs as? LoadState.Success)?.data ?: return
        viewModelScope.launch {
            isLoadingMoreSongs = true
            val pageSize = LibraryRepository.SONGS_PAGE_SIZE
            libraryRepository.getSongs(offset = songsOffset, limit = pageSize)
                .onSuccess { page ->
                    songs = LoadState.Success(current + page)
                    likedSongIds = likedSongIds + page.filter { it.starred }.map { it.id }
                    songsOffset += page.size
                    canLoadMoreSongs = page.size == pageSize
                }
            isLoadingMoreSongs = false
        }
    }

    fun playSong(song: Song) {
        viewModelScope.launch {
            val list = (songs as? LoadState.Success)?.data ?: listOf(song)
            val index = list.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
            playerController.playSongs(list, index)
        }
    }

    fun toggleFollowedArtist(artistId: String) {
        val nowFollowed = artistId !in followedArtistIds
        followedArtistIds = if (nowFollowed) followedArtistIds + artistId else followedArtistIds - artistId
        viewModelScope.launch {
            if (nowFollowed) libraryRepository.starArtist(artistId)
            else libraryRepository.unstarArtist(artistId)
        }
    }

    fun toggleLikedSong(songId: String) {
        val nowLiked = songId !in likedSongIds
        likedSongIds = if (nowLiked) likedSongIds + songId else likedSongIds - songId
        viewModelScope.launch {
            if (nowLiked) libraryRepository.starSong(songId)
            else libraryRepository.unstarSong(songId)
        }
    }

    /** Lance la lecture de la chanson à la une depuis le bouton play du hero. */
    fun playFeaturedSong() {
        featuredSong?.let { playSong(it) }
    }

    /** Lecture aléatoire de toute la bibliothèque (bouton shuffle du hero Chansons). */
    fun shufflePlayAllSongs() {
        val list = (songs as? LoadState.Success)?.data ?: return
        if (list.isEmpty()) return
        viewModelScope.launch {
            playerController.playSongs(list.shuffled(), 0)
        }
    }

    fun toggleFeaturedAlbumStar() {
        val album = featuredAlbum ?: return
        val newStarred = !featuredAlbumStarred
        featuredAlbumStarred = newStarred
        viewModelScope.launch {
            if (newStarred) libraryRepository.starAlbum(album.id)
            else libraryRepository.unstarAlbum(album.id)
            loadLikedAlbums()
        }
    }

    /** Récupère les titres de l'album puis lance la lecture (pour le bouton du hero). */
    fun playAlbum(albumId: String, shuffled: Boolean = false) {
        viewModelScope.launch {
            libraryRepository.getAlbum(albumId).onSuccess { detail ->
                val songs = if (shuffled) detail.songs.shuffled() else detail.songs
                playerController.playSongs(songs, 0)
            }
        }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer {
                LibraryViewModel(container.libraryRepository, container.playerController)
            }
        }
    }
}
