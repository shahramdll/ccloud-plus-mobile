package com.farshidrezaei.ccloudplus.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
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
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Source
import com.farshidrezaei.ccloudplus.data.model.Genre
import com.farshidrezaei.ccloudplus.data.model.toFavoriteItem
import com.farshidrezaei.ccloudplus.player.VideoPlayerActivity
import com.farshidrezaei.ccloudplus.ui.components.ExpandableSynopsis
import com.farshidrezaei.ccloudplus.ui.components.KeepInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.RequestInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.SimilarTitlesRow
import com.farshidrezaei.ccloudplus.ui.components.rememberSimilarMovies
import com.farshidrezaei.ccloudplus.ui.components.TvDetailAction
import com.farshidrezaei.ccloudplus.ui.components.TvDetailActions
import com.farshidrezaei.ccloudplus.ui.components.TvDetailHero
import com.farshidrezaei.ccloudplus.ui.components.TvInlinePill
import com.farshidrezaei.ccloudplus.ui.components.TvQualityChip
import com.farshidrezaei.ccloudplus.ui.components.TagChipRow
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import kotlinx.serialization.json.Json

private enum class MovieDetailTab(val title: String) {
    ABOUT("درباره فیلم"),
    QUALITIES("کیفیت‌های پخش"),
    SPECS("مشخصات")
}

private val detailJson = Json { ignoreUnknownKeys = true }

/**
 * The film the page describes, kept in the navigation state.
 *
 * A title reaches this page as a file on disk, and the disk keeps one film's file at a
 * time: opening a similar title from the shelf below overwrites the record of the one
 * being read. The page therefore hands the object it already loaded to the back stack,
 * so coming back lands on a page that still knows its own film instead of a notice
 * that its information is gone.
 */
private val MovieDetailSaver = Saver<Movie?, String>(
    save = { movie ->
        movie?.let { runCatching { detailJson.encodeToString(Movie.serializer(), it) }.getOrNull() }
            .orEmpty()
    },
    restore = { saved ->
        saved.takeIf { it.isNotBlank() }
            ?.let { runCatching { detailJson.decodeFromString(Movie.serializer(), it) }.getOrNull() }
    }
)

