package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.farshidrezaei.ccloudplus.core.config.AppConstants
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.utils.DescriptionUtils
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.displayName
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.core.utils.TitleOverrides
import com.farshidrezaei.ccloudplus.data.model.Movie
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Long edge, in pixels, of the banner backdrop. It is only ever read scaled up
 * behind the poster card, so a thumbnail is all the detail it needs; at this size
 * the upscale itself reads as a soft blur instead of showing blocks.
 */
private const val BACKDROP_THUMBNAIL_PX = 128

@Composable
fun FeaturedHeroCarousel(
    featuredItems: List<Movie>,
    onPlayClick: (Movie) -> Unit,
    onDetailsClick: (Movie) -> Unit,
    modifier: Modifier = Modifier,
    initialFocusRequester: FocusRequester? = null
) {
    if (featuredItems.isEmpty()) return

    val localContext = LocalContext.current
    val isTv = remember(localContext) { DeviceUtils.isTv(localContext) }
    val items = remember(featuredItems) { featuredItems.take(6) }
    val pagerState = rememberPagerState(pageCount = { items.size })
    val scope = rememberCoroutineScope()

    // Half of the old height: the banner introduces the shelves, it no longer
    // owns the screen, so the rows under it stay above the fold.
    val heroHeight = 340.dp / 2

    // Auto-advance stops as soon as the user is on the banner, otherwise the
    // artwork changes under the focused button while the poster is being read.
    var actionsFocused by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState, actionsFocused, items.size) {
        if (actionsFocused || items.size <= 1) return@LaunchedEffect
        while (true) {
            delay(AppConstants.HERO_CAROUSEL_AUTO_SCROLL_SECONDS * 1000)
            val nextPage = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(nextPage, animationSpec = tween(600))
        }
    }

    // The two page arrows are the only way the banner moves on TV. They live in
    // the panel, outside the pager, so pressing one never disposes the focused
    // node and the remote stays where the user left it.
    val previousPage: (() -> Unit)? = if (items.size > 1) {
        {
            scope.launch {
                pagerState.animateScrollToPage(
                    (pagerState.currentPage - 1 + items.size) % items.size,
                    animationSpec = tween(400)
                )
            }
        }
    } else null
    val nextPage: (() -> Unit)? = if (items.size > 1) {
        {
            scope.launch {
                pagerState.animateScrollToPage(
                    (pagerState.currentPage + 1) % items.size,
                    animationSpec = tween(400)
                )
            }
        }
    } else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeight)
            .clip(RoundedCornerShape(20.dp))
    ) {
        if (isTv) {
            // TV keeps a split banner: the story panel takes one half, the
            // artwork the other. The row follows the (RTL) reading order, so
            // the panel is declared first and lands on the right. Only the
            // artwork pages inside the pager, so the panel and its arrows stay
            // mounted while the banner changes underneath them.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CCloudColors.SurfaceDark)
            ) {
                HeroInfoPanel(
                    movie = items[pagerState.currentPage],
                    playFocusRequester = initialFocusRequester,
                    onActionsFocusChange = { actionsFocused = it },
                    titleMaxLines = 1,
                    synopsisMaxLines = 0,
                    onPlayClick = onPlayClick,
                    onDetailsClick = onDetailsClick,
                    onPreviousPage = previousPage,
                    onNextPage = nextPage,
                    // The panel is a half-height block beside the artwork, so
                    // its content sits centred instead of sinking to the floor.
                    centerContent = true,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 28.dp, vertical = 6.dp)
                )

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    // No page is reachable by swiping or by the side keys of the
                    // remote: the panel arrows are the only page controls.
                    userScrollEnabled = false
                ) { page ->
                    HeroArtwork(
                        movie = items[page],
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                // Only the page on screen owns the requester: the pager composes
                // neighbour pages, and two nodes sharing one FocusRequester is
                // undefined. Pinning it to page 0 lost the remote whenever the
                // banner had already advanced before the first payload landed.
                HeroOverlayPage(
                    movie = items[page],
                    playFocusRequester =
                        if (page == pagerState.currentPage) initialFocusRequester else null,
                    onActionsFocusChange = { actionsFocused = it },
                    onPlayClick = onPlayClick,
                    onDetailsClick = onDetailsClick
                )
            }
        }

        // Dot indicators at top-right
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(items.size) { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 8.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) CCloudColors.AccentRed
                            else Color.White.copy(alpha = 0.45f)
                        )
                )
            }
        }
    }
}

