package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.data.model.MediaSection

/** Short chip caption; the catalogue header carries the longer title. */
fun MediaSection.chipLabel(): String = when (this) {
    MediaSection.LATEST -> "جدیدترین"
    MediaSection.LATEST_HOLLYWOOD -> "جدیدترین هالیوود"
    MediaSection.TOP -> "برترین"
    MediaSection.HOLLYWOOD -> "هالیوود"
    MediaSection.INDIA -> "هند"
    MediaSection.SOUTH_KOREA -> "کره جنوبی"
    MediaSection.TURKEY -> "ترکیه"
    MediaSection.SPAIN -> "اسپانیا"
    MediaSection.CHINA -> "چین"
    MediaSection.JAPAN -> "ژاپن"
    MediaSection.IRAN -> "ایران"
    MediaSection.ANIMATION -> "انیمیشن+انیمه"
    MediaSection.ENGLISH_COURSE -> "آموزش زبان انگلیسی"
    MediaSection.ENGLISH_SUBTITLES -> "زیرنویس انگلیسی"
}

/** Page heading, e.g. "فیلم‌های هند" or "برترین سریال‌ها". */
fun MediaSection.screenTitle(series: Boolean): String = when (this) {
    MediaSection.LATEST -> if (series) "سریال‌ها" else "فیلم‌ها"
    // One shared heading: it names the slice, not the media, and reads the same
    // way on both pages.
    MediaSection.LATEST_HOLLYWOOD -> "جدیدترین‌های هالیوود"
    MediaSection.TOP -> if (series) "برترین سریال‌ها" else "برترین فیلم‌ها"
    // One shared heading: the slice holds both animation and anime.
    MediaSection.ANIMATION -> "انیمیشن و انیمه"
    // A collection rather than an origin, so the media name reads oddly before it.
    MediaSection.ENGLISH_COURSE -> "آموزش زبان انگلیسی"
    MediaSection.ENGLISH_SUBTITLES -> if (series) "سریال‌های زیرنویس انگلیسی" else "فیلم‌های زیرنویس انگلیسی"
    else -> (if (series) "سریال‌های " else "فیلم‌های ") + chipLabel()
}

/**
 * Section switcher shown on the Movies/Series pages. It mirrors the Home
 * shelves: a catalogue page opened from a shelf starts on that shelf's chip,
 * and picking another chip re-requests the matching feed.
 */
@Composable
fun SectionFilterChips(
    selected: MediaSection,
    enableDpadFocus: Boolean,
    onSelect: (MediaSection) -> Unit,
    modifier: Modifier = Modifier
) {
    // A lazy row: the country chips alone overflow a TV width, and the remote
    // scrolls the strip to whatever chip it focuses.
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(MediaSection.entries) { section ->
            val isSelected = section == selected
            GlassBox(
                shape = RoundedCornerShape(12.dp),
                backgroundColor = if (isSelected) CCloudColors.AccentRed else CCloudColors.GlassSurface,
                borderColor = if (isSelected) CCloudColors.AccentRed else CCloudColors.GlassBorder,
                enableDpadFocus = enableDpadFocus,
                onClick = { if (!isSelected) onSelect(section) }
            ) {
                Text(
                    text = section.chipLabel(),
                    style = CCloudTypography.LabelSmall,
                    color = if (isSelected) Color.White else CCloudColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}