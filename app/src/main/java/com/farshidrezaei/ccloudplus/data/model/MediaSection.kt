package com.farshidrezaei.ccloudplus.data.model

// Both Hollywood slices narrow the same way, so they share the tags instead of
// keeping two lists that can drift apart.
private val HOLLYWOOD_COUNTRY_TAGS = setOf("امریکا", "آمریکا", "usa", "united states")

/**
 * One filterable slice of the catalogue.
 *
 * Home shelves and the Movies/Series pages share these values, so pressing
 * "مشاهده همه" on a shelf always opens the catalogue with that shelf's own
 * ordering and origin filter already applied.
 */
enum class MediaSection(
    val route: String,
    /** Origin tags ("کشور سازنده") the API uses for this slice. */
    val countryTags: Set<String> = emptySet(),
    /**
     * Country id of the poster feed. That endpoint is the only one that filters
     * by origin on the server, so a country with few titles still opens full.
     */
    val countryId: Int? = null,
    /**
     * Genre id the catalogue endpoint filters by. The API keeps a couple of
     * collections (an English course, English subtitles) among its genres, and
     * titles never carry those tags in their own list, so they can only be
     * asked for server-side instead of narrowed down like a country slice.
     */
    val genreId: Int? = null
) {
    /** `/created/` feed: newest additions first. */
    LATEST("latest"),

    /**
     * The newest additions cut down to American productions: the same feed the
     * "جدیدترین" chip asks for, narrowed by the client like the Hollywood row of
     * Home does. It opens the catalogue pages, so it is the section a visitor
     * meets first.
     */
    LATEST_HOLLYWOOD("latest-hollywood", countryTags = HOLLYWOOD_COUNTRY_TAGS),

    /** `/imdb/` feed: highest rated first. */
    TOP("top"),

    /**
     * The IMDb feed narrowed down to American productions. It keeps the client
     * filter on purpose: Home's Hollywood row is built from that same feed, so
     * the shelf and the page it opens must stay identical.
     */
    HOLLYWOOD("hollywood", countryTags = HOLLYWOOD_COUNTRY_TAGS),

    /**
     * Genre id 16: the catalogue's own shelf of recently added crowd-pleasers.
     * The API files it among the genres although it behaves like a collection,
     * so it gets a chip of its own next to the other shelves.
     */
    COOL_NEW("cool-new", genreId = 16),

    /** Genre id 49: the weekly pick collection. */
    WEEKLY_PICK("weekly-pick", genreId = 49),

    INDIA("india", countryTags = setOf("هند"), countryId = 13),

    SOUTH_KOREA("south-korea", countryTags = setOf("کره جنوبی"), countryId = 10),

    TURKEY("turkey", countryTags = setOf("ترکیه"), countryId = 12),

    SPAIN("spain", countryTags = setOf("اسپانیا"), countryId = 14),

    CHINA("china", countryTags = setOf("چین"), countryId = 6),

    JAPAN("japan", countryTags = setOf("ژاپن"), countryId = 9),

    IRAN("iran", countryTags = setOf("ایران"), countryId = 35),

    /**
     * Genre id 3: animation and anime share one tag. The catalogue filters it
     * server-side, so the chip asks for that genre instead of combing the IMDb
     * feed for the tag. The strip used to carry the label twice - once as this
     * shelf, once as the genre of the same name - and the shelf could only ever
     * show what the first pages of the feed happened to hold.
     */
    ANIMATION("animation", genreId = 3),

    /** Genre id 47: the language-teaching collection. */
    ENGLISH_COURSE("english-course", genreId = 47),

    /** Genre id 52: titles released with English subtitles. */
    ENGLISH_SUBTITLES("english-subtitles", genreId = 52);

    /**
     * True when the feed has to be narrowed on the client. The catalogue
     * endpoint sorts and filters by genre but never by origin, so an origin
     * slice is picked out of the feed here instead.
     */
    val isNarrowed: Boolean
        get() = countryTags.isNotEmpty()

    /** True when the slice is served by the country filter of the poster feed. */
    val isCountryFeed: Boolean
        get() = countryId != null

    /**
     * True when the slice asks for the `/created/` feed instead of `/imdb/`.
     * Only the newest-first chips get that ordering; every other one ranks by
     * score, which is what a country or a genre page is read for.
     */
    val usesCreatedFeed: Boolean
        get() = this == LATEST || this == LATEST_HOLLYWOOD

    companion object {
        fun fromRoute(value: String?): MediaSection =
            entries.firstOrNull { it.route == value } ?: LATEST
    }
}