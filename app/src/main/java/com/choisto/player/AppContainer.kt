package com.choisto.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.offline.DefaultDownloadIndex
import androidx.media3.exoplayer.offline.DefaultDownloaderFactory
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.choisto.player.data.auth.CredentialStore
import com.choisto.player.data.local.AppDatabase
import com.choisto.player.data.network.NavidromeDiscovery
import com.choisto.player.data.network.SubsonicApi
import com.choisto.player.data.network.SubsonicAuthInterceptor
import com.choisto.player.data.network.SubsonicConstants
import com.choisto.player.data.network.SubsonicUrlBuilder
import com.choisto.player.data.repository.AuthRepository
import com.choisto.player.data.repository.LibraryRepository
import com.choisto.player.data.repository.PlaylistRepository
import com.choisto.player.data.repository.SearchRepository
import com.choisto.player.data.settings.CacheSettingsStore
import com.choisto.player.data.settings.QualitySettingsStore
import com.choisto.player.download.ChoistoDownloadService
import com.choisto.player.download.DownloadTracker
import com.choisto.player.playback.PlayerController
import com.choisto.player.playback.SongCacheKeyFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Hand-rolled dependency graph, built once in [ChoistoApplication.onCreate]. A personal app has
 * only a handful of singletons, so this is simpler and lighter than a DI framework. Everything
 * here is process-wide and shares one authenticated OkHttp client and one pair of Media3 caches.
 */
@OptIn(markerClass = [UnstableApi::class])
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // --- Auth + networking ------------------------------------------------

    val credentialStore = CredentialStore(appContext, json)
    val qualitySettingsStore = QualitySettingsStore(appContext)
    val cacheSettingsStore = CacheSettingsStore(appContext)

    /** Shared client: adds Subsonic auth to every request (API, streaming, art, downloads). */
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(SubsonicAuthInterceptor(credentialStore))
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(
                    HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC },
                )
            }
        }
        .build()

    /** Plain client used only for the login ping (no stored credentials yet). */
    private val loginClient = OkHttpClient.Builder().build()

    /** Short-timeout client for the local-network scan: most probed IPs won't answer. */
    private val discoveryClient = OkHttpClient.Builder()
        .connectTimeout(600, TimeUnit.MILLISECONDS)
        .readTimeout(800, TimeUnit.MILLISECONDS)
        .callTimeout(1200, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    val serverDiscovery = NavidromeDiscovery(discoveryClient, json)

    /**
     * API-only client: shares the connection pool/auth of [okHttpClient] but adds an overall
     * call timeout. A short metadata request that stalls (headers received, body never read)
     * then fails instead of spinning forever → the screen can show "Réessayer". The timeout is
     * deliberately NOT on the shared client, which also serves long-lived streaming & downloads.
     */
    private val apiClient: OkHttpClient = okHttpClient.newBuilder()
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(SubsonicConstants.PLACEHOLDER_BASE_URL)
        .client(apiClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    val api: SubsonicApi = retrofit.create(SubsonicApi::class.java)
    val urlBuilder = SubsonicUrlBuilder(credentialStore, qualitySettingsStore)

    // --- Persistence ------------------------------------------------------

    private val database = AppDatabase.build(appContext)
    private val downloadedSongDao = database.downloadedSongDao()

    // --- Repositories -----------------------------------------------------

    val authRepository = AuthRepository(credentialStore, loginClient, json)
    val libraryRepository = LibraryRepository(api)
    val searchRepository = SearchRepository(api)
    val playlistRepository = PlaylistRepository(api)

    // --- Media3 caches & data sources ------------------------------------

    private val databaseProvider = StandaloneDatabaseProvider(appContext)

    /** Permanent store for explicit downloads (app-internal; cleared on uninstall). */
    private val downloadCache = SimpleCache(
        File(appContext.filesDir, "downloads"),
        NoOpCacheEvictor(),
        databaseProvider,
    )

    /** Transient LRU cache for streamed (non-downloaded) audio. Size is read once at startup
     * from [cacheSettingsStore]; changing it in Settings takes effect on next app launch. */
    private val streamCache = SimpleCache(
        File(appContext.cacheDir, "media_stream"),
        LeastRecentlyUsedCacheEvictor(cacheSettingsStore.current()),
        databaseProvider,
    )

    val httpDataSourceFactory = OkHttpDataSource.Factory(okHttpClient)

    /** Streaming tier: read/write the LRU cache, fall back to the network. */
    private val streamingCacheFactory = CacheDataSource.Factory()
        .setCache(streamCache)
        .setUpstreamDataSourceFactory(httpDataSourceFactory)
        .setCacheKeyFactory(SongCacheKeyFactory)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    /** Playback tier: read-only download cache first, then the streaming tier. */
    val playbackDataSourceFactory: CacheDataSource.Factory = CacheDataSource.Factory()
        .setCache(downloadCache)
        .setUpstreamDataSourceFactory(streamingCacheFactory)
        .setCacheKeyFactory(SongCacheKeyFactory)
        .setCacheWriteDataSinkFactory(null)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    // --- Downloads --------------------------------------------------------

    private val downloadCacheDataSourceFactory = CacheDataSource.Factory()
        .setCache(downloadCache)
        .setUpstreamDataSourceFactory(httpDataSourceFactory)
        .setCacheKeyFactory(SongCacheKeyFactory)

    val downloadManager: DownloadManager = DownloadManager(
        appContext,
        DefaultDownloadIndex(databaseProvider),
        DefaultDownloaderFactory(
            downloadCacheDataSourceFactory,
            Executors.newFixedThreadPool(MAX_PARALLEL_DOWNLOADS),
        ),
    ).apply {
        maxParallelDownloads = MAX_PARALLEL_DOWNLOADS
    }

    val downloadNotificationHelper =
        DownloadNotificationHelper(appContext, ChoistoDownloadService.DOWNLOAD_CHANNEL_ID)

    val downloadTracker = DownloadTracker(
        appContext,
        downloadManager,
        downloadedSongDao,
        urlBuilder,
        appScope,
    )

    // --- Playback + images -----------------------------------------------

    val playerController = PlayerController(appContext, urlBuilder)

    /** Coil loader that reuses the authenticated client so cover art carries auth params. */
    val imageLoader: ImageLoader = ImageLoader.Builder(appContext)
        .components {
            add(OkHttpNetworkFetcherFactory(callFactory = { okHttpClient }))
        }
        .build()

    /** Empties the transient streaming cache (does not touch explicit downloads). */
    fun clearStreamCache() {
        for (key in HashSet(streamCache.keys)) {
            streamCache.removeResource(key)
        }
    }

    /** Current on-disk size of the transient streaming cache, in bytes. */
    fun streamCacheSizeBytes(): Long = streamCache.cacheSpace

    companion object {
        private const val MAX_PARALLEL_DOWNLOADS = 3
    }
}
