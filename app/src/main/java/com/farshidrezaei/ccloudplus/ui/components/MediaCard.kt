package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.core.utils.TitleOverrides
import com.farshidrezaei.ccloudplus.core.utils.displayName
import com.farshidrezaei.ccloudplus.core.utils.originLabel
import com.farshidrezaei.ccloudplus.data.model.Movie

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MediaCard(
    movie: Movie,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    // A page that lists saved titles needs a way out of the list; when given,
    // the card grows a corner badge of its own.
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null
) {
    val localContext = LocalContext.current
    val isTv = remember(localContext) { DeviceUtils.isTv(localContext) }

    // A title the viewer renamed reads under that name everywhere, including on
    // the card's caption and the accessibility label that describes it. The name
    // is looked up in the info sheet, and a card recomposes on every focus
    // change, so it is kept until the title or the chosen language moves.
    val title = remember(movie, TitleOverrides.language) { movie.displayName() }

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isFocused) TvDimens.FocusScaleCard else 1.0f,
        animationSpec = tween(180),
        label = "card_scale"
    )

    // The name always reserves two lines, so the plate keeps one height in a
    // row; the genre sits on the artwork, so the frame ends under the name.
    val titleStyle = if (isTv) {
        CCloudTypography.TitleSmall.copy(fontSize = TvDimens.CardTitleSize)
    } else {
        CCloudTypography.TitleSmall
    }
    val titlePlateHeight = with(LocalDensity.current) {
        (titleStyle.lineHeight * 2).toDp()
    } + 10.dp

    Column(
        modifier = modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            // `combinedClickable` already publishes a focus target; adding
            // `focusable` on top of it would create a second node and swallow
            // the first D-pad press.
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        // The frame now runs from the artwork down past the title: the name is
        // part of the card, and its plate keeps it readable on any backdrop.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                // The growth sits inside the focusable node. A focused card that
                // scales the node itself also grows the bounds the lazy list is
                // asked to reveal, so the page nudged on every arrow press.
                .tvFocusScale(scale)
                .then(
                    if (isFocused) {
                        Modifier.shadow(16.dp, RoundedCornerShape(14.dp), spotColor = CCloudColors.AccentRedGlow)
                    } else Modifier
                )
                .clip(RoundedCornerShape(14.dp))
                .background(CCloudColors.GlassSurface)
                .border(
                    if (isFocused) 2.dp else 1.dp,
                    if (isFocused) CCloudColors.GlassBorderFocus else CCloudColors.GlassBorder,
                    RoundedCornerShape(14.dp)
                )
                .padding(TvDimens.CardInnerPadding)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.68f)
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    AsyncImage(
                        model = movie.image,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Rating Pill at top-left
                    Box(
                        modifier = Modifier
                            .padding(6.dp)
                            .align(Alignment.TopStart)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.75f))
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
                                text = TextUtils.format("%.1f", movie.imdb),
                                style = CCloudTypography.BadgeText,
                                color = Color.White
                            )
                        }
                    }

                    // Year Pill at top-right
                    if (movie.year > 0) {
                        Box(
                            modifier = Modifier
                                .padding(6.dp)
                                .align(Alignment.TopEnd)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.75f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${movie.year}",
                                // The tag matches the genre chip, so neither reads
                                // smaller than the other over the artwork.
                                style = if (isTv) {
                                    CCloudTypography.LabelSmall.copy(fontSize = TvDimens.CardMetaSize)
                                } else {
                                    CCloudTypography.LabelSmall
                                },
                                // The pill is a black scrim over the poster in both themes.
                                color = Color.White
                            )
                        }
                    }

                    // A remote has no long press, so the quick actions need their own
                    // focusable affordance on TV.
                    if (isTv && onLongClick != null) {
                        CardOverflowButton(
                            onClick = onLongClick,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                        )
                    }

                    if (onRemove != null) {
                        RemoveBadge(
                            contentDescription = "حذف $title",
                            onRemove = onRemove,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                        )
                    }

                    // The tags live on the artwork itself, so the frame can
                    // close right under the name. The producing country sits
                    // above the genre, so a country shelf reads at a glance.
                    val originLabel = movie.country.originLabel()
                    if (originLabel.isNotEmpty() || movie.genres.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(
                                    start = 6.dp,
                                    bottom = 6.dp,
                                    // Keep the chips clear of the corner
                                    // buttons (quick actions or the remove badge).
                                    end = if ((isTv && onLongClick != null) || onRemove != null) 40.dp else 6.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (originLabel.isNotEmpty()) {
                                CardTag(text = originLabel, isTv = isTv)
                            }

                            if (movie.genres.isNotEmpty()) {
                                // One genre keeps the tag clear of the quick-action
                                // button on a narrow poster.
                                CardTag(text = movie.genres.first().title, isTv = isTv)
                            }
                        }
                    }
                }

                // Title plate, inside the same frame as the artwork. Two lines
                // are always reserved, so every card in a row is the same height.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(titlePlateHeight)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CCloudColors.SurfaceElevated)
                        // The caption turns with the frame, so even a dark poster
                        // shows which card the remote is on.
                        .background(
                            if (isFocused) CCloudColors.AccentRed.copy(alpha = 0.16f) else Color.Transparent
                        )
                        .padding(horizontal = 6.dp),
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

        Spacer(modifier = Modifier.height(4.dp))
    }
}

// Poster caption on a black scrim: shared by the origin and genre tags.
@Composable
private fun CardTag(
    text: String,
    isTv: Boolean
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.75f))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            // The tag matches the year pill, so neither reads smaller than the
            // other over the artwork.
            style = if (isTv) {
                CCloudTypography.LabelSmall.copy(fontSize = TvDimens.CardMetaSize)
            } else {
                CCloudTypography.LabelSmall
            },
            // The pill is a black scrim over the poster in both themes.
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CardOverflowButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(
                if (isFocused) CCloudColors.GlassSurfaceElevated else Color.Black.copy(alpha = 0.65f)
            )
            .border(
                width = if (isFocused) TvDimens.FocusBorderWidth else 1.dp,
                color = if (isFocused) CCloudColors.GlassBorderFocus else CCloudColors.GlassBorder,
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = "گزینه‌های بیشتر",
            tint = if (isFocused) CCloudColors.AccentRed else Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}
