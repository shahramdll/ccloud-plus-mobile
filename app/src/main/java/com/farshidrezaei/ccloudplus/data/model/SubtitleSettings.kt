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
    val bottomPaddingPercent: Int = 8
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