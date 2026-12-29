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
import com.farshidrezaei.ccloudplus.data.model.CountryFilter
import com.farshidrezaei.ccloudplus.data.model.FilterType
import com.farshidrezaei.ccloudplus.data.model.MediaSection
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.model.toMovie
import com.farshidrezaei.ccloudplus.ui.components.*
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import com.farshidrezaei.ccloudplus.ui.viewmodel.CountriesViewModel
import com.farshidrezaei.ccloudplus.ui.viewmodel.SeriesViewModel

// A page can still open shorter than a screenful: the ranked feed has to be walked
// for the animation chip, and a country page holds both media types, so keep
// pulling pages until the grid fills or the feed ends.
private const val SECTION_MIN_CARDS = 12
private const val SECTION_MAX_AUTO_PAGES = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesScreen(
    navController: NavController,
    initialSection: MediaSection = MediaSection.LATEST,
    initialGenreId: Int = 0,
    initialCountryId: Int = CountryFilter.ALL_ID,
    viewModel: SeriesViewModel = viewModel(),
    countriesViewModel: CountriesViewModel = viewModel()
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }

    var selectedSeriesForAction by remember { mutableStateOf<Series?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    // Same contract as the Movies page: the upper chip row shows which Home shelf
    // the page represents, and switching a chip re-requests that shelf's ordering.
    var sectionRoute by rememberSaveable { mutableStateOf(initialSection.route) }
    val section = MediaSection.fromRoute(sectionRoute)

    // The row under it is the origin. "همه" reads the series feed; any other chip
    // sends the same request to the poster endpoint, which filters by country on
    // the server and takes the genre and the ordering with it, so one page of
    // results answers both rows.
    var countryId by rememberSaveable { mutableStateOf(initialCountryId) }
    val countries = remember(countriesViewModel.countries) {
        CountryFilter.chips(countriesViewModel.countries)
    }
    val pickedCountry = countries.firstOrNull { it.id == countryId }
        ?.takeIf { countryId != CountryFilter.ALL_ID }

    val seriesList = viewModel.seriesList
    val isLoading = viewModel.isLoading
    val isLoadingMore = viewModel.isLoadingMore
    val error = viewModel.error
    val selectedGenreId = viewModel.selectedGenreId
    // Neither list changes while the app runs, so the two rows read one copy of
    // them instead of refetching on every filter tap.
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
        // So does the origin of a Home shelf, which is why a Hollywood shelf opens
        // on the titles it showed instead of on the whole catalogue.
        if (initialCountryId != CountryFilter.ALL_ID) {
            viewModel.selectCountry(initialCountryId)
        }
    }

    // Two chips name a server genre instead of a slice of their own: the endpoint
    // can filter by it, so entering the chip hands its genre over.
    LaunchedEffect(section) {
        val owned = section.genreId
        if (owned != null && viewModel.selectedGenreId != owned) {
            viewModel.selectGenre(owned)
        }
    }

    // The poster feed mixes series and movies, so an origin page keeps series only.
    val visibleSeries = remember(seriesList, countryId) {
        seriesList.distinctBy { it.id }
            .let { list ->
                if (countryId == CountryFilter.ALL_ID) list else list.filter { it.type.startsWith("serie") }
            }
    }

    // An origin page spends part of every page on the other media type, so it has
    // to be walked further than a series page before the grid fills up.
    var autoLoadedPages by remember(section, countryId) { mutableIntStateOf(0) }
    LaunchedEffect(
        section,
        countryId,
        visibleSeries.size,
        isLoading,
        isLoadingMore,
        viewModel.canLoadMore
    ) {
        if (countryId != CountryFilter.ALL_ID &&
            visibleSeries.size < SECTION_MIN_CARDS &&
            autoLoadedPages < SECTION_MAX_AUTO_PAGES &&
            !isLoading && !isLoadingMore && viewModel.canLoadMore
        ) {
            autoLoadedPages++
            viewModel.loadMore()
        }
    }

    val headerTitle = section.screenTitle(series = true, country = pickedCountry?.title)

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
                    onRetry = { viewModel.retry() }
                )
            }
            else -> {
                RefreshableContent(
                    isTv = isTv,
                    isRefreshing = isLoading && seriesList.isNotEmpty(),
                    onRefresh = { viewModel.refresh() },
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

                        // 2. The two filter rows: the advanced-filter button with the
                        //    shelf and genre chips, and the origins under them.
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SectionFilterChips(
                                selected = section,
                                enableDpadFocus = isTv,
                                genres = genres,
                                selectedGenreId = selectedGenreId,
                                onSelectGenre = { id ->
                                    // One filter at a time in the upper row: a genre chip
                                    // takes the strip over from the shelf chip it
                                    // was lit beside, so the page returns to the
                                    // newest feed and the genre alone narrows it.
                                    // "همه" clears the two together.
                                    sectionRoute = MediaSection.LATEST.route
                                    viewModel.selectFilterType(FilterType.DEFAULT)
                                    viewModel.selectGenre(id)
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
                                },
                                countries = countries,
                                selectedCountryId = countryId,
                                onSelectCountry = { id ->
                                    // The lower row is the other dimension: it narrows
                                    // whatever the upper one selected instead of
                                    // switching the shelf chip off.
                                    countryId = id
                                    viewModel.selectCountry(id)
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
                                                tint = if (viewModel.advancedFilter.minImdb > 0f) CCloudColors.AccentRed else CCloudColors.TextPrimary,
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
                            if (index >= visibleSeries.size - 4 && !isLoadingMore && viewModel.canLoadMore) {
                                LaunchedEffect(Unit) {
                                    viewModel.loadMore()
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
                                            // Naming the lit chips turns "the filter is
                                            // broken" into "this collection holds no
                                            // series", which is the honest answer the
                                            // catalogue gives for a few combinations.
                                            selectedGenreId != 0 && pickedCountry != null ->
                                                "«${genres.firstOrNull { it.id == selectedGenreId }?.title.orEmpty()}» از ${pickedCountry.title} سریالی ندارد"
                                            selectedGenreId != 0 ->
                                                "«${genres.firstOrNull { it.id == selectedGenreId }?.title.orEmpty()}» سریالی ندارد"
                                            pickedCountry != null ->
                                                "${pickedCountry.title} سریالی ندارد"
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
                initialFilter = viewModel.advancedFilter,
                onApply = { newFilter ->
                    viewModel.applyAdvancedFilter(newFilter)
                    showFilterSheet = false
                },
                onDismiss = { showFilterSheet = false }
            )
        }
    }
}