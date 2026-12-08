package com.farshidrezaei.ccloudplus.ui.viewmodel

import com.farshidrezaei.ccloudplus.data.model.FilterType

/**
 * The movie catalogue in IMDb order (`/imdb/`).
 *
 * Home's "برترین"/"هالیوود" rows and the matching catalogue section read the
 * same feed, so a shelf and its "مشاهده همه" page can never disagree about the
 * ranking. A separate instance from the tab keeps the newest-first catalogue
 * untouched.
 */
class TopMoviesViewModel : MoviesViewModel() {
    override val initialFilterType: FilterType get() = FilterType.BY_IMDB

    // Home shows no genre filter, so this instance keeps the request off its
    // start-up path.
    override val wantsGenres: Boolean get() = false
}