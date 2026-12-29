package com.farshidrezaei.ccloudplus.ui.navigation

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.farshidrezaei.ccloudplus.R
import com.farshidrezaei.ccloudplus.data.model.CountryFilter
import com.farshidrezaei.ccloudplus.data.model.MediaSection

sealed class AppScreens(
    val route: String,
    @StringRes val resourceId: Int,
    val icon: ImageVector? = null,
    val showBottomBar: Boolean = true
) {
    data object Splash : AppScreens(
        route = "splash",
        resourceId = R.string.app_name,
        showBottomBar = false
    )

    data object Home : AppScreens(
        route = "home",
        resourceId = R.string.home,
        icon = Icons.Default.Home
    )

    data object Movies : AppScreens(
        route = "movies",
        resourceId = R.string.movies,
        icon = Icons.Default.Movie
    )

    data object Series : AppScreens(
        route = "series",
        resourceId = R.string.series,
        icon = Icons.Default.Tv
    )

    /**
     * Catalogue page opened from a Home shelf, starting on that shelf's filter.
     * The origin rides along so a shelf that shows one country's titles hands the
     * page over with that chip already lit.
     */
    data object MoviesSection : AppScreens(
        route = "movies_section/{section}?country={countryId}",
        resourceId = R.string.movies,
        icon = Icons.Default.Movie
    ) {
        fun createRoute(section: MediaSection, countryId: Int = CountryFilter.ALL_ID) =
            "movies_section/${section.route}?country=$countryId"
    }

    /** Series counterpart of [MoviesSection]. */
    data object SeriesSection : AppScreens(
        route = "series_section/{section}?country={countryId}",
        resourceId = R.string.series,
        icon = Icons.Default.Tv
    ) {
        fun createRoute(section: MediaSection, countryId: Int = CountryFilter.ALL_ID) =
            "series_section/${section.route}?country=$countryId"
    }

    /**
     * Catalogue page reached by picking a genre tag on a detail page, or a Home
     * shelf that is really one collection. The genre is applied to the very first
     * request, so the list opens already filtered.
     */
    data object MoviesGenre : AppScreens(
        route = "movies_genre/{genreId}?country={countryId}",
        resourceId = R.string.movies,
        icon = Icons.Default.Movie
    ) {
        fun createRoute(genreId: Int, countryId: Int = CountryFilter.ALL_ID) =
            "movies_genre/$genreId?country=$countryId"
    }

    /** Series counterpart of [MoviesGenre]. */
    data object SeriesGenre : AppScreens(
        route = "series_genre/{genreId}?country={countryId}",
        resourceId = R.string.series,
        icon = Icons.Default.Tv
    ) {
        fun createRoute(genreId: Int, countryId: Int = CountryFilter.ALL_ID) =
            "series_genre/$genreId?country=$countryId"
    }

    data object Search : AppScreens(
        route = "search",
        resourceId = R.string.search,
        icon = Icons.Default.Search
    )

    /**
     * Search opened with a name taken from a detail page. Typing a person's name
     * on a remote is miserable work, so the cast and director chips hand the
     * query over ready-made and the results arrive without a keystroke.
     */
    data object SearchPerson : AppScreens(
        route = "search_person/{query}",
        resourceId = R.string.search,
        icon = Icons.Default.Search
    ) {
        fun createRoute(query: String) = "search_person/${Uri.encode(query)}"
    }

    data object Favorites : AppScreens(
        route = "favorites",
        resourceId = R.string.favorites,
        icon = Icons.Default.Favorite,
        showBottomBar = true
    )

    data object Downloads : AppScreens(
        route = "downloads",
        resourceId = R.string.downloads,
        icon = Icons.Default.Download,
        showBottomBar = false
    )

    /** Full watch history behind the arrow at the end of the Home row. */
    data object Watched : AppScreens(
        route = "watched",
        resourceId = R.string.watched,
        showBottomBar = false
    )

    data object Settings : AppScreens(
        route = "settings",
        resourceId = R.string.settings,
        icon = Icons.Default.Settings,
        showBottomBar = false
    )

    data object SingleMovie : AppScreens(
        route = "single_movie/{movieId}",
        resourceId = R.string.movie_details,
        showBottomBar = false
    ) {
        fun createRoute(movieId: Int) = "single_movie/$movieId"
    }

    data object SingleSeries : AppScreens(
        route = "single_series/{seriesId}",
        resourceId = R.string.series_details,
        showBottomBar = false
    ) {
        fun createRoute(seriesId: Int) = "single_series/$seriesId"
    }

    data object Country : AppScreens(
        route = "country/{countryId}",
        resourceId = R.string.country,
        showBottomBar = false
    ) {
        fun createRoute(countryId: Int) = "country/$countryId"
    }

    data object About : AppScreens(
        route = "about",
        resourceId = R.string.about,
        showBottomBar = false
    )

    companion object {
        val navigationItems = listOf(
            Home,
            Movies,
            Series,
            Search,
            Favorites
        )

        /**
         * Tab that owns [route]. Catalogue pages opened from a Home shelf are
         * their own destinations, so the rail/bottom bar would otherwise lose
         * the mark while the user is still inside the Movies or Series tab.
         */
        fun tabRouteOf(route: String?): String? = when {
            route == null -> null
            route.startsWith(MoviesSection.route.substringBefore('/')) -> Movies.route
            route.startsWith(SeriesSection.route.substringBefore('/')) -> Series.route
            route.startsWith(MoviesGenre.route.substringBefore('/')) -> Movies.route
            route.startsWith(SeriesGenre.route.substringBefore('/')) -> Series.route
            route.startsWith(SearchPerson.route.substringBefore('/')) -> Search.route
            else -> route
        }
    }
}
