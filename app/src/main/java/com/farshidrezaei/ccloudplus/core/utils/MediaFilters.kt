package com.farshidrezaei.ccloudplus.core.utils

import com.farshidrezaei.ccloudplus.data.model.AudioType
import com.farshidrezaei.ccloudplus.data.model.Country
import com.farshidrezaei.ccloudplus.data.model.MediaSection
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.model.Source

// Origin tags are compared loosely: the feed writes the same country two ways,
// "امریکا" and "آمریکا", and spells a two-word origin with a plain space.
private fun String.asTag(): String = trim().lowercase().replace(" ", "")

/** One of the producer countries carries one of the section's tags. */
private fun List<Country>.matchesOrigin(tags: Set<String>): Boolean {
    val origins = map { it.title.asTag() }
    return tags.any { it.asTag() in origins }
}

/**
 * True when the title belongs to the shelf/section asked for. Sorting and
 * paging are done by the API, and so is the genre narrowing - only an origin
 * slice still has to be picked out of the feed here.
 */
fun Movie.inSection(section: MediaSection): Boolean =
    section.countryTags.isEmpty() || country.matchesOrigin(section.countryTags)

fun Series.inSection(section: MediaSection): Boolean =
    section.countryTags.isEmpty() || country.matchesOrigin(section.countryTags)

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

// The catalogue keeps no audio field: it writes what a title offers into the info
// sheet ("زبان: دوبله پارسی", "زیرنویس چسبیده پارسی") and into the download
// labels ("1080 دوبله", "480 زیرنویس"). One of those labels reads
// "بدون زیرنویس", which a plain keyword search would count the wrong way round.
private const val DUB_TAG = "دوبله"
private const val SUB_TAG = "زیرنویس"

// The sheet also breaks the subtitle word apart.
private const val SUB_TAG_SPLIT = "زیر نویس"
private const val AUDIO_NEGATION = "بدون"

/** True when the text names [tag] somewhere that does not follow a "بدون". */
private fun String.mentionsAudio(tag: String): Boolean {
    var at = indexOf(tag)
    while (at >= 0) {
        if (!substring(0, at).trimEnd().endsWith(AUDIO_NEGATION)) return true
        at = indexOf(tag, at + tag.length)
    }
    return false
}

private fun audioOffered(audio: AudioType, description: String, sources: List<Source>): Boolean {
    if (audio == AudioType.ALL) return true
    val signals = buildString {
        append(description)
        sources.forEach { append('\n').append(it.quality).append(' ').append(it.type) }
    }
    return when (audio) {
        AudioType.DUBBED -> signals.mentionsAudio(DUB_TAG)
        AudioType.SUBTITLED ->
            signals.mentionsAudio(SUB_TAG) || signals.mentionsAudio(SUB_TAG_SPLIT)
        AudioType.ALL -> true
    }
}

/** Does the title offer what the "صوت و دوبله" row of the filter sheet asks for? */
fun Movie.matchesAudio(audio: AudioType): Boolean = audioOffered(audio, description, sources)

// The series feed ships no sources, so its info sheet is all there is to read.
fun Series.matchesAudio(audio: AudioType): Boolean = audioOffered(audio, description, emptyList())