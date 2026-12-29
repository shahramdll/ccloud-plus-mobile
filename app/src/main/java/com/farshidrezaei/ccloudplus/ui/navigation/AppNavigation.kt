package com.farshidrezaei.ccloudplus.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.farshidrezaei.ccloudplus.data.model.CountryFilter
import com.farshidrezaei.ccloudplus.data.model.MediaSection
import com.farshidrezaei.ccloudplus.ui.screens.*

/**
 * Switches to one of the top-level tabs.
 *
 * Home is the exception: popping up to it without saving and without restoring
 * guarantees a clean Home page. Restoring its saved back stack would put a
 * detail page the user had opened from Home back on top, so pressing Home would
 * look like it did nothing.
 */
fun NavController.navigateToTab(route: String) {
    if (route == AppScreens.Home.route) {
        navigate(route) {
            popUpTo(graph.findStartDestination().id) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    } else {
        navigate(route) {
            popUpTo(graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
}

/**
 * Steps an already-open tab back to its own page.
 *
 * A shelf or a genre page belongs to a tab, so pressing that tab a second time
 * is read as "enough of these sub-pages": everything stacked above the tab is
 * dropped. When the tab has no entry of its own in the stack (a shelf opened
 * straight from Home), a normal tab switch is all there is to do.
 */
fun NavController.popTabToRoot(route: String) {
    if (!popBackStack(route, inclusive = false)) {
        navigateToTab(route)
    }
}

/**
 * Arguments of the shelf routes. The origin defaults to "همه", so a page opened
 * from a link that names no country still resolves its filters.
 */
private val sectionArguments = listOf(
    navArgument("section") { type = NavType.StringType },
    navArgument("countryId") { type = NavType.IntType; defaultValue = CountryFilter.ALL_ID }
)

/** The same pair for a route that names a genre instead of a shelf. */
private val genreArguments = listOf(
    navArgument("genreId") { type = NavType.IntType },
    navArgument("countryId") { type = NavType.IntType; defaultValue = CountryFilter.ALL_ID }
)

@Composable
fun AppNavigation(
    navController: NavHostController
) {
    NavHost(
        navController = navController,
        startDestination = AppScreens.Home.route,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() }
    ) {
        composable(AppScreens.Home.route) {
            HomeScreen(navController = navController)
        }

        composable(AppScreens.Movies.route) {
            MoviesScreen(navController = navController)
        }

        composable(AppScreens.Series.route) {
            SeriesScreen(navController = navController)
        }

        composable(
            route = AppScreens.MoviesSection.route,
            arguments = sectionArguments
        ) { backStackEntry ->
            MoviesScreen(
                navController = navController,
                initialSection = MediaSection.fromRoute(backStackEntry.arguments?.getString("section")),
                initialCountryId = backStackEntry.arguments?.getInt("countryId") ?: CountryFilter.ALL_ID
            )
        }

        composable(
            route = AppScreens.SeriesSection.route,
            arguments = sectionArguments
        ) { backStackEntry ->
            SeriesScreen(
                navController = navController,
                initialSection = MediaSection.fromRoute(backStackEntry.arguments?.getString("section")),
                initialCountryId = backStackEntry.arguments?.getInt("countryId") ?: CountryFilter.ALL_ID
            )
        }

        composable(AppScreens.Search.route) {
            SearchScreen(navController = navController)
        }

        composable(
            route = AppScreens.MoviesGenre.route,
            arguments = genreArguments
        ) { backStackEntry ->
            MoviesScreen(
                navController = navController,
                initialSection = MediaSection.LATEST,
                initialGenreId = backStackEntry.arguments?.getInt("genreId") ?: 0,
                initialCountryId = backStackEntry.arguments?.getInt("countryId") ?: CountryFilter.ALL_ID
            )
        }

        composable(
            route = AppScreens.SeriesGenre.route,
            arguments = genreArguments
        ) { backStackEntry ->
            SeriesScreen(
                navController = navController,
                initialSection = MediaSection.LATEST,
                initialGenreId = backStackEntry.arguments?.getInt("genreId") ?: 0,
                initialCountryId = backStackEntry.arguments?.getInt("countryId") ?: CountryFilter.ALL_ID
            )
        }

        composable(
            route = AppScreens.SearchPerson.route,
            arguments = listOf(navArgument("query") { type = NavType.StringType })
        ) { backStackEntry ->
            SearchScreen(
                navController = navController,
                initialQuery = backStackEntry.arguments?.getString("query").orEmpty()
            )
        }

        composable(AppScreens.Favorites.route) {
            FavoritesScreen(navController = navController)
        }

        composable(AppScreens.Downloads.route) {
            DownloadsScreen(navController = navController)
        }

        composable(AppScreens.Watched.route) {
            WatchedScreen(navController = navController)
        }

        composable(AppScreens.Settings.route) {
            SettingsScreen(navController = navController)
        }

        composable(AppScreens.About.route) {
            AboutScreen(navController = navController)
        }

        composable(
            route = AppScreens.Country.route,
            arguments = listOf(navArgument("countryId") { type = NavType.IntType; defaultValue = 0 })
        ) { backStackEntry ->
            val countryId = backStackEntry.arguments?.getInt("countryId") ?: 0
            CountryScreen(countryId = countryId, navController = navController)
        }

        composable(
            route = AppScreens.SingleMovie.route,
            arguments = listOf(navArgument("movieId") { type = NavType.IntType })
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getInt("movieId") ?: 0
            SingleMovieScreen(movieId = movieId, navController = navController)
        }

        composable(
            route = AppScreens.SingleSeries.route,
            arguments = listOf(navArgument("seriesId") { type = NavType.IntType })
        ) { backStackEntry ->
            val seriesId = backStackEntry.arguments?.getInt("seriesId") ?: 0
            SingleSeriesScreen(seriesId = seriesId, navController = navController)
        }
    }
}
