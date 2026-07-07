package com.choisto.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.choisto.player.ui.downloads.DownloadsScreen
import com.choisto.player.ui.library.AlbumDetailScreen
import com.choisto.player.ui.library.ArtistDetailScreen
import com.choisto.player.ui.library.LibraryHomeScreen
import com.choisto.player.ui.library.LikedSongsScreen
import com.choisto.player.ui.nowplaying.MiniPlayerBar
import com.choisto.player.ui.nowplaying.PlayerSheet
import com.choisto.player.ui.nowplaying.rememberPlayerSheetState
import com.choisto.player.ui.playlist.PlaylistDetailScreen
import com.choisto.player.ui.playlist.PlaylistsScreen
import com.choisto.player.ui.search.SearchScreen
import com.choisto.player.ui.settings.SettingsScreen
import com.choisto.player.ui.theme.NocturneScreenBg as DockBg
import com.choisto.player.ui.theme.NocturneTextMuted as IconMuted
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import com.choisto.player.ui.theme.NocturneVioletMid as VioletMid

object Routes {
    const val LIBRARY = "library"
    const val SEARCH = "search"
    const val PLAYLISTS = "playlists"
    const val DOWNLOADS = "downloads"
    const val SETTINGS = "settings"
    const val ARTIST = "artist/{artistId}"
    const val ALBUM = "album/{albumId}"
    const val PLAYLIST = "playlist/{playlistId}"
    const val LIKED_SONGS = "liked-songs"

    fun artist(id: String) = "artist/$id"
    fun album(id: String) = "album/$id"
    fun playlist(id: String) = "playlist/$id"
}

private data class TopLevelItem(
    val route: String,
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
)

private val topLevelItems = listOf(
    TopLevelItem(Routes.LIBRARY, "Bibliothèque", "Biblio", Icons.Filled.LibraryMusic),
    TopLevelItem(Routes.SEARCH, "Recherche", "Recherche", Icons.Filled.Search),
    TopLevelItem(Routes.PLAYLISTS, "Playlists", "Playlists", Icons.AutoMirrored.Filled.QueueMusic),
    TopLevelItem(Routes.DOWNLOADS, "Téléchargements", "Téléch.", Icons.Filled.Download),
    TopLevelItem(Routes.SETTINGS, "Réglages", "Réglages", Icons.Filled.Settings),
)

@Composable
fun MainScaffold() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val sheetState = rememberPlayerSheetState()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = DockBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                NocturneBottomDock(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        // Ni saveState ni restoreState : les écrans de détail (album/artiste/playlist)
                        // sont poussés à plat par-dessus l'onglet courant dans ce même graphe (pas de
                        // sous-graphe par onglet). Avec saveState+restoreState, taper sur l'onglet actif
                        // pendant qu'un écran de détail est ouvert sauvegardait puis restaurait aussitôt
                        // cette pile, donnant l'impression que le bouton ne faisait rien (ou pire,
                        // ressuscitait un vieil écran de détail en revenant plus tard sur l'onglet).
                        navController.navigate(route) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    onExpandPlayer = { sheetState.expand() },
                    onPlayerDrag = sheetState::onDrag,
                    onPlayerDragEnd = sheetState::onDragEnd,
                )
            },
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Routes.LIBRARY,
                modifier = Modifier.padding(padding),
            ) {
                composable(Routes.LIBRARY) {
                    LibraryHomeScreen(
                        onAlbumClick = { navController.navigate(Routes.album(it)) },
                        onArtistClick = { navController.navigate(Routes.artist(it)) },
                    )
                }
                composable(Routes.SEARCH) {
                    SearchScreen(
                        onArtistClick = { navController.navigate(Routes.artist(it)) },
                        onAlbumClick = { navController.navigate(Routes.album(it)) },
                    )
                }
                composable(Routes.PLAYLISTS) {
                    PlaylistsScreen(
                        onPlaylistClick = { navController.navigate(Routes.playlist(it)) },
                        onLikedSongsClick = { navController.navigate(Routes.LIKED_SONGS) },
                    )
                }
                composable(Routes.DOWNLOADS) { DownloadsScreen() }
                composable(Routes.SETTINGS) { SettingsScreen() }

                composable(
                    route = Routes.ARTIST,
                    arguments = listOf(navArgument("artistId") { type = NavType.StringType }),
                ) { entry ->
                    ArtistDetailScreen(
                        artistId = entry.arguments?.getString("artistId").orEmpty(),
                        onAlbumClick = { navController.navigate(Routes.album(it)) },
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    route = Routes.ALBUM,
                    arguments = listOf(navArgument("albumId") { type = NavType.StringType }),
                ) { entry ->
                    AlbumDetailScreen(
                        albumId = entry.arguments?.getString("albumId").orEmpty(),
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(
                    route = Routes.PLAYLIST,
                    arguments = listOf(navArgument("playlistId") { type = NavType.StringType }),
                ) { entry ->
                    PlaylistDetailScreen(
                        playlistId = entry.arguments?.getString("playlistId").orEmpty(),
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(Routes.LIKED_SONGS) {
                    LikedSongsScreen(onBack = { navController.popBackStack() })
                }
            }
        }

        PlayerSheet(state = sheetState)
    }
}

/** Dock vitré sombre : mini-lecteur + barre de navigation à pilule active. */
@Composable
private fun NocturneBottomDock(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onExpandPlayer: () -> Unit,
    onPlayerDrag: (Float) -> Unit,
    onPlayerDragEnd: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DockBg.copy(alpha = 0.94f)),
    ) {
        // Filet de séparation.
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))

        MiniPlayerBar(onExpand = onExpandPlayer, onDrag = onPlayerDrag, onDragEnd = onPlayerDragEnd)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            topLevelItems.forEach { item ->
                val selected = currentRoute == item.route
                if (selected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(Brush.linearGradient(listOf(VioletDeep, VioletMid)))
                            .clickable { onNavigate(item.route) }
                            .padding(horizontal = 15.dp, vertical = 9.dp),
                    ) {
                        Icon(item.icon, contentDescription = item.label, tint = Color.White, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(item.shortLabel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .clickable { onNavigate(item.route) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(item.icon, contentDescription = item.label, tint = IconMuted, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}
