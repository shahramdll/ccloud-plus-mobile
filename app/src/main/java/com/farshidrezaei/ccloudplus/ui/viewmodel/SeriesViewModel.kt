package com.farshidrezaei.ccloudplus.ui.viewmodel

import com.farshidrezaei.ccloudplus.core.utils.matchesAudio
import com.farshidrezaei.ccloudplus.data.model.*
import com.farshidrezaei.ccloudplus.data.repository.CountryPostersRepository
import com.farshidrezaei.ccloudplus.data.repository.SeriesRepository

open class SeriesViewModel : BaseMediaListViewModel<Series>() {
    private val repository by lazy { SeriesRepository() }
    private val postersRepository by lazy { CountryPostersRepository() }

    init {
        initialize()
    }

    override val featuredItems: List<Movie>
        get() = allItems.filter { it.cover.isNotBlank() || it.image.isNotBlank() }.take(6).map { it.toMovie() }

    // See MoviesViewModel: an empty result is the filter's answer, not a reason
    // to hand back the feed the viewer just asked to narrow.
    val seriesList: List<Series>
        get() = filteredItems

    override suspend fun fetchItems(
        page: Int,
        genreId: Int,
        countryId: Int,
        filterType: FilterType
    ): List<Series> {
        // See MoviesViewModel: the poster endpoint is the one that narrows by origin,
        // and its pages carry both media types.
        if (countryId != CountryFilter.ALL_ID) {
            return postersRepository.getPostersByCountry(countryId, page, filterType, genreId)
                .map { it.toSeries() }
        }
        return repository.getSeries(page = page, genreId = genreId, filterType = filterType)
    }

    override fun matchesFilter(item: Series, filter: AdvancedFilter): Boolean {
        if (filter.minImdb > 0f && item.imdb < filter.minImdb) return false
        if (!item.matchesAudio(filter.audioType)) return false
        return when (filter.era) {
            ReleaseEra.Y2024_PLUS -> item.year >= 2024
            ReleaseEra.Y2020_2023 -> item.year in 2020..2023
            ReleaseEra.Y2010_2019 -> item.year in 2010..2019
            ReleaseEra.CLASSIC -> item.year < 2010
            ReleaseEra.ALL -> true
        }
    }
}
