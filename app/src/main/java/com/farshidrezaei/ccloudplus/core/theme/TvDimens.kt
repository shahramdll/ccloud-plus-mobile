package com.farshidrezaei.ccloudplus.core.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

    const val GridColumns = 7
    val GridSpacing = 14.dp

    // Cards -------------------------------------------------------------------

    val CardCorner = 14.dp
    val CardInnerPadding = 6.dp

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
