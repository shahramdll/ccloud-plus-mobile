package com.farshidrezaei.ccloudplus.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.theme.tvGridCells
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.core.utils.inSection
import com.farshidrezaei.ccloudplus.core.utils.isPlayable
import com.farshidrezaei.ccloudplus.data.model.FilterType
import com.farshidrezaei.ccloudplus.data.model.MediaSection
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.ui.components.*
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import com.farshidrezaei.ccloudplus.ui.viewmodel.CountryMoviesViewModel
import com.farshidrezaei.ccloudplus.ui.viewmodel.MoviesViewModel

// A slice can still open shorter than a screenful (the ranked feed has to be
// narrowed for the animation chip, and a country feed holds both media types),
// so keep pulling pages until the grid fills or the feed ends.
private const val SECTION_MIN_CARDS = 12
private const val SECTION_MAX_AUTO_PAGES = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoviesScreen(
    navController: NavController,
    initialSection: MediaSection = MediaSection.LATEST_HOLLYWOOD,
    initialGenreId: Int = 0,
    viewModel: MoviesViewModel = viewModel()
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }

    var selectedMovieForAction by remember { mutableStateOf<Movie?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    // The chip row is the Home shelf's filter made visible: a page opened from
    // a shelf starts on that shelf's chip, and every chip asks for its own feed
    // (the newest-first chips = /created/, every other chip = /imdb/).
    var sectionRoute by rememberSaveable { mutableStateOf(initialSection.route) }
    val section = MediaSection.fromRoute(sectionRoute)

    // Country chips are served by the country feed; one view model per country
    // keeps the pages when the user steps back to a country already opened.
    val countryId = section.countryId
    val countryFeed: CountryMoviesViewModel? = if (countryId != null) {
        viewModel<CountryMoviesViewModel>(
            key = "country-movies-$countryId",
            factory = CountryMoviesViewModel.factory(countryId)
        )
    } else {
        null
    }
    val feed = countryFeed ?: viewModel

    val movies = feed.movies
    val isLoading = feed.isLoading
    val isLoadingMore = feed.isLoadingMore
    val error = feed.error
    val selectedGenreId = feed.selectedGenreId
    // The genre list never changes, so the chips reuse the catalogue view
    // model's copy instead of waiting for a country feed to fetch it again.
    val genres = viewModel.genres

    LaunchedEffect(Unit) {
        if (!initialSection.usesCreatedFeed) {
            viewModel.selectFilterType(FilterType.BY_IMDB)
        }
        // A genre tag picked on a detail page arrives as the page's own filter,
        // so the very first request already carries it.
        if (initialGenreId != 0) {
            viewModel.selectGenre(initialGenreId)
        }
    }

    // Two chips name a server genre instead of a client slice: the catalogue
    // endpoint can filter by it, so entering the chip hands its genre over.
    LaunchedEffect(section) {
        val owned = section.genreId
        if (owned != null && viewModel.selectedGenreId != owned) {
            viewModel.selectGenre(owned)
        }
    }

    // Announcements (app updates, subtitle notices) ship without a source; they
    // belong to no shelf, so they never enter the grid. The poster feed mixes
    // movies and series, so a country page keeps its own media type only.
    val pool = remember(movies, countryFeed) {
        movies.distinctBy { it.id }
            .filter { it.isPlayable() }
            .let { list -> if (countryFeed != null) list.filter { it.type == "movie" } else list }
    }
    val visibleMovies = remember(pool, section, countryFeed, selectedGenreId) {
        when {
            // The country feed has no genre parameter, so that chip narrows the
            // pages the page already holds.
            countryFeed != null -> if (selectedGenreId == 0) {
                pool
            } else {
                pool.filter { movie -> movie.genres.any { it.id == selectedGenreId } }
            }
            else -> pool.filter { it.inSection(section) }
        }
    }

    var autoLoadedPages by remember(section) { mutableIntStateOf(0) }
    LaunchedEffect(
        section,
        visibleMovies.size,
        isLoading,
        isLoadingMore,
        feed.canLoadMore
    ) {
        if (section.isNarrowed &&
            visibleMovies.size < SECTION_MIN_CARDS &&
            autoLoadedPages < SECTION_MAX_AUTO_PAGES &&
            !isLoading && !isLoadingMore && feed.canLoadMore
        ) {
            autoLoadedPages++
            feed.loadMore()
        }
    }

    val headerTitle = section.screenTitle(series = false)

    // Three columns on a phone. On a TV the count comes from the window, so a poster
    // is the size of a home shelf card instead of a thumbnail of one.
    val gridColumns = if (isTv) tvGridCells(TvDimens.Overscan) else GridCells.Fixed(3)

    // TV focus memory: the grid keeps the index of the card that had focus, so
    // coming back from a detail screen lands on the same poster instead of the
    // top-left corner.
    var focusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val cardFocusRequester = remember { FocusRequester() }
    RequestInitialTvFocus(cardFocusRequester, enabled = isTv && visibleMovies.isNotEmpty())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CCloudTheme.colors.background)
    ) {
        when {
            isLoading && movies.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CCloudColors.AccentRed)
                }
            }
            error != null && movies.isEmpty() -> {
                ErrorStateView(
                    error = error,
                    onRetry = { feed.retry() }
                )
            }
            else -> {
                RefreshableContent(
                    isTv = isTv,
                    isRefreshing = isLoading && movies.isNotEmpty(),
                    onRefresh = { feed.refresh() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyVerticalGrid(
                        columns = gridColumns,
                        contentPadding = PaddingValues(
                            start = if (isTv) TvDimens.Overscan else 12.dp,
                            end = if (isTv) TvDimens.Overscan else 12.dp,
                            top = if (isTv) TvDimens.ContentGutter else 12.dp,
                            bottom = if (isTv) TvDimens.ListBottomPadding else 96.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(if (isTv) TvDimens.GridSpacing else 10.dp),
                        verticalArrangement = Arrangement.spacedBy(if (isTv) TvDimens.GridSpacing else 12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // 1. Header Title
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = headerTitle,
                                    style = CCloudTypography.TitleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CCloudColors.TextPrimary
                                )
                            }
                        }

                        // 2. Section Chips (the shelf filter the page was opened with)
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SectionFilterChips(
                                selected = section,
                                enableDpadFocus = isTv,
                                onSelect = { next ->
                                    val previous = section
                                    sectionRoute = next.route
                                    viewModel.selectFilterType(
                                        if (next.usesCreatedFeed) FilterType.DEFAULT else FilterType.BY_IMDB
                                    )
                                    // A genre chip owns the filter only while it is
                                    // selected: leaving it gives the choice back, an
                                    // ordinary chip keeps what the viewer picked.
                                    if (previous.genreId != null || next.genreId != null) {
                                        viewModel.selectGenre(next.genreId ?: 0)
                                    }
                                },
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        // 3. Genre Chips & Filter Row (Full span)
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Filter Button
                                GlassBox(
                                    shape = RoundedCornerShape(12.dp),
                                    backgroundColor = CCloudColors.GlassSurfaceElevated,
                                    onClick = { showFilterSheet = true },
                                    enableDpadFocus = isTv,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.FilterList,
                                            contentDescription = "فیلتر",
                                            tint = if (feed.advancedFilter.minImdb > 0f) CCloudColors.AccentRed else CCloudColors.TextPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Genre list
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    item {
                                        val isAllSelected = selectedGenreId == 0
                                        GlassBox(
                                            shape = RoundedCornerShape(12.dp),
                                            backgroundColor = if (isAllSelected) CCloudColors.AccentRed else CCloudColors.GlassSurface,
                                            borderColor = if (isAllSelected) CCloudColors.AccentRed else CCloudColors.GlassBorder,
                                            onClick = { feed.selectGenre(0) },
                                            enableDpadFocus = isTv
                                        ) {
                                            Text(
                                                text = "همه",
                                                style = CCloudTypography.LabelSmall,
                                                color = if (isAllSelected) Color.White else CCloudColors.TextSecondary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }

                                    items(genres) { genre ->
                                        val isSelected = selectedGenreId == genre.id
                                        GlassBox(
                                            shape = RoundedCornerShape(12.dp),
                                            backgroundColor = if (isSelected) CCloudColors.AccentRed else CCloudColors.GlassSurface,
                                            borderColor = if (isSelected) CCloudColors.AccentRed else CCloudColors.GlassBorder,
                                            onClick = { feed.selectGenre(genre.id) },
                                            enableDpadFocus = isTv
                                        ) {
                                            Text(
                                                text = genre.title,
                                                style = CCloudTypography.LabelSmall,
                                                color = if (isSelected) Color.White else CCloudColors.TextSecondary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4. Grid of Movie Posters (3-column on mobile)
                        itemsIndexed(visibleMovies) { index, movie ->
                            if (index >= visibleMovies.size - 4 && !isLoadingMore && feed.canLoadMore) {
                                LaunchedEffect(Unit) {
                                    feed.loadMore()
                                }
                            }

                            MediaCard(
                                movie = movie,
                                onClick = {
                                    StorageUtils.saveMovieToFile(context, movie)
                                    navController.navigate(AppScreens.SingleMovie.createRoute(movie.id))
                                },
                                onLongClick = {
                                    selectedMovieForAction = movie
                                },
                                focusRequester = if (index == focusedIndex) cardFocusRequester else null,
                                modifier = if (isTv) {
                                    Modifier.onFocusChanged {
                                        if (it.isFocused) focusedIndex = index
                                    }
                                } else {
                                    Modifier
                                }
                            )
                        }

                        // 5. Empty result for the current filter
                        if (visibleMovies.isEmpty() && !isLoading && !isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (section.isNarrowed) {
                                            "برای این بخش فیلمی پیدا نشد"
                                        } else {
                                            "موردی برای نمایش نیست"
                                        },
                                        style = CCloudTypography.BodyMedium,
                                        color = CCloudColors.TextSecondary
                                    )
                                }
                            }
                        }

                        // 6. Loading More Spinner
                        if (isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = CCloudColors.AccentRed,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Action Bottom Sheet
        selectedMovieForAction?.let { movie ->
            MediaActionSheet(
                item = movie,
                mediaType = "movie",
                onDismiss = { selectedMovieForAction = null }
            )
        }

        // Advanced Filter Bottom Sheet
        if (showFilterSheet) {
            AdvancedFilterSheet(
                initialFilter = feed.advancedFilter,
                onApply = { newFilter ->
                    feed.applyAdvancedFilter(newFilter)
                    showFilterSheet = false
                },
                onDismiss = { showFilterSheet = false }
            )
        }
    }
}