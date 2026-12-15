package com.farshidrezaei.ccloudplus.ui.screens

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
import com.farshidrezaei.ccloudplus.data.model.FilterType
import com.farshidrezaei.ccloudplus.data.model.MediaSection
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.model.toMovie
import com.farshidrezaei.ccloudplus.ui.components.*
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import com.farshidrezaei.ccloudplus.ui.viewmodel.CountrySeriesViewModel
import com.farshidrezaei.ccloudplus.ui.viewmodel.SeriesViewModel

// A slice can still open shorter than a screenful (the ranked feed has to be
// narrowed for the animation chip, and a country feed holds both media types),
// so keep pulling pages until the grid fills or the feed ends.
private const val SECTION_MIN_CARDS = 12
private const val SECTION_MAX_AUTO_PAGES = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesScreen(
    navController: NavController,
    initialSection: MediaSection = MediaSection.LATEST_HOLLYWOOD,
    initialGenreId: Int = 0,
    viewModel: SeriesViewModel = viewModel()
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }

    var selectedSeriesForAction by remember { mutableStateOf<Series?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    // Same contract as the Movies page: the chip row shows which Home shelf the
    // page represents, and switching a chip re-requests that shelf's feed.
    var sectionRoute by rememberSaveable { mutableStateOf(initialSection.route) }
    val section = MediaSection.fromRoute(sectionRoute)

    // Country chips are served by the country feed; one view model per country
    // keeps the pages when the user steps back to a country already opened.
    val countryId = section.countryId
    val countryFeed: CountrySeriesViewModel? = if (countryId != null) {
        viewModel<CountrySeriesViewModel>(
            key = "country-series-$countryId",
            factory = CountrySeriesViewModel.factory(countryId)
        )
    } else {
        null
    }
    val feed = countryFeed ?: viewModel

    val seriesList = feed.seriesList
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

    // The poster feed mixes series and movies, so a country page keeps its own
    // media type only.
    val pool = remember(seriesList, countryFeed) {
        seriesList.distinctBy { it.id }
            .let { list -> if (countryFeed != null) list.filter { it.type.startsWith("serie") } else list }
    }
    val visibleSeries = remember(pool, section, countryFeed, selectedGenreId) {
        when {
            // The country feed has no genre parameter, so that chip narrows the
            // pages the page already holds.
            countryFeed != null -> if (selectedGenreId == 0) {
                pool
            } else {
                pool.filter { series -> series.genres.any { it.id == selectedGenreId } }
            }
            else -> pool.filter { it.inSection(section) }
        }
    }

    var autoLoadedPages by remember(section) { mutableIntStateOf(0) }
    LaunchedEffect(
        section,
        visibleSeries.size,
        isLoading,
        isLoadingMore,
        feed.canLoadMore
    ) {
        if (section.isNarrowed &&
            visibleSeries.size < SECTION_MIN_CARDS &&
            autoLoadedPages < SECTION_MAX_AUTO_PAGES &&
            !isLoading && !isLoadingMore && feed.canLoadMore
        ) {
            autoLoadedPages++
            feed.loadMore()
        }
    }

    val headerTitle = section.screenTitle(series = true)

    // Three columns on a phone; on a TV the grid is measured, so a series poster
    // matches the shelf cards of Home on any set.
    val gridColumns = if (isTv) tvGridCells(TvDimens.Overscan) else GridCells.Fixed(3)

    // Keeps the poster that had focus, so coming back from a detail screen does
    // not drop the user at the top of the grid. The requester is handed to one
    // card once: choosing it from the live index recomposed every visible card on
    // every arrow press, which made the page shuffle up and down.
    var focusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val restoreIndex = remember { focusedIndex }
    val cardFocusRequester = remember { FocusRequester() }
    RequestInitialTvFocus(cardFocusRequester, enabled = isTv && visibleSeries.isNotEmpty())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CCloudTheme.colors.background)
    ) {
        when {
            isLoading && seriesList.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CCloudColors.AccentRed)
                }
            }
            error != null && seriesList.isEmpty() -> {
                ErrorStateView(
                    error = error,
                    onRetry = { feed.retry() }
                )
            }
            else -> {
                RefreshableContent(
                    isTv = isTv,
                    isRefreshing = isLoading && seriesList.isNotEmpty(),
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

                        // 2. The one filter strip: the advanced-filter button, the
                        //    shelf chips and the genre chips in a single row.
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SectionFilterChips(
                                selected = section,
                                enableDpadFocus = isTv,
                                genres = genres,
                                selectedGenreId = selectedGenreId,
                                onSelectGenre = { id ->
                                    // One filter at a time, both ways: a genre chip
                                    // takes the strip over from the shelf chip it
                                    // was lit beside, so the page returns to the
                                    // newest feed and the genre alone narrows it.
                                    // "همه" clears the two together.
                                    sectionRoute = MediaSection.LATEST.route
                                    viewModel.selectFilterType(FilterType.DEFAULT)
                                    viewModel.selectGenre(id)
                                    countryFeed?.selectGenre(id)
                                },
                                onSelect = { next ->
                                    sectionRoute = next.route
                                    viewModel.selectFilterType(
                                        if (next.usesCreatedFeed) FilterType.DEFAULT else FilterType.BY_IMDB
                                    )
                                    // One filter at a time: a chip hands the genre
                                    // choice over to whatever it owns, so a genre
                                    // picked under the old chip cannot keep
                                    // narrowing the new feed as well.
                                    viewModel.selectGenre(next.genreId ?: 0)
                                    countryFeed?.selectGenre(next.genreId ?: 0)
                                },
                                leading = {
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
                                },
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        // 3. Grid of Series Posters (3-column on mobile)
                        itemsIndexed(visibleSeries) { index, series ->
                            if (index >= visibleSeries.size - 4 && !isLoadingMore && feed.canLoadMore) {
                                LaunchedEffect(Unit) {
                                    feed.loadMore()
                                }
                            }

                            MediaCard(
                                movie = series.toMovie(),
                                onClick = {
                                    StorageUtils.saveSeriesToFile(context, series)
                                    navController.navigate(AppScreens.SingleSeries.createRoute(series.id))
                                },
                                onLongClick = {
                                    selectedSeriesForAction = series
                                },
                                focusRequester = if (index == restoreIndex) cardFocusRequester else null,
                                modifier = if (isTv) {
                                    Modifier.onFocusChanged {
                                        if (it.isFocused) focusedIndex = index
                                    }
                                } else {
                                    Modifier
                                }
                            )
                        }

                        // 4. Empty result for the current filter
                        if (visibleSeries.isEmpty() && !isLoading && !isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when {
                                            // Naming the chip turns "the filter is
                                            // broken" into "this collection holds no
                                            // series", which is the honest answer the
                                            // catalogue gives for a few of them.
                                            selectedGenreId != 0 ->
                                                "«${genres.firstOrNull { it.id == selectedGenreId }?.title.orEmpty()}» سریالی ندارد"
                                            section.isNarrowed -> "برای این بخش سریالی پیدا نشد"
                                            else -> "موردی برای نمایش نیست"
                                        },
                                        style = CCloudTypography.BodyMedium,
                                        color = CCloudColors.TextSecondary
                                    )
                                }
                            }
                        }

                        // 5. Loading More Spinner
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
        selectedSeriesForAction?.let { series ->
            MediaActionSheet(
                item = series,
                mediaType = "series",
                onDismiss = { selectedSeriesForAction = null }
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