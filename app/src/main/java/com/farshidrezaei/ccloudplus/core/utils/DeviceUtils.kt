package com.farshidrezaei.ccloudplus.core.utils

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import com.farshidrezaei.ccloudplus.BuildConfig

object DeviceUtils {
    /** Debug-only switch that lets a phone or WSA render the TV layout. */
    private const val FORCE_TV_SETTING = "ccloud_force_tv"

    /**
     * Whether the platform itself reports a television.
     *
     * Debug builds can also be forced into the TV layout to preview it without a
     * real set:
     *   adb shell settings put global ccloud_force_tv 1
     * and reverted with:
     *   adb shell settings put global ccloud_force_tv 0
     */
    fun isTvDevice(context: Context): Boolean {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as UiModeManager
        if (uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) return true
        return BuildConfig.DEBUG && isTvForced(context)
    }

    /**
     * Effective TV mode, which is what every screen asks for.
     *
     * The Settings switch writes an explicit override, so a TV box the system
     * does not report as a television still gets the 10-foot layout, and a
     * viewer who prefers the phone layout on such a box can opt out. Without an
     * override the detection decides, which is why the mode is on by default on
     * a real TV and never leaks onto phones.
     */
    fun isTv(context: Context): Boolean =
        StorageUtils.loadTvModeOverride(context) ?: isTvDevice(context)

    private fun isTvForced(context: Context): Boolean {
        return try {
            Settings.Global.getInt(context.contentResolver, FORCE_TV_SETTING, 0) == 1
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Check if the device is a tablet
     */
    fun isTablet(context: Context): Boolean {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val display = windowManager.defaultDisplay
        val width = display.width
        val height = display.height
        val density = context.resources.displayMetrics.density
        val dpHeight = height / density
        val dpWidth = width / density
        val smallestWidth = Math.min(dpWidth, dpHeight)
        return smallestWidth >= 600
    }
    
    /**
     * Get the number of grid columns based on screen size and device type
     */
    fun getGridColumns(resources: Resources): Int {
        val displayMetrics = resources.displayMetrics
        val screenWidthDp = displayMetrics.widthPixels / displayMetrics.density
        val isTv = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK == Configuration.UI_MODE_TYPE_TELEVISION
        
        return when {
            isTv -> 5 // More columns for TV screens
            screenWidthDp >= 600 -> 4 // Tablets
            else -> 2 // Phones
        }
    }
}