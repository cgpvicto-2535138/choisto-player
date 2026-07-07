package com.choisto.player.ui.library

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items as rowItems
import androidx.compose.foundation.lazy.items as columnItems
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import com.choisto.player.data.model.Album
import com.choisto.player.data.model.Artist
import com.choisto.player.data.model.Song
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.AlbumArt
import com.choisto.player.ui.common.EmptyBox
import com.choisto.player.ui.common.ErrorBox
import com.choisto.player.ui.common.LikeHeartIcon
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.LoadingBox
import com.choisto.player.ui.theme.NocturneElevSurface as ElevSurface
import com.choisto.player.ui.theme.NocturneOnViolet as OnViolet
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneViolet as Violet
import com.choisto.player.ui.theme.NocturneVioletDeep as VioletDeep
import com.choisto.player.ui.theme.NocturneVioletMid as VioletMid

// Palette « Nocturne » — fonds immersifs sombres, indépendants du thème système
// pour garder l'identité quelle que soit la luminosité du téléphone. Définie une
// seule fois dans theme/Color.kt pour éviter que chaque écran la redéclare.

@Composable
fun LibraryHomeScreen(
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: LibraryViewModel = viewModel(factory = LibraryViewModel.factory(container))
    // Le retour depuis AlbumDetailScreen (like/unlike) ne met pas à jour cet écran tout seul :
    // son ViewModel garde son propre état starred. On rafraîchit donc le rail à chaque résumé.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshLikedAlbums()
        onPauseOrDispose { }
    }
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val onTabSelected: (Int) -> Unit = { tab ->
        scope.launch { pagerState.animateScrollToPage(tab, animationSpec = tween(420, easing = FastOutSlowInEasing)) }
    }

    Scaffold(
        containerColor = ScreenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        // Pager plutôt qu'AnimatedContent : les 3 pages restent vivantes (positions de
        // défilement et images conservées) et le geste de swipe suit le doigt.
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 2,
            modifier = Modifier.fillMaxSize().background(ScreenBg),
        ) { page ->
            when (page) {
                0 -> AlbumsTab(
                    albums = viewModel.albums,
                    featured = viewModel.featuredAlbum,
                    featuredStarred = viewModel.featuredAlbumStarred,
                    likedAlbums = viewModel.likedAlbums,
                    canLoadMore = viewModel.canLoadMoreAlbums,
                    isLoadingMore = viewModel.isLoadingMoreAlbums,
                    onLoadMore = viewModel::loadMoreAlbums,
                    pagerState = pagerState,
                    onTabSelected = onTabSelected,
                    onAlbumClick = onAlbumClick,
                    onPlayAlbum = { viewModel.playAlbum(it) },
                    onShuffleAlbum = { viewModel.playAlbum(it, shuffled = true) },
                    onToggleFeaturedStar = viewModel::toggleFeaturedAlbumStar,
                    onRetry = viewModel::refresh,
                    bottomInset = padding.calculateBottomPadding(),
                )
                1 -> ArtistsTab(
                    artists = viewModel.artists,
                    featured = viewModel.featuredArtist,
                    followedArtistIds = viewModel.followedArtistIds,
                    pagerState = pagerState,
                    onTabSelected = onTabSelected,
                    onArtistClick = onArtistClick,
                    onToggleFollowArtist = viewModel::toggleFollowedArtist,
                    onRetry = viewModel::refresh,
                    bottomInset = padding.calculateBottomPadding(),
                )
                else -> SongsTab(
                    songs = viewModel.songs,
                    featured = viewModel.featuredSong,
                    likedSongIds = viewModel.likedSongIds,
                    canLoadMore = viewModel.canLoadMoreSongs,
                    isLoadingMore = viewModel.isLoadingMoreSongs,
                    onLoadMore = viewModel::loadMoreSongs,
                    pagerState = pagerState,
                    onTabSelected = onTabSelected,
                    onSongClick = viewModel::playSong,
                    onPlayFeatured = viewModel::playFeaturedSong,
                    onShuffleAll = viewModel::shufflePlayAllSongs,
                    onToggleLikeSong = viewModel::toggleLikedSong,
                    onRetry = viewModel::refresh,
                    bottomInset = padding.calculateBottomPadding(),
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Onglet Albums : héro immersif + onglets + rail « récemment » + grille
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun AlbumsTab(
    albums: LoadState<List<Album>>,
    featured: Album?,
    featuredStarred: Boolean,
    likedAlbums: LoadState<List<Album>>,
    canLoadMore: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    pagerState: PagerState,
    onTabSelected: (Int) -> Unit,
    onAlbumClick: (String) -> Unit,
    onPlayAlbum: (String) -> Unit,
    onShuffleAlbum: (String) -> Unit,
    onToggleFeaturedStar: () -> Unit,
    onRetry: () -> Unit,
    bottomInset: androidx.compose.ui.unit.Dp,
) {
    when (albums) {
        is LoadState.Loading -> LoadingBox()
        is LoadState.Error -> ErrorBox(albums.message, onRetry = onRetry)
        is LoadState.Success -> {
            if (albums.data.isEmpty()) {
                EmptyBox("Aucun album.")
            } else {
                val hero = featured ?: albums.data.first()
                val rest = albums.data.filter { it.id != hero.id }
                val recent = rest.take(8)
                val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
                LoadMoreOnScroll(gridState, canLoadMore, isLoadingMore, onLoadMore)

                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // ── Héro immersif (pleine largeur, sous la barre de statut) ──
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HeroFeatured(
                            album = hero,
                            starred = featuredStarred,
                            onClick = { onAlbumClick(hero.id) },
                            onPlay = { onPlayAlbum(hero.id) },
                            onShuffle = { onShuffleAlbum(hero.id) },
                            onToggleStar = onToggleFeaturedStar,
                        )
                    }
                    // ── Onglets pilule ──
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        PillTabs(
                            pagerState = pagerState,
                            onSelect = onTabSelected,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        )
                    }
                    // ── Rail « Récemment ajoutés » ──
                    if (recent.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            AlbumRail("Récemment ajoutés", recent, onAlbumClick)
                        }
                    }
                    // ── Rail « Albums aimés » (starred côté serveur) ──
                    val liked = (likedAlbums as? LoadState.Success)?.data.orEmpty()
                    if (liked.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            AlbumRail("Albums aimés", liked, onAlbumClick, titleIcon = Icons.Filled.Favorite)
                        }
                    }
                    // ── Titre de section ──
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp),
                        ) {
                            Text(
                                "Tous les albums",
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${albums.data.size}",
                                color = TextFaint,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                    }
                    // ── Grille ──
                    items(rest, key = { it.id }) { album ->
                        AlbumCard(album, onClick = { onAlbumClick(album.id) }, Modifier.padding(horizontal = 20.dp))
                    }
                    if (isLoadingMore) {
                        item(span = { GridItemSpan(maxLineSpan) }) { LoadMoreSpinner() }
                    }
                }
            }
        }
    }
}

