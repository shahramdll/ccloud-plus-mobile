package com.farshidrezaei.ccloudplus.core.utils

import androidx.compose.ui.text.style.TextAlign

/**
 * The UI runs right-to-left, but most catalogue titles are Latin. A Latin title
 * flush against the right edge reads away from its poster and looks broken, so
 * every caption picks the edge that matches the script it is written in.
 */
object TextUtils {

    private val RTL_RANGES = listOf(
        0x0590..0x05FF, // Hebrew
        0x0600..0x06FF, // Arabic, Persian
        0x0750..0x077F, // Arabic supplement
        0xFB50..0xFDFF, // Arabic presentation forms A
        0xFE70..0xFEFF  // Arabic presentation forms B
    )

    /** True when the text is made mostly of right-to-left letters. */
    fun isRtl(text: String): Boolean {
        val letters = text.filter { it.isLetter() }
        if (letters.isEmpty()) return false
        val rtlCount = letters.count { char -> RTL_RANGES.any { char.code in it } }
        return rtlCount * 2 > letters.length
    }

    /** Physical edge that a caption of this text should sit on. */
    fun alignFor(text: String): TextAlign =
        if (isRtl(text)) TextAlign.Right else TextAlign.Left
}
