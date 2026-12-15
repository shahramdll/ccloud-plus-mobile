package com.farshidrezaei.ccloudplus.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.farshidrezaei.ccloudplus.R
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.ui.components.tvFocusFrame
import com.farshidrezaei.ccloudplus.ui.components.tvFocusScale

@Composable
fun GlassSidebarNavigation(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    // A shelf page inside the Movies/Series tab must keep that tab marked.
    val currentTab = AppScreens.tabRouteOf(currentRoute)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .width(84.dp)
            // Follows the palette: a hardcoded dark rail made the text-colored
            // icons unreadable whenever the light theme was active.
            .background(CCloudTheme.colors.surface)
            .border(width = 1.dp, color = CCloudColors.GlassBorder)
            .padding(vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // App Logo
            Image(
                painter = painterResource(id = R.drawable.splash_logo),
                contentDescription = "CCloud+",
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
            )

            // Navigation Items
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppScreens.navigationItems.forEach { screen ->
                    val isSelected = currentTab == screen.route
                    val interactionSource = remember { MutableInteractionSource() }
                    val isFocused by interactionSource.collectIsFocusedAsState()

                    val scale by animateFloatAsState(
                        targetValue = if (isFocused) 1.15f else 1.0f,
                        animationSpec = tween(150),
                        label = "sidebar_scale"
                    )

                    val tint by animateColorAsState(
                        targetValue = if (isSelected || isFocused) CCloudColors.AccentRed else CCloudColors.TextSecondary,
                        animationSpec = tween(150),
                        label = "sidebar_tint"
                    )

                    Box(
                        modifier = Modifier
                            .tvFocusScale(scale)
                            .size(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            // The page you are on keeps a solid tile; the remote
                            // cursor adds the accent wash and ring on top of it.
                            .background(
                                if (isSelected) CCloudColors.GlassSurfaceElevated else Color.Transparent
                            )
                            .tvFocusFrame(isFocused, RoundedCornerShape(14.dp), washAlpha = 0.22f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (currentTab != screen.route) {
                                    // Home always lands on a clean Home page, so the tab
                                    // the user left from can never win over the tile.
                                    navController.navigateToTab(screen.route)
                                } else if (currentRoute != screen.route) {
                                    // The tile is already marked, yet the viewer is
                                    // deeper than the tab's own page: a shelf or a
                                    // genre list. A second press ends that detour.
                                    navController.popTabToRoot(screen.route)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            screen.icon?.let { icon ->
                                Icon(
                                    imageVector = icon,
                                    contentDescription = stringResource(screen.resourceId),
                                    tint = tint,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Settings Icon at bottom of Sidebar for TV
            val isSettingsSelected = currentRoute == AppScreens.Settings.route
            val settingsInteractionSource = remember { MutableInteractionSource() }
            val isSettingsFocused by settingsInteractionSource.collectIsFocusedAsState()
            val settingsScale by animateFloatAsState(
                targetValue = if (isSettingsFocused) 1.15f else 1.0f,
                animationSpec = tween(150),
                label = "sidebar_settings_scale"
            )
            Box(
                modifier = Modifier
                    .tvFocusScale(settingsScale)
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isSettingsSelected) CCloudColors.GlassSurfaceElevated else Color.Transparent
                    )
                    .tvFocusFrame(isSettingsFocused, RoundedCornerShape(14.dp), washAlpha = 0.22f)
                    .clickable(
                        interactionSource = settingsInteractionSource,
                        indication = null
                    ) {
                        // Already here: a second push would only stack copies.
                        if (currentRoute != AppScreens.Settings.route) {
                            navController.navigate(AppScreens.Settings.route) {
                                launchSingleTop = true
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "تنظیمات",
                    tint = if (isSettingsSelected || isSettingsFocused) CCloudColors.AccentRed else CCloudColors.TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
