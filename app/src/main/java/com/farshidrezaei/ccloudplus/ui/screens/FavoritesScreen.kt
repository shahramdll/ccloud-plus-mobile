package com.farshidrezaei.ccloudplus.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.theme.tvGridCells
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.data.model.toMovie
import com.farshidrezaei.ccloudplus.ui.components.MediaCard
import com.farshidrezaei.ccloudplus.ui.components.RequestInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.TvButton
import com.farshidrezaei.ccloudplus.ui.components.TvIconButton
import com.farshidrezaei.ccloudplus.ui.components.TvTextButton
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens

private enum class FavoriteTab(val title: String) {
    ALL("همه"),
    MOVIES("فیلم‌ها"),
    SERIES("سریال‌ها")
}

@Composable
fun FavoritesScreen(navController: NavController) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }

    var favorites by remember { mutableStateOf(StorageUtils.loadAllFavorites(context)) }
    var selectedTab by remember { mutableStateOf(FavoriteTab.ALL) }

    LaunchedEffect(Unit) {
        favorites = StorageUtils.loadAllFavorites(context)
    }

    val filteredFavorites = remember(favorites, selectedTab) {
        when (selectedTab) {
            FavoriteTab.ALL -> favorites
            FavoriteTab.MOVIES -> favorites.filter { it.type == "movie" }
            FavoriteTab.SERIES -> favorites.filter { it.type == "series" }
        }
    }

    val moviesCount = remember(favorites) { favorites.count { it.type == "movie" } }
    val seriesCount = remember(favorites) { favorites.count { it.type == "series" } }

    // Focus memory for the list, so returning from a detail page keeps the row.
    // The requester is given to one card once: reading the live index instead
    // recomposed every visible card on every arrow press, which made the page
    // shuffle up and down.
    var focusedIndex by rememberSaveable { mutableIntStateOf(0) }
    val restoreIndex = remember { focusedIndex }
    val firstItemRequester = remember { FocusRequester() }
    RequestInitialTvFocus(firstItemRequester, enabled = isTv && filteredFavorites.isNotEmpty())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CCloudTheme.colors.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (isTv) TvDimens.Overscan else 0.dp,
                    end = if (isTv) TvDimens.Overscan else 0.dp,
                    top = 12.dp,
                    bottom = if (isTv) TvDimens.ListBottomPadding else 96.dp
                )
        ) {
            // 1. Header (نشان‌شده‌ها)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "نشان‌شده‌ها",
                    style = CCloudTypography.TitleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.TextPrimary
                )

                // Delete All Button if not empty
                if (favorites.isNotEmpty()) {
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
                            contentDescription = "پاک کردن همه",
                            tint = if (focused) CCloudColors.AccentRed else CCloudColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (showClearConfirm) {
                        AlertDialog(
                            onDismissRequest = { showClearConfirm = false },
                            containerColor = CCloudColors.OnDarkSurface,
                            title = {
                                Text(
                                    text = "حذف همه نشان‌شده‌ها",
                                    style = CCloudTypography.TitleSmall,
                                    color = CCloudColors.OnDarkPrimary
                                )
                            },
                            text = {
                                Text(
                                    text = "آیا مطمئن هستید که می‌خواهید تمام فیلم‌ها و سریال‌های نشان‌شده را پاک کنید؟",
                                    style = CCloudTypography.BodyMedium,
                                    color = CCloudColors.OnDarkSecondary
                                )
                            },
                            confirmButton = {
                                TvButton(
                                    onClick = {
                                        StorageUtils.clearAllFavorites(context)
                                        favorites = emptyList()
                                        showClearConfirm = false
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CCloudColors.AccentRed)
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

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Filter Tabs (همه / فیلم‌ها / سریال‌ها) with counts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FavoriteTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val count = when (tab) {
                        FavoriteTab.ALL -> favorites.size
                        FavoriteTab.MOVIES -> moviesCount
                        FavoriteTab.SERIES -> seriesCount
                    }

                    val tabTitle = "${tab.title} ($count)"
                    val tabInteraction = remember { MutableInteractionSource() }
                    val tabFocused by tabInteraction.collectIsFocusedAsState()

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                when {
                                    tabFocused -> CCloudColors.GlassSurfaceHover
                                    isSelected -> CCloudColors.AccentRed
                                    else -> CCloudColors.GlassSurface
                                }
                            )
                            .border(
                                width = if (tabFocused) TvDimens.FocusBorderWidth else 1.dp,
                                color = when {
                                    tabFocused -> CCloudColors.GlassBorderFocus
                                    isSelected -> CCloudColors.AccentRed
                                    else -> CCloudColors.GlassBorder
                                },
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = null
                            ) { selectedTab = tab }
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabTitle,
                            style = CCloudTypography.LabelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isSelected) Color.White else CCloudColors.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Favorite Items List
            if (filteredFavorites.isEmpty()) {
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
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = CCloudColors.TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = "هنوز هیچ فیلم یا سریالی را نشان نکرده‌اید",
                            style = CCloudTypography.BodyMedium,
                            color = CCloudColors.TextSecondary
                        )
                        TvButton(
                            onClick = {
                                navController.navigate(AppScreens.Movies.route)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CCloudColors.AccentRed),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("مرور فیلم‌ها", color = Color.White)
                        }
                    }
                }
            } else {
                // The saved titles sit in the same frame they wear everywhere
                // else: a poster card, not a row of text. The corner badge is the
                // way back out of the list.
                LazyVerticalGrid(
                    columns = if (isTv) tvGridCells(TvDimens.ContentGutter)
                    else GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = if (isTv) TvDimens.ContentGutter else 16.dp,
                        end = if (isTv) TvDimens.ContentGutter else 16.dp,
                        bottom = 4.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(
                        if (isTv) TvDimens.GridSpacing else 10.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(
                        if (isTv) TvDimens.GridSpacing else 12.dp
                    )
                ) {
                    itemsIndexed(
                        items = filteredFavorites,
                        key = { _, item -> "${item.type}_${item.id}" }
                    ) { index, item ->
                        MediaCard(
                            movie = item.toMovie(),
                            onClick = {
                                if (item.type == "movie") {
                                    StorageUtils.saveFavoriteToDatabase(context, item)
                                    navController.navigate(AppScreens.SingleMovie.createRoute(item.id))
                                } else {
                                    StorageUtils.saveFavoriteToDatabase(context, item)
                                    navController.navigate(AppScreens.SingleSeries.createRoute(item.id))
                                }
                            },
                            onRemove = {
                                StorageUtils.removeFavorite(context, item.id, item.type)
                                favorites = StorageUtils.loadAllFavorites(context)
                                // The card that was focused may be the one that
                                // just left, so the remote keeps a valid target.
                                focusedIndex =
                                    focusedIndex.coerceIn(0, (filteredFavorites.size - 1).coerceAtLeast(0))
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
