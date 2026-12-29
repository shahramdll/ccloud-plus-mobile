package com.farshidrezaei.ccloudplus.data.model

import kotlinx.serialization.Serializable

/** Removes the trailing quality tag, e.g. "(1080p)", from a saved title. */
private val QUALITY_TAG = Regex("\\s*\\([^)]*\\)\\s*$")

@Serializable
data class ContinueWatchingItem(
    val id: Int,
    val type: String, // "movie" or "series"
    val title: String,
    val poster: String,
    val videoUrl: String,
    val positionMs: Long,
    val durationMs: Long,
    val seriesId: Int = 0,
    val seasonId: Int = 0,
    val episodeId: Int = 0,
    // Position of the episode inside its series, recorded when playback starts.
    // Entries written before this existed keep 0 and fall back to the title.
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    /**
     * True once the viewer reached the end of a film. The entry stays in the
     * history — it is the record that the title was seen — but home's "continue"
     * row has nothing left to continue, so it hides these.
     */
    val finished: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    val progressFloat: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    /** True when the entry belongs to an episode rather than to a film. */
    val isSeries: Boolean
        get() = type == "series"

    /** The name a card shows, without the quality tag the player appends. */
    val cardTitle: String
        get() = QUALITY_TAG.replace(title, "").trim()

    /**
     * Series entries read as two card lines — the show above, where the viewer
     * stands below — so a history full of episodes still reads as a list of
     * shows. The second line is the season and episode number rather than the
     * episode's own name; older entries without those numbers keep the name.
     *
     * Both screens that list the history (home and the watched page) go through
     * here, so the two never drift apart.
     */
    val cardLines: Pair<String, String>?
        get() {
            if (!isSeries) return null
            val cleaned = cardTitle
            val separator = cleaned.indexOf(" - ")
            if (separator <= 0) return null
            val show = cleaned.substring(0, separator).trim()
            val episode = cleaned.substring(separator + 3).trim()
            val position = if (seasonNumber > 0 && episodeNumber > 0) {
                "فصل $seasonNumber - قسمت $episodeNumber"
            } else {
                episode
            }
            return if (show.isNotEmpty() && position.isNotEmpty()) show to position else null
        }
}