@Composable
fun SingleMovieScreen(
    movieId: Int,
    navController: NavController
) {
    val context = LocalContext.current
    var movie by rememberSaveable(stateSaver = MovieDetailSaver) { mutableStateOf<Movie?>(null) }
    // A page that comes back still holding its film has nothing to wait for.
    var isLoading by remember { mutableStateOf(movie == null) }
    val similarMovies = rememberSimilarMovies(movie)

    LaunchedEffect(movieId) {
        // The restored title is read from the navigation state, so the overwritten
        // file is only asked for on the way in.
        if (movie == null) {
            movie = StorageUtils.loadMovieFromFile(context, movieId)
        }
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // The page sits on the palette gradient, so day and night each get
            // their own soft tint instead of a single flat colour.
            .background(CCloudTheme.colors.detailGradient)
    ) {
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CCloudColors.AccentRed)
                }
            }
            movie != null -> {
                MovieDetailContent(
                    movie = movie!!,
                    similarMovies = similarMovies,
                    onBackClick = { navController.popBackStack() },
                    // A tag on the page is a question to the catalogue: the genre
                    // opens the filtered list, a name opens its search.
                    onGenreClick = { genre ->
                        navController.navigate(AppScreens.MoviesGenre.createRoute(genre.id))
                    },
                    onPersonClick = { name ->
                        navController.navigate(AppScreens.SearchPerson.createRoute(name))
                    },
                    onPlaySource = { source ->
                        val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                            putExtra("video_url", source.url)
                            putExtra("video_title", "${movie!!.displayName()} (${source.quality})")
                            putExtra("media_id", movie!!.id)
                            putExtra("media_type", "movie")
                            putExtra("media_poster", movie!!.image)
                        }
                        context.startActivity(intent)
                    },
                    // A related film opens the way every other card in the app does:
                    // its own record is written first, because the page reads a file.
                    onSimilarClick = { similar ->
                        StorageUtils.saveMovieToFile(context, similar)
                        navController.navigate(AppScreens.SingleMovie.createRoute(similar.id))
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
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "اطلاعات فیلم یافت نشد",
                            style = CCloudTypography.TitleLarge,
                            color = CCloudTheme.colors.textPrimary
                        )
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(containerColor = CCloudColors.AccentRed),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("بازگشت", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieDetailContent(
    movie: Movie,
    similarMovies: List<Movie>,
    onBackClick: () -> Unit,
    onGenreClick: (Genre) -> Unit,
    onPersonClick: (String) -> Unit,
    onPlaySource: (Source) -> Unit,
    onSimilarClick: (Movie) -> Unit
) {
    val context = LocalContext.current

    // The TV page is its own composition: the story sits beside the name, so its
    // sections and its actions are laid out differently from the phone.
    if (remember(context) { DeviceUtils.isTv(context) }) {
        TvMovieDetailContent(
            movie = movie,
            similarMovies = similarMovies,
            onBackClick = onBackClick,
            onGenreClick = onGenreClick,
            onPersonClick = onPersonClick,
            onPlaySource = onPlaySource,
            onSimilarClick = onSimilarClick
        )
        return
    }

    var selectedTab by remember { mutableStateOf(MovieDetailTab.ABOUT) }
    var isFavorite by remember { mutableStateOf(StorageUtils.isFavorite(context, movie.id, "movie")) }

    val defaultSource = remember(movie.sources) {
        movie.sources.firstOrNull { it.url.isNotBlank() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // 1. Cinematic Hero Header with Backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
        ) {
            // Backdrop Image
            AsyncImage(
                model = if (movie.cover.isNotBlank()) movie.cover else movie.image,
                contentDescription = movie.displayName(),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Deep Vignette Gradient
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x99000000),
                                Color.Transparent,
                                CCloudTheme.colors.detailGradientStart.copy(alpha = 0.85f),
                                CCloudTheme.colors.detailGradientStart
                            )
                        )
                    )
            )

            // Top Bar Icons: Back + CCloud+ Logo + Favorite
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0x66000000))
                        .border(1.dp, CCloudColors.AccentRed.copy(alpha = 0.85f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Official CCloud+ App Logo in Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = "CCloud+",
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Text(
                        text = "CCLOUD+",
                        style = CCloudTypography.TitleMedium.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        ),
                        color = Color.White
                    )
                }

                // Favorite Toggle Button
                IconButton(
                    onClick = {
                        if (isFavorite) {
                            StorageUtils.removeFavorite(context, movie.id, "movie")
                            isFavorite = false
                            Toast.makeText(context, "از نشان‌شده‌ها حذف شد", Toast.LENGTH_SHORT).show()
                        } else {
                            StorageUtils.saveFavorite(context, movie.toFavoriteItem())
                            isFavorite = true
                            Toast.makeText(context, "به نشان‌شده‌ها افزوده شد", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0x66000000))
                        .border(1.dp, CCloudColors.AccentRed.copy(alpha = 0.85f), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "نشان کردن",
                        tint = if (isFavorite) CCloudColors.AccentRed else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Bottom Hero Content: Poster + Title + Info
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.BottomStart),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Movie Poster Thumbnail
                Box(
                    modifier = Modifier
                        .width(105.dp)
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = movie.image,
                        contentDescription = movie.displayName(),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Info Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = movie.displayName(),
                        style = CCloudTypography.TitleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        // The vignette fades into the page background, so the
                        // title has to follow the palette instead of staying white.
                        color = CCloudTheme.colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Country & Year
                    val countryYearText = buildString {
                        if (movie.country.isNotEmpty()) {
                            append(movie.country.joinToString("، ") { it.title })
                            append(" • ")
                        }
                        if (movie.year > 0) {
                            append(movie.year)
                        }
                    }
                    if (countryYearText.isNotBlank()) {
                        Text(
                            text = countryYearText,
                            style = CCloudTypography.BodySmall,
                            color = CCloudColors.TextSecondary
                        )
                    }

                    // Rating badge
                    if (movie.imdb > 0.0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "امتیاز",
                                tint = CCloudColors.RatingGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = TextUtils.format("%.1f", movie.imdb),
                                style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CCloudColors.RatingGold
                            )
                            Text(
                                text = "IMDb",
                                style = CCloudTypography.LabelSmall,
                                color = CCloudTheme.colors.textSecondary
                            )
                        }
                    }

                    // Genres Pills
                    if (movie.genres.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            items(movie.genres) { genre ->
                                // The pill is a filter, not a caption: it opens the
                                // catalogue with this genre applied.
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CCloudTheme.colors.surfaceCard)
                                        .border(0.8.dp, CCloudTheme.colors.glassBorder, RoundedCornerShape(8.dp))
                                        .clickable { onGenreClick(genre) }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = genre.title,
                                        style = CCloudTypography.LabelSmall,
                                        color = CCloudTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Big Primary Action Button: "تماشای فیلم"
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    if (defaultSource != null) {
                        onPlaySource(defaultSource)
                    } else {
                        Toast.makeText(context, "لینک پخشی برای این فیلم یافت نشد", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CCloudColors.AccentRed
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "پخش",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "تماشای فیلم",
                        style = CCloudTypography.ButtonText.copy(fontSize = 16.sp),
                        color = Color.White
                    )
                }
            }

            // Secondary Quick Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Play in External Player (VLC / MX Player)
                DetailActionPill(
                    icon = Icons.Default.OpenInNew,
                    label = "پلیر خارجی",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val url = defaultSource?.url ?: ""
                        if (url.isNotBlank()) {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(Uri.parse(url), "video/*")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "پلیر خارجی یافت نشد", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "لینک ویدیو موجود نیست", Toast.LENGTH_SHORT).show()
                        }
                    }
                )

                // Direct Download with browser / ADM
                DetailActionPill(
                    icon = Icons.Default.Download,
                    label = "دانلود",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val url = defaultSource?.url ?: ""
                        if (url.isNotBlank()) {
                            DownloadUtils.openUrl(context, url)
                        } else {
                            Toast.makeText(context, "لینک دانلود موجود نیست", Toast.LENGTH_SHORT).show()
                        }
                    }
                )

                // Copy Stream URL
                DetailActionPill(
                    icon = Icons.Default.ContentCopy,
                    label = "کپی لینک",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val url = defaultSource?.url ?: ""
                        if (url.isNotBlank()) {
                            DownloadUtils.copyToClipboard(context, url)
                        } else {
                            Toast.makeText(context, "لینکی برای کپی وجود ندارد", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3. Tab Navigation ("درباره فیلم" / "کیفیت‌های پخش" / "مشخصات")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MovieDetailTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) CCloudColors.AccentRed else CCloudTheme.colors.surfaceCard
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) CCloudColors.AccentRed else CCloudTheme.colors.glassBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedTab = tab }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        style = CCloudTypography.BodySmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) Color.White else CCloudTheme.colors.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4. Tab Content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
        ) {
            when (selectedTab) {
                MovieDetailTab.ABOUT -> {
                    // The API bundles the metadata sheet with the story.
                    val synopsis = DescriptionUtils.synopsis(movie.description)
                    // The same sheet credits the people, and on a phone their names
                    // have to work as queries the way they do on the banner.
                    val director = DescriptionUtils.director(movie.description)
                    val castNames = DescriptionUtils.cast(movie.description)
                        .split(',', '،')
                        .map { it.trim() }
                        .filter { it.isNotBlank() }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (synopsis.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CCloudTheme.colors.surfaceCard)
                                    .border(1.dp, CCloudTheme.colors.glassBorder, RoundedCornerShape(14.dp))
                                    .padding(16.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "خلاصه داستان",
                                        style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CCloudTheme.colors.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    // Six lines on the card, the rest behind an
                                    // "ادامه ..." label.
                                    ExpandableSynopsis(
                                        text = synopsis,
                                        style = CCloudTypography.BodyMedium,
                                        color = CCloudTheme.colors.textSecondary
                                    )
                                }
                            }
                        }

                        // Its own card, so the names stay reachable when a title
                        // ships no story at all.
                        if (director.isNotBlank() || castNames.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CCloudTheme.colors.surfaceCard)
                                    .border(1.dp, CCloudTheme.colors.glassBorder, RoundedCornerShape(14.dp))
                                    .padding(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                }

                MovieDetailTab.QUALITIES -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (movie.sources.isEmpty()) {
                            Text(
                                text = "هیچ کیفیتی برای این فیلم ثبت نشده است.",
                                style = CCloudTypography.BodyMedium,
                                color = CCloudTheme.colors.textMuted
                            )
                        } else {
                            movie.sources.forEach { source ->
                                QualityItemCard(
                                    source = source,
                                    onPlay = { onPlaySource(source) },
                                    onDownload = {
                                        DownloadUtils.openUrl(context, source.url)
                                    }
                                )
                            }
                        }
                    }
                }

                MovieDetailTab.SPECS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpecRowCard(title = "مدت زمان", value = if (movie.duration.isNullOrBlank()) "نامشخص" else movie.duration!!)
                        SpecRowCard(title = "سال تولید", value = if (movie.year > 0) movie.year.toString() else "نامشخص")
                        SpecRowCard(title = "امتیاز IMDb", value = if (movie.imdb > 0) TextUtils.format("%.1f از ۱۰", movie.imdb) else "ثبت نشده")
                        if (movie.country.isNotEmpty()) {
                            SpecRowCard(title = "کشور سازنده", value = movie.country.joinToString("، ") { it.title })
                        }
                    }
                }
            }
        }

        // 5. What to watch after this one: the films that share its genre.
        SimilarTitlesRow(
            title = "فیلم‌های مشابه",
            items = similarMovies,
            cardOf = { it },
            onItemClick = onSimilarClick,
            modifier = Modifier.padding(top = 12.dp)
        )

        Spacer(modifier = Modifier.height(36.dp))
    }
}