/** Petit spinner en pied de liste pendant le chargement de la page suivante. */
@Composable
private fun LoadMoreSpinner() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.CircularProgressIndicator(color = Violet, modifier = Modifier.size(28.dp))
    }
}

/**
 * Déclenche [onLoadMore] quand le dernier élément visible approche de la fin de la liste
 * ([threshold] éléments avant la fin), tant qu'une page suivante existe ([canLoadMore])
 * et qu'aucun chargement n'est déjà en cours ([isLoadingMore]).
 */
@Composable
private fun LoadMoreOnScroll(
    state: androidx.compose.foundation.lazy.grid.LazyGridState,
    canLoadMore: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    threshold: Int = 8,
) {
    androidx.compose.runtime.LaunchedEffect(state, canLoadMore, isLoadingMore) {
        androidx.compose.runtime.snapshotFlow {
            val layoutInfo = state.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible to layoutInfo.totalItemsCount
        }.collect { (lastVisible, totalCount) ->
            if (canLoadMore && !isLoadingMore && totalCount > 0 && lastVisible >= totalCount - threshold) {
                onLoadMore()
            }
        }
    }
}

/** Variante [LazyColumn] de [LoadMoreOnScroll] pour la liste « Toutes les chansons ». */
@Composable
private fun LoadMoreOnScroll(
    state: androidx.compose.foundation.lazy.LazyListState,
    canLoadMore: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    threshold: Int = 8,
) {
    androidx.compose.runtime.LaunchedEffect(state, canLoadMore, isLoadingMore) {
        androidx.compose.runtime.snapshotFlow {
            val layoutInfo = state.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible to layoutInfo.totalItemsCount
        }.collect { (lastVisible, totalCount) ->
            if (canLoadMore && !isLoadingMore && totalCount > 0 && lastVisible >= totalCount - threshold) {
                onLoadMore()
            }
        }
    }
}

