package com.farshidrezaei.ccloudplus.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.core.utils.TitleOverrides
import com.farshidrezaei.ccloudplus.core.utils.displayCardLines
import com.farshidrezaei.ccloudplus.core.utils.displayName
import com.farshidrezaei.ccloudplus.core.utils.isHollywood
import com.farshidrezaei.ccloudplus.core.utils.isPlayable
import com.farshidrezaei.ccloudplus.core.utils.primaryOrigin
import com.farshidrezaei.ccloudplus.data.model.ContinueWatchingItem
import com.farshidrezaei.ccloudplus.data.model.CountryFilter
import com.farshidrezaei.ccloudplus.data.model.MediaSection
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.player.VideoPlayerActivity
import com.farshidrezaei.ccloudplus.ui.components.ErrorStateView
import com.farshidrezaei.ccloudplus.ui.components.FeaturedHeroCarousel
import com.farshidrezaei.ccloudplus.ui.components.GlassBox
import com.farshidrezaei.ccloudplus.ui.components.RefreshableContent
import com.farshidrezaei.ccloudplus.ui.components.RequestInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.RemoveBadge
import com.farshidrezaei.ccloudplus.ui.components.TvButton
import com.farshidrezaei.ccloudplus.ui.components.TvTextButton
import com.farshidrezaei.ccloudplus.ui.components.tvFocusFrame
import com.farshidrezaei.ccloudplus.ui.components.tvFocusScale
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import com.farshidrezaei.ccloudplus.ui.viewmodel.MoviesViewModel
import com.farshidrezaei.ccloudplus.ui.viewmodel.SeriesViewModel
import com.farshidrezaei.ccloudplus.ui.viewmodel.TopMoviesViewModel
import com.farshidrezaei.ccloudplus.ui.viewmodel.TopSeriesViewModel
import com.farshidrezaei.ccloudplus.ui.viewmodel.UpdatedSeriesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Ranked shelves read two pages of the rating feed: three rows of ten cannot be
// filled from a single page without repeating posters.
private const val HOME_RANKED_PAGES = 2

// Scroll depth at which the shelves below the updated-series rows begin: top bar,
// banner, continue watching and then those two rows, which fetch their own pages.
// Reaching this depth is what asks for the second rating page and for the extra
// pages of the newest feed, because everything below it is built from a wider
// window than a single page. The top bar is only emitted on a phone, which is why a
// TV shifts the count up by one.
private const val HOME_RANKED_SHELF_TRIGGER = 3

// A row that picks the American titles out of a feed cannot fill from one page:
// only a fraction of the newest additions are American, and the updated collection
// is mostly Asian productions, so one page left the newest series row with four
// cards. Keep asking until the row can fill, then stop - past this ceiling a short
// row is what the catalogue holds, not a loading bug.
private const val HOME_SLICED_SHELF_CARDS = 10
private const val HOME_SLICED_SHELF_MAX_PAGES = 4

