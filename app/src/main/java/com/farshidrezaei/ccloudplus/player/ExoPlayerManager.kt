package com.farshidrezaei.ccloudplus.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import com.farshidrezaei.ccloudplus.core.config.ApiConfig
import com.farshidrezaei.ccloudplus.core.config.AppConstants
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import java.io.File

@OptIn(UnstableApi::class)
object ExoPlayerManager {
    @Volatile
    private var simpleCache: SimpleCache? = null

    @Volatile
    private var databaseProvider: StandaloneDatabaseProvider? = null

    /** Budget the open cache was built with, so a changed setting can be noticed. */
    @Volatile
    private var openedCacheSizeBytes: Long = -1L

    /**
     * The disk budget the user picked in Settings, in bytes.
     */
    private fun configuredCacheSizeBytes(context: Context): Long =
        StorageUtils.loadVideoPlayerSettings(context.applicationContext)
            .cacheSizeMb.coerceAtLeast(1) * AppConstants.BYTES_PER_MB

    private fun getSimpleCache(context: Context): SimpleCache {
        val appContext = context.applicationContext
        val sizeBytes = configuredCacheSizeBytes(appContext)
        return synchronized(this) {
            val cached = simpleCache
            if (cached != null && openedCacheSizeBytes == sizeBytes) return@synchronized cached

            // The eviction budget is fixed when a SimpleCache is constructed, so
            // a size change needs a fresh instance. Safe here: players are built
            // per screen and Settings is only reachable while none is open.
            if (cached != null) releaseCache()

            val cacheDir = File(appContext.cacheDir, AppConstants.VIDEO_CACHE_DIR_NAME)
            val provider = StandaloneDatabaseProvider(appContext)
            val evictor = LeastRecentlyUsedCacheEvictor(sizeBytes)
            SimpleCache(cacheDir, evictor, provider).also { cache ->
                databaseProvider = provider
                openedCacheSizeBytes = sizeBytes
                simpleCache = cache
            }
        }
    }

    fun buildCacheDataSourceFactory(context: Context): DataSource.Factory {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs((ApiConfig.CONNECT_TIMEOUT_SECONDS * 1000).toInt())
            .setReadTimeoutMs((ApiConfig.READ_TIMEOUT_SECONDS * 1000).toInt())
            .setAllowCrossProtocolRedirects(true)
            
        val defaultDataSourceFactory = DefaultDataSource.Factory(context.applicationContext, httpDataSourceFactory)
        val cache = getSimpleCache(context)

        return CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(defaultDataSourceFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    /**
     * Media source factory that keeps captions in reach of the sync control.
     *
     * Parsing subtitles while the track is read (instead of at the last moment)
     * is what lets [SubtitleSync] move a caption before or after the picture;
     * the cached stream is unchanged.
     */
    private fun buildMediaSourceFactory(context: Context): MediaSource.Factory {
        val factory = DefaultMediaSourceFactory(buildCacheDataSourceFactory(context))
        factory.experimentalParseSubtitlesDuringExtraction(true)
        factory.setSubtitleParserFactory(
            SubtitleSyncParserFactory(DefaultSubtitleParserFactory())
        )
        return factory
    }

    /**
     * Points a player at the on-disk media cache, so a rewatch or a seek
     * backwards plays from storage instead of downloading the stream again.
     *
     * The cache is best effort: a device that cannot open it must still be able
     * to play, which is why the caller keeps its plain builder as a fallback.
     */
    fun withMediaCache(builder: ExoPlayer.Builder, context: Context): ExoPlayer.Builder =
        builder.setMediaSourceFactory(buildMediaSourceFactory(context))

    /**
     * Ties the disk cache to the stream that is about to play.
     *
     * A TV box only has room for the film in front of the viewer, so the cache
     * follows the stream instead of accumulating fragments of everything that
     * was ever watched. Opening a different stream drops the previous one;
     * reopening the same stream keeps it, so coming back to a film still seeks
     * offline. Must be called before the player is built.
     */
    fun openMediaSession(context: Context, mediaKey: String) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(AppConstants.PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(AppConstants.KEY_CACHED_MEDIA, null) == mediaKey) return

        clearCache(appContext)
        prefs.edit().putString(AppConstants.KEY_CACHED_MEDIA, mediaKey).apply()
    }

    /** Drops the cached stream and the directory that holds it. */
    fun clearCache(context: Context) {
        releaseCache()
        try {
            File(context.applicationContext.cacheDir, AppConstants.VIDEO_CACHE_DIR_NAME)
                .deleteRecursively()
        } catch (ignored: Exception) {}
    }

    fun createOptimizedPlayer(context: Context): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                AppConstants.DEFAULT_BUFFER_MIN_MS,
                AppConstants.DEFAULT_BUFFER_MAX_MS,
                AppConstants.DEFAULT_BUFFER_FOR_PLAYBACK_MS,
                AppConstants.DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val mediaSourceFactory = buildMediaSourceFactory(context)

        return ExoPlayer.Builder(context.applicationContext)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setSeekForwardIncrementMs(10000)
            .setSeekBackIncrementMs(10000)
            .build()
    }

    fun releaseCache() {
        synchronized(this) {
            try {
                simpleCache?.release()
            } catch (ignored: Exception) {}
            // SimpleCache does not own the database provider, so closing it here
            // is what lets the cache directory be wiped while the app is alive.
            try {
                databaseProvider?.close()
            } catch (ignored: Exception) {}
            simpleCache = null
            databaseProvider = null
            openedCacheSizeBytes = -1L
        }
    }
}
