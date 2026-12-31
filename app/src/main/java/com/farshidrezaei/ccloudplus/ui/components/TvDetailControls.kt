package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.data.model.Episode

/**
 * One action of the TV detail page.
 *
 * A blank [label] makes it an icon-only button, which is what a toggle like the
 * favourite wants: the heart already says what it does, and the row keeps its
 * width for the actions that carry text.
 */
data class TvDetailAction(
    val label: String = "",
    val icon: ImageVector,
    val isPrimary: Boolean = false,
    val onClick: () -> Unit
)

/**
 * The actions of a detail page on Android TV.
 *
 * A ten-foot screen has the width for every action at once, so they sit on a
 * single line instead of a stacked primary button over a row of pills that the
 * remote has to walk down one by one.
 */
@Composable
fun TvDetailActions(
    actions: List<TvDetailAction>,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onPrimaryFocusChanged: ((Boolean) -> Unit)? = null
) {
    // The row can open with a secondary action (the favourite), but the remote
    // still lands on the primary one: that is the button the page is there for.
    val focusIndex = actions.indexOfFirst { it.isPrimary }.takeIf { it >= 0 } ?: 0

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEachIndexed { index, action ->
            GlassButton(
                text = action.label,
                onClick = action.onClick,
                isPrimary = action.isPrimary,
                focusRequester = if (index == focusIndex) focusRequester else null,
                leadingIcon = {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = if (action.isPrimary) Color.White else CCloudColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                modifier = Modifier
                    .height(50.dp)
                    .widthIn(
                        min = when {
                            action.isPrimary -> 220.dp
                            action.label.isBlank() -> 56.dp
                            else -> 168.dp
                        }
                    )
                    .then(
                        if (index == focusIndex && onPrimaryFocusChanged != null) {
                            Modifier.onFocusChanged { onPrimaryFocusChanged(it.isFocused) }
                        } else Modifier
                    )
            )
        }
    }
}

/**
 * The section switcher of a TV detail page.
 *
 * `clickable` alone navigates on a remote but leaves the focused chip looking
 * like every other chip, so each tab carries the same focus ring the cards and
 * the buttons use.
 */
@Composable
fun TvDetailTabStrip(
    titles: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        titles.forEachIndexed { index, title ->
            val selected = index == selectedIndex
            GlassBox(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                backgroundColor = if (selected) CCloudColors.AccentRed else CCloudTheme.colors.surfaceCard,
                borderColor = if (selected) CCloudColors.AccentRed else CCloudTheme.colors.glassBorder,
                enableDpadFocus = true,
                onClick = { onSelect(index) }
            ) {
                Text(
                    text = title,
                    style = CCloudTypography.ButtonText.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) Color.White else CCloudTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

/**
 * A section pill that takes only the width of its label.
 *
 * The switcher above stretches its tabs across the screen, but the quality row
 * shares a line with the qualities themselves, so the pills there size to the
 * text and let the rest of the row fill up.
 */
@Composable
fun TvInlinePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassBox(
        modifier = modifier
            .height(46.dp)
            .widthIn(min = 132.dp),
        shape = RoundedCornerShape(12.dp),
        backgroundColor = if (selected) CCloudColors.AccentRed else CCloudTheme.colors.surfaceCard,
        borderColor = if (selected) CCloudColors.AccentRed else CCloudTheme.colors.glassBorder,
        enableDpadFocus = true,
        onClick = onClick
    ) {
        Text(
            text = text,
            style = CCloudTypography.ButtonText.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) Color.White else CCloudTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 18.dp)
        )
    }
}

/**
 * One playable quality, compact enough to sit on the same line as its pill.
 *
 * The card it replaces was a full-width row per quality, which pushed the
 * qualities off the first screen; the remote now only has to cross one or two
 * lines to reach them.
 */
@Composable
fun TvQualityChip(
    label: String,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
    // The row that appears after an episode is picked wants its first chip to
    // hold the focus, so the caller has to be able to name it.
    focusRequester: FocusRequester? = null
) {
    GlassBox(
        modifier = modifier
            .height(46.dp)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
        shape = RoundedCornerShape(12.dp),
        backgroundColor = CCloudTheme.colors.surfaceCard,
        borderColor = CCloudTheme.colors.glassBorder,
        enableDpadFocus = true,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 12.dp, end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(CCloudColors.AccentRed),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }

            Text(
                text = label,
                style = CCloudTypography.ButtonText.copy(fontWeight = FontWeight.SemiBold),
                color = CCloudTheme.colors.textPrimary,
                maxLines = 1
            )

            // The download keeps a target of its own inside the chip.
            ChipIconButton(
                icon = Icons.Default.Download,
                contentDescription = "دانلود $label",
                onClick = onDownload
            )
        }
    }
}

@Composable
private fun ChipIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .size(30.dp)
            .tvFocusScale(if (isFocused) 1.12f else 1f)
            .clip(CircleShape)
            .background(if (isFocused) CCloudColors.AccentRed else CCloudTheme.colors.surfaceElevated)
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
            tint = if (isFocused) Color.White else CCloudTheme.colors.textSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

// Eight stills per row put a whole season on one screen at ten feet.
private const val TV_EPISODES_PER_ROW = 8

/**
 * The episodes of a season as a grid of stills.
 *
 * The list it replaces stacked one full-width row per episode, so the remote
 * had to walk down the page to reach the fifth episode. The caption now sits
 * under the still instead of beside it, which leaves the picture as the only
 * thing the focus ring lands on.
 *
 * [watchedIds] are the episodes of the series already opened once; the cells
 * carry a tick for them, so a viewer can see where he stands without replaying.
 */
@Composable
fun TvEpisodeGrid(
    episodes: List<Episode>,
    onPlay: (Episode) -> Unit,
    modifier: Modifier = Modifier,
    watchedIds: Set<Int> = emptySet()
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        episodes.chunked(TV_EPISODES_PER_ROW).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { episode ->
                    TvEpisodeCell(
                        episode = episode,
                        onClick = { onPlay(episode) },
                        isWatched = episode.id in watchedIds,
                        modifier = Modifier.weight(1f)
                    )
                }

                // A short last row keeps the same cell width as the ones above.
                repeat(TV_EPISODES_PER_ROW - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TvEpisodeCell(
    episode: Episode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isWatched: Boolean = false
) {
    Column(modifier = modifier) {
        GlassBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
            shape = RoundedCornerShape(10.dp),
            backgroundColor = CCloudColors.SurfaceDark,
            borderColor = CCloudTheme.colors.glassBorder,
            enableDpadFocus = true,
            onClick = onClick
        ) {
            if (episode.image.isNotBlank()) {
                AsyncImage(
                    model = episode.image,
                    contentDescription = episode.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // A still-less episode still needs something to focus.
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = CCloudTheme.colors.textMuted,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // The mark rides on the still itself, big enough to answer "have I seen
            // this one" from the sofa. The end side keeps the play glyph of a
            // still-less episode readable underneath it.
            EpisodeWatchedTick(
                visible = isWatched,
                size = 34.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
            )
        }

        Text(
            text = episode.title,
            style = CCloudTypography.LabelSmall,
            color = CCloudTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // Persian numbers read from the right, a Latin caption from the left.
            textAlign = TextUtils.alignFor(episode.title),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
    }
}
