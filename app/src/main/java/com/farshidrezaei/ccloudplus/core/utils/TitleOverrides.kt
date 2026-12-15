package com.farshidrezaei.ccloudplus.core.utils

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.farshidrezaei.ccloudplus.data.model.ContinueWatchingItem
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Poster
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.model.TitleNameLanguage
import com.farshidrezaei.ccloudplus.data.model.TitleOverride
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * The names the viewer chose for titles, readable from any composable.
 *
 * Held as Compose state rather than read from disk at every call: a poster grid
 * asks for a hundred names per frame and the list only changes on the settings
 * screen. Saving a name therefore repaints the cards that show it instead of
 * waiting for the next fetch.
 */
object TitleOverrides {
    private const val TAG = "TitleOverrides"
    private const val FILE_NAME = "title_overrides.json"
    private const val LANGUAGE_FILE = "title_name_language.txt"

    private val json = Json { ignoreUnknownKeys = true }
    private val listSerializer = ListSerializer(TitleOverride.serializer())

    var names by mutableStateOf<List<TitleOverride>>(emptyList())
        private set

    var language by mutableStateOf(TitleNameLanguage.PERSIAN)
        private set

    /** Read once at startup, so the first frame already carries the names. */
    fun initialize(context: Context) {
        names = load(context)
        language = try {
            val saved = File(context.filesDir, LANGUAGE_FILE).takeIf { it.exists() }?.readText()?.trim()
            TitleNameLanguage.values().firstOrNull { it.name == saved } ?: TitleNameLanguage.PERSIAN
        } catch (e: Exception) {
            Log.e(TAG, "Error loading the preferred name language", e)
            TitleNameLanguage.PERSIAN
        }
    }

    fun setLanguage(context: Context, value: TitleNameLanguage) {
        if (value == language) return
        language = value
        try {
            File(context.filesDir, LANGUAGE_FILE).writeText(value.name)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving the preferred name language", e)
        }
    }

    /** Stored name of one title, or null when it was never renamed. */
    fun find(id: Int, type: String): TitleOverride? =
        names.firstOrNull { it.id == id && it.type == type }

    /**
     * Write a title's names. Blank on both sides removes the entry, so the
     * catalogue name comes back rather than an empty caption.
     */
    fun save(context: Context, id: Int, type: String, original: String, nameFa: String, nameEn: String) {
        val fa = nameFa.trim()
        val en = nameEn.trim()
        val next = names.filterNot { it.id == id && it.type == type }.toMutableList()
        if (fa.isNotEmpty() || en.isNotEmpty()) {
            next += TitleOverride(id = id, type = type, original = original, nameFa = fa, nameEn = en)
        }
        names = next.sortedBy { it.original }
        persist(context)
    }

    fun remove(context: Context, id: Int, type: String) {
        names = names.filterNot { it.id == id && it.type == type }
        persist(context)
    }

    /**
     * Back to the catalogue names everywhere. Deleting one entry at a time is
     * slow with a remote, which is the only way to reach the list on a TV.
     */
    fun clearAll(context: Context) {
        if (names.isEmpty()) return
        names = emptyList()
        persist(context)
    }

    /**
     * The two names the catalogue itself ships for a title: the Persian one the
     * info sheet writes and the Latin one the entry is listed under. When the
     * sheet carries only one of them, the title is read as the other side only if
     * its own script matches, so a Persian title never fills the English field.
     *
     * Returned as `persian to english`; either half can be empty.
     */
    fun apiNames(description: String?, title: String): Pair<String, String> {
        val persian = DescriptionUtils.persianTitle(description)
            .ifBlank { title.takeIf { TextUtils.isRtl(it) }.orEmpty() }
        val english = DescriptionUtils.originalTitle(description)
            .ifBlank { title.takeIf { it.isNotBlank() && !TextUtils.isRtl(it) }.orEmpty() }
        return persian to english
    }

    /**
     * The name a card should print. A name written by the viewer wins; without
     * one, [autoFa] and [autoEn] (the pair the API publishes) decide, so the
     * switch between the Persian and the English spelling happens on its own.
     * The catalogue title is what is left when neither source has the name.
     */
    fun nameFor(
        id: Int,
        type: String,
        fallback: String,
        autoFa: String = "",
        autoEn: String = ""
    ): String {
        find(id, type)?.let { entry ->
            val preferred =
                if (language == TitleNameLanguage.PERSIAN) entry.nameFa else entry.nameEn
            val other =
                if (language == TitleNameLanguage.PERSIAN) entry.nameEn else entry.nameFa
            val manual = preferred.ifBlank { other }
            if (manual.isNotBlank()) return manual
        }

        val preferred =
            if (language == TitleNameLanguage.PERSIAN) autoFa else autoEn
        val other =
            if (language == TitleNameLanguage.PERSIAN) autoEn else autoFa
        return preferred.ifBlank { other }.ifBlank { fallback }
    }

    private fun load(context: Context): List<TitleOverride> =
        try {
            val file = File(context.filesDir, FILE_NAME)
            if (file.exists()) json.decodeFromString(listSerializer, file.readText()) else emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading custom titles", e)
            emptyList()
        }

    private fun persist(context: Context) {
        try {
            File(context.filesDir, FILE_NAME).writeText(json.encodeToString(listSerializer, names))
        } catch (e: Exception) {
            Log.e(TAG, "Error saving custom titles", e)
        }
    }
}

/**
 * Catalogue title replaced by the one the viewer asked for, or by the Persian or
 * English name the API publishes for it when nothing was written by hand.
 */
fun Movie.displayName(): String {
    val (fa, en) = TitleOverrides.apiNames(description, title)
    return TitleOverrides.nameFor(id, type, title, fa, en)
}

/**
 * Catalogue title replaced by the one the viewer asked for, or by the Persian or
 * English name the API publishes for it when nothing was written by hand.
 */
fun Series.displayName(): String {
    val (fa, en) = TitleOverrides.apiNames(description, title)
    return TitleOverrides.nameFor(id, type, title, fa, en)
}

/**
 * Catalogue title replaced by the one the viewer asked for, or by the Persian or
 * English name the API publishes for it when nothing was written by hand.
 */
fun Poster.displayName(): String {
    val (fa, en) = TitleOverrides.apiNames(description, title)
    return TitleOverrides.nameFor(id, type, title, fa, en)
}

/**
 * Name a history entry is listed under. The entry stores the name as it read when
 * playback started and carries no info sheet, so only a name written by hand can
 * still change it; without one the saved spelling survives.
 */
fun ContinueWatchingItem.displayName(): String =
    TitleOverrides.nameFor(id, type, cardTitle)

/**
 * The two lines of a series entry, with the show name read the way [displayName]
 * reads it. The episode line is left alone: it is the app's own wording.
 */
fun ContinueWatchingItem.displayCardLines(): Pair<String, String>? =
    cardLines?.let { TitleOverrides.nameFor(id, type, it.first) to it.second }
