package com.farshidrezaei.ccloudplus.ui.viewmodel

import com.farshidrezaei.ccloudplus.core.utils.isPlayable
import com.farshidrezaei.ccloudplus.core.utils.matchesAudio
import com.farshidrezaei.ccloudplus.data.model.*
import com.farshidrezaei.ccloudplus.data.repository.CountryPostersRepository
import com.farshidrezaei.ccloudplus.data.repository.MovieRepository

open class MoviesViewModel : BaseMediaListViewModel<Movie>() {
    private val repository by lazy { MovieRepository() }
    private val postersRepository by lazy { CountryPostersRepository() }

    init {
        initialize()
    }

    override val featuredItems: List<Movie>
        // The hero is the first thing on screen; an announcement entry (no
        // playable source) must never take it, even though it carries a poster.
        get() = allItems
            .filter { it.isPlayable() && (it.cover.isNotBlank() || it.image.isNotBlank()) }
            .take(6)

    // The filtered list is the answer on its own: falling back to the unfiltered
    // feed whenever a filter excluded everything made that filter look ignored.
    val movies: List<Movie>
        get() = filteredItems

    override suspend fun fetchItems(
        page: Int,
        genreId: Int,
        countryId: Int,
        filterType: FilterType
    ): List<Movie> {
        // Only the poster endpoint filters by origin, and it takes the genre and the
        // ordering too, so the two filter rows are one request. Its pages mix films
        // and series, which the screen sorts out.
        if (countryId != CountryFilter.ALL_ID) {
            return postersRepository.getPostersByCountry(countryId, page, filterType, genreId)
                .map { it.toMovie() }
        }
        return repository.getMovies(page = page, genreId = genreId, filterType = filterType)
    }

    override fun matchesFilter(item: Movie, filter: AdvancedFilter): Boolean {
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
