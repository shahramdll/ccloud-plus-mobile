package com.farshidrezaei.ccloudplus.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.farshidrezaei.ccloudplus.R
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.utils.DescriptionUtils
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.DownloadUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.core.utils.displayName
import com.farshidrezaei.ccloudplus.data.model.Episode
import com.farshidrezaei.ccloudplus.data.model.Genre
import com.farshidrezaei.ccloudplus.data.model.Season
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.model.Source
import com.farshidrezaei.ccloudplus.data.model.toFavoriteItem
import com.farshidrezaei.ccloudplus.player.VideoPlayerActivity
import com.farshidrezaei.ccloudplus.ui.components.ExpandableSynopsis
import com.farshidrezaei.ccloudplus.ui.components.EpisodeWatchedTick
import com.farshidrezaei.ccloudplus.ui.components.KeepInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.RequestInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.SimilarTitlesRow
import com.farshidrezaei.ccloudplus.ui.components.rememberSimilarSeries
import com.farshidrezaei.ccloudplus.ui.components.TvDetailAction
import com.farshidrezaei.ccloudplus.ui.components.TvDetailActions
import com.farshidrezaei.ccloudplus.ui.components.TvDetailHero
import com.farshidrezaei.ccloudplus.ui.components.TvDetailTabStrip
import com.farshidrezaei.ccloudplus.ui.components.TvEpisodeGrid
import com.farshidrezaei.ccloudplus.ui.components.TvQualityChip
import com.farshidrezaei.ccloudplus.ui.components.TagChipRow
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import com.farshidrezaei.ccloudplus.ui.viewmodel.SeasonsViewModel
import kotlinx.serialization.json.Json

private enum class SeriesDetailTab(val title: String) {
    EPISODES("فصل‌ها و قسمت‌ها"),
    ABOUT("درباره سریال"),
    SPECS("مشخصات")
}

private val detailJson = Json { ignoreUnknownKeys = true }

/**
 * The series the page describes, kept in the navigation state.
 *
 * A title reaches this page as a file on disk, and the disk keeps one series' file at a
 * time: opening a similar series from the shelf below overwrites the record of the one
 * being watched. The page therefore hands the object it already loaded to the back
 * stack, so coming back lands on a page that still knows its own series.
 */
private val SeriesDetailSaver = Saver<Series?, String>(
    save = { series ->
        series?.let { runCatching { detailJson.encodeToString(Series.serializer(), it) }.getOrNull() }
            .orEmpty()
    },
    restore = { saved ->
        saved.takeIf { it.isNotBlank() }
            ?.let { runCatching { detailJson.decodeFromString(Series.serializer(), it) }.getOrNull() }
    }
)

