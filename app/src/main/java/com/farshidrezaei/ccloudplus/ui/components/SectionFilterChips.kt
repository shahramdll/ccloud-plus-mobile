package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.data.model.Genre
import com.farshidrezaei.ccloudplus.data.model.MediaSection

/** Short chip caption; the catalogue header carries the longer title. */
fun MediaSection.chipLabel(): String = when (this) {
    MediaSection.LATEST -> "جدیدترین"
    MediaSection.LATEST_HOLLYWOOD -> "جدیدترین هالیوود"
    MediaSection.TOP -> "برترین"
    MediaSection.HOLLYWOOD -> "هالیوود"
    MediaSection.COOL_NEW -> "تازه های باحال"
    MediaSection.WEEKLY_PICK -> "پیشنهادی هفته"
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
    // Both name a curated shelf, so the media word in front of them reads wrong.
    MediaSection.COOL_NEW -> "تازه‌های باحال"
    MediaSection.WEEKLY_PICK -> "پیشنهادی هفته"
    // One shared heading: the slice holds both animation and anime.
    MediaSection.ANIMATION -> "انیمیشن و انیمه"
    // A collection rather than an origin, so the media name reads oddly before it.
    MediaSection.ENGLISH_COURSE -> "آموزش زبان انگلیسی"
    MediaSection.ENGLISH_SUBTITLES -> if (series) "سریال‌های زیرنویس انگلیسی" else "فیلم‌های زیرنویس انگلیسی"
    else -> (if (series) "سریال‌های " else "فیلم‌های ") + chipLabel()
}

/**
 * The filter strip of the Movies/Series pages.
 *
 * It mirrors the Home shelves: a catalogue page opened from a shelf starts on
 * that shelf's chip, and picking another chip re-requests the matching feed.
 *
 * Sections and genres share this one row on purpose. Two stacked strips gave the
 * remote two rows to cross for the same job and let a section and a genre narrow
 * the page at the same time, so the page looked filtered twice over.
 */
@Composable
fun SectionFilterChips(
    selected: MediaSection,
    enableDpadFocus: Boolean,
    onSelect: (MediaSection) -> Unit,
    genres: List<Genre>,
    selectedGenreId: Int,
    onSelectGenre: (Int) -> Unit,
    // The advanced-filter button belongs to the screen, which owns the sheet it
    // opens; the strip only gives it a seat at its head.
    leading: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // The strip is one filter and lights exactly one chip: the genre the viewer
    // picked, otherwise the shelf chip that narrowed the feed, otherwise "همه"
    // while nothing narrows anything. A chip that owns a genre of its own (the
    // course and subtitle collections) keeps that genre to itself, so the genre
    // chip of the same name does not light up beside it.
    val genreOwnedBySection = selected.genreId != null && selected.genreId == selectedGenreId
    val pickedGenre = if (genreOwnedBySection) 0 else selectedGenreId
    val unfiltered = pickedGenre == 0 && selected == MediaSection.LATEST

    // A shelf that is really one genre of the catalogue (the course, the subtitle
    // collection, animation, the two curated shelves) owns that genre, so the
    // genre list must not hand it a second chip. Only one of the two could ever
    // light up, and pressing the other looked like a filter that was broken.
    val sectionGenreIds = MediaSection.entries.mapNotNullTo(hashSetOf()) { it.genreId }
    val genreChips = genres.filterNot { it.id in sectionGenreIds }

    // A lazy row: the country chips alone overflow a TV width, and the remote
    // scrolls the strip to whatever chip it focuses.
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            item { leading() }
        }

        // "همه" opens the strip. It is the way out of a genre filter, and parked
        // behind the whole row of section chips it could not be reached without
        // first scrolling the strip.
        if (genreChips.isNotEmpty()) {
            item {
                CatalogueChip(
                    label = "همه",
                    selected = unfiltered,
                    enableDpadFocus = enableDpadFocus,
                    onClick = { if (!unfiltered) onSelectGenre(0) }
                )
            }
        }

        items(MediaSection.entries) { section ->
            CatalogueChip(
                label = section.chipLabel(),
                // The newest-first chip is the state "همه" already stands for, so
                // it steps back while the page is unfiltered.
                selected = section == selected && pickedGenre == 0 &&
                        !(unfiltered && section == MediaSection.LATEST),
                enableDpadFocus = enableDpadFocus,
                onClick = { if (section != selected || pickedGenre != 0) onSelect(section) }
            )
        }

        if (genreChips.isNotEmpty()) {
            items(genreChips) { genre ->
                CatalogueChip(
                    label = genre.title,
                    selected = pickedGenre == genre.id,
                    enableDpadFocus = enableDpadFocus,
                    onClick = { if (selectedGenreId != genre.id) onSelectGenre(genre.id) }
                )
            }
        }
    }
}

/** One chip of [SectionFilterChips]: the selected one carries the brand red. */
@Composable
private fun CatalogueChip(
    label: String,
    selected: Boolean,
    enableDpadFocus: Boolean,
    onClick: () -> Unit
) {
    GlassBox(
        shape = RoundedCornerShape(12.dp),
        backgroundColor = if (selected) CCloudColors.AccentRed else CCloudColors.GlassSurface,
        borderColor = if (selected) CCloudColors.AccentRed else CCloudColors.GlassBorder,
        enableDpadFocus = enableDpadFocus,
        onClick = onClick
    ) {
        Text(
            text = label,
            style = CCloudTypography.LabelSmall,
            color = if (selected) Color.White else CCloudColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}