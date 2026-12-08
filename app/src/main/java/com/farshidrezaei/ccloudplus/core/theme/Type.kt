package com.farshidrezaei.ccloudplus.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily

/**
 * Material's type scale in the app's own face.
 *
 * Replacing one style is not enough: the other fourteen keep the family they
 * were built with, and those fourteen are what a dropdown, a dialog or a menu
 * item draws. So the scale Material ships is taken as it stands and every style
 * in it is re-labelled, which leaves sizes, weights and line heights untouched.
 */
private fun Typography.inAppFace(): Typography {
    val face: FontFamily = FontManager.appFontFamily
    return copy(
        displayLarge = displayLarge.copy(fontFamily = face),
        displayMedium = displayMedium.copy(fontFamily = face),
        displaySmall = displaySmall.copy(fontFamily = face),
        headlineLarge = headlineLarge.copy(fontFamily = face),
        headlineMedium = headlineMedium.copy(fontFamily = face),
        headlineSmall = headlineSmall.copy(fontFamily = face),
        titleLarge = titleLarge.copy(fontFamily = face),
        titleMedium = titleMedium.copy(fontFamily = face),
        titleSmall = titleSmall.copy(fontFamily = face),
        bodyLarge = bodyLarge.copy(fontFamily = face),
        bodyMedium = bodyMedium.copy(fontFamily = face),
        bodySmall = bodySmall.copy(fontFamily = face),
        labelLarge = labelLarge.copy(fontFamily = face),
        labelMedium = labelMedium.copy(fontFamily = face),
        labelSmall = labelSmall.copy(fontFamily = face)
    )
}

val Typography = Typography().inAppFace()
