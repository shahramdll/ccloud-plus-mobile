package com.farshidrezaei.ccloudplus.ui.screens

import android.content.Intent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.theme.tvGridCells
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.core.utils.TitleOverrides
import com.farshidrezaei.ccloudplus.core.utils.displayCardLines
import com.farshidrezaei.ccloudplus.core.utils.displayName
import com.farshidrezaei.ccloudplus.data.model.ContinueWatchingItem
import com.farshidrezaei.ccloudplus.player.VideoPlayerActivity
import com.farshidrezaei.ccloudplus.ui.components.RemoveBadge
import com.farshidrezaei.ccloudplus.ui.components.RequestInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.TvButton
import com.farshidrezaei.ccloudplus.ui.components.TvIconButton
import com.farshidrezaei.ccloudplus.ui.components.TvTextButton
import com.farshidrezaei.ccloudplus.ui.components.tvFocusScale
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import com.farshidrezaei.ccloudplus.ui.navigation.navigateToTab

/**
 * Everything the viewer has started, newest first.
 *
 * Home only teases five titles, so this page is where the whole history lives;
 * every card resumes its own title from the position stored on the device.
 */
@Composable
fun WatchedScreen(navController: NavController) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }

    var items by remember { mutableStateOf(StorageUtils.getContinueWatchingList(context)) }
    LaunchedEffect(Unit) {
        items = StorageUtils.getContinueWatchingList(context)
    }

    // Watching changes the positions and can even finish a title, so the page
    // reloads every time the player closes and leaves its activity behind.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                items = StorageUtils.getContinueWatchingList(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // The remote needs a starting point; the header alone cannot take it.
    val firstItemRequester = remember { FocusRequester() }
    RequestInitialTvFocus(firstItemRequester, enabled = isTv && items.isNotEmpty())

    // Coming back from the player should land on the card that was pressed. The
    // requester is given to one card once: reading the live index instead
    // recomposed every visible card on every arrow press, which made the page
    // shuffle up and down.
    var focusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val restoreIndex = remember { focusedIndex }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CCloudTheme.colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isTv) TvDimens.Overscan else 16.dp,
                    end = if (isTv) TvDimens.Overscan else 16.dp,
                    // The header sits a little lower than the other screens so
                    // it clears the status bar on a phone and the overscan band
                    // of a television.
                    top = if (isTv) TvDimens.Overscan else 28.dp,
                    bottom = if (isTv) TvDimens.ListBottomPadding else 96.dp
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TvIconButton(
                    onClick = { navController.popBackStack() },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(CCloudColors.GlassSurface)
                ) { focused ->
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = if (focused) CCloudColors.AccentRed else CCloudColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = "مشاهده‌شده‌ها",
                        style = CCloudTypography.TitleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CCloudColors.TextPrimary
                    )
                    Text(
                        text = "${items.size} مورد، از آخرین پخش",
                        style = CCloudTypography.LabelSmall,
                        color = CCloudColors.TextMuted
                    )
                }

                // Bulk cleanup sits at the far end of the header, one D-pad step
                // away from the back button, so the remote never lands on it by
                // accident while leaving the page.
                Spacer(modifier = Modifier.weight(1f))

                if (items.isNotEmpty()) {
                    var showClearConfirm by remember { mutableStateOf(false) }

                    TvIconButton(
                        onClick = { showClearConfirm = true },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CCloudColors.GlassSurface)
                    ) { focused ->
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "حذف همه مشاهده‌شده‌ها",
                            tint = if (focused) CCloudColors.AccentRed else CCloudColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (showClearConfirm) {
                        // An unfocused panel swallows the first OK press, like
                        // every other dialog of the app that the remote opens.
                        val confirmFocus = remember { FocusRequester() }
                        RequestInitialTvFocus(confirmFocus)

                        AlertDialog(
                            onDismissRequest = { showClearConfirm = false },
                            containerColor = CCloudColors.OnDarkSurface,
                            title = {
                                Text(
                                    text = "حذف همه مشاهده‌شده‌ها",
                                    style = CCloudTypography.TitleSmall,
                                    color = CCloudColors.OnDarkPrimary
                                )
                            },
                            text = {
                                Text(
                                    // The resume positions live in the same
                                    // file, so the warning names them too.
                                    text = "آیا مطمئن هستید؟ با این کار تاریخچه تماشا و محل توقف همه فیلم‌ها و قسمت‌ها پاک می‌شود.",
                                    style = CCloudTypography.BodyMedium,
                                    color = CCloudColors.OnDarkSecondary
                                )
                            },
                            confirmButton = {
                                TvButton(
                                    onClick = {
                                        StorageUtils.clearContinueWatching(context)
                                        items = emptyList()
                                        focusedIndex = 0
                                        showClearConfirm = false
                                    },
                                    modifier = Modifier.focusRequester(confirmFocus),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CCloudColors.AccentRed
                                    )
                                ) {
                                    Text("بله، پاک کن", color = Color.White)
                                }
                            },
                            dismissButton = {
                                TvTextButton(onClick = { showClearConfirm = false }) {
                                    Text("انصراف", color = CCloudColors.OnDarkSecondary)
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = CCloudColors.TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "هنوز چیزی تماشا نکرده‌اید",
                            style = CCloudTypography.BodyMedium,
                            color = CCloudColors.TextSecondary
                        )
                        Text(
                            text = "هر فیلم یا قسمتی که باز کنید، از همین‌جا ادامه پیدا می‌کند.",
                            style = CCloudTypography.LabelSmall,
                            color = CCloudColors.TextMuted
                        )
                        TvButton(
                            onClick = { navController.navigateToTab(AppScreens.Home.route) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CCloudColors.AccentRed
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("مرور فیلم‌ها", color = Color.White)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    // The grid itself carries no gutter; the column around it insets
                    // every row by the overscan, so that is the chrome to subtract.
                    columns = if (isTv) tvGridCells(TvDimens.Overscan)
                    else GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(
                        if (isTv) TvDimens.GridSpacing else 10.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (isTv) TvDimens.GridSpacing else 12.dp
                    )
                ) {
                    itemsIndexed(
                        items = items,
                        key = { _, item -> "${item.type}_${item.id}" }
                    ) { index, item ->
                        WatchedCard(
                            item = item,
                            isTv = isTv,
                            onClick = { startWatching(context, item) },
                            onRemove = {
                                StorageUtils.removeContinueWatching(context, item.id, item.type)
                                items = StorageUtils.getContinueWatchingList(context)
                                // The card that was focused may be the one that
                                // just left, so the remote keeps a valid target.
                                focusedIndex =
                                    focusedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
                            },
                            focusRequester = if (index == restoreIndex) firstItemRequester else null,
                            modifier = if (isTv) {
                                Modifier.onFocusChanged {
                                    if (it.isFocused) focusedIndex = index
                                }
                            } else {
                                Modifier
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Opens the film or the episode at the position stored for it. */
private fun startWatching(
    context: android.content.Context,
    item: ContinueWatchingItem
) {
    val intent = Intent(context, VideoPlayerActivity::class.java).apply {
        putExtra("video_url", item.videoUrl)
        putExtra("video_title", item.title)
        putExtra("media_id", item.id)
        putExtra("media_type", item.type)
        putExtra("media_poster", item.poster)
        putExtra("seek_to", item.positionMs)
        // Resuming keeps the episode's place in the series, so the card still
        // reads as season and episode after the next save.
        putExtra(VideoPlayerActivity.EXTRA_SEASON_NUMBER, item.seasonNumber)
        putExtra(VideoPlayerActivity.EXTRA_EPISODE_NUMBER, item.episodeNumber)
    }
    context.startActivity(intent)
}

@Composable
private fun WatchedCard(
    item: ContinueWatchingItem,
    isTv: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isFocused) TvDimens.FocusScaleCard else 1.0f,
        animationSpec = tween(180),
        label = "watched_scale"
    )

    val titleStyle = if (isTv) {
        CCloudTypography.TitleSmall.copy(fontSize = TvDimens.CardTitleSize)
    } else {
        CCloudTypography.TitleSmall
    }
    val titlePlateHeight = with(LocalDensity.current) {
        (titleStyle.lineHeight * 2).toDp()
    } + 10.dp

    // A series keeps the show on the first line and the episode on the second,
    // so a history full of episodes still reads as a list of shows. The split
    // lives on the model, so home and this page never drift apart.
    val cardLines = remember(item.title, item.type, TitleOverrides.language) {
        item.displayCardLines()
    }
    val shownName = remember(item.title, item.type, TitleOverrides.language) {
        item.displayName()
    }
    val episodeStyle = if (isTv) {
        CCloudTypography.LabelSmall.copy(fontSize = TvDimens.CardMetaSize)
    } else {
        CCloudTypography.LabelSmall
    }

    Column(modifier = modifier) {
        // The card holds focus on its own node, so on a television the delete
        // control placed below it becomes a stop of its own instead of a second
        // child the remote can never reach.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                // Inside the focusable node, so the grown card does not also grow
                // the bounds the list is asked to reveal.
                .tvFocusScale(scale)
                .then(
                    if (isFocused) {
                        Modifier.shadow(16.dp, RoundedCornerShape(14.dp), spotColor = CCloudColors.AccentRedGlow)
                    } else Modifier
                )
                .clip(RoundedCornerShape(14.dp))
                .background(CCloudColors.GlassSurface)
                .border(
                    width = if (isFocused) 2.dp else 1.dp,
                    color = if (isFocused) CCloudColors.GlassBorderFocus else CCloudColors.GlassBorder,
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(TvDimens.CardInnerPadding)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The saved artwork is a portrait poster, so the card keeps
                        // the ratio of every other card in the app instead of
                        // cutting it into a landscape strip.
                        .aspectRatio(TvDimens.HomeRowPosterRatio)
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    AsyncImage(
                        model = item.poster,
                        contentDescription = shownName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x44000000))
                    )

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CCloudColors.AccentRed)
                            .align(Alignment.Center),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "ادامه پخش",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(Color(0x66000000))
                            .align(Alignment.BottomCenter)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(item.progressFloat)
                                .background(CCloudColors.AccentRed)
                        )
                    }

                    // A press resumes the title, so the corner button is the
                    // only way to take it out of the history - on a touchscreen.
                    // A remote gets its own stop below the card instead.
                    if (!isTv) {
                        RemoveBadge(
                            contentDescription = "حذف $shownName از مشاهده‌شده‌ها",
                            onRemove = onRemove,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .height(titlePlateHeight)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CCloudColors.SurfaceElevated)
                        .background(
                            if (isFocused) CCloudColors.AccentRed.copy(alpha = 0.16f) else Color.Transparent
                        )
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (cardLines != null) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = cardLines.first,
                                style = titleStyle,
                                color = CCloudColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextUtils.alignFor(cardLines.first),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = cardLines.second,
                                style = episodeStyle,
                                color = CCloudColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextUtils.alignFor(cardLines.second),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Text(
                            text = shownName,
                            style = titleStyle,
                            color = CCloudColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextUtils.alignFor(shownName)
                        )
                    }
                }

                Text(
                    // Persian first, otherwise the paragraph turns Latin and the
                    // caption drifts to the wrong edge of the card.
                    text = if (item.finished) {
                        "تا پایان دیده شده"
                    } else {
                        "باقی‌مانده: ${formatRemaining(item.durationMs - item.positionMs)}"
                    },
                    style = CCloudTypography.LabelSmall,
                    color = if (item.finished) CCloudColors.SuccessGreen else CCloudColors.TextMuted,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                )
            }
        }

        // On a television the delete control belongs under the card: the badge in
        // the corner sits inside the card's own press area, so the remote stops on
        // the card and never on it. Here it is a stop of its own, one press down.
        if (isTv) {
            WatchedDeleteButton(
                shownName = shownName,
                onRemove = onRemove,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

/**
 * Delete control of a history card on a television.
 *
 * Wide enough to land on from a sofa and labelled, so the viewer knows before the
 * press that this takes the title out of his history rather than playing it.
 */
@Composable
private fun WatchedDeleteButton(
    shownName: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    TvTextButton(
        onClick = onRemove,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.textButtonColors(
            containerColor = CCloudColors.GlassSurface,
            contentColor = CCloudColors.TextSecondary
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "حذف $shownName از مشاهده‌شده‌ها",
            tint = CCloudColors.TextSecondary,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "حذف",
            style = CCloudTypography.LabelSmall.copy(fontWeight = FontWeight.Bold),
            color = CCloudColors.TextSecondary
        )
    }
}

/** h:mm:ss for long titles, m:ss for short ones; empty when unknown. */
private fun formatRemaining(remainingMs: Long): String {
    if (remainingMs <= 0L) return "--:--"
    val totalSeconds = remainingMs / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        TextUtils.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        TextUtils.format("%d:%02d", minutes, seconds)
    }
}