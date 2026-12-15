package com.farshidrezaei.ccloudplus.data.model

import kotlinx.serialization.Serializable

/**
 * A name the viewer gave to a title themselves.
 *
 * The catalogue keeps one name per title and that name is whatever the uploader
 * typed, so a Persian audience often meets a series under an English title it
 * never uses in speech. Both spellings are stored side by side and the reader
 * decides which one the app shows, so the same entry works for a viewer who
 * wants the translated name and for one who only wants the Latin one.
 */
@Serializable
data class TitleOverride(
    val id: Int,
    /** `"movie"` or `"series"`; the two feeds can share a number. */
    val type: String,
    /** Catalogue name, kept so the list can show what was renamed. */
    val original: String = "",
    val nameFa: String = "",
    val nameEn: String = ""
) {
    companion object {
        /** Identity of a title across the two feeds. */
        fun keyOf(id: Int, type: String): String = "$type-$id"
    }
}

/** Which of the two stored spellings reaches the screen. */
enum class TitleNameLanguage(val labelFa: String) {
    PERSIAN("فارسی"),
    ENGLISH("انگلیسی")
}
