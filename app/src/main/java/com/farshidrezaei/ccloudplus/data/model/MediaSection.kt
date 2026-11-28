package com.farshidrezaei.ccloudplus.data.model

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
    /** Genre tags the API uses when the slice is not a country. */
    val genreTags: Set<String> = emptySet(),
    /**
     * Country id of the poster feed. That endpoint is the only one that filters
     * by origin on the server, so a country with few titles still opens full.
     */
    val countryId: Int? = null
) {
    /** `/created/` feed: newest additions first. */
    LATEST("latest"),

    /** `/imdb/` feed: highest rated first. */
    TOP("top"),

    /**
     * The IMDb feed narrowed down to American productions. It keeps the client
     * filter on purpose: Home's Hollywood row is built from that same feed, so
     * the shelf and the page it opens must stay identical.
     */
    HOLLYWOOD("hollywood", countryTags = setOf("امریکا", "آمریکا", "usa", "united states")),

    INDIA("india", countryTags = setOf("هند"), countryId = 13),

    SOUTH_KOREA("south-korea", countryTags = setOf("کره جنوبی"), countryId = 10),

    TURKEY("turkey", countryTags = setOf("ترکیه"), countryId = 12),

    SPAIN("spain", countryTags = setOf("اسپانیا"), countryId = 14),

    CHINA("china", countryTags = setOf("چین"), countryId = 6),

    JAPAN("japan", countryTags = setOf("ژاپن"), countryId = 9),

    IRAN("iran", countryTags = setOf("ایران"), countryId = 35),

    /** Genre id 3 in the API: animation and anime share one tag. */
    ANIMATION("animation", genreTags = setOf("انیمیشن + انیمه"));

    /**
     * True when the feed has to be narrowed on the client: the catalogue
     * endpoint only sorts, it cannot filter by origin or by anime.
     */
    val isNarrowed: Boolean
        get() = countryTags.isNotEmpty() || genreTags.isNotEmpty()

    /** True when the slice is served by the country filter of the poster feed. */
    val isCountryFeed: Boolean
        get() = countryId != null

    companion object {
        fun fromRoute(value: String?): MediaSection =
            entries.firstOrNull { it.route == value } ?: LATEST
    }
}