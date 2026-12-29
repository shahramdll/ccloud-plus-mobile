package com.farshidrezaei.ccloudplus.data.model

import android.content.Context
import android.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color as ComposeColor
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import kotlinx.serialization.Serializable

@Serializable
data class SubtitleSettings(
    val textColor: Int = Color.YELLOW,
    val borderColor: Int = Color.argb(128, 0, 0, 0), // Glass background (50% transparent black)
    val textSize: Float = 17f,
    /** Fill drawn behind the caption text; transparent keeps the picture visible. */
    val backgroundColor: Int = Color.TRANSPARENT,
    /** Gap between the caption and the bottom edge, in percent of the frame height. */
    val bottomPaddingPercent: Int = 8,
    /**
     * Face the captions are drawn in, one of the [FONT_OPTIONS] keys. Vazirmatn is
     * the default because the subtitles of this catalogue are Persian and the
     * system face of a TV box rarely joins their letters correctly.
     */
    val fontKey: String = FONT_VAZIRMATN
) {
    companion object {
        // Bounds of the player's subtitle controls, so the step buttons can stop
        // at the end of a range instead of wrapping or drifting.
        const val MIN_TEXT_SIZE = 12f
        const val MAX_TEXT_SIZE = 44f
        const val TEXT_SIZE_STEP = 2f
        const val MIN_BOTTOM_PADDING_PERCENT = 0
        const val MAX_BOTTOM_PADDING_PERCENT = 40
        const val BOTTOM_PADDING_STEP_PERCENT = 2

        // Keys of the faces the subtitle dialog offers. They are stored as text,
        // so a value that a later build drops still decodes and falls back.
        const val FONT_VAZIRMATN = "vazirmatn"
        const val FONT_VAZIRMATN_BOLD = "vazirmatn_bold"
        const val FONT_SYSTEM = "system"
        const val FONT_SANS = "sans"
        const val FONT_SERIF = "serif"
        const val FONT_MONO = "mono"

        /** Key to its label, in the order the dialog lists them. */
        val FONT_OPTIONS = listOf(
            FONT_VAZIRMATN to "وزیرمتن",
            FONT_VAZIRMATN_BOLD to "وزیرمتن درشت",
            FONT_SYSTEM to "پیش‌فرض دستگاه",
            FONT_SANS to "Sans",
            FONT_SERIF to "Serif",
            FONT_MONO to "Monospace"
        )

        // Default subtitle settings with transparent background
        val DEFAULT = SubtitleSettings()
        
        // Get default settings based on device type
        fun getDefaultSettings(context: Context): SubtitleSettings {
            val textSize = if (DeviceUtils.isTv(context)) 25f else 17f
            return SubtitleSettings(textSize = textSize)
        }
        
        // Convert Android Color int to Compose Color
        fun Int.toComposeColor(): ComposeColor = ComposeColor(this)
        
        // Convert Compose Color to Android Color int
        fun ComposeColor.toInt(): Int = this.toArgb()
    }
}