/** Héro « À LA UNE » : pochette plein cadre, scrims dégradés, FAB de lecture pulsant. */
@Composable
private fun HeroFeatured(
    album: Album,
    starred: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleStar: () -> Unit,
) {
    LibraryHero(
        coverArtId = album.coverArt,
        title = album.name,
        subtitle = buildString {
            append(album.artist ?: "")
            album.year?.let { append(" · $it") }
            album.genre?.let { if (it.isNotBlank()) append(" · $it") }
        },
        liked = starred,
        likeDescription = "J'aime",
        onClick = onClick,
        onPlay = onPlay,
        onToggleLike = onToggleStar,
        onShuffle = onShuffle,
    )
}

/** Bouton d'action principal (lecture par défaut). 46 dp : au-dessus des boutons
 * secondaires (42 dp) pour rester l'action dominante. */
@Composable
internal fun PlayFab(
    onPlay: () -> Unit,
    label: String = "Lecture",
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.PlayArrow,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(46.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(Brush.linearGradient(listOf(Violet, VioletMid)))
            .clickable(onClick = onPlay)
            .padding(start = 16.dp, end = 20.dp),
    ) {
        Icon(icon, contentDescription = null, tint = OnViolet, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = OnViolet, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
internal fun CircleGhostButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: Color = TextPrimary,
    onClick: (() -> Unit)? = null,
) {
    // 42 dp : nettement plus petit que le bouton principal (50 dp) pour marquer la
    // hiérarchie, tout en restant au-dessus du plancher tactile de 40 dp.
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(19.dp))
    }
}

