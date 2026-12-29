package com.farshidrezaei.ccloudplus.ui.viewmodel

/**
 * The catalogue's own "سریال های بروز شده" collection: series whose pages the site
 * has touched most recently, in that order. It is the only update signal the API
 * offers - no list item, season or episode carries a date - and it is what the
 * genre tag printed on a card already points at.
 *
 * Home reads it twice, so the fetch happens once: the Hollywood slice as one shelf
 * and the rest of the collection as the shelf below it. Paging is what fills the
 * Hollywood row, because the collection is mostly Asian titles and an American
 * production appears only every few cards.
 */
class UpdatedSeriesViewModel : SeriesViewModel() {
    companion object {
        /** Id of the collection in `/genre/all`, also the tag a card can carry. */
        const val UPDATED_SERIES_GENRE_ID = 31
    }

    /** Applied to the first request, so the feed opens already narrowed. */
    override val initialGenreId: Int get() = UPDATED_SERIES_GENRE_ID

    /** Counterpart of [TopSeriesViewModel]: Home never shows a genre filter. */
    override val wantsGenres: Boolean get() = false
}
