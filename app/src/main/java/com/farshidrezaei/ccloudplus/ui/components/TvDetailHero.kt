package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.farshidrezaei.ccloudplus.R
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.data.model.Genre

/**
 * The detail hero on Android TV.
 *
 * The artwork owns the top of the banner and dissolves into the page colour
 * right above the text, so the identity of the title (poster, name, scores,
 * genres, cast) and the story opposite it stand on the page itself: no panel,
 * no card and no tinted slab behind them. Both halves share the bottom line of
 * the banner, where the photograph has already handed over to the page.
 */

// The banner takes this much of a ten-foot screen before the text starts.
private const val TV_HERO_HEIGHT_RATIO = 0.64f

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvDetailHero(
    title: String,
    posterUrl: String,
    backdropUrl: String,
    imdb: Double,
    year: Int,
    duration: String?,
    genres: List<Genre>,
    cast: String,
    director: String,
    country: String,
    synopsis: String,
    aboutTitle: String,
    onBackClick: () -> Unit,
    onGenreClick: (Genre) -> Unit,
    onPersonClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pageColor = CCloudTheme.colors.background

    // The banner keeps the bottom third of a ten-foot screen for the text, so
    // the name and the story sit low on the page instead of floating above it.
    val heroHeight = (LocalConfiguration.current.screenHeightDp * TV_HERO_HEIGHT_RATIO)
        .dp
        .coerceIn(420.dp, 660.dp)

    // The scrim only has to carry the top bar. Pinning it to a fixed height
    // instead of a fraction keeps the photograph untouched when a long story
    // makes the banner taller.
    val scrimHeight = with(LocalDensity.current) { 180.dp.toPx() }

    // The banner takes over the specs the page used to hide behind a tab. What
    // it already shows on screen (year, score, running time, genres) is left
    // out, and the director is a chip below rather than a line of text.
    val specs = country.takeIf { it.isNotBlank() }?.let { "محصول: $it" }.orEmpty()

    // The info sheet lists the cast as a single string; every name is its own
    // pick here, so an actor opens a search without the viewer typing anything.
    val castNames = remember(cast) {
        cast.split(',', '،').map { it.trim() }.filter { it.isNotBlank() }
    }

    Box(modifier = modifier.fillMaxWidth().heightIn(min = heroHeight)) {
        // The backdrop fills whatever the content needs instead of pinning the
        // hero to a fixed height, so a long story is never cut off mid-sentence.
        AsyncImage(
            model = backdropUrl,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xCC000000),
                        0.5f to Color(0x40000000),
                        1.0f to Color.Transparent,
                        startY = 0f,
                        endY = scrimHeight
                    )
                )
        )

        // Back and the brand stay on the top bar of the hero; the favourite
        // moved down to the action row, where the remote can reach it.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HeroIconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "بازگشت",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    style = CCloudTypography.TitleSmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White
                )
            }
        }

        // The bottom block keeps the photograph behind the text: a short, light
        // veil instead of an opaque band, so the artwork still reads through
        // while the name and the story keep their contrast.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            // The last stretch of the photograph, dissolving into the veil.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            1.0f to pageColor.copy(alpha = 0.66f)
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.0f to pageColor.copy(alpha = 0.66f),
                            0.7f to pageColor.copy(alpha = 0.74f),
                            1.0f to pageColor
                        )
                    )
                    .padding(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 24.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                // Identity block: declared first, so it lands on the right half.
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    AsyncImage(
                        model = posterUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(112.dp)
                            .height(168.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(12.dp))
                    )

                    Column(
                        modifier = Modifier.heightIn(min = 168.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = title,
                                style = CCloudTypography.TitleLarge.copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = CCloudTheme.colors.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (imdb > 0.0) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xE6F59E0B))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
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
                                            text = TextUtils.format("%.1f", imdb),
                                            style = CCloudTypography.BadgeText,
                                            color = Color.Black
                                        )
                                    }
                                }

                                if (year > 0) {
                                    Text(
                                        text = "$year",
                                        style = CCloudTypography.LabelSmall,
                                        color = CCloudTheme.colors.textSecondary
                                    )
                                }

                                if (!duration.isNullOrBlank()) {
                                    Text(
                                        text = "•  $duration",
                                        style = CCloudTypography.LabelSmall,
                                        color = CCloudTheme.colors.textSecondary
                                    )
                                }
                            }

                            // Every tag is a way out of the page: a genre opens the
                            // catalogue filtered by it, a name opens that name's search.
                            if (genres.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    genres.forEach { genre ->
                                        HeroTagChip(text = genre.title) { onGenreClick(genre) }
                                    }
                                }
                            }

                            if (director.isNotBlank()) {
                                HeroTagChip(text = "کارگردان: $director") {
                                    onPersonClick(director)
                                }
                            }

                            if (castNames.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    castNames.forEach { name ->
                                        HeroTagChip(text = name) { onPersonClick(name) }
                                    }
                                }
                            }
                        }

                        // The rest of the info sheet ends the block, right under
                        // the artwork's lower corner, so the page needs no tab
                        // for it.
                        if (specs.isNotBlank()) {
                            Text(
                                text = specs,
                                style = CCloudTypography.LabelSmall,
                                color = CCloudTheme.colors.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Story block on the left half, opposite the name.
                if (synopsis.isNotBlank()) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = aboutTitle,
                            style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CCloudTheme.colors.textPrimary
                        )
                        // A long story stays six lines deep and hands the rest to
                        // an "ادامه ..." pill, so the banner keeps its shape and the
                        // actions under it stay on the first screen.
                        ExpandableSynopsis(
                            text = synopsis,
                            style = CCloudTypography.BodyMedium,
                            // The photograph sits behind the words, so the story
                            // takes the strongest ink the theme has.
                            color = CCloudTheme.colors.textPrimary.copy(alpha = 0.9f),
                            lineHeight = 20.sp,
                            pillToggle = true
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * A pickable tag of the banner: a genre, a cast name, the director.
 *
 * The tag used to be decoration, so it kept the plain glass chip. Now each one
 * is a way out of the page and has to answer the remote, which is what the glass
 * box gives it: a focus ring, a scale and an activation.
 */
@Composable
private fun HeroTagChip(
    text: String,
    onClick: () -> Unit
) {
    GlassBox(
        shape = RoundedCornerShape(8.dp),
        backgroundColor = CCloudTheme.colors.surfaceCard,
        borderColor = CCloudTheme.colors.glassBorder,
        borderWidth = 0.8.dp,
        enableDpadFocus = true,
        onClick = onClick
    ) {
        Text(
            text = text,
            style = CCloudTypography.LabelSmall.copy(fontSize = 12.sp),
            color = CCloudTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun HeroIconButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.12f else 1.0f,
        animationSpec = tween(160),
        label = "hero_button_scale"
    )

    IconButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .tvFocusScale(scale)
            .size(42.dp)
            .clip(CircleShape)
            // The button sits on artwork, so focus darkens the disc and throws
            // a white ring instead of a red one that the photo would swallow.
            .background(if (isFocused) Color(0xCC000000) else Color(0x66000000))
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) Color.White else CCloudColors.AccentRed.copy(alpha = 0.85f),
                shape = CircleShape
            )
            .then(
                if (isFocused) {
                    Modifier.shadow(14.dp, CircleShape, spotColor = CCloudColors.AccentRedGlow)
                } else Modifier
            )
    ) {
        content()
    }
}