@Composable
fun SingleSeriesScreen(
    seriesId: Int,
    navController: NavController
) {
    val context = LocalContext.current
    var series by rememberSaveable(stateSaver = SeriesDetailSaver) { mutableStateOf<Series?>(null) }
    // A page that comes back still holding its series has nothing to wait for.
    var isLoading by remember { mutableStateOf(series == null) }
    val seasonsViewModel: SeasonsViewModel = viewModel()
    val similarSeries = rememberSimilarSeries(series)

    LaunchedEffect(seriesId) {
        // The restored title is read from the navigation state, so the overwritten
        // file is only asked for on the way in.
        if (series == null) {
            series = StorageUtils.loadSeriesFromFile(context, seriesId)
        }
        seasonsViewModel.loadSeasons(seriesId)
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Same palette gradient as the movie page, so both detail screens
            // share one day/night tone.
            .background(CCloudTheme.colors.detailGradient)
    ) {
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CCloudColors.AccentRed)
                }
            }
            series != null -> {
                SeriesDetailContent(
                    series = series!!,
                    similarSeries = similarSeries,
                    seasons = seasonsViewModel.seasons,
                    isSeasonsLoading = seasonsViewModel.isLoading,
                    onBackClick = { navController.popBackStack() },
                    // A tag on the page is a question to the catalogue: the genre
                    // opens the filtered list, a name opens its search.
                    onGenreClick = { genre ->
                        navController.navigate(AppScreens.SeriesGenre.createRoute(genre.id))
                    },
                    onPersonClick = { name ->
                        navController.navigate(AppScreens.SearchPerson.createRoute(name))
                    },
                    onPlayEpisode = { episode, source ->
                        // The top bar names the season and the part, and the player
                        // walks to the neighbours on its own, so the whole series
                        // travels with the intent.
                        val seasons = seasonsViewModel.seasons
                        val seasonIndex = seasons
                            .indexOfFirst { season -> season.episodes.any { it.id == episode.id } }
                        val seasonNumber = if (seasonIndex >= 0) seasonIndex + 1 else 0
                        val episodeNumber = if (seasonIndex >= 0) {
                            seasons[seasonIndex].episodes.indexOfFirst { it.id == episode.id } + 1
                        } else 0
                        val playlist = VideoPlayerActivity.episodePlaylist(
                            seriesId = series!!.id,
                            seriesTitle = series!!.title,
                            seriesPoster = series!!.image,
                            seasons = seasons
                        )
                        val playlistIndex = playlist.indexOfFirst {
                            it.getInt(VideoPlayerActivity.PLAYLIST_ID) == episode.id
                        }
                        val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                            putExtra("video_url", source.url)
                            putExtra(
                                "video_title",
                                VideoPlayerActivity.episodeTitle(
                                    series!!.title,
                                    seasonNumber,
                                    episodeNumber,
                                    episode.title
                                )
                            )
                            putExtra("media_id", series!!.id)
                            putExtra("media_type", "series")
                            putExtra("media_poster", episode.image.ifBlank { series!!.image })
                            putExtra(VideoPlayerActivity.EXTRA_SERIES_ID, series!!.id)
                            putExtra(VideoPlayerActivity.EXTRA_EPISODE_ID, episode.id)
                            // The watch mark needs the season it belongs to; the grid
                            // knows it, so the page hands it over instead of leaving
                            // the episode unrecorded.
                            putExtra(
                                VideoPlayerActivity.EXTRA_SEASON_ID,
                                if (seasonIndex >= 0) seasons[seasonIndex].id else 0
                            )
                            putExtra(VideoPlayerActivity.EXTRA_SEASON_NUMBER, seasonNumber)
                            putExtra(VideoPlayerActivity.EXTRA_EPISODE_NUMBER, episodeNumber)
                            putParcelableArrayListExtra(VideoPlayerActivity.EXTRA_EPISODE_PLAYLIST, playlist)
                            putExtra(VideoPlayerActivity.EXTRA_PLAYLIST_INDEX, playlistIndex)
                        }
                        context.startActivity(intent)
                    },
                    // A related series opens the way every other card in the app does:
                    // its own record is written first, because the page reads a file.
                    onSimilarClick = { similar ->
                        StorageUtils.saveSeriesToFile(context, similar)
                        navController.navigate(AppScreens.SingleSeries.createRoute(similar.id))
                    }
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "سریال مورد نظر یافت نشد.",
                        style = CCloudTypography.TitleMedium,
                        color = CCloudTheme.colors.textSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeriesDetailContent(
    series: Series,
    similarSeries: List<Series>,
    seasons: List<Season>,
    isSeasonsLoading: Boolean,
    onBackClick: () -> Unit,
    onGenreClick: (Genre) -> Unit,
    onPersonClick: (String) -> Unit,
    onPlayEpisode: (Episode, Source) -> Unit,
    onSimilarClick: (Series) -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // The TV page is its own composition: the story sits beside the name, so its
    // sections and its actions are laid out differently from the phone.
    if (remember(context) { DeviceUtils.isTv(context) }) {
        TvSeriesDetailContent(
            series = series,
            similarSeries = similarSeries,
            seasons = seasons,
            isSeasonsLoading = isSeasonsLoading,
            onBackClick = onBackClick,
            onGenreClick = onGenreClick,
            onPersonClick = onPersonClick,
            onPlayEpisode = onPlayEpisode,
            onSimilarClick = onSimilarClick
        )
        return
    }

    var isFavorite by remember {
        mutableStateOf(StorageUtils.isFavorite(context, series.id, "series"))
    }
    var selectedTab by remember { mutableStateOf(SeriesDetailTab.EPISODES) }
    var selectedSeasonIndex by remember { mutableStateOf(0) }
    var seasonDropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        // Hero Backdrop with Vignette Gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
        ) {
            val heroImage = series.cover.ifBlank { series.image }
            AsyncImage(
                model = heroImage,
                contentDescription = series.displayName(),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Vignette overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.5f),
                                Color.Transparent,
                                CCloudTheme.colors.detailGradientStart.copy(alpha = 0.8f),
                                CCloudTheme.colors.detailGradientStart
                            )
                        )
                    )
            )

            // Top bar overlay: Back, Logo, Bookmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, CCloudColors.GlassBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // App Brand in Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.app_logo),
                        contentDescription = "CCloud+",
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "CCLOUD+",
                        style = CCloudTypography.BadgeText.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = Color.White
                    )
                }

                // Bookmark Button
                IconButton(
                    onClick = {
                        if (isFavorite) {
                            StorageUtils.removeFavorite(context, series.id, "series")
                            isFavorite = false
                            Toast.makeText(context, "از نشان‌شده‌ها حذف شد", Toast.LENGTH_SHORT).show()
                        } else {
                            StorageUtils.saveFavorite(context, series.toFavoriteItem())
                            isFavorite = true
                            Toast.makeText(context, "به نشان‌شده‌ها اضافه شد", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, CCloudColors.GlassBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "نشان‌کردن",
                        tint = if (isFavorite) CCloudColors.AccentRed else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Series Poster & Badges overlay at bottom of Hero
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Floating poster
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(12.dp))
                        .background(CCloudColors.SurfaceDark)
                ) {
                    AsyncImage(
                        model = series.image,
                        contentDescription = series.displayName(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Title and Meta
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = series.displayName(),
                        style = CCloudTypography.TitleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = CCloudTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // IMDb Badge
                        if (series.imdb > 0.0) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(CCloudColors.RatingGold.copy(alpha = 0.2f))
                                    .border(0.8.dp, CCloudColors.RatingGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = CCloudColors.RatingGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = TextUtils.format("%.1f", series.imdb),
                                    style = CCloudTypography.BadgeText.copy(fontWeight = FontWeight.Bold),
                                    color = CCloudColors.RatingGold
                                )
                            }
                        }

                        if (series.year > 0) {
                            Text(
                                text = "${series.year}",
                                style = CCloudTypography.LabelSmall,
                                color = CCloudTheme.colors.textSecondary
                            )
                        }

                        series.duration?.let {
                            if (it.isNotBlank()) {
                                Text(
                                    text = "• $it",
                                    style = CCloudTypography.LabelSmall,
                                    color = CCloudTheme.colors.textSecondary
                                )
                            }
                        }
                    }

                    // Genres Row
                    if (series.genres.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            items(series.genres) { genre ->
                                // The pill is a filter, not a caption: it opens the
                                // catalogue with this genre applied.
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(CCloudTheme.colors.surfaceCard)
                                        .border(0.8.dp, CCloudColors.GlassBorder, RoundedCornerShape(6.dp))
                                        .clickable { onGenreClick(genre) }
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = genre.title,
                                        style = CCloudTypography.LabelSmall.copy(fontSize = 11.sp),
                                        color = CCloudTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Primary Action Button (Play Season 1 / First Episode)
        val firstEpisode = seasons.firstOrNull()?.episodes?.firstOrNull()
        val firstSource = firstEpisode?.sources?.firstOrNull()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Button(
                onClick = {
                    if (firstEpisode != null && firstSource != null) {
                        onPlayEpisode(firstEpisode, firstSource)
                    } else {
                        Toast.makeText(context, "در حال بارگیری فصل‌ها...", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CCloudColors.AccentRed,
                    contentColor = Color.White
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (seasons.isNotEmpty()) "تماشای ${seasons.first().title}" else "تماشای سریال",
                    style = CCloudTypography.ButtonText.copy(fontSize = 15.sp)
                )
            }
        }

        // Tabs Header (Episodes, About, Specs)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CCloudTheme.colors.surfaceElevated)
                // The tab strip is a card like any other on this page.
                .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(10.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SeriesDetailTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) CCloudColors.AccentRed else Color.Transparent)
                        .clickable { selectedTab = tab }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        style = CCloudTypography.LabelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) Color.White else CCloudTheme.colors.textSecondary
                    )
                }
            }
        }

        // Tab Content
        when (selectedTab) {
            SeriesDetailTab.EPISODES -> {
                EpisodesTabContent(
                    seasons = seasons,
                    isLoading = isSeasonsLoading,
                    selectedSeasonIndex = selectedSeasonIndex,
                    seasonDropdownExpanded = seasonDropdownExpanded,
                    onDropdownExpandChange = { seasonDropdownExpanded = it },
                    onSeasonSelect = {
                        selectedSeasonIndex = it
                        seasonDropdownExpanded = false
                    },
                    onPlayEpisode = onPlayEpisode,
                    watchedIds = rememberWatchedEpisodeIds(series.id)
                )
            }
            SeriesDetailTab.ABOUT -> {
                AboutTabContent(series = series, onPersonClick = onPersonClick)
            }
            SeriesDetailTab.SPECS -> {
                SpecsTabContent(series = series)
            }
        }

        // What to watch after this one: the series that share its genre. The card
        // reads a film's shape, so the page's own series are handed over as cards and
        // come back unchanged on the click.
        SimilarTitlesRow(
            title = "سریال‌های مشابه",
            items = similarSeries,
            cardOf = { it.toMovie() },
            onItemClick = onSimilarClick,
            modifier = Modifier.padding(top = 16.dp),
            contentPadding = 20.dp
        )

        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
