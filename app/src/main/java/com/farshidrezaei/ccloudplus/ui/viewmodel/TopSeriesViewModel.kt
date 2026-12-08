package com.farshidrezaei.ccloudplus.ui.viewmodel

import com.farshidrezaei.ccloudplus.data.model.FilterType

/** Series counterpart of [TopMoviesViewModel]: the catalogue in IMDb order. */
class TopSeriesViewModel : SeriesViewModel() {
    override val initialFilterType: FilterType get() = FilterType.BY_IMDB

    /** Counterpart of [TopMoviesViewModel]: Home never shows a genre filter. */
    override val wantsGenres: Boolean get() = false
}