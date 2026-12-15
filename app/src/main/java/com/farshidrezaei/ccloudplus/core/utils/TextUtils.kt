package com.farshidrezaei.ccloudplus.core.utils

import androidx.compose.ui.text.style.TextAlign
import java.util.Locale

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

    /**
     * A number written the way the catalogue means it rather than the way the
     * device reads it.
     *
     * `String.format` follows the system locale, and a Persian locale swaps the
     * decimal point for a slash, so a rating of 8.5 reached the screen as 8/5.
     * Every score, playback speed and clock in the app is formatted here.
     */
    fun format(pattern: String, vararg args: Any?): String =
        String.format(Locale.ROOT, pattern, *args)
}
