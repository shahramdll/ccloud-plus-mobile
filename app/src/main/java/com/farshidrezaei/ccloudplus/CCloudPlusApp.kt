package com.farshidrezaei.ccloudplus

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.farshidrezaei.ccloudplus.core.error.CrashHandler
import com.farshidrezaei.ccloudplus.core.theme.ThemeManager
import com.farshidrezaei.ccloudplus.core.utils.TitleOverrides
import java.io.File

class CCloudPlusApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        // Install global crash guard
        CrashHandler.install(this)
        ThemeManager.initialize(this)
        // Custom titles are read by the poster cards, so they have to be in
        // memory before the first shelf is composed rather than after a fetch.
        TitleOverrides.initialize(this)
    }

    /**
     * Posters are most of what this app holds in memory and most of what it waits
     * for on first paint, so Coil is configured once here and every `AsyncImage`
     * in the app picks it up.
     *
     * Coil is told to keep its own copy of every poster instead of trusting the
     * headers of the image host (`respectCacheHeaders`): a shelf that was on screen
     * a minute ago would otherwise be downloaded and decoded again from scratch,
     * which is what makes a second visit to Home crawl on a TV box.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            // A shelf on a TV set is a row of full-height posters; 20% of the heap
            // holds the visible ones plus the neighbours, and trimming is cheaper
            // than pushing the process toward the low-memory threshold.
            .memoryCache {
                MemoryCache.Builder(this@CCloudPlusApp)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "image_cache"))
                    .maxSizeBytes(DISK_CACHE_BYTES)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()

    private companion object {
        /** Room for the posters of a few hundred titles, no more. */
        const val DISK_CACHE_BYTES = 150L * 1024 * 1024
    }
}
