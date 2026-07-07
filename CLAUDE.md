# Choisto Player — guide pour Claude

App Android native de streaming Navidrome (API Subsonic). Package : `com.choisto.player`.

## Contraintes de build critiques

- **Kotlin pinné à 2.3.21** — KSP (requis par Room) n'a pas encore de build pour Kotlin 2.4+. Ne pas monter Kotlin sans vérifier KSP.
- AGP 8.13.2 / Gradle 8.14.5 / compileSdk 36 / targetSdk 36.
- **Le build se fait dans Android Studio uniquement.** `./gradlew` échoue dans cet environnement (sélecteurs NIO bloqués). Ne jamais tenter de compiler via Bash/PowerShell ici.
- Media3 `@UnstableApi` : toujours `@androidx.annotation.OptIn(markerClass=[UnstableApi::class])` — pas `kotlin.OptIn`, pas `@UnstableApi` propagant.

## Architecture

```
app/src/main/java/com/choisto/player/
├── AppContainer.kt          DI manuel, singleton par Activity
├── data/
│   ├── model/Models.kt      Album, Artist, Song, Playlist, …
│   ├── network/
│   │   ├── SubsonicApi.kt   Interface Retrofit (endpoints Subsonic)
│   │   ├── SubsonicAuthInterceptor.kt  Auth token salé md5(password+salt)
│   │   └── dto/SubsonicDtos.kt  DTOs JSON + toDomain()
│   ├── auth/                ServerConfig + Android Keystore + DataStore
│   ├── local/               Room DB (téléchargements)
│   └── repository/
│       ├── LibraryRepository.kt   getArtists, getAlbum, getAlbumList, getSongs
│       ├── SearchRepository.kt
│       └── PlaylistRepository.kt
├── playback/
│   ├── PlaybackService.kt   MediaLibraryService (foreground)
│   ├── PlayerController.kt  playSongs(list, index), pause, seek, …
│   └── SubsonicDataSourceFactory.kt + SongCacheKeyFactory.kt
├── download/DownloadManager.kt  Media3, cache LRU + offline
└── ui/
    ├── ChoistoNavHost.kt    Navigation Compose
    ├── common/              LoadState, AlbumArt, EmptyBox, ErrorBox, LoadingBox
    ├── library/
    │   ├── LibraryHomeScreen.kt  Onglets Albums / Artistes / Chansons
    │   ├── LibraryViewModel.kt   albums, artists, songs (LoadState), featuredAlbum
    │   └── ArtistDetailScreen.kt
    ├── nowplaying/NowPlayingScreen.kt
    ├── search/SearchScreen.kt + SearchViewModel.kt
    ├── playlist/
    ├── downloads/
    ├── settings/SettingsScreen.kt
    └── login/LoginScreen.kt
```

## Écran Bibliothèque (LibraryHomeScreen)

3 onglets pilule : **Albums** (0) · **Artistes** (1) · **Chansons** (2).

- **AlbumsTab** : héro immersif (`HeroFeatured`, 392 dp), onglets, rail « Récemment ajoutés » (8 albums), grille `LazyVerticalGrid`.
- **ArtistsTab** : `LazyColumn` de `ArtistRow` (avatar circulaire + nom + nb albums).
- **SongsTab** : `LazyColumn` de `SongRow` (pochette 52 dp arrondie + titre + artiste · album). Un tap lance la lecture depuis la position dans la liste complète.

`PillTabs` : indicateur violet glissant animé (`tween(340)`), 3 cellules égales.

## Palette « Nocturne » (fixe, dynamicColor = off)

| Variable | Hex |
|---|---|
| `ScreenBg` | `#0D0B12` |
| `ElevSurface` | `#191621` |
| `TextPrimary` | `#ECE7F2` |
| `TextMuted` | `#9B91A8` |
| `TextFaint` | `#7E7589` |
| `Violet` | `#CFBCFF` |
| `VioletMid` | `#8A6AD8` |
| `VioletDeep` | `#6A4FB0` |
| `Pink` | `#EFB8E6` |

Style général : coins très arrondis (12–18 dp), ombres portées (`shadow`), boutons pilule.

## LoadState

```kotlin
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Success<T>(val data: T) : LoadState<T>
    data class Error(val message: String) : LoadState<Nothing>
}
```

Chaque ViewModel a un `LoadState` par ressource indépendante — jamais un objet combiné partagé entre 2 coroutines (risque de lost-update).

## Réseau / Auth

- HTTP en clair autorisé globalement (`network_security_config.xml`) — l'hôte est saisi à l'exécution.
- Auth Subsonic : paramètres `u`, `t` (md5), `s` (salt), `v=1.16.1`, `c=choisto`, `f=json` injectés par `SubsonicAuthInterceptor`.
- Client OkHttp partagé entre API, streaming et downloads. **Ne pas ajouter de timeout global dessus** ; utiliser un client dérivé (`apiClient`) pour les appels API seuls.

## Serveur de développement

`http://desktopserver:4533` — Navidrome 0.62.0, API Subsonic 1.16.1. Non accessible depuis l'émulateur (sous-réseaux disjoints) ; tester sur vrai téléphone ou brancher l'émulateur sur le même réseau.

## Émulateur

AVD `Pixel_7_API36` sur `system-images;android-36;google_apis_playstore;x86_64` (image stable 4 Ko). Éviter les images preview ou `ps16k`.