// The updated-series rows sit at the top of the page, above the depth the other
// shelves have to reach before they are widened, so waiting for a scroll would
// leave the Hollywood row at three cards in front of the viewer. It chains its own
// pages instead, one beat after the previous answer lands: nothing is asked for in
// front of the first frame, and the row fills while it is being looked at.
private const val HOME_UPDATED_SHELF_PAGE_DELAY_MS = 1200L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    moviesViewModel: MoviesViewModel = viewModel(),
    seriesViewModel: SeriesViewModel = viewModel(),
    topMoviesViewModel: TopMoviesViewModel = viewModel(),
    topSeriesViewModel: TopSeriesViewModel = viewModel(),
    updatedSeriesViewModel: UpdatedSeriesViewModel = viewModel()
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }

    val movies = moviesViewModel.movies
    val featuredMovies = moviesViewModel.featuredItems
    val series = seriesViewModel.seriesList
    val updatedFeed = updatedSeriesViewModel.seriesList
    val isLoading = moviesViewModel.isLoading && seriesViewModel.isLoading
    val error = moviesViewModel.error ?: seriesViewModel.error

    // Page two of the rating feed only feeds the ranked shelves, which sit at the
    // far end of the page. Asking for it while the first payload is still landing
    // put two more responses in front of the first frame on a TV box, so it waits
    // until the viewer has actually moved down towards those shelves.
    val listState = rememberLazyListState()
    val rankedShelfTrigger =
        if (isTv) HOME_RANKED_SHELF_TRIGGER - 1 else HOME_RANKED_SHELF_TRIGGER
    val nearRankedShelves by remember(rankedShelfTrigger) {
        derivedStateOf { listState.firstVisibleItemIndex >= rankedShelfTrigger }
    }
    LaunchedEffect(nearRankedShelves, topMoviesViewModel.currentPage, topMoviesViewModel.canLoadMore) {
        if (nearRankedShelves) topMoviesViewModel.ensurePages(HOME_RANKED_PAGES)
    }
    LaunchedEffect(nearRankedShelves, topSeriesViewModel.currentPage, topSeriesViewModel.canLoadMore) {
        if (nearRankedShelves) topSeriesViewModel.ensurePages(HOME_RANKED_PAGES)
    }

    // `/created/` is the API's newest-first order, so the head of a list holds
    // the latest additions. The ranked rows read the `/imdb/` feed instead, so
    // "برترین" really means best rated and not just "next page of the newest".
    // The rating feed carries announcements (client updates) that the API scores
    // 10.0 even though they have no source; they must never reach a shelf.
    // Brand new titles sit in the ranked feed too, hence the id-free rows below.
    val rankedMovies = topMoviesViewModel.movies
    val rankedSeries = topSeriesViewModel.seriesList

    // Newest: head of the created feed, playable titles only.
    val latestMovies = remember(movies) {
        movies.distinctBy { it.id }.filter { it.isPlayable() }.take(10)
    }
    val latestSeries = remember(series) {
        series.distinctBy { it.id }.take(10)
    }

    // The two Hollywood newest-first rows read the /created/ feed exactly the way
    // the catalogue's "جدیدترین هالیوود" chip does - the same client narrowing over
    // the same ordering - so a shelf and the page it opens stay identical. They
    // sit outside the ranked chain below and share nothing with it: that one
    // hands out its own titles, these two come from the other feed.
    val latestHollywoodMovies = remember(movies) {
        movies.distinctBy { it.id }
            .filter { it.isPlayable() && it.isHollywood() }
            .take(10)
    }
    val latestHollywoodSeries = remember(series) {
        series.distinctBy { it.id }
            .filter { it.isHollywood() }
            .take(10)
    }

    // Both updated-series rows read the catalogue's own updated-series collection,
    // the genre a card already prints as its tag, instead of guessing at it: no
    // list item, season or episode carries an update date, so that curated
    // collection is the only real signal of what the site has just added episodes
    // to. The American slice sits above the rest of the collection and keeps what
    // it shows, so no poster appears in two rows at once.
    val updatedHollywoodSeries = remember(updatedFeed) {
        updatedFeed.distinctBy { it.id }
            .filter { it.isHollywood() }
            .take(10)
    }
    val updatedSeries = remember(updatedFeed, updatedHollywoodSeries) {
        val taken = updatedHollywoodSeries.map { it.id }.toSet()
        updatedFeed.distinctBy { it.id }
            .filter { it.id !in taken }
            .take(10)
    }

    // Widening a narrowed row means more pages, and asking for them in front of
    // the first frame is what made Home slow to open on a TV box. They wait for the
    // same scroll depth as the ranked shelves, and a feed is asked for once even
    // when two rows read it.
    LaunchedEffect(
        nearRankedShelves,
        latestHollywoodMovies.size,
        moviesViewModel.currentPage,
        moviesViewModel.canLoadMore
    ) {
        if (nearRankedShelves &&
            latestHollywoodMovies.size < HOME_SLICED_SHELF_CARDS &&
            moviesViewModel.currentPage < HOME_SLICED_SHELF_MAX_PAGES
        ) {
            moviesViewModel.loadMore()
        }
    }
    LaunchedEffect(
        nearRankedShelves,
        latestHollywoodSeries.size,
        seriesViewModel.currentPage,
        seriesViewModel.canLoadMore
    ) {
        if (nearRankedShelves &&
            latestHollywoodSeries.size < HOME_SLICED_SHELF_CARDS &&
            seriesViewModel.currentPage < HOME_SLICED_SHELF_MAX_PAGES
        ) {
            seriesViewModel.loadMore()
        }
    }
    LaunchedEffect(
        updatedSeriesViewModel.currentPage,
        updatedHollywoodSeries.size
    ) {
        if (updatedHollywoodSeries.size < HOME_SLICED_SHELF_CARDS &&
            updatedSeriesViewModel.currentPage < HOME_SLICED_SHELF_MAX_PAGES
        ) {
            delay(HOME_UPDATED_SHELF_PAGE_DELAY_MS)
            updatedSeriesViewModel.loadMore()
        }
    }

    // Hollywood owns the titles it shows, and the two following tiers continue
    // down the same ranking, so no poster sits in two rows at once.
    val hollywoodMovies = remember(rankedMovies) {
        rankedMovies.distinctBy { it.id }
            .filter { it.isPlayable() && it.isHollywood() }
            .sortedByDescending { it.imdb }
            .take(10)
    }
    val hollywoodSeries = remember(rankedSeries) {
        rankedSeries.distinctBy { it.id }
            .filter { it.isHollywood() }
            .sortedByDescending { it.imdb }
            .take(10)
    }
    val topMovies = remember(rankedMovies, hollywoodMovies) {
        val taken = hollywoodMovies.map { it.id }.toSet()
        rankedMovies.distinctBy { it.id }
            .filter { it.isPlayable() && it.id !in taken }
            .sortedByDescending { it.imdb }
            .take(10)
    }
    val topSeries = remember(rankedSeries, hollywoodSeries) {
        val taken = hollywoodSeries.map { it.id }.toSet()
        rankedSeries.distinctBy { it.id }
            .filter { it.id !in taken }
            .sortedByDescending { it.imdb }
            .take(10)
    }

    // "پیشنهادهای اختصاصی" was this tier of the ranking; the updated-series rows above
    // took its place, so the rating feed now stops handing out titles after the two
    // rows that follow Hollywood.

    // Reading the row is a file read plus a JSON parse, and a TV box reads its
    // flash slowly: on the UI thread it pushed back the first frame of Home and
    // hitched on every return from the player.
    //
    // The row is the resume list rather than the whole history: a film whose end
    // was reached has nothing left to continue, so it stays on the watched page
    // and leaves here.
    val scope = rememberCoroutineScope()
    var continueWatchingList by remember {
        mutableStateOf<List<ContinueWatchingItem>>(emptyList())
    }
    var continueWatchingRevision by remember { mutableStateOf(0) }

    LaunchedEffect(continueWatchingRevision) {
        continueWatchingList = withContext(Dispatchers.IO) {
            StorageUtils.getResumeWatchingList(context)
        }
    }

    // The player is its own activity, so the row keeps the positions it had
    // when the film started; reload them as soon as Home is back in front.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                continueWatchingRevision++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // The remote needs a starting point, otherwise the first D-pad press is lost.
    // The hero only exists once the first payload lands, so the request waits for it.
    val heroFocusRequester = remember { FocusRequester() }
    RequestInitialTvFocus(heroFocusRequester, enabled = isTv && featuredMovies.isNotEmpty())

    // Home is the start destination, so BACK there is the way out of the app
    // itself. Asking first keeps a press meant for a row from dropping the
    // viewer out of the box mid-browse.
    var showExitConfirm by remember { mutableStateOf(false) }
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    BackHandler(enabled = currentRoute == AppScreens.Home.route) {
        showExitConfirm = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CCloudTheme.colors.background)
    ) {
        when {
            isLoading && movies.isEmpty() && series.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CCloudColors.AccentRed)
                }
            }
            error != null && movies.isEmpty() && series.isEmpty() -> {
                ErrorStateView(
                    error = error,
                    onRetry = {
                        moviesViewModel.retry()
                        seriesViewModel.retry()
                        topMoviesViewModel.retry()
                        topSeriesViewModel.retry()
                        updatedSeriesViewModel.retry()
                    }
                )
            }
            else -> {
                RefreshableContent(
                    isTv = isTv,
                    isRefreshing = (moviesViewModel.isLoading || seriesViewModel.isLoading) && (movies.isNotEmpty() || series.isNotEmpty()),
                    onRefresh = {
                        moviesViewModel.refresh()
                        seriesViewModel.refresh()
                        // The ranked shelves are their own feeds; a pull has to
                        // reload them too or they would keep the old ranking.
                        topMoviesViewModel.refresh()
                        topSeriesViewModel.refresh()
                        updatedSeriesViewModel.refresh()
                        continueWatchingRevision++
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = if (isTv) TvDimens.ContentGutter else 0.dp,
                            end = if (isTv) TvDimens.ContentGutter else 0.dp,
                            top = if (isTv) TvDimens.ContentGutter else 8.dp,
                            bottom = if (isTv) TvDimens.ListBottomPadding else 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(22.dp)
                    ) {
                        // 1. Top Bar: Settings Button + CCloud+ Logo + Search Button.
                        // The TV rail already carries the logo, the search tile and
                        // the settings tile, so the row only pushed the first shelf
                        // down and added focus stops the remote never wanted.
                        if (!isTv) {
                            item {
                                HomeTopBar(
                                    onSettingsClick = {
                                        navController.navigate(AppScreens.Settings.route)
                                    },
                                    onSearchClick = {
                                        navController.navigate(AppScreens.Search.route)
                                    }
                                )
                            }
                        }

                        // 2. Featured Hero Carousel (Banner)
                        if (featuredMovies.isNotEmpty()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    FeaturedHeroCarousel(
                                        featuredItems = featuredMovies,
                                        initialFocusRequester = heroFocusRequester,
                                        onPlayClick = { movie ->
                                            val source = movie.sources.firstOrNull()?.url ?: ""
                                            val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                                                putExtra("video_url", source)
                                                putExtra("video_title", movie.displayName())
                                                putExtra("media_id", movie.id)
                                                putExtra("media_type", "movie")
                                                putExtra("media_poster", movie.image)
                                            }
                                            context.startActivity(intent)
                                        },
                                        onDetailsClick = { movie ->
                                            StorageUtils.saveMovieToFile(context, movie)
                                            navController.navigate(AppScreens.SingleMovie.createRoute(movie.id))
                                        }
                                    )
                                }
                            }
                        }

                        // 3. Continue Watching (ادامه تماشا)
                        if (continueWatchingList.isNotEmpty()) {
                            item {
                                ContinueWatchingSection(
                                    items = continueWatchingList,
                                    onSeeAll = {
                                        navController.navigate(AppScreens.Watched.route)
                                    },
                                    onItemClick = { item ->
                                        val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                                            putExtra("video_url", item.videoUrl)
                                            putExtra("video_title", item.title)
                                            putExtra("media_id", item.id)
                                            putExtra("media_type", item.type)
                                            putExtra("media_poster", item.poster)
                                            putExtra("seek_to", item.positionMs)
                                            putExtra(VideoPlayerActivity.EXTRA_SEASON_NUMBER, item.seasonNumber)
                                            putExtra(VideoPlayerActivity.EXTRA_EPISODE_NUMBER, item.episodeNumber)
                                        }
                                        context.startActivity(intent)
                                    },
                                    onRemove = { item ->
                                        // Both the rewrite and the read back are file
                                        // work, so neither runs on the UI thread.
                                        scope.launch {
                                            val rest = withContext(Dispatchers.IO) {
                                                StorageUtils.removeContinueWatching(
                                                    context, item.id, item.type
                                                )
                                                StorageUtils.getResumeWatchingList(context)
                                            }
                                            continueWatchingList = rest
                                        }
                                    }
                                )
                            }
                        }

                        // 4. Updated Hollywood Series (سریال‌های بروز شده هالیوود)
                        if (updatedHollywoodSeries.isNotEmpty()) {
                            item {
                                SeriesHorizontalRow(
                                    title = "سریال‌های بروز شده هالیوود",
                                    items = updatedHollywoodSeries,
                                    isTv = isTv,
                                    onItemClick = { s ->
                                        StorageUtils.saveSeriesToFile(context, s)
                                        navController.navigate(AppScreens.SingleSeries.createRoute(s.id))
                                    },
                                    // The row is one collection cut to American
                                    // titles, so the page it opens carries both: the
                                    // genre route reaches the collection and the origin
                                    // argument keeps the row's own country lit.
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.SeriesGenre.createRoute(
                                                UpdatedSeriesViewModel.UPDATED_SERIES_GENRE_ID,
                                                CountryFilter.USA_ID
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        // 5. Updated Series (سریال‌های بروز شده)
                        if (updatedSeries.isNotEmpty()) {
                            item {
                                SeriesHorizontalRow(
                                    title = "سریال‌های بروز شده",
                                    items = updatedSeries,
                                    isTv = isTv,
                                    onItemClick = { s ->
                                        StorageUtils.saveSeriesToFile(context, s)
                                        navController.navigate(AppScreens.SingleSeries.createRoute(s.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.SeriesGenre.createRoute(
                                                UpdatedSeriesViewModel.UPDATED_SERIES_GENRE_ID
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        // 6. Latest Hollywood Movies (جدیدترین فیلم‌های هالیوود)
                        if (latestHollywoodMovies.isNotEmpty()) {
                            item {
                                MediaHorizontalRow(
                                    title = "جدیدترین فیلم‌های هالیوود",
                                    items = latestHollywoodMovies,
                                    isTv = isTv,
                                    onItemClick = { movie ->
                                        StorageUtils.saveMovieToFile(context, movie)
                                        navController.navigate(AppScreens.SingleMovie.createRoute(movie.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.MoviesSection.createRoute(
                                                MediaSection.LATEST, CountryFilter.USA_ID
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        // 7. Latest Hollywood Series (جدیدترین سریال‌های هالیوود)
                        if (latestHollywoodSeries.isNotEmpty()) {
                            item {
                                SeriesHorizontalRow(
                                    title = "جدیدترین سریال‌های هالیوود",
                                    items = latestHollywoodSeries,
                                    isTv = isTv,
                                    onItemClick = { s ->
                                        StorageUtils.saveSeriesToFile(context, s)
                                        navController.navigate(AppScreens.SingleSeries.createRoute(s.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.SeriesSection.createRoute(
                                                MediaSection.LATEST, CountryFilter.USA_ID
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        // 8. Latest Movies (جدیدترین فیلم‌ها)
                        if (latestMovies.isNotEmpty()) {
                            item {
                                MediaHorizontalRow(
                                    title = "جدیدترین فیلم‌ها",
                                    items = latestMovies,
                                    isTv = isTv,
                                    onItemClick = { movie ->
                                        StorageUtils.saveMovieToFile(context, movie)
                                        navController.navigate(AppScreens.SingleMovie.createRoute(movie.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.MoviesSection.createRoute(MediaSection.LATEST)
                                        )
                                    }
                                )
                            }
                        }

                        // 9. Latest TV Series (جدیدترین سریال‌ها)
                        if (latestSeries.isNotEmpty()) {
                            item {
                                SeriesHorizontalRow(
                                    title = "جدیدترین سریال‌ها",
                                    items = latestSeries,
                                    isTv = isTv,
                                    onItemClick = { s ->
                                        StorageUtils.saveSeriesToFile(context, s)
                                        navController.navigate(AppScreens.SingleSeries.createRoute(s.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.SeriesSection.createRoute(MediaSection.LATEST)
                                        )
                                    }
                                )
                            }
                        }

                        // 10. Top Hollywood Movies (برترین فیلم‌های هالیوود)
                        if (hollywoodMovies.isNotEmpty()) {
                            item {
                                MediaHorizontalRow(
                                    title = "برترین فیلم‌های هالیوود",
                                    items = hollywoodMovies,
                                    isTv = isTv,
                                    onItemClick = { movie ->
                                        StorageUtils.saveMovieToFile(context, movie)
                                        navController.navigate(AppScreens.SingleMovie.createRoute(movie.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.MoviesSection.createRoute(
                                                MediaSection.TOP, CountryFilter.USA_ID
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        // 11. Top Hollywood Series (برترین سریال‌های هالیوود)
                        if (hollywoodSeries.isNotEmpty()) {
                            item {
                                SeriesHorizontalRow(
                                    title = "برترین سریال‌های هالیوود",
                                    items = hollywoodSeries,
                                    isTv = isTv,
                                    onItemClick = { s ->
                                        StorageUtils.saveSeriesToFile(context, s)
                                        navController.navigate(AppScreens.SingleSeries.createRoute(s.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.SeriesSection.createRoute(
                                                MediaSection.TOP, CountryFilter.USA_ID
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        // 12. Top Movies (برترین فیلم‌ها)
                        if (topMovies.isNotEmpty()) {
                            item {
                                MediaHorizontalRow(
                                    title = "برترین فیلم‌ها",
                                    items = topMovies,
                                    isTv = isTv,
                                    onItemClick = { movie ->
                                        StorageUtils.saveMovieToFile(context, movie)
                                        navController.navigate(AppScreens.SingleMovie.createRoute(movie.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.MoviesSection.createRoute(MediaSection.TOP)
                                        )
                                    }
                                )
                            }
                        }

                        // 13. Top TV Series (برترین سریال‌ها)
                        if (topSeries.isNotEmpty()) {
                            item {
                                SeriesHorizontalRow(
                                    title = "برترین سریال‌ها",
                                    items = topSeries,
                                    isTv = isTv,
                                    onItemClick = { s ->
                                        StorageUtils.saveSeriesToFile(context, s)
                                        navController.navigate(AppScreens.SingleSeries.createRoute(s.id))
                                    },
                                    onMoreClick = {
                                        navController.navigate(
                                            AppScreens.SeriesSection.createRoute(MediaSection.TOP)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExitConfirm) {
        ExitConfirmDialog(
            onConfirm = {
                showExitConfirm = false
                // The task leaves with the activity: a plain finish would keep
                // an empty shell of the app in the recents row of the box.
                context.findActivity()?.finishAndRemoveTask()
            },
            onDismiss = { showExitConfirm = false }
        )
    }
}

@Composable
private fun HomeTopBar(
    onSettingsClick: () -> Unit,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val settingsInteraction = remember { MutableInteractionSource() }
        val settingsFocused by settingsInteraction.collectIsFocusedAsState()
        val searchInteraction = remember { MutableInteractionSource() }
        val searchFocused by searchInteraction.collectIsFocusedAsState()

        // Settings Button (Replaces profile/bell as requested)
        IconButton(
            onClick = onSettingsClick,
            interactionSource = settingsInteraction,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(CCloudColors.GlassSurface)
                .border(1.dp, CCloudColors.GlassBorder, CircleShape)
                .tvFocusFrame(settingsFocused, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "تنظیمات",
                tint = if (settingsFocused) CCloudColors.AccentRed else CCloudColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        // CCloud+ Signature Logo in Center
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(com.farshidrezaei.ccloudplus.R.drawable.app_logo),
                contentDescription = "CCloud+ Logo",
                modifier = Modifier.size(28.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "CCLOUD",
                    style = CCloudTypography.TitleMedium.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = CCloudTheme.colors.textPrimary
                )
                Text(
                    text = "+",
                    style = CCloudTypography.TitleMedium.copy(
                        fontWeight = FontWeight.Black
                    ),
                    color = CCloudColors.AccentRed
                )
            }
        }

        // Search Button
        IconButton(
            onClick = onSearchClick,
            interactionSource = searchInteraction,
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(CCloudColors.GlassSurface)
                .border(1.dp, CCloudColors.GlassBorder, CircleShape)
                .tvFocusFrame(searchFocused, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "جستجو",
                tint = if (searchFocused) CCloudColors.AccentRed else CCloudColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private const val CONTINUE_WATCHING_HOME_LIMIT = 5

@Composable
private fun ContinueWatchingSection(
    items: List<ContinueWatchingItem>,
    onItemClick: (ContinueWatchingItem) -> Unit,
    onRemove: (ContinueWatchingItem) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ادامه تماشا",
                style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                color = CCloudColors.TextPrimary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Home is a teaser for the history: five titles are enough to pick
            // up the evening, and the rest waits behind the arrow.
            items(items.take(CONTINUE_WATCHING_HOME_LIMIT)) { item ->
                ContinueWatchingCard(
                    item = item,
                    onClick = { onItemClick(item) },
                    onRemove = { onRemove(item) }
                )
            }

            item {
                RowSeeAllCard(
                    label = "همه موارد",
                    contentDescription = "همه تماشا شده‌ها",
                    width = TvDimens.HomeRowCardWidth,
                    onClick = onSeeAll
                )
            }
        }
    }
}

/**
 * The last tile of a shelf: the action that opens the whole list, as a card of
 * the row instead of a chip in its header. A remote walks along cards, so an
 * action that floats above them is a stop the focus never reaches; at the end of
 * the row it is the next thing the viewer lands on.
 *
 * Every card on the page is one poster now, the continue watching tiles among
 * them, so the tile that opens the rest of the list is cut like its neighbours:
 * the same frame, the same artwork ratio, the same title plate. A remote walks
 * along cards, so an action that floats above them is a stop the focus never
 * reaches; at the end of the row it is the next thing the viewer lands on.
 */
@Composable
private fun RowSeeAllCard(
    label: String,
    contentDescription: String,
    width: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1.0f,
        label = "see_all_scale"
    )

    // The corners are those of the shelf cards the tile closes, so the row ends
    // on the same frame it started with.
    val cardCorner = 12.dp
    val artCorner = 8.dp

    val titleStyle = CCloudTypography.BodySmall.copy(fontWeight = FontWeight.Medium)
    val titlePlateHeight = with(LocalDensity.current) {
        (titleStyle.lineHeight * 2).toDp()
    } + 8.dp

    Column(
        modifier = modifier
            .width(width)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // Scaled inside the focusable node, as on [MediaCard].
                .tvFocusScale(scale)
                .clip(RoundedCornerShape(cardCorner))
                .background(CCloudColors.GlassSurface)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) CCloudColors.GlassBorderFocus else CCloudColors.GlassBorder,
                    shape = RoundedCornerShape(cardCorner)
                )
                .padding(TvDimens.CardInnerPadding)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(TvDimens.HomeRowPosterRatio)
                        .clip(RoundedCornerShape(artCorner))
                        .background(CCloudColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isFocused) CCloudColors.AccentRed else CCloudColors.GlassSurfaceHover),
                        contentAlignment = Alignment.Center
                    ) {
                        // Auto-mirrored, so in the right-to-left row it points
                        // to the far end, where the rest of the list waits.
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = contentDescription,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(titlePlateHeight)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CCloudColors.SurfaceElevated)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = titleStyle,
                        color = CCloudColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: ContinueWatchingItem,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isFocused) 1.05f else 1.0f,
        label = "scale"
    )

    // Two title lines are reserved so the cards of a row line up; a shorter
    // title stays centred in its plate. A series fills both lines — the show on
    // the first, the episode on the second — while a film keeps one label.
    val titleStyle = CCloudTypography.BodySmall.copy(fontWeight = FontWeight.Medium)
    val episodeStyle = CCloudTypography.LabelSmall
    val titlePlateHeight = with(LocalDensity.current) {
        (titleStyle.lineHeight * 2).toDp()
    } + 8.dp
    val cardLines = remember(item.title, item.type, TitleOverrides.language) {
        item.displayCardLines()
    }
    val shownName = remember(item.title, item.type, TitleOverrides.language) {
        item.displayName()
    }

    Column(
        modifier = modifier
            .width(TvDimens.HomeRowCardWidth)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // The frame runs down past the title, so the name sits inside the card.
        // Its corners and its artwork ratio are those of [MiniPosterCard], the card
        // of every other shelf, so one page does not mix two card shapes.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // Scaled inside the focusable node, as on [MediaCard].
                .tvFocusScale(scale)
                .clip(RoundedCornerShape(12.dp))
                .background(CCloudColors.GlassSurface)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) CCloudColors.GlassBorderFocus else CCloudColors.GlassBorder,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(TvDimens.CardInnerPadding)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The saved artwork is a portrait poster, so the tile takes
                        // the ratio of every other card instead of cutting it into a
                        // landscape strip.
                        .aspectRatio(TvDimens.HomeRowPosterRatio)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    AsyncImage(
                        model = item.poster,
                        contentDescription = shownName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Dim gradient overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x55000000))
                    )

                    // Play Icon in Center
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CCloudColors.AccentRed)
                            .align(Alignment.Center),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "پخش",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Progress bar at bottom of card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color(0x66000000))
                            .align(Alignment.BottomCenter)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction = item.progressFloat)
                                .background(CCloudColors.AccentRed)
                        )
                    }

                    RemoveBadge(
                        contentDescription = "حذف $shownName از ادامه تماشا",
                        onRemove = onRemove,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(titlePlateHeight)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CCloudColors.SurfaceElevated)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (cardLines != null) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = cardLines.first,
                                style = titleStyle,
                                color = CCloudColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextUtils.alignFor(cardLines.first),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = cardLines.second,
                                style = episodeStyle,
                                color = CCloudColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextUtils.alignFor(cardLines.second),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Text(
                            text = shownName,
                            style = titleStyle,
                            color = CCloudColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            // Latin titles read away from the artwork when flush right.
                            textAlign = TextUtils.alignFor(shownName)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Row header action, for the phones: the thumb reaches it where it sits. A TV
 * puts the same action at the end of the row instead, as a card the remote can
 * walk into. The filled accent pill survives because a thin caption on a thin
 * border all but vanishes from across the room.
 */
@Composable
private fun SeeAllChip(onClick: () -> Unit) {
    GlassBox(
        shape = RoundedCornerShape(10.dp),
        backgroundColor = CCloudColors.AccentRed,
        borderColor = CCloudColors.AccentRed,
        onClick = onClick
    ) {
        Text(
            text = "مشاهده همه",
            style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun MediaHorizontalRow(
    title: String,
    items: List<Movie>,
    isTv: Boolean,
    onItemClick: (Movie) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // A TV sits three metres away, so its shelf cards take the width of a
    // continue watching tile; a phone keeps the thumbnail its rows were cut for.
    val cardWidth = if (isTv) TvDimens.HomeRowCardWidth else 120.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                color = CCloudColors.TextPrimary
            )

            // On a TV the action closes the row as a card of its own, because a
            // remote walks along cards. The phone keeps it in the header, where a
            // thumb can reach it.
            if (!isTv) {
                SeeAllChip(onClick = onMoreClick)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items) { movie ->
                MiniPosterCard(
                    title = movie.displayName(),
                    posterUrl = movie.image,
                    rating = movie.imdb,
                    year = movie.year,
                    onClick = { onItemClick(movie) },
                    genre = movie.genres.firstOrNull()?.title,
                    origin = movie.country.primaryOrigin(),
                    width = cardWidth
                )
            }

            if (isTv) {
                item {
                    RowSeeAllCard(
                        label = "مشاهده همه",
                        contentDescription = "همه فیلم‌ها",
                        width = cardWidth,
                        onClick = onMoreClick
                    )
                }
            }
        }
    }
}

@Composable
private fun SeriesHorizontalRow(
    title: String,
    items: List<Series>,
    isTv: Boolean,
    onItemClick: (Series) -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardWidth = if (isTv) TvDimens.HomeRowCardWidth else 120.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                color = CCloudColors.TextPrimary
            )

            // The series shelves close the same way the film shelves do.
            if (!isTv) {
                SeeAllChip(onClick = onMoreClick)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items) { s ->
                MiniPosterCard(
                    title = s.displayName(),
                    posterUrl = s.image,
                    rating = s.imdb,
                    year = s.year,
                    onClick = { onItemClick(s) },
                    genre = s.genres.firstOrNull()?.title,
                    origin = s.country.primaryOrigin(),
                    width = cardWidth
                )
            }

            if (isTv) {
                item {
                    RowSeeAllCard(
                        label = "مشاهده همه",
                        contentDescription = "همه سریال‌ها",
                        width = cardWidth,
                        onClick = onMoreClick
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPosterCard(
    title: String,
    posterUrl: String,
    rating: Double,
    year: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    genre: String? = null,
    origin: String? = null,
    width: Dp = 120.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isFocused) TvDimens.FocusScaleCard else 1.0f,
        label = "scale"
    )

    // Two title lines are reserved so the cards of a row line up; a shorter
    // title stays centred in its plate.
    val titleStyle = CCloudTypography.BodySmall.copy(fontWeight = FontWeight.Medium)
    val titlePlateHeight = with(LocalDensity.current) {
        (titleStyle.lineHeight * 2).toDp()
    } + 8.dp

    Column(
        modifier = modifier
            .width(width)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // The frame runs down past the title, so the name sits inside the card.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // Scaled inside the focusable node, as on [MediaCard].
                .tvFocusScale(scale)
                .clip(RoundedCornerShape(12.dp))
                .background(CCloudColors.GlassSurface)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) CCloudColors.GlassBorderFocus else CCloudColors.GlassBorder,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(TvDimens.CardInnerPadding)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(TvDimens.HomeRowPosterRatio)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // IMDb rating badge on the top corner (RTL start).
                    if (rating > 0.0) {
                        Box(
                            modifier = Modifier
                                .padding(6.dp)
                                .align(Alignment.TopStart)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xCC000000))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = CCloudColors.RatingGold,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = TextUtils.format("%.1f", rating),
                                    style = CCloudTypography.LabelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Year badge opposite the rating, so the bottom edge is free
                    // for the genre like it is on the catalog cards.
                    if (year > 0) {
                        Box(
                            modifier = Modifier
                                .padding(6.dp)
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0x99000000))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "$year",
                                style = CCloudTypography.LabelSmall.copy(fontSize = 11.sp),
                                // Sits on a black scrim over the poster, not on the card.
                                color = Color.White
                            )
                        }
                    }

                    // The origin and the genre ride on the artwork, the same way
                    // they do on the catalog cards: country above, genre below.
                    if (!origin.isNullOrBlank() || !genre.isNullOrBlank()) {
                        Column(
                            modifier = Modifier
                                .padding(6.dp)
                                .align(Alignment.BottomStart),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (!origin.isNullOrBlank()) {
                                MiniCardTag(text = origin)
                            }

                            if (!genre.isNullOrBlank()) {
                                MiniCardTag(text = genre)
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(titlePlateHeight)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CCloudColors.SurfaceElevated)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        style = titleStyle,
                        color = CCloudColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        // Latin titles read away from the poster when flush right.
                        textAlign = TextUtils.alignFor(title)
                    )
                }
            }
        }
    }
}

/** Last word of the app: leaves only on a deliberate press. */
@Composable
private fun ExitConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CCloudColors.OnDarkSurface,
        title = {
            Text(
                text = "خروج از برنامه",
                style = CCloudTypography.TitleMedium,
                color = CCloudColors.OnDarkPrimary
            )
        },
        text = {
            Text(
                text = "می‌خواهید از CCloud+ خارج شوید؟",
                style = CCloudTypography.BodyMedium,
                color = CCloudColors.OnDarkSecondary
            )
        },
        confirmButton = {
            TvButton(onClick = onConfirm) {
                Text("خروج")
            }
        },
        dismissButton = {
            TvTextButton(onClick = onDismiss) {
                Text("انصراف", color = CCloudColors.OnDarkPrimary)
            }
        }
    )
}

/**
 * Walks the context chain: `LocalContext` hands out a wrapper rather than the
 * activity itself, and only the activity owns the task the app lives in.
 */
private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext ?: return null
    }
    return null
}

// Poster caption on a black scrim, shared by the origin and genre tags.
@Composable
private fun MiniCardTag(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.75f))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = CCloudTypography.LabelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