@Composable
private fun DetailActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CCloudTheme.colors.surfaceCard)
            .border(1.dp, CCloudTheme.colors.glassBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = CCloudTheme.colors.textPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = CCloudTypography.LabelSmall,
                color = CCloudTheme.colors.textPrimary
            )
        }
    }
}

@Composable
private fun QualityItemCard(
    source: Source,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CCloudTheme.colors.surfaceCard)
            .border(1.dp, CCloudTheme.colors.glassBorder, RoundedCornerShape(14.dp))
            .clickable { onPlay() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Red Play Button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(CCloudColors.AccentRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "پخش",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = source.quality.ifBlank { "کیفیت استاندارد" },
                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = CCloudTheme.colors.textPrimary
                )
                Text(
                    text = "لینک استریم پرسرعت مستقیم",
                    style = CCloudTypography.LabelSmall,
                    color = CCloudTheme.colors.textMuted
                )
            }
        }

        // Direct Download Icon Button
        IconButton(
            onClick = onDownload,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(CCloudTheme.colors.surfaceElevated)
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = "دانلود",
                tint = CCloudTheme.colors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SpecRowCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CCloudTheme.colors.surfaceCard)
            .border(1.dp, CCloudTheme.colors.glassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = CCloudTypography.BodyMedium,
            color = CCloudTheme.colors.textSecondary
        )
        Text(
            text = value,
            style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.Bold),
            color = CCloudTheme.colors.textPrimary
        )
    }
}

