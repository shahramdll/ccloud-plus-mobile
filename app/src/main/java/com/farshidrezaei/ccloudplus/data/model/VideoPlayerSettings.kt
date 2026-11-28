package com.farshidrezaei.ccloudplus.data.model

import kotlinx.serialization.Serializable

@Serializable
data class VideoPlayerSettings(
    val seekTimeSeconds: Int = 10,
    /** Budget of the on-disk media cache, in megabytes. */
    val cacheSizeMb: Int = DEFAULT_CACHE_SIZE_MB
) {
    companion object {
        const val DEFAULT_CACHE_SIZE_MB = 30

        /** Sizes offered in Settings, ascending so the chip row reads naturally. */
        val CACHE_SIZE_OPTIONS_MB = listOf(20, 30, 50, 100, 200, 300, 400, 500)

        val DEFAULT = VideoPlayerSettings()
    }
}