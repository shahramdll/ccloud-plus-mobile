package com.farshidrezaei.ccloudplus.data.repository

import com.farshidrezaei.ccloudplus.data.model.Country
import com.farshidrezaei.ccloudplus.data.model.FilterType
import com.farshidrezaei.ccloudplus.data.model.Genre
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Series
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** How many titles the bottom shelf of a detail page offers. */
private const val SIMILAR_LIMIT = 12

/** What one shared genre is worth against one shared producing country. */
private const val GENRE_WEIGHT = 3

/**
 * The titles that read like the one the viewer is looking at.
 *
 * The catalogue keeps no "similar" call, and a genre is what similar means here: the
 * same kind of story. The title's own lead genre is therefore asked for at its
 * best-rated order, and the shelf that comes back is weighed by how much of the title
 * it shares - the extra genres first, the producing countries next - so the row leads
 * with the closest titles instead of with the loudest ones.
 *
 * A shelf that cannot be fetched answers with nothing. A detail page without the row
 * is still a page that works, and a failed related list is not worth an error screen.
 */
class SimilarTitlesRepository {
    private val movieRepository = MovieRepository()
    private val seriesRepository = SeriesRepository()

    /** Films that share [movie]'s genre, the closest of them first. */
    suspend fun getSimilarMovies(movie: Movie): List<Movie> {
        val genreId = movie.genres.firstOrNull()?.id ?: return emptyList()
        return withContext(Dispatchers.IO) {
            try {
                movieRepository
                    .getMovies(page = 0, genreId = genreId, filterType = FilterType.BY_IMDB)
                    .filter { it.id != movie.id && it.image.isNotBlank() }
                    .sortedByDescending {
                        closeness(it.genres, it.country, movie.genres, movie.country)
                    }
                    .take(SIMILAR_LIMIT)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /** Series that share [series]'s genre, the closest of them first. */
    suspend fun getSimilarSeries(series: Series): List<Series> {
        val genreId = series.genres.firstOrNull()?.id ?: return emptyList()
        return withContext(Dispatchers.IO) {
            try {
                seriesRepository
                    .getSeries(page = 0, genreId = genreId, filterType = FilterType.BY_IMDB)
                    .filter { it.id != series.id && it.image.isNotBlank() }
                    .sortedByDescending {
                        closeness(it.genres, it.country, series.genres, series.country)
                    }
                    .take(SIMILAR_LIMIT)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /**
     * How much a candidate shares with the title on screen. The requested genre is
     * common to all of them already, so what lifts a candidate is the rest of its
     * list and the countries behind it: a story's kind outranks the studio that paid
     * for it. The order the API returned survives inside one score, since the sort is
     * stable and a tie therefore keeps the better-rated title first.
     */
    private fun closeness(
        genres: List<Genre>,
        countries: List<Country>,
        titleGenres: List<Genre>,
        titleCountries: List<Country>
    ): Int {
        val genreIds = titleGenres.map { it.id }.toSet()
        val countryIds = titleCountries.map { it.id }.toSet()
        return genres.count { it.id in genreIds } * GENRE_WEIGHT +
            countries.count { it.id in countryIds }
    }
}