private fun EpisodesTabContent(
    seasons: List<Season>,
    isLoading: Boolean,
    selectedSeasonIndex: Int,
    seasonDropdownExpanded: Boolean,
    onDropdownExpandChange: (Boolean) -> Unit,
    onSeasonSelect: (Int) -> Unit,
    onPlayEpisode: (Episode, Source) -> Unit,
    contentPadding: Dp = 20.dp,
    // Episodes already opened, ticked wherever the season is listed.
    watchedIds: Set<Int> = emptySet(),
    // A ten-foot screen shows the season as a grid of stills instead of a
    // column of rows the remote has to walk down.
    gridEpisodes: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = contentPadding, vertical = 12.dp)
    ) {
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CCloudColors.AccentRed)
            }
            return
        }

        if (seasons.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "قسمتی برای این سریال ثبت نشده است.",
                    style = CCloudTypography.BodyMedium,
                    color = CCloudTheme.colors.textMuted
                )
            }
            return
        }

        val currentSeason = seasons.getOrNull(selectedSeasonIndex) ?: seasons.first()

        // TV: an episode that carries more than one stream parks here, so the
        // qualities hidden behind its first source stay reachable.
        var pickedEpisode by remember { mutableStateOf<Episode?>(null) }
        val qualityFocus = remember { FocusRequester() }
        LaunchedEffect(selectedSeasonIndex, currentSeason.id) { pickedEpisode = null }

        // Season Selector Dropdown
        Box(modifier = Modifier.fillMaxWidth()) {
            val selectorInteraction = remember { MutableInteractionSource() }
            val selectorFocused by selectorInteraction.collectIsFocusedAsState()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(CCloudTheme.colors.surfaceCard)
                    // The row is the only way into the seasons, so the remote
                    // gets the same accent fill and ring every other control
                    // carries.
                    .background(
                        color = if (selectorFocused) {
                            CCloudColors.AccentRed.copy(alpha = 0.16f)
                        } else {
                            Color.Transparent
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                    .border(
                        width = if (selectorFocused) 2.dp else 1.dp,
                        color = if (selectorFocused) {
                            CCloudColors.GlassBorderFocus
                        } else {
                            CCloudColors.GlassBorder
                        },
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable(
                        interactionSource = selectorInteraction,
                        indication = null
                    ) { onDropdownExpandChange(true) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentSeason.title,
                    style = CCloudTypography.TitleMedium,
                    color = if (selectorFocused) CCloudColors.AccentRed else CCloudTheme.colors.textPrimary
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = CCloudTheme.colors.textSecondary
                )
            }

            DropdownMenu(
                expanded = seasonDropdownExpanded,
                onDismissRequest = { onDropdownExpandChange(false) },
                modifier = Modifier
                    .background(CCloudTheme.colors.surfaceElevated)
                    .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(8.dp))
            ) {
                seasons.forEachIndexed { index, season ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = season.title,
                                style = CCloudTypography.BodyMedium,
                                color = if (index == selectedSeasonIndex) CCloudColors.AccentRed else CCloudTheme.colors.textPrimary
                            )
                        },
                        onClick = { onSeasonSelect(index) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Episodes List
        if (gridEpisodes) {
            TvEpisodeGrid(
                episodes = currentSeason.episodes,
                watchedIds = watchedIds,
                onPlay = { episode ->
                    // A single stream needs no choice; anything more is offered
                    // as a quality row instead of playing the first hit.
                    if (episode.sources.size > 1) {
                        pickedEpisode = episode
                    } else {
                        episode.sources.firstOrNull()?.let { onPlayEpisode(episode, it) }
                    }
                }
            )

            pickedEpisode?.let { episode ->
                TvEpisodeQualities(
                    episode = episode,
                    focusRequester = qualityFocus,
                    onPlay = { source -> onPlayEpisode(episode, source) }
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                currentSeason.episodes.forEach { episode ->
                    EpisodeGlassCard(
                        episode = episode,
                        isWatched = episode.id in watchedIds,
                        onPlay = { source -> onPlayEpisode(episode, source) }
                    )
                }
            }
        }
    }
}

/**
 * Episodes of [seriesId] the viewer has opened at least once.
 *
 * The player is its own activity, so a tick for the episode just watched cannot
 * arrive by observation. The page notices it the way every stored list in the app
 * does: on the resume that follows the player closing.
 */
@Composable
private fun rememberWatchedEpisodeIds(seriesId: Int): Set<Int> {
    val context = LocalContext.current
    var watchedIds by remember(seriesId) { mutableStateOf(emptySet<Int>()) }
    var revision by remember(seriesId) { mutableStateOf(0) }

    // Reading the marks is a file read and a parse, so it stays off the UI thread.
    LaunchedEffect(seriesId, revision) {
        if (seriesId <= 0) return@LaunchedEffect
        watchedIds = withContext(Dispatchers.IO) {
            StorageUtils.watchedEpisodeIds(context, seriesId)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, seriesId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return watchedIds
}

/** Source types the API uses for "nothing worth showing next to a resolution". */
private val HIDDEN_SOURCE_TYPES = setOf("", "-", "null", "unknown", "نامشخص")

/** A quality caption: the resolution, and what the stream is when that adds anything. */
private fun sourceLabel(source: Source): String {
    val quality = source.quality.trim().ifBlank { "کیفیت استاندارد" }
    val type = source.type.trim().lowercase()
    return if (type in HIDDEN_SOURCE_TYPES) quality else "$quality • $type"
}

/**
 * Every stream of the episode the remote just picked.
 *
 * The grid hands playback the first source of an episode, which hides the rest
 * of the qualities a title ships with (480, 720, 1080, dubbed). They are laid
 * out below the grid as the same compact chips the movie page uses, and the
 * focus moves onto the first one so the row is usable without hunting for it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvEpisodeQualities(
    episode: Episode,
    focusRequester: FocusRequester,
    onPlay: (Source) -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(episode.id) {
        // The chips are composed together with this block, so the node needs a
        // moment before it can hold the focus.
        delay(150)
        runCatching { focusRequester.requestFocus() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "کیفیت‌های پخش ${episode.title}",
            style = CCloudTypography.LabelSmall.copy(fontWeight = FontWeight.Bold),
            color = CCloudTheme.colors.textMuted
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            episode.sources.forEachIndexed { index, source ->
                TvQualityChip(
                    label = sourceLabel(source),
                    onPlay = { onPlay(source) },
                    onDownload = { DownloadUtils.openUrl(context, source.url) },
                    focusRequester = if (index == 0) focusRequester else null
                )
            }
        }
    }
}

@Composable
private fun EpisodeGlassCard(
    episode: Episode,
    onPlay: (Source) -> Unit,
    isWatched: Boolean = false
) {
    val context = LocalContext.current
    var isExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CCloudTheme.colors.surfaceCard)
            .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(12.dp))
            .animateContentSize()
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Episode Thumbnail
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(CCloudColors.SurfaceDark)
                    .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(8.dp))
            ) {
                if (episode.image.isNotBlank()) {
                    AsyncImage(
                        model = episode.image,
                        contentDescription = episode.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayCircle,
                            contentDescription = null,
                            tint = CCloudTheme.colors.textMuted,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // The mark rides on the still itself, the way it does on the TV grid:
                // a corner dot this small is answered better by the caption beside it.
                EpisodeWatchedTick(
                    visible = isWatched,
                    size = 26.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                )
            }

            // Title & Duration
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = episode.title,
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                episode.duration?.let { dur ->
                    if (dur.isNotBlank()) {
                        Text(
                            text = dur,
                            style = CCloudTypography.LabelSmall,
                            color = CCloudTheme.colors.textMuted
                        )
                    }
                }
            }

            // Quick Play Button (Plays first source)
            val firstSource = episode.sources.firstOrNull()
            if (firstSource != null) {
                IconButton(
                    onClick = { onPlay(firstSource) },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CCloudColors.AccentRed)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "پخش",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Expand qualities button
            if (episode.sources.size > 1 || episode.description.isNotBlank()) {
                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "کیفیت‌ها",
                        tint = CCloudTheme.colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Expanded Sources & Actions
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (episode.description.isNotBlank()) {
                    Text(
                        text = episode.description,
                        style = CCloudTypography.BodySmall,
                        color = CCloudTheme.colors.textSecondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Text(
                    text = "کیفیت‌های موجود:",
                    style = CCloudTypography.LabelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudTheme.colors.textMuted
                )

                episode.sources.forEach { source ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CCloudTheme.colors.surfaceElevated)
                            .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = source.quality,
                            style = CCloudTypography.LabelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CCloudTheme.colors.textPrimary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // External VLC Play
                            IconButton(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(source.url), "video/*")
                                        setPackage("org.videolan.vlc")
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (e: Exception) {
                                        val genericIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(source.url), "video/*")
                                        }
                                        context.startActivity(Intent.createChooser(genericIntent, "پخش با پلیر خارجی"))
                                    }
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = "پلیر خارجی",
                                    tint = CCloudTheme.colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Download
                            IconButton(
                                onClick = {
                                    DownloadUtils.openUrl(context, source.url)
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "دانلود",
                                    tint = CCloudTheme.colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Play
                            Button(
                                onClick = { onPlay(source) },
                                modifier = Modifier.height(28.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CCloudColors.AccentRed,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("پخش", style = CCloudTypography.BadgeText)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutTabContent(
    series: Series,
    onPersonClick: (String) -> Unit,
    contentPadding: Dp = 20.dp
) {
    // The info sheet credits the people next to the story, and their names work
    // as queries: picking one opens a search nobody had to type.
    val director = DescriptionUtils.director(series.description)
    val castNames = DescriptionUtils.cast(series.description)
        .split(',', '،')
        .map { it.trim() }
        .filter { it.isNotBlank() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = contentPadding, vertical = 12.dp)
    ) {
        // The synopsis is a card here too, matching every other block on the
        // detail page instead of floating as bare text.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CCloudTheme.colors.surfaceCard)
                .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Text(
                text = "خلاصه داستان",
                style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                color = CCloudTheme.colors.textPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            val synopsis = DescriptionUtils.synopsis(series.description)
                .ifBlank { "خلاصه‌ای برای این سریال ثبت نشده است." }
            // Six lines on the card, the rest behind an "ادامه ..." label.
            ExpandableSynopsis(
                text = synopsis,
                style = CCloudTypography.BodyMedium,
                color = CCloudTheme.colors.textSecondary
            )
        }

        if (director.isNotBlank() || castNames.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CCloudTheme.colors.surfaceCard)
                    .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "کارگردان و بازیگران",
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudTheme.colors.textPrimary
                )

                if (director.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "کارگردان",
                            style = CCloudTypography.LabelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CCloudTheme.colors.textMuted
                        )
                        TagChipRow(labels = listOf(director), onPick = onPersonClick)
                    }
                }

                if (castNames.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "بازیگران",
                            style = CCloudTypography.LabelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CCloudTheme.colors.textMuted
                        )
                        TagChipRow(labels = castNames, onPick = onPersonClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecsTabContent(series: Series, contentPadding: Dp = 20.dp) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = contentPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SpecRow(label = "نوع محتوا", value = "سریال تلویزیونی")
        if (series.year > 0) {
            SpecRow(label = "سال تولید", value = "${series.year}")
        }
        if (series.imdb > 0.0) {
            SpecRow(label = "امتیاز IMDb", value = TextUtils.format("%.1f / 10", series.imdb))
        }
        series.duration?.let {
            if (it.isNotBlank()) SpecRow(label = "مدت هر قسمت", value = it)
        }
        if (series.country.isNotEmpty()) {
            SpecRow(label = "کشور سازنده", value = series.country.joinToString("، ") { it.title })
        }
        if (series.genres.isNotEmpty()) {
            SpecRow(label = "ژانرها", value = series.genres.joinToString("، ") { it.title })
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CCloudTheme.colors.surfaceCard)
            .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = CCloudTypography.BodySmall,
            color = CCloudTheme.colors.textMuted
        )
        Text(
            text = value,
            style = CCloudTypography.BodySmall.copy(fontWeight = FontWeight.Bold),
            color = CCloudTheme.colors.textPrimary
        )
    }
}

/**
 * The series page on Android TV.
 *
 * The name and the story share the top of the page, and the play action sits on
 * one line under it, so a remote never has to walk down a stack of controls.
 */
@Composable
private fun TvSeriesDetailContent(
    series: Series,
    similarSeries: List<Series>,
    seasons: List<Season>,
    isSeasonsLoading: Boolean,
    onBackClick: () -> Unit,
    onGenreClick: (Genre) -> Unit,
    onPersonClick: (String) -> Unit,
    onPlayEpisode: (Episode, Source) -> Unit,
    onSimilarClick: (Series) -> Unit
) {
    val context = LocalContext.current
    var isFavorite by remember {
        mutableStateOf(StorageUtils.isFavorite(context, series.id, "series"))
    }
    var selectedSeasonIndex by remember { mutableStateOf(0) }
    var seasonDropdownExpanded by remember { mutableStateOf(false) }

    val synopsis = remember(series.description) { DescriptionUtils.synopsis(series.description) }
    val cast = remember(series.description) { DescriptionUtils.cast(series.description) }
    val director = remember(series.description) { DescriptionUtils.director(series.description) }
    val country = remember(series.country) { series.country.joinToString("، ") { it.title } }

    // The hero already carries the story and the specs, so the page only keeps
    // the sections it cannot show; a title without a story keeps the tab as its
    // only source.
    val tabs = remember(synopsis) {
        SeriesDetailTab.entries.filter {
            it != SeriesDetailTab.SPECS && (it != SeriesDetailTab.ABOUT || synopsis.isBlank())
        }
    }
    var selectedTab by remember(tabs) { mutableStateOf(tabs.first()) }

    val firstEpisode = seasons.firstOrNull()?.episodes?.firstOrNull()
    val firstSource = firstEpisode?.sources?.firstOrNull()

    val playFocus = remember { FocusRequester() }
    // The navigation hand-over can clear a focus that was granted a moment
    // earlier, so the play button takes its cursor back during the first second.
    val playFocused = remember { mutableStateOf(false) }
    RequestInitialTvFocus(playFocus)
    KeepInitialTvFocus(playFocus, playFocused)

    // The button row carries the favourite now, so the toggle and its toast
    // live here instead of on the hero's top bar.
    val toggleFavorite: () -> Unit = {
        if (isFavorite) {
            StorageUtils.removeFavorite(context, series.id, "series")
            isFavorite = false
            Toast.makeText(context, "از نشان‌شده‌ها حذف شد", Toast.LENGTH_SHORT).show()
        } else {
            StorageUtils.saveFavorite(context, series.toFavoriteItem())
            isFavorite = true
            Toast.makeText(context, "به نشان‌شده‌ها افزوده شد", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            // The banner hands over to this colour, so the page below it is the
            // same colour and the artwork leaves no edge behind.
            .background(CCloudTheme.colors.background)
            .verticalScroll(rememberScrollState())
    ) {
        TvDetailHero(
            title = series.displayName(),
            posterUrl = series.image,
            backdropUrl = series.cover.ifBlank { series.image },
            imdb = series.imdb,
            year = series.year,
            duration = series.duration,
            genres = series.genres,
            cast = cast,
            director = director,
            country = country,
            synopsis = synopsis,
            aboutTitle = SeriesDetailTab.ABOUT.title,
            onBackClick = onBackClick,
            onGenreClick = onGenreClick,
            onPersonClick = onPersonClick
        )

        Spacer(modifier = Modifier.height(20.dp))

        TvDetailActions(
            actions = listOf(
                // The favourite opens the row so the eye meets it before play,
                // while the remote still lands on play — the primary action. It is
                // icon-only, so the state reads from the heart itself.
                TvDetailAction(
                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    onClick = toggleFavorite
                ),
                TvDetailAction(
                    label = if (seasons.isNotEmpty()) "تماشای ${seasons.first().title}" else "تماشای سریال",
                    icon = Icons.Default.PlayArrow,
                    isPrimary = true
                ) {
                    if (firstEpisode != null && firstSource != null) {
                        onPlayEpisode(firstEpisode, firstSource)
                    } else {
                        Toast.makeText(context, "در حال بارگیری فصل‌ها...", Toast.LENGTH_SHORT).show()
                    }
                }
            ),
            focusRequester = playFocus,
            onPrimaryFocusChanged = { playFocused.value = it },
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        TvDetailTabStrip(
            titles = tabs.map { it.title },
            selectedIndex = tabs.indexOf(selectedTab),
            onSelect = { selectedTab = tabs[it] },
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        when (selectedTab) {
            SeriesDetailTab.EPISODES -> EpisodesTabContent(
                seasons = seasons,
                isLoading = isSeasonsLoading,
                selectedSeasonIndex = selectedSeasonIndex,
                seasonDropdownExpanded = seasonDropdownExpanded,
                onDropdownExpandChange = { seasonDropdownExpanded = it },
                onSeasonSelect = {
                    selectedSeasonIndex = it
                    seasonDropdownExpanded = false
                },
                onPlayEpisode = onPlayEpisode,
                contentPadding = 32.dp,
                watchedIds = rememberWatchedEpisodeIds(series.id),
                gridEpisodes = true
            )

            // Only reachable when the hero had no story to show.
            SeriesDetailTab.ABOUT -> AboutTabContent(
                series = series,
                onPersonClick = onPersonClick,
                contentPadding = 32.dp
            )

            // The specs are part of the banner now, so this tab is never offered.
            SeriesDetailTab.SPECS -> Unit
        }

        // The shelf closes the page the way a Home shelf opens a next series, so the
        // remote walks out of this title into one of the same kind.
        SimilarTitlesRow(
            title = "سریال‌های مشابه",
            items = similarSeries,
            cardOf = { it.toMovie() },
            onItemClick = onSimilarClick,
            modifier = Modifier.padding(top = 32.dp),
            contentPadding = 32.dp
        )

        Spacer(modifier = Modifier.height(48.dp))
    }
}
