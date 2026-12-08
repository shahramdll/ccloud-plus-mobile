package com.farshidrezaei.ccloudplus.core.theme

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Measurements for the Android TV (10-foot) experience.
 *
 * Phone and tablet values stay next to their screens; anything that has to change
 * on a TV set is collected here so a screen never invents its own TV literal.
 * Colors and text styles live in [CCloudColors] and [CCloudTypography].
 */
object TvDimens {

    /** Safe margin every actionable element keeps from the screen edge (overscan). */
    val Overscan = 48.dp

    /** Horizontal gutter for content that already sits beside the navigation rail. */
    val ContentGutter = 24.dp

    /** Vertical padding of a lazy list so the last row is not clipped by the edge. */
    val ListBottomPadding = 32.dp

    // Grids -------------------------------------------------------------------

    val GridSpacing = 14.dp

    /** Width of the sidebar rail every TV screen sits beside. */
    val NavRail = 84.dp

    /**
     * Columns that bring a catalogue grid as close as possible to a home shelf
     * card, [HomeRowCardWidth].
     *
     * A grid stretches its cells to fill the row, so the count is picked for the
     * smallest difference from that width rather than for the most cards that fit.
     * A 960dp set-top box then shows four posters across and a wide emulator nine,
     * while the poster itself stays the size it has in the shelves of Home.
     */
    fun columnsFor(availableWidth: Dp, spacing: Dp = GridSpacing): Int {
        val target = HomeRowCardWidth.value
        val gap = spacing.value
        val width = availableWidth.value

        var best = 1
        var bestDifference = Float.MAX_VALUE
        for (columns in 1..MAX_GRID_COLUMNS) {
            val cell = (width - gap * (columns - 1)) / columns
            if (cell <= 0f) break
            val difference = abs(cell - target)
            if (difference < bestDifference) {
                bestDifference = difference
                best = columns
            }
        }
        return best
    }

    private const val MAX_GRID_COLUMNS = 12

    // Cards -------------------------------------------------------------------

    val CardCorner = 14.dp
    val CardInnerPadding = 6.dp

    // Home shelves -------------------------------------------------------------

    /**
     * Width of a shelf card on Home. A catalogue poster on a phone is 120dp, which
     * is a thumbnail from across the room; at 180dp the shelf fills the ten-foot
     * view, and every shelf on the page reads as one grid.
     */
    val HomeRowCardWidth = 180.dp

    /**
     * Poster ratio of a card's artwork: taller than it is wide, like a film poster.
     *
     * One ratio for every card in the app, the continue watching tiles included,
     * so a row never mixes a poster with a strip cut out of one.
     */
    const val HomeRowPosterRatio = 0.68f

    // Focus -------------------------------------------------------------------

    const val FocusScaleCard = 1.08f
    const val FocusScaleButton = 1.06f
    val FocusBorderWidth = 2.dp

    // Typography (readable at ~3 m) -------------------------------------------

    val CardTitleSize = 13.sp
    /** Year and genre pills that sit over the artwork on a card. */
    val CardMetaSize = 13.sp
    val RowTitleSize = 22.sp
    val ScreenTitleSize = 28.sp
}

/**
 * Cells for a TV catalogue grid: as many home-sized cards as the window fits.
 *
 * [sidePadding] is the start (or end) content padding of the grid and [spacing]
 * the gap between its cells, because a screen is free to pack its rows tighter
 * than another. The window width is measured instead of a column count being
 * hardcoded so the poster keeps one physical size on every set.
 */
@Composable
fun tvGridCells(sidePadding: Dp, spacing: Dp = TvDimens.GridSpacing): GridCells {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val chrome = TvDimens.NavRail + sidePadding + sidePadding
    return GridCells.Fixed(TvDimens.columnsFor(screenWidth - chrome, spacing))
}
