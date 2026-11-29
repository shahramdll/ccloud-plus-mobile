package com.farshidrezaei.ccloudplus.data.model

import kotlinx.serialization.Serializable

@Serializable
data class VideoPlayerSettings(
    val seekTimeSeconds: Int = DEFAULT_SEEK_TIME_SECONDS,
    /** Budget of the on-disk media cache, in megabytes. */
    val cacheSizeMb: Int = DEFAULT_CACHE_SIZE_MB
) {
    companion object {
        const val DEFAULT_CACHE_SIZE_MB = 30

        /**
         * Step of the fast-forward and rewind keys. Five seconds is the value a
         * viewer expects from a remote, so a fresh install starts there.
         */
        const val DEFAULT_SEEK_TIME_SECONDS = 5

        /** Offered in Settings, ascending so the chip row reads naturally. */
        val SEEK_TIME_OPTIONS_SECONDS = listOf(3, 5, 10, 15, 30)

        /** Sizes offered in Settings, ascending so the chip row reads naturally. */
        val CACHE_SIZE_OPTIONS_MB = listOf(20, 30, 50, 100, 200, 300, 400, 500)

        val DEFAULT = VideoPlayerSettings()
    }
}