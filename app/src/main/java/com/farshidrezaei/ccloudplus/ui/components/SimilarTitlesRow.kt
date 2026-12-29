package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.repository.SimilarTitlesRepository

/**
 * Films that share [movie]'s genre, fetched once for the title it is opened on.
 *
 * The list stays empty while the request is on its way, when the title carries no
 * genre to share, and when the catalogue cannot answer, so the page keeps its shape
 * instead of showing a shelf that never fills.
 */
@Composable
fun rememberSimilarMovies(movie: Movie?): List<Movie> {
    val repository = remember { SimilarTitlesRepository() }
    var similar by remember(movie?.id) { mutableStateOf(emptyList<Movie>()) }

    LaunchedEffect(movie?.id) {
        val title = movie ?: return@LaunchedEffect
        similar = repository.getSimilarMovies(title)
    }

    return similar
}

/** [Series] counterpart of [rememberSimilarMovies]. */
@Composable
fun rememberSimilarSeries(series: Series?): List<Series> {
    val repository = remember { SimilarTitlesRepository() }
    var similar by remember(series?.id) { mutableStateOf(emptyList<Series>()) }

    LaunchedEffect(series?.id) {
        val title = series ?: return@LaunchedEffect
        similar = repository.getSimilarSeries(title)
    }

    return similar
}

/**
 * The shelf that closes a detail page: the titles that read like this one.
 *
 * It is deliberately the catalogue's own card, so a related poster is picked up the
 * same way a shelf on Home is - same frame, same grown border under the remote - and
 * the row disappears entirely when there is nothing to recommend.
 *
 * [cardOf] is how a page of series borrows the shelf: [Series] carries no sources, so
 * [Movie] is the shape the card reads, and the page's own type is what the click hands
 * back.
 */
@Composable
fun <T> SimilarTitlesRow(
    title: String,
    items: List<T>,
    cardOf: (T) -> Movie,
    modifier: Modifier = Modifier,
    contentPadding: Dp = 16.dp,
    onItemClick: (T) -> Unit
) {
    if (items.isEmpty()) return

    val context = LocalContext.current
    val isTv = remember(context) { DeviceUtils.isTv(context) }

    // A TV sits across the room, so its shelf takes the home-sized card; a phone
    // keeps the thumbnail the detail page is built out of.
    val cardWidth = if (isTv) TvDimens.HomeRowCardWidth else 120.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
            color = CCloudTheme.colors.textPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = contentPadding)
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = contentPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(items) { item ->
                MediaCard(
                    movie = cardOf(item),
                    onClick = { onItemClick(item) },
                    modifier = Modifier.width(cardWidth)
                )
            }
        }
    }
}