/**
 * The poster of the featured title, shown as a card beside the story panel.
 *
 * The card keeps the artwork's own ratio and is only scaled down until it fits
 * the space it gets, so the whole poster stays visible instead of being cut by
 * the carousel. A soft copy of the same still sits behind it, so the half never
 * looks empty on a poster that is narrower than the banner.
 */
@Composable
private fun HeroArtwork(
    movie: Movie,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // The poster carries the whole artwork (title, credits), the still is only
    // a fallback when a title has no poster at all.
    val poster = movie.image.ifBlank { movie.cover }
    val painter = rememberAsyncImagePainter(model = poster)
    val intrinsic = painter.intrinsicSize

    // A thumbnail of the same artwork stands behind the card. A real blur is a
    // RenderEffect pass over the whole banner half on every frame, which is the
    // heaviest thing Home does on a TV box; decoding the poster at thumbnail
    // size and scaling it up gives the same soft wash, because the upscale is
    // already interpolated, and it carries a few hundred pixels instead of a
    // full-frame bitmap.
    val backdropModel = remember(poster) {
        ImageRequest.Builder(context)
            .data(poster)
            .size(BACKDROP_THUMBNAIL_PX)
            .build()
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // The backdrop runs edge to edge so no empty frame shows around the half;
        // only the poster keeps an inset. It is scaled past the edges so the soft
        // rim of the upscale never darkens the frame.
        AsyncImage(
            model = backdropModel,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.18f
                    scaleY = 1.18f
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CCloudColors.SurfaceDark.copy(alpha = 0.35f))
        )

        // The blur blends into the story panel so the two halves read as one
        // banner instead of two stacked blocks.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to CCloudColors.SurfaceDark
                    )
                )
        )

        // Reading a size that Coil has not resolved yet throws, so the aspect
        // falls back to a landscape still until the artwork arrives.
        val ratio = if (intrinsic.isSpecified && intrinsic.width > 0f && intrinsic.height > 0f) {
            intrinsic.width / intrinsic.height
        } else {
            16f / 9f
        }
        val outerWidth = maxWidth - 24.dp
        val outerHeight = maxHeight - 24.dp
        val cardWidth = minOf(outerWidth, outerHeight * ratio)
        val cardHeight = cardWidth / ratio

        Image(
            painter = painter,
            contentDescription = remember(movie, TitleOverrides.language) { movie.displayName() },
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .size(cardWidth, cardHeight)
                .clip(RoundedCornerShape(14.dp))
        )
    }
}

/**
 * Phone layout: the artwork stays full bleed and the story is laid over it.
 */
