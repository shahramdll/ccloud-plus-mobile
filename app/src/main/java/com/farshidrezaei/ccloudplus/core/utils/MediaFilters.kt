package com.farshidrezaei.ccloudplus.core.utils

import com.farshidrezaei.ccloudplus.data.model.Country
import com.farshidrezaei.ccloudplus.data.model.Genre
import com.farshidrezaei.ccloudplus.data.model.MediaSection
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Series

// Origin tags are compared loosely: the feed mixes "امریکا" and "آمریکا" for
// the same country, and "انیمیشن + انیمه" ships with spaces around the plus.
private fun String.asTag(): String = trim().lowercase().replace(" ", "")

/** One of the producer countries carries one of the section's tags. */
private fun List<Country>.matchesOrigin(tags: Set<String>): Boolean {
    val origins = map { it.title.asTag() }
    return tags.any { it.asTag() in origins }
}

/** One of the genres carries one of the section's tags (animation/anime). */
private fun List<Genre>.matchesGenre(tags: Set<String>): Boolean {
    val names = map { it.title.asTag() }
    return tags.any { it.asTag() in names }
}

/**
 * True when the title belongs to the shelf/section asked for. Sorting and
 * paging are done by the API, the slice itself is narrowed here.
 */
fun Movie.inSection(section: MediaSection): Boolean = when {
    section.countryTags.isNotEmpty() -> country.matchesOrigin(section.countryTags)
    section.genreTags.isNotEmpty() -> genres.matchesGenre(section.genreTags)
    else -> true
}

fun Series.inSection(section: MediaSection): Boolean = when {
    section.countryTags.isNotEmpty() -> country.matchesOrigin(section.countryTags)
    section.genreTags.isNotEmpty() -> genres.matchesGenre(section.genreTags)
    else -> true
}

fun Movie.isHollywood(): Boolean = inSection(MediaSection.HOLLYWOOD)

fun Series.isHollywood(): Boolean = inSection(MediaSection.HOLLYWOOD)

/**
 * Announcement entries (app updates, subtitle notices) ship without a playable
 * source. They belong to no poster shelf and would otherwise rank first in the
 * IMDb feed, where the API gives them a 10.0 score.
 */
fun Movie.isPlayable(): Boolean = sources.isNotEmpty()

// A co-production lists its lead country first; two captions is all a poster
// chip can show before the label starts to ellipsize.
private const val CARD_ORIGIN_LIMIT = 2

/** Producer countries as one card caption, e.g. "امریکا، انگلستان". */
fun List<Country>.originLabel(): String =
    map { it.title.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(CARD_ORIGIN_LIMIT)
        .joinToString("، ")

/** Lead producer country for the narrow Home cards. */
fun List<Country>.primaryOrigin(): String? =
    map { it.title.trim() }.firstOrNull { it.isNotEmpty() }