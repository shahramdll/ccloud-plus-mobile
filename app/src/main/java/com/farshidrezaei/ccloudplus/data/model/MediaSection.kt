package com.farshidrezaei.ccloudplus.data.model

/**
 * One filterable slice of the catalogue.
 *
 * Home shelves and the Movies/Series pages share these values, so pressing
 * "مشاهده همه" on a shelf always opens the catalogue with that shelf's own
 * ordering and collection already applied.
 *
 * A section names no country any more. Origin is the second filter row of the
 * catalogue pages, so "برترین" and "امریکا" can be asked for together instead of
 * being two chips that switch each other off.
 */
enum class MediaSection(
    val route: String,
    /**
     * Genre id the catalogue endpoint filters by. The API keeps a couple of
     * collections (an English course, English subtitles) among its genres, and
     * titles never carry those tags in their own list, so they can only be
     * asked for server-side instead of narrowed down out of the pages.
     */
    val genreId: Int? = null
) {
    /** `/created/` feed: newest additions first. */
    LATEST("latest"),

    /** `/imdb/` feed: highest rated first. */
    TOP("top"),

    /**
     * Genre id 16: the catalogue's own shelf of recently added crowd-pleasers.
     * The API files it among the genres although it behaves like a collection,
     * so it gets a chip of its own next to the other shelves.
     */
    COOL_NEW("cool-new", genreId = 16),

    /** Genre id 49: the weekly pick collection. */
    WEEKLY_PICK("weekly-pick", genreId = 49),

    /**
     * Genre id 3: animation and anime share one tag. The catalogue filters it
     * server-side, so the chip asks for that genre instead of combing the ranked
     * feed for the tag.
     */
    ANIMATION("animation", genreId = 3),

    /** Genre id 47: the language-teaching collection. */
    ENGLISH_COURSE("english-course", genreId = 47),

    /** Genre id 52: titles released with English subtitles. */
    ENGLISH_SUBTITLES("english-subtitles", genreId = 52);

    /**
     * True when the slice asks for the `/created/` feed instead of `/imdb/`.
     * Only the newest-first chip gets that ordering; every other one ranks by
     * score, which is what a collection page is read for.
     */
    val usesCreatedFeed: Boolean
        get() = this == LATEST

    companion object {
        fun fromRoute(value: String?): MediaSection =
            entries.firstOrNull { it.route == value } ?: LATEST
    }
}