/** Onglets pilule dont l'indicateur suit la position réelle du pager (doigt compris). */
@Composable
private fun PillTabs(
    pagerState: PagerState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = remember { listOf("Albums", "Artistes", "Chansons") }
    val selected = pagerState.targetPage
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ElevSurface)
            .padding(5.dp),
    ) {
        val cellW = maxWidth / tabs.size
        // Indicateur — offset lambda : la position du pager est lue à la phase de
        // layout, pas de recomposition à chaque frame de swipe.
        Box(
            modifier = Modifier
                .offset {
                    val position = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                        .coerceIn(0f, (tabs.size - 1).toFloat())
                    IntOffset(x = (cellW.toPx() * position).roundToInt(), y = 0)
                }
                .width(cellW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.linearGradient(listOf(VioletDeep, VioletMid))),
        )
        Row(Modifier.fillMaxSize()) {
            tabs.forEachIndexed { i, title ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        title,
                        color = if (i == selected) TextPrimary else TextMuted,
                        fontSize = 13.sp,
                        fontWeight = if (i == selected) FontWeight.Bold else FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * Rail horizontal d'albums (« Récemment ajoutés », « Albums aimés », …).
 * L'icône de titre optionnelle remplace l'ancien « Tout voir », qui ressemblait
 * à un bouton mais n'avait aucune action : pas d'affordance sans destination.
 */
@Composable
private fun AlbumRail(
    title: String,
    albums: List<Album>,
    onAlbumClick: (String) -> Unit,
    titleIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Column {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        ) {
            Text(title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
            if (titleIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(titleIcon, contentDescription = null, tint = Violet, modifier = Modifier.size(16.dp))
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            rowItems(albums, key = { it.id }) { album ->
                Column(modifier = Modifier.width(124.dp).clickable { onAlbumClick(album.id) }) {
                    AlbumArt(
                        coverArtId = album.coverArt,
                        modifier = Modifier
                            .size(124.dp)
                            .shadow(10.dp, RoundedCornerShape(16.dp), clip = false)
                            .clip(RoundedCornerShape(16.dp)),
                        sizePx = 300,
                        shape = RoundedCornerShape(16.dp),
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(album.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Carte d'album de la grille. [subtitle] null → nom d'artiste (défaut) ; chaîne vide →
 * pas de sous-titre (page artiste, où répéter le nom serait redondant).
 */
@Composable
internal fun AlbumCard(
    album: Album,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Column(modifier = modifier.clickable(onClick = onClick)) {
        AlbumArt(
            coverArtId = album.coverArt,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(14.dp, RoundedCornerShape(18.dp), clip = false)
                .clip(RoundedCornerShape(18.dp)),
            sizePx = 400,
            shape = RoundedCornerShape(18.dp),
        )
        Spacer(Modifier.height(11.dp))
        Text(album.name, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val sub = subtitle ?: album.artist
        if (!sub.isNullOrBlank()) {
            Text(sub, color = TextMuted, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/**
 * Grille d'albums publique réutilisée par [ArtistDetailScreen]. On garde la même
 * signature que l'ancien écran pour ne rien casser, avec le style sombre « Nocturne ».
 */
@Composable
fun AlbumGrid(
    albums: List<Album>,
    onAlbumClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        modifier = modifier.fillMaxSize().background(ScreenBg),
    ) {
        items(albums, key = { it.id }) { album ->
            AlbumCard(album, onClick = { onAlbumClick(album.id) }, Modifier.padding(horizontal = 20.dp))
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Onglet Artistes : même rythme que l'onglet Albums — héro immersif, onglets,
//  rail puis grille — pour une cohérence visuelle entre les deux onglets.
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun ArtistsTab(
    artists: LoadState<List<Artist>>,
    featured: Artist?,
    followedArtistIds: Set<String>,
    pagerState: PagerState,
    onTabSelected: (Int) -> Unit,
    onArtistClick: (String) -> Unit,
    onToggleFollowArtist: (String) -> Unit,
    onRetry: () -> Unit,
    bottomInset: androidx.compose.ui.unit.Dp,
) {
    when (artists) {
        is LoadState.Loading -> LoadingBox()
        is LoadState.Error -> ErrorBox(artists.message, onRetry = onRetry)
        is LoadState.Success -> {
            if (artists.data.isEmpty()) {
                EmptyBox("Aucun artiste.")
            } else {
                val hero = featured ?: artists.data.first()
                val rest = artists.data.filter { it.id != hero.id }
                // Rail appuyé sur une donnée réelle (le nombre d'albums), pas une
                // « récence » inventée — l'API artiste ne fournit pas de date d'ajout.
                val mostAlbums = rest.sortedByDescending { it.albumCount }.take(8)

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                    contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // ── Héro immersif (miroir de HeroFeatured) ──
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HeroArtist(
                            artist = hero,
                            followed = hero.id in followedArtistIds,
                            onClick = { onArtistClick(hero.id) },
                            onToggleFollow = { onToggleFollowArtist(hero.id) },
                        )
                    }
                    // ── Onglets pilule ──
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        PillTabs(
                            pagerState = pagerState,
                            onSelect = onTabSelected,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        )
                    }
                    // ── Rail « Le plus d'albums » ──
                    if (mostAlbums.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            TopArtistsRail(mostAlbums, onArtistClick)
                        }
                    }
                    // ── Titre de section ──
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 4.dp),
                        ) {
                            Text(
                                "Tous les artistes",
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${artists.data.size}",
                                color = TextFaint,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                    }
                    // ── Grille ──
                    items(rest, key = { it.id }) { artist ->
                        ArtistCard(artist, onClick = { onArtistClick(artist.id) }, Modifier.padding(horizontal = 20.dp))
                    }
                }
            }
        }
    }
}

/** Héro « ARTISTE EN VEDETTE » : même structure que [HeroFeatured], photo circulaire en fond. */
@Composable
private fun HeroArtist(
    artist: Artist,
    followed: Boolean,
    onClick: () -> Unit,
    onToggleFollow: () -> Unit,
) {
    LibraryHero(
        coverArtId = artist.coverArt,
        title = artist.name,
        subtitle = if (artist.albumCount > 1) "${artist.albumCount} albums" else "1 album",
        liked = followed,
        likeDescription = "Suivre",
        onClick = onClick,
        // Le bouton principal ouvre la page artiste : on l'étiquette honnêtement
        // « Découvrir » plutôt que « Lecture », qui promettait une lecture immédiate.
        onPlay = onClick,
        onToggleLike = onToggleFollow,
        playLabel = "Découvrir",
        playIcon = Icons.AutoMirrored.Filled.ArrowForward,
    )
}

/** Rail horizontal « Le plus d'albums » : même gabarit que [AlbumRail], photos circulaires. */
@Composable
private fun TopArtistsRail(artists: List<Artist>, onArtistClick: (String) -> Unit) {
    Column {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        ) {
            Text("Le plus d'albums", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            rowItems(artists, key = { it.id }) { artist ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(124.dp).clickable { onArtistClick(artist.id) },
                ) {
                    AlbumArt(
                        coverArtId = artist.coverArt,
                        modifier = Modifier
                            .size(124.dp)
                            .shadow(10.dp, CircleShape, clip = false)
                            .clip(CircleShape),
                        sizePx = 300,
                        shape = CircleShape,
                    )
                    Spacer(Modifier.height(9.dp))
                    Text(artist.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Carte d'artiste de la grille — même gabarit que [AlbumCard], photo circulaire. */
@Composable
private fun ArtistCard(artist: Artist, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        AlbumArt(
            coverArtId = artist.coverArt,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .shadow(14.dp, CircleShape, clip = false)
                .clip(CircleShape),
            sizePx = 400,
            shape = CircleShape,
        )
        Spacer(Modifier.height(11.dp))
        Text(artist.name, color = TextPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (artist.albumCount > 0) {
            Text(
                if (artist.albumCount > 1) "${artist.albumCount} albums" else "1 album",
                color = TextMuted, fontSize = 12.5.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Onglet Chansons : même rythme que les deux autres onglets — héro immersif,
//  onglets, puis liste — pour une cohérence visuelle sur les 3 onglets.
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun SongsTab(
    songs: LoadState<List<Song>>,
    featured: Song?,
    likedSongIds: Set<String>,
    canLoadMore: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    pagerState: PagerState,
    onTabSelected: (Int) -> Unit,
    onSongClick: (Song) -> Unit,
    onPlayFeatured: () -> Unit,
    onShuffleAll: () -> Unit,
    onToggleLikeSong: (String) -> Unit,
    onRetry: () -> Unit,
    bottomInset: androidx.compose.ui.unit.Dp,
) {
    when (songs) {
        is LoadState.Loading -> LoadingBox()
        is LoadState.Error -> ErrorBox(songs.message, onRetry = onRetry)
        is LoadState.Success -> {
            if (songs.data.isEmpty()) {
                EmptyBox("Aucune chanson.")
            } else {
                val hero = featured ?: songs.data.first()
                val rest = songs.data.filter { it.id != hero.id }
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                LoadMoreOnScroll(listState, canLoadMore, isLoadingMore, onLoadMore)

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = bottomInset + 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // ── Héro immersif (miroir de HeroFeatured) ──
                    item {
                        HeroSong(
                            song = hero,
                            liked = hero.id in likedSongIds,
                            onClick = onPlayFeatured,
                            onPlay = onPlayFeatured,
                            onShuffle = onShuffleAll,
                            onToggleLike = { onToggleLikeSong(hero.id) },
                        )
                    }
                    // ── Onglets pilule ──
                    item {
                        PillTabs(
                            pagerState = pagerState,
                            onSelect = onTabSelected,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        )
                    }
                    // ── Titre de section ──
                    item {
                        Column(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 4.dp)) {
                            Text(
                                "Toutes les chansons",
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text("${songs.data.size} titres", color = TextFaint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    // ── Liste ──
                    columnItems(rest, key = { it.id }) { song ->
                        SongRow(
                            song,
                            onClick = { onSongClick(song) },
                            liked = song.id in likedSongIds,
                            onToggleLike = { onToggleLikeSong(song.id) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    if (isLoadingMore) {
                        item { LoadMoreSpinner() }
                    }
                }
            }
        }
    }
}

/** Héro « EN VEDETTE » pour les chansons : même structure que [HeroFeatured]/[HeroArtist]. */
@Composable
private fun HeroSong(
    song: Song,
    liked: Boolean,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleLike: () -> Unit,
) {
    LibraryHero(
        coverArtId = song.coverArt,
        title = song.title,
        subtitle = buildString {
            append(song.artist ?: "")
            if (!song.album.isNullOrBlank()) append(" · ${song.album}")
        },
        liked = liked,
        likeDescription = "J'aime",
        onClick = onClick,
        onPlay = onPlay,
        onToggleLike = onToggleLike,
        onShuffle = onShuffle,
    )
}

@Composable
private fun SongRow(
    song: Song,
    onClick: () -> Unit,
    liked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        AlbumArt(
            coverArtId = song.coverArt,
            modifier = Modifier.size(52.dp).shadow(6.dp, RoundedCornerShape(10.dp), clip = false).clip(RoundedCornerShape(10.dp)),
            sizePx = 160,
            shape = RoundedCornerShape(10.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(song.title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!song.artist.isNullOrBlank()) {
                Text(
                    buildString {
                        append(song.artist)
                        if (!song.album.isNullOrBlank()) append(" · ${song.album}")
                    },
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (onToggleLike != null) {
            LikeHeartIcon(
                liked = liked,
                onToggle = onToggleLike,
                modifier = Modifier.size(48.dp),
            )
        }
    }
}
