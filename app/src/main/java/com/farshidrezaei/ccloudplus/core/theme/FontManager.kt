package com.farshidrezaei.ccloudplus.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.farshidrezaei.ccloudplus.R
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.data.model.FontSettings

object FontManager {
    /**
     * The face every caption, title and button in the app reads in.
     *
     * The interface is Persian, and a system face is a gamble: on a phone it is
     * whatever the vendor shipped, on a TV box often something that only happens
     * to join the letters of a word. Vazirmatn is bundled for it.
     *
     * All nine shipped weights are named, so a bold line draws its own file
     * instead of a synthetic thickening of the regular one. Nothing is paid for
     * up front: a font file is read the first time a style naming it is drawn.
     */
    val appFontFamily: FontFamily by lazy {
        FontFamily(
            Font(R.font.vazirmatn_thin, FontWeight.Thin),
            Font(R.font.vazirmatn_extralight, FontWeight.ExtraLight),
            Font(R.font.vazirmatn_light, FontWeight.Light),
            Font(R.font.vazirmatn_regular, FontWeight.Normal),
            Font(R.font.vazirmatn_medium, FontWeight.Medium),
            Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
            Font(R.font.vazirmatn_bold, FontWeight.Bold),
            Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
            Font(R.font.vazirmatn_black, FontWeight.Black)
        )
    }
}

/**
 * The stored font choice. It no longer picks the interface face, which is
 * Vazirmatn everywhere; the player still reads it for the subtitle track, whose
 * own look is set by the viewer while a film plays.
 */
@Composable
fun rememberFontSettings(): FontSettings {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember { StorageUtils.loadFontSettings(context) }
}