/**
 * The movie page on Android TV.
 *
 * The name and the story share the top of the page, and every action sits on one
 * line under it, so a remote never has to walk down a stack of buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TvMovieDetailContent(
    movie: Movie,
    similarMovies: List<Movie>,
    onBackClick: () -> Unit,
    onGenreClick: (Genre) -> Unit,
    onPersonClick: (String) -> Unit,
    onPlaySource: (Source) -> Unit,
    onSimilarClick: (Movie) -> Unit
) {
    val context = LocalContext.current
    var isFavorite by remember { mutableStateOf(StorageUtils.isFavorite(context, movie.id, "movie")) }
    val defaultSource = remember(movie.sources) {
        movie.sources.firstOrNull { it.url.isNotBlank() }
    }

    val synopsis = remember(movie.description) { DescriptionUtils.synopsis(movie.description) }
    val cast = remember(movie.description) { DescriptionUtils.cast(movie.description) }
    val director = remember(movie.description) { DescriptionUtils.director(movie.description) }
    val country = remember(movie.country) { movie.country.joinToString("، ") { it.title } }

    // The hero already carries the story and the specs, so the page only keeps
    // the sections it cannot show; a title without a story keeps the tab as its
    // only source.
    val tabs = remember(synopsis) {
        MovieDetailTab.entries.filter {
            it != MovieDetailTab.SPECS && (it != MovieDetailTab.ABOUT || synopsis.isBlank())
        }
    }
    var selectedTab by remember(tabs) { mutableStateOf(tabs.first()) }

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
            StorageUtils.removeFavorite(context, movie.id, "movie")
            isFavorite = false
            Toast.makeText(context, "از نشان‌شده‌ها حذف شد", Toast.LENGTH_SHORT).show()
        } else {
            StorageUtils.saveFavorite(context, movie.toFavoriteItem())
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
            title = movie.displayName(),
            posterUrl = movie.image,
            backdropUrl = movie.cover.ifBlank { movie.image },
            imdb = movie.imdb,
            year = movie.year,
            duration = movie.duration,
            genres = movie.genres,
            cast = cast,
            director = director,
            country = country,
            synopsis = synopsis,
            aboutTitle = MovieDetailTab.ABOUT.title,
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
                TvDetailAction("تماشای فیلم", Icons.Default.PlayArrow, isPrimary = true) {
                    val source = defaultSource
                    if (source != null) {
                        onPlaySource(source)
                    } else {
                        Toast.makeText(context, "لینک پخشی برای این فیلم یافت نشد", Toast.LENGTH_SHORT).show()
                    }
                },
                TvDetailAction("پلیر خارجی", Icons.Default.OpenInNew) {
                    val url = defaultSource?.url ?: ""
                    if (url.isNotBlank()) {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(Uri.parse(url), "video/*")
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        } catch (e: Exception) {
                            Toast.makeText(context, "پلیر خارجی یافت نشد", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(context, "لینک ویدیو موجود نیست", Toast.LENGTH_SHORT).show()
                    }
                },
                TvDetailAction("دانلود", Icons.Default.Download) {
                    val url = defaultSource?.url ?: ""
                    if (url.isNotBlank()) {
                        DownloadUtils.openUrl(context, url)
                    } else {
                        Toast.makeText(context, "لینک دانلود موجود نیست", Toast.LENGTH_SHORT).show()
                    }
                },
                TvDetailAction("کپی لینک", Icons.Default.ContentCopy) {
                    val url = defaultSource?.url ?: ""
                    if (url.isNotBlank()) {
                        DownloadUtils.copyToClipboard(context, url)
                    } else {
                        Toast.makeText(context, "لینکی برای کپی وجود ندارد", Toast.LENGTH_SHORT).show()
                    }
                }
            ),
            focusRequester = playFocus,
            onPrimaryFocusChanged = { playFocused.value = it },
            modifier = Modifier.padding(horizontal = 32.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        // The section pill and the qualities share one or two lines, so the
        // remote walks a single row instead of dropping into a stack of
        // full-width cards.
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            tabs.forEach { tab ->
                TvInlinePill(
                    text = tab.title,
                    selected = tab == selectedTab,
                    onClick = { selectedTab = tab }
                )
            }

            if (selectedTab == MovieDetailTab.QUALITIES) {
                if (movie.sources.isEmpty()) {
                    Text(
                        text = "هیچ کیفیتی برای این فیلم ثبت نشده است.",
                        style = CCloudTypography.LabelSmall,
                        color = CCloudTheme.colors.textMuted,
                        modifier = Modifier.padding(top = 15.dp)
                    )
                } else {
                    movie.sources.forEach { source ->
                        TvQualityChip(
                            label = source.quality.ifBlank { "کیفیت استاندارد" },
                            onPlay = { onPlaySource(source) },
                            onDownload = { DownloadUtils.openUrl(context, source.url) }
                        )
                    }
                }
            }
        }

        // Only reachable when the hero had no story to show.
        if (selectedTab == MovieDetailTab.ABOUT) {
            Text(
                text = "خلاصه‌ای برای این فیلم ثبت نشده است.",
                style = CCloudTypography.BodyMedium,
                color = CCloudTheme.colors.textMuted,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp, end = 32.dp, top = 16.dp)
            )
        }

        // The shelf closes the page the way a Home shelf opens a next film, so the
        // remote walks out of this title into one of the same kind.
        SimilarTitlesRow(
            title = "فیلم‌های مشابه",
            items = similarMovies,
            cardOf = { it },
            onItemClick = onSimilarClick,
            modifier = Modifier.padding(top = 32.dp),
            contentPadding = 32.dp
        )

        Spacer(modifier = Modifier.height(48.dp))
    }
}