@Composable
private fun HeroOverlayPage(
    movie: Movie,
    playFocusRequester: FocusRequester?,
    onActionsFocusChange: (Boolean) -> Unit,
    onPlayClick: (Movie) -> Unit,
    onDetailsClick: (Movie) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val backdrop = if (movie.cover.isNotBlank()) movie.cover else movie.image
    // The page is recomposed while it slides, so the name is resolved once per
    // title instead of on every frame of the transition.
    val shownTitle = remember(movie, TitleOverrides.language) { movie.displayName() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CCloudColors.SurfaceDark)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onDetailsClick(movie) }
            )
    ) {
        // The still is scaled to fit the frame instead of being cropped, so no
        // part of the artwork is cut off; the blurred, dimmed copy behind it
        // fills the bands that fitting leaves on the sides.
        AsyncImage(
            model = backdrop,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(24.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CCloudColors.OnDarkSurface.copy(alpha = 0.55f))
        )

        AsyncImage(
            model = backdrop,
            contentDescription = shownTitle,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        // Vignette Gradients (Both Vertical and Horizontal for cinema look)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CCloudColors.HeroVignette)
        )

        HeroInfoPanel(
            movie = movie,
            playFocusRequester = playFocusRequester,
            onActionsFocusChange = onActionsFocusChange,
            titleMaxLines = 1,
            synopsisMaxLines = 1,
            onPlayClick = onPlayClick,
            onDetailsClick = onDetailsClick,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun HeroInfoPanel(
    movie: Movie,
    playFocusRequester: FocusRequester?,
    onActionsFocusChange: (Boolean) -> Unit,
    titleMaxLines: Int,
    synopsisMaxLines: Int,
    onPlayClick: (Movie) -> Unit,
    onDetailsClick: (Movie) -> Unit,
    modifier: Modifier = Modifier,
    centerContent: Boolean = false,
    onPreviousPage: (() -> Unit)? = null,
    onNextPage: (() -> Unit)? = null
) {
    // The panel is recomposed while the hero slides, so the name is resolved
    // once per title instead of on every frame of the transition.
    val shownTitle = remember(movie, TitleOverrides.language) { movie.displayName() }

    Column(
        modifier = modifier,
        verticalArrangement = if (centerContent) Arrangement.Center else Arrangement.Bottom
    ) {
        // Rating & Year Badges
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // IMDb Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xE6F59E0B))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = TextUtils.format("%.1f", movie.imdb),
                        style = CCloudTypography.BadgeText,
                        color = Color.Black
                    )
                }
            }

            // Year Badge
            Text(
                text = "${movie.year}",
                style = CCloudTypography.LabelSmall,
                color = CCloudColors.OnDarkSecondary
            )

            // Genres summary
            if (movie.genres.isNotEmpty()) {
                Text(
                    text = "•  " + movie.genres.take(2).joinToString(", ") { it.title },
                    style = CCloudTypography.LabelSmall,
                    color = CCloudColors.OnDarkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Title
        Text(
            text = shownTitle,
            style = CCloudTypography.HeroTitle,
            // The banner stays dark in both themes, so the title must not
            // follow the (possibly light) palette.
            color = CCloudColors.OnDarkPrimary,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Description / Synopsis. The API stores the metadata sheet inside
        // `description`, so the banner has to pick the story out of it;
        // otherwise it renders the original-title header.
        val synopsis = remember(movie.description) {
            DescriptionUtils.synopsis(movie.description)
        }
        if (synopsis.isNotBlank() && synopsisMaxLines > 0) {
            Text(
                text = synopsis,
                maxLines = synopsisMaxLines,
                style = CCloudTypography.BodyMedium,
                color = CCloudColors.OnDarkSecondary,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // The banner slides with these two arrows instead of the side keys of
        // the remote, so they sit right above the play button. While one of
        // them holds the focus the auto-advance pauses, so the artwork never
        // changes under the remote.
        if (onPreviousPage != null && onNextPage != null) {
            Row(
                modifier = Modifier.onFocusChanged { onActionsFocusChange(it.hasFocus) },
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroArrowButton(
                    icon = Icons.Filled.KeyboardArrowRight,
                    contentDescription = "بنر قبلی",
                    onClick = onPreviousPage
                )
                HeroArrowButton(
                    icon = Icons.Filled.KeyboardArrowLeft,
                    contentDescription = "بنر بعدی",
                    onClick = onNextPage
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }

        // Action buttons
        Row(
            modifier = Modifier.onFocusChanged { onActionsFocusChange(it.hasFocus) },
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlassButton(
                text = "تماشا",
                isPrimary = true,
                focusRequester = playFocusRequester,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = { onPlayClick(movie) }
            )

            GlassButton(
                text = "اطلاعات بیشتر",
                isPrimary = false,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = CCloudColors.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                onClick = { onDetailsClick(movie) }
            )
        }
    }
}

/** Small page arrow of the banner, sized to sit above the action row. */
@Composable
private fun HeroArrowButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(
                if (focused) CCloudColors.GlassSurfaceHover else CCloudColors.GlassSurface
            )
            .border(
                if (focused) 2.dp else 1.dp,
                if (focused) CCloudColors.GlassBorderFocus else CCloudColors.GlassBorder,
                CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = CCloudColors.TextPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}
