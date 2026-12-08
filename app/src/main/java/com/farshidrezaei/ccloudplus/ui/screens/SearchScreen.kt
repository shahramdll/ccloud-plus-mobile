package com.farshidrezaei.ccloudplus.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.farshidrezaei.ccloudplus.R
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.theme.tvGridCells
import com.farshidrezaei.ccloudplus.ui.components.MediaCard
import com.farshidrezaei.ccloudplus.ui.components.GlassBox
import com.farshidrezaei.ccloudplus.ui.components.GlassButton
import com.farshidrezaei.ccloudplus.ui.components.RequestInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.TvIconButton
import com.farshidrezaei.ccloudplus.ui.components.tvFocusScale
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import com.farshidrezaei.ccloudplus.data.model.Poster
import com.farshidrezaei.ccloudplus.ui.viewmodel.SearchViewModel
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils

@Composable
fun SearchScreen(
    viewModel: SearchViewModel = viewModel(),
    navController: NavController? = null,
    initialQuery: String = ""
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isTv = remember { DeviceUtils.isTv(context) }
    val focusRequester = remember { FocusRequester() }
    var searchFieldFocused by remember { mutableStateOf(false) }

    // First recent-search tag: the D-pad target for DOWN, because a text field
    // swallows the arrow keys while it holds the focus.
    val firstTagRequester = remember { FocusRequester() }
    val hasRecentSearches = !viewModel.hasSearched && viewModel.recentSearches.isNotEmpty()

    // TV has no touch: the search field has to own the focus as soon as the
    // screen opens, otherwise the on-screen keyboard never appears.
    RequestInitialTvFocus(focusRequester)

    // The history lives in a JSON file next to the other local stores; the
    // ViewModel keeps it in memory so removals redraw the strip immediately.
    LaunchedEffect(Unit) {
        viewModel.loadRecentSearches(context)
    }

    // A name picked on a detail page arrives with its query already written: the
    // remote makes typing labour, so the search runs as the screen opens.
    LaunchedEffect(initialQuery) {
        if (initialQuery.isNotBlank() && viewModel.searchQuery != initialQuery) {
            viewModel.updateSearchQuery(initialQuery)
            viewModel.submitSearch(context)
        }
    }

    // A focused text field is not enough on a remote: TV inputs (and any device
    // with a hardware keyboard attached) skip the automatic IME request, so the
    // cursor sits in the field with nothing to type on. Ask for the keyboard
    // every time the field takes focus, including after leaving it for the
    // country strip or the results grid.
    LaunchedEffect(searchFieldFocused) {
        if (!searchFieldFocused) return@LaunchedEffect
        repeat(2) { withFrameNanos { } }
        keyboardController?.show()
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CCloudTheme.colors.background)
            .padding(if (isTv) TvDimens.Overscan else 16.dp)
    ) {
        // Search bar. Outlined instead of filled so it can carry the brand-red
        // border: `TextField` only exposes a bottom indicator line.
        OutlinedTextField(
            value = viewModel.searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { searchFieldFocused = it.isFocused }
                .onPreviewKeyEvent { event ->
                    if (hasRecentSearches && event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                        runCatching { firstTagRequester.requestFocus() }.isSuccess
                    } else {
                        false
                    }
                },
            placeholder = { 
                Text(
                    text = "جستجوی فیلم و سریال...",
                    color = CCloudColors.TextSecondary
                ) 
            },
            leadingIcon = {
                TvIconButton(onClick = {
                    if (viewModel.searchQuery.isNotEmpty()) {
                        viewModel.submitSearch(context)
                        focusManager.clearFocus()
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "جستجو",
                        tint = CCloudColors.AccentRed
                    )
                }
            },
            trailingIcon = {
                if (viewModel.searchQuery.isNotEmpty()) {
                    TvIconButton(onClick = {
                        viewModel.clearSearch()
                        focusManager.clearFocus()
                    }) { focused ->
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "پاک کردن",
                            tint = if (focused) CCloudColors.AccentRed else CCloudColors.TextSecondary
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (viewModel.searchQuery.isNotEmpty()) {
                        viewModel.submitSearch(context)
                    }
                    focusManager.clearFocus()
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CCloudColors.AccentRed,
                unfocusedBorderColor = CCloudColors.GlassBorder,
                focusedContainerColor = CCloudColors.GlassSurfaceElevated,
                unfocusedContainerColor = CCloudColors.GlassSurface,
                // The field follows the palette: white text is invisible on the
                // light-theme container.
                focusedTextColor = CCloudColors.TextPrimary,
                unfocusedTextColor = CCloudColors.TextPrimary,
                cursorColor = CCloudColors.AccentRed
            ),
            shape = RoundedCornerShape(16.dp),
            singleLine = true
        )

        // Recent searches as removable tags, right under the field and above
        // the country stories. They step aside once a query is running.
        if (!viewModel.hasSearched && viewModel.recentSearches.isNotEmpty()) {
            RecentSearchTags(
                queries = viewModel.recentSearches,
                isTv = isTv,
                firstTagRequester = firstTagRequester,
                onSelect = { query ->
                    viewModel.updateSearchQuery(query)
                    viewModel.submitSearch(context)
                    focusManager.clearFocus()
                },
                onRemove = { query -> viewModel.removeRecentSearch(context, query) },
                onClearAll = { viewModel.clearRecentSearches(context) }
            )
        }
        
        // Country stories section - only visible when no search has been performed
        if (!viewModel.hasSearched) {
            if (viewModel.isCountriesLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = CCloudColors.AccentRed
                    )
                }
            } else if (viewModel.countries.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(viewModel.countries) { country ->
                        CountryStoryItem(
                            country = country,
                            onClick = {
                                navController?.navigate(AppScreens.Country.createRoute(country.id))
                            }
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Search results
        when {
            viewModel.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(40.dp),
                        color = CCloudColors.AccentRed
                    )
                }
            }
            viewModel.errorMessage != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "خطا: ${viewModel.errorMessage}",
                            style = CCloudTypography.BodyMedium,
                            color = CCloudColors.AccentRed
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        GlassButton(
                            text = "تلاش مجدد",
                            onClick = { viewModel.triggerSearch() }
                        )
                    }
                }
            }
            viewModel.searchResults.isNotEmpty() -> {
                SearchResultsGrid(
                    posters = viewModel.searchResults,
                    navController = navController,
                    context = context
                )
            }
            viewModel.hasSearched && viewModel.searchQuery.isNotEmpty() && !viewModel.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "نتیجه‌ای یافت نشد",
                        style = CCloudTypography.TitleMedium,
                        color = CCloudColors.TextSecondary
                    )
                }
            }
            else -> {
                // Initial state - show search instructions
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "جستجو",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "جستجو در فیلم ها و سریال ها",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "برای شروع جستجو عبارتی را وارد کنید",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Recent-search strip: a caption with a "clear all" action, then one tag per
 * query. A tag runs its search again; the X inside it drops that single entry.
 */
@Composable
private fun RecentSearchTags(
    queries: List<String>,
    isTv: Boolean,
    firstTagRequester: FocusRequester,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "جستجوهای اخیر",
                style = CCloudTypography.LabelSmall,
                color = CCloudColors.TextSecondary,
                modifier = Modifier.weight(1f)
            )
            // An 11sp red caption on bare background disappeared next to the
            // tag chips, so the action gets a chip of its own. Red lettering on
            // any of our dark surfaces stays low contrast at TV distance, so the
            // label is white bold over a glass fill: the red survives as the X
            // and the border, which mark the action as destructive without
            // costing legibility.
            GlassBox(
                shape = RoundedCornerShape(10.dp),
                backgroundColor = CCloudColors.GlassSurfaceElevated,
                borderColor = CCloudColors.AccentRed.copy(alpha = 0.6f),
                onClick = onClearAll
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = CCloudColors.AccentRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "حذف همه",
                        style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = CCloudColors.TextPrimary
                    )
                }
            }
        }

        // Lazy like the section chips: the strip scrolls itself when the remote
        // walks past the edge instead of pushing tags off the row.
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(queries, key = { _, query -> query }) { index, query ->
                RecentSearchTag(
                    query = query,
                    isTv = isTv,
                    focusRequester = if (index == 0) firstTagRequester else null,
                    onSelect = { onSelect(query) },
                    onRemove = { onRemove(query) }
                )
            }
        }
    }
}

