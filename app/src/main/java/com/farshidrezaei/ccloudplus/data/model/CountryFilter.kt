package com.farshidrezaei.ccloudplus.data.model

/**
 * The origin row of the catalogue pages, sitting under the shelf chips.
 *
 * The poster endpoint is the only one that filters by country, and it takes the
 * genre and the ordering as well, so a picked origin composes with the chip above
 * it in a single request instead of being narrowed out of pages that mostly hold
 * other countries.
 */
object CountryFilter {
    /** "همه": no origin is asked for, so the pure movie/serie feed answers. */
    const val ALL_ID = 0

    /**
     * The United States leads the row: it is what the "هالیوود" shelves have
     * always meant, and the biggest share of the catalogue.
     */
    const val USA_ID = 1

    private const val ALL_LABEL = "همه"
    private const val USA_LABEL = "آمریکا"

    // The catalogue writes the same country two ways, and lists one or two of them
    // under the same name twice, so the row collapses those entries.
    private val USA_NAMES = setOf(USA_LABEL, "امریکا")

    /**
     * The origins worth reaching before the alphabet, in the order the row shows
     * them. They are matched by name rather than by id: the catalogue numbers its
     * countries for internal use, while these are the labels it prints.
     */
    private val pinnedNames = listOf(
        USA_LABEL, "هند", "کره جنوبی", "ترکیه", "ایران", "فرانسه", "اسپانیا",
        "چین", "ژاپن", "ایتالیا", "آلمان", "کانادا", "استرالیا", "انگلستان"
    )

    /** Sentinel chip that stands for [ALL_ID] at the head of the row. */
    private val allChip = Country(id = ALL_ID, title = ALL_LABEL, image = "")

    /** Fallback chip for a catalogue that stops listing its own first country. */
    private val usaChip = Country(id = USA_ID, title = USA_LABEL, image = "")

    /** Catalogue spelling folded onto the single name the row prints for it. */
    private fun chipName(country: Country): String {
        val title = country.title.trim()
        return if (country.id == USA_ID || title in USA_NAMES) USA_LABEL else title
    }

    /**
     * Chip order: "همه", then [pinnedNames] in that order, then every remaining
     * country as the catalogue lists it, each name once. A pinned name the
     * catalogue stopped printing is skipped rather than invented, so the tail
     * never loses its real entry to a placeholder. Empty while the list is still
     * on its way, so the row appears with its full set instead of as a lone "همه".
     */
    fun chips(countries: List<Country>): List<Country> {
        if (countries.isEmpty()) return emptyList()

        val byName = LinkedHashMap<String, Country>()
        for (country in countries) {
            val name = chipName(country)
            if (name.isNotEmpty() && !byName.containsKey(name)) byName[name] = country
        }

        // Removing as the head takes a chip is what keeps it out of the tail.
        val pinned = pinnedNames.mapNotNull { name ->
            byName.remove(name) ?: name.takeIf { it == USA_LABEL }?.let { usaChip }
        }

        return listOf(allChip) + pinned + byName.values
    }
}
