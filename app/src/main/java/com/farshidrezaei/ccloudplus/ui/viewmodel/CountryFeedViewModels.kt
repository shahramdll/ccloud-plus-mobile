package com.farshidrezaei.ccloudplus.ui.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.farshidrezaei.ccloudplus.data.model.FilterType
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.repository.CountryPostersRepository

/**
 * Country slices read `/poster/by/filtres/0/{country}/{sort}/`: the only
 * endpoint that filters by origin on the server. The catalogue feed can only
 * sort, so a country with a small share of the ranking would open on an almost
 * empty grid there.
 *
 * The poster feed mixes both media types on every page. The screen drops the
 * other one, and paging keeps walking because the page itself is never empty.
 */
open class CountryMoviesViewModel(private val countryId: Int) : MoviesViewModel() {
    private val repository by lazy { CountryPostersRepository() }

    override val initialFilterType: FilterType get() = FilterType.BY_IMDB

    // The poster endpoint has no genre parameter: the page narrows the posters
    // it already has, so a chip tap must not throw the feed away.
    override fun selectGenre(genreId: Int) {
        selectedGenreId = genreId
    }

    override suspend fun fetchItems(page: Int, genreId: Int, filterType: FilterType): List<Movie> =
        repository.getPostersByCountry(countryId, page, filterType).map { it.toMovie() }

    companion object {
        fun factory(countryId: Int): ViewModelProvider.Factory = viewModelFactory {
            initializer { CountryMoviesViewModel(countryId) }
        }
    }
}

open class CountrySeriesViewModel(private val countryId: Int) : SeriesViewModel() {
    private val repository by lazy { CountryPostersRepository() }

    override val initialFilterType: FilterType get() = FilterType.BY_IMDB

    override fun selectGenre(genreId: Int) {
        selectedGenreId = genreId
    }

    override suspend fun fetchItems(page: Int, genreId: Int, filterType: FilterType): List<Series> =
        repository.getPostersByCountry(countryId, page, filterType).map { it.toSeries() }

    companion object {
        fun factory(countryId: Int): ViewModelProvider.Factory = viewModelFactory {
            initializer { CountrySeriesViewModel(countryId) }
        }
    }
}