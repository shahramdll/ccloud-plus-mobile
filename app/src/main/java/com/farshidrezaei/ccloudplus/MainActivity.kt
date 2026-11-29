package com.farshidrezaei.ccloudplus

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.systemuicontroller.rememberSystemUiController
import com.farshidrezaei.ccloudplus.core.theme.AppThemeMode
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.ThemeManager
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.ui.components.TvFocusIndication
import com.farshidrezaei.ccloudplus.ui.navigation.AppNavigation
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import com.farshidrezaei.ccloudplus.ui.navigation.GlassBottomNavigation
import com.farshidrezaei.ccloudplus.ui.navigation.GlassSidebarNavigation

class MainActivity : ComponentActivity() {
    /**
     * Page the player asked to see when its own back button left the film. The
     * player is a separate activity, so it can only point; this one navigates.
     */
    private val pendingDetailRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readDetailRequest(intent)
        
        // Set both branches explicitly: the TV mode can be toggled from Settings on
        // a device the system does not report as a television, and a portrait lock
        // set by an earlier launch would survive the activity recreation and keep
        // the 10-foot layout in portrait.
        requestedOrientation = if (DeviceUtils.isTv(this)) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            enableEdgeToEdge()
        }
        
        setContent {
            CCloudTheme {
                MainApp(
                    detailRoute = pendingDetailRoute.value,
                    onDetailRouteShown = { pendingDetailRoute.value = null }
                )
            }
        }
    }

    /** The player already sat on this task: it hands its request over here. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readDetailRequest(intent)
    }

    private fun readDetailRequest(intent: Intent?) {
        val seriesId = intent?.getIntExtra(EXTRA_OPEN_SERIES_ID, 0) ?: 0
        val movieId = intent?.getIntExtra(EXTRA_OPEN_MOVIE_ID, 0) ?: 0
        if (seriesId > 0) {
            pendingDetailRoute.value = AppScreens.SingleSeries.createRoute(seriesId)
        } else if (movieId > 0) {
            pendingDetailRoute.value = AppScreens.SingleMovie.createRoute(movieId)
        }
        // The request is spent; a rotation must not reopen the page.
        intent?.removeExtra(EXTRA_OPEN_SERIES_ID)
        intent?.removeExtra(EXTRA_OPEN_MOVIE_ID)
    }

    companion object {
        const val EXTRA_OPEN_MOVIE_ID = "open_movie_id"
        const val EXTRA_OPEN_SERIES_ID = "open_series_id"
    }
}

@Composable
fun MainApp(
    detailRoute: String? = null,
    onDetailRouteShown: () -> Unit = {}
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // A player that closed on its back button asks for the page of the title it
    // was showing; the request is spent once that page is on screen.
    LaunchedEffect(detailRoute) {
        val route = detailRoute ?: return@LaunchedEffect
        navController.navigate(route) { launchSingleTop = true }
        onDetailRouteShown()
    }

    val isDark = when (ThemeManager.currentThemeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }

    val systemUiController = rememberSystemUiController()
    LaunchedEffect(isDark) {
        systemUiController.setStatusBarColor(
            color = Color.Transparent,
            darkIcons = !isDark
        )
        systemUiController.setNavigationBarColor(
            color = Color.Transparent,
            darkIcons = !isDark
        )
    }

    val currentScreen = remember(currentRoute) {
        when {
            currentRoute?.startsWith("single_movie") == true -> AppScreens.SingleMovie
            currentRoute?.startsWith("single_series") == true -> AppScreens.SingleSeries
            currentRoute?.startsWith("country") == true -> AppScreens.Country
            currentRoute?.startsWith("movies_section") == true -> AppScreens.MoviesSection
            currentRoute?.startsWith("series_section") == true -> AppScreens.SeriesSection
            currentRoute == "favorites" -> AppScreens.Favorites
            currentRoute == "about" -> AppScreens.About
            currentRoute == "downloads" -> AppScreens.Downloads
            currentRoute == "watched" -> AppScreens.Watched
            currentRoute == "settings" -> AppScreens.Settings
            else -> AppScreens.navigationItems.find { it.route == currentRoute } ?: AppScreens.Home
        }
    }

    // Enforce 100% Native RTL Layout
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // Every plain clickable gets the same red ring on D-pad focus, so no
        // control can be reached without the user seeing where the remote is.
        LocalIndication provides TvFocusIndication,
        // The TV shell is a bare Box instead of a Scaffold, so texts that rely on
        // the inherited content color would fall back to black and disappear on
        // the OLED background. Bind them to the scheme instead.
        LocalContentColor provides MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isDark) CCloudColors.BackgroundOled else CCloudColors.BackgroundLight)
        ) {
            if (isTv) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // The rail stays on every screen. It is the only place the
                    // remote can press Home, so hiding it on Settings or a
                    // detail page left the user with repeated Back presses.
                    GlassSidebarNavigation(navController = navController)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        AppNavigation(navController = navController)
                    }
                }
            } else {
                Scaffold(
                    containerColor = if (isDark) CCloudColors.BackgroundOled else CCloudColors.BackgroundLight,
                    contentWindowInsets = WindowInsets.statusBars,
                    bottomBar = {
                        if (currentScreen.showBottomBar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                            ) {
                                GlassBottomNavigation(navController = navController)
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = innerPadding.calculateTopPadding(),
                                bottom = innerPadding.calculateBottomPadding()
                            )
                    ) {
                        AppNavigation(navController = navController)
                    }
                }
            }
        }
    }
}