@Composable
private fun RecentSearchTag(
    query: String,
    isTv: Boolean,
    focusRequester: FocusRequester?,
    onSelect: () -> Unit,
    onRemove: () -> Unit
) {
    GlassBox(
        modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
        shape = RoundedCornerShape(12.dp),
        backgroundColor = CCloudColors.GlassSurface,
        borderColor = CCloudColors.GlassBorder,
        onClick = onSelect
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = CCloudColors.TextSecondary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = query,
                style = if (isTv) {
                    CCloudTypography.LabelSmall.copy(fontSize = TvDimens.CardMetaSize)
                } else {
                    CCloudTypography.LabelSmall
                },
                color = CCloudColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            RecentSearchRemoveButton(query = query, onRemove = onRemove)
        }
    }
}

/**
 * Sits inside the tag's own click area, so it carries its own focus fill: on a
 * remote the ring has to show which of the two targets the OK press hits.
 */
@Composable
private fun RecentSearchRemoveButton(query: String, onRemove: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (isFocused) CCloudColors.AccentRed else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onRemove
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "حذف $query",
            tint = if (isFocused) Color.White else CCloudColors.TextSecondary,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
fun CountryStoryItem(
    country: com.farshidrezaei.ccloudplus.data.model.Country,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .tvFocusScale(
                animateFloatAsState(
                    targetValue = if (isFocused) TvDimens.FocusScaleCard else 1f,
                    label = "country_scale"
                ).value
            )
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isFocused) TvDimens.FocusBorderWidth else 0.dp,
                color = if (isFocused) CCloudColors.GlassBorderFocus else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(LocalContext.current)
                        .data(country.image)
                        .crossfade(true)
                        .build()
                ),
                contentDescription = country.title,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = country.title,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(70.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SearchResultsGrid(
    posters: List<Poster>,
    navController: NavController?,
    context: Context
) {
    val isTv = remember { DeviceUtils.isTv(context) }
    // The result grid is measured on a TV like every other catalogue; a phone
    // keeps the adaptive 150dp tiles.
    val gridColumns = if (isTv) tvGridCells(TvDimens.Overscan, spacing = 12.dp)
    else GridCells.Adaptive(minSize = 150.dp)

    LazyVerticalGrid(
        columns = gridColumns,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (isTv) TvDimens.Overscan else 0.dp,
            end = if (isTv) TvDimens.Overscan else 0.dp,
            bottom = if (isTv) TvDimens.ListBottomPadding else 24.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(posters) { poster ->
            MediaCard(
                movie = poster.toMovie(),
                onClick = {
                    if (poster.isMovie()) {
                        StorageUtils.saveMovieToFile(context, poster.toMovie())
                        navController?.navigate(AppScreens.SingleMovie.createRoute(poster.id))
                    } else {
                        StorageUtils.saveSeriesToFile(context, poster.toSeries())
                        navController?.navigate(AppScreens.SingleSeries.createRoute(poster.id))
                    }
                }
            )
        }
    }
}