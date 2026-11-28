package com.farshidrezaei.ccloudplus.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class CCloudColorPalette(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceCard: Color,
    val glassBorder: Color,
    val glassBorderFocus: Color,
    val accentRed: Color = Color(0xFFE50914),
    val accentRedHover: Color = Color(0xFFFF2E36),
    val accentRedGlow: Color = Color(0x66E50914),
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val ratingGold: Color = Color(0xFFFFB800),
    val heroVignette: Brush,
    // Detail pages carry their own soft gradient: the hero artwork dissolves
    // into it at the top and the page keeps that tint all the way down.
    val detailGradient: Brush,
    val detailGradientStart: Color,
    val isDark: Boolean
)

val DarkColorPalette = CCloudColorPalette(
    background = Color(0xFF090A0E),
    surface = Color(0xFF13151B),
    surfaceElevated = Color(0x24FFFFFF),
    surfaceCard = Color(0x14FFFFFF),
    // Resting borders stay a whisper of white, so the one red ring on the page
    // is always the focused element. A red resting border made every card look
    // selected and the D-pad cursor impossible to find.
    glassBorder = Color(0x1FFFFFFF),
    glassBorderFocus = Color(0xFFE50914),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    textMuted = Color(0xFF64748B),
    heroVignette = Brush.verticalGradient(
        colors = listOf(
            Color.Transparent,
            Color(0x99090A0E),
            Color(0xFF090A0E)
        )
    ),
    // Night: soft violet charcoal easing into the OLED black.
    detailGradient = Brush.verticalGradient(
        0.0f to Color(0xFF1C1A24),
        0.55f to Color(0xFF12131A),
        1.0f to Color(0xFF090A0E)
    ),
    detailGradientStart = Color(0xFF1C1A24),
    isDark = true
)

val LightColorPalette = CCloudColorPalette(
    background = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF1F5F9),
    surfaceCard = Color(0xFFFFFFFF),
    // Same rule as the night palette: a faint hairline at rest, brand red when
    // the remote lands on it.
    glassBorder = Color(0x1F0F172A),
    glassBorderFocus = Color(0xFFE50914),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    // Muted captions still have to pass a readable contrast on white cards.
    textMuted = Color(0xFF64748B),
    // Backdrops are photos, so the hero scrim stays dark in both themes:
    // light text keeps a readable contrast over any artwork.
    heroVignette = Brush.verticalGradient(
        colors = listOf(
            Color.Transparent,
            Color(0x99090A0E),
            Color(0xFF090A0E)
        )
    ),
    // Day: a faint warm blush under the artwork that settles into cool paper.
    detailGradient = Brush.verticalGradient(
        0.0f to Color(0xFFFFF3F1),
        0.55f to Color(0xFFF7F8FB),
        1.0f to Color(0xFFEFF2F8)
    ),
    detailGradientStart = Color(0xFFFFF3F1),
    isDark = false
)

val LocalCCloudColors = staticCompositionLocalOf { DarkColorPalette }

object CCloudTheme {
    val colors: CCloudColorPalette
        @Composable
        get() = LocalCCloudColors.current

    val typography: CCloudTypography
        get() = CCloudTypography
}

object CCloudColors {
    // Dynamic accessors tied to Compose theme
    val Background: Color @Composable get() = CCloudTheme.colors.background
    val Surface: Color @Composable get() = CCloudTheme.colors.surface
    val SurfaceElevated: Color @Composable get() = CCloudTheme.colors.surfaceElevated
    val TextPrimary: Color @Composable get() = CCloudTheme.colors.textPrimary
    val TextSecondary: Color @Composable get() = CCloudTheme.colors.textSecondary
    val TextMuted: Color @Composable get() = CCloudTheme.colors.textMuted
    val GlassBorder: Color @Composable get() = CCloudTheme.colors.glassBorder
    val GlassSurface: Color @Composable get() = CCloudTheme.colors.surfaceCard

    // Constant signature colors
    val AccentRed = Color(0xFFE50914)
    val AccentRedHover = Color(0xFFFF2E36)
    val AccentRedGlow = Color(0x66E50914)
    val RatingGold = Color(0xFFFFB800)
    val SuccessGreen = Color(0xFF22C55E)
    val ErrorRed = Color(0xFFEF4444)

    // Content that always sits on a dark, theme-independent backdrop (dialogs,
    // bottom sheets and hero banners). Using them keeps contrast identical in
    // both themes, because the palette text colors flip for light surfaces.
    val OnDarkPrimary = Color(0xFFF8FAFC)
    val OnDarkSecondary = Color(0xFFB7C1CF)
    val OnDarkSurface = Color(0xFF13151B)
    val OnDarkSurfaceElevated = Color(0x1FFFFFFF)
    val OnDarkSurfaceHover = Color(0x2EFFFFFF)

    // Fallback static constants for non-composable scopes
    val BackgroundOled = Color(0xFF090A0E)
    val BackgroundLight = Color(0xFFF8F9FA)
    val SurfaceDark = Color(0xFF13151B)
    val SurfaceLight = Color(0xFFFFFFFF)
    val GlassSurfaceElevated = Color(0x24FFFFFF)
    val GlassSurfaceHover = Color(0x38FFFFFF)
    val GlassBorderFocus = Color(0xFFE50914)
    val HeroVignette = Brush.verticalGradient(
        listOf(Color.Transparent, Color(0x99090A0E), Color(0xFF090A0E))
    )
}
