package com.farshidrezaei.ccloudplus.core.utils

/**
 * The catalogue API ships the whole info sheet inside `description`: the
 * original title, rating, quality and size, and only at the end the story under
 * its own heading. Rendering that raw value puts the metadata header on screen,
 * which is why the banner showed the original title instead of the synopsis.
 */
object DescriptionUtils {

    // More specific headings first: "خلاصه:" never matches "خلاصه سریال :".
    private val SYNOPSIS_HEADINGS = listOf(
        "خلاصه داستان",
        "خلاصه سریال",
        "خلاصه فیلم",
        "خلاصه انیمیشن",
        "خلاصه:",
        "Synopsis",
        "Plot"
    )

    private val TRAILING_HEADINGS = listOf(
        "زیرنویس چسبیده",
        "برای تماشای",
        "دو بار برنده",
        "برچسب‌ها",
        "تگ‌ها",
        "تگ ها"
    )

    private val PLACEHOLDERS = setOf(
        "", "...", "…", ".", "-", "null", "n/a", "بدون توضیحات"
    )

    // The info sheet labels the cast differently from one title to the next:
    // "بازیگران" on some, "ستارگان" on the majority.
    private val CAST_LABELS = listOf(
        "کارگردان و بازیگران",
        "بازیگران",
        "ستارگان",
        "ستاره‌ها",
        "ستاره ها",
        "بازیگر",
        "Cast",
        "Actors",
        "Starring",
        "Stars"
    )

    // A cast field always starts a line with its label, so a mention of an
    // actor inside the story is never mistaken for the list itself.
    private val CAST_LINE = Regex(
        "^\\s*(?:" + CAST_LABELS.joinToString("|") { Regex.escape(it) } + ")\\s*[:：]\\s*(.+)$",
        RegexOption.IGNORE_CASE
    )

    /**
     * Returns the cast names from the info sheet, or an empty string when the
     * payload does not list any.
     */
    fun cast(raw: String?): String {
        val text = raw.orEmpty()
        if (text.isBlank()) return ""

        for (line in text.lineSequence()) {
            val value = CAST_LINE.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (value.isBlank() || value.lowercase() in PLACEHOLDERS) continue

            // The sheet separates names with either comma, padded by spaces.
            val names = value.split(',', '،')
                .map { it.trim() }
                .filter { it.isNotBlank() && it.lowercase() !in PLACEHOLDERS }
                .joinToString(", ")

            if (names.isNotBlank()) return names
        }

        return ""
    }

    // The sheet names the director as "کارگردان", occasionally "کارگردانان".
    private val DIRECTOR_LINE = Regex(
        "^\\s*(?:کارگردانان|کارگردان|Director)\\s*[:：]\\s*(.+)$",
        RegexOption.IGNORE_CASE
    )

    /**
     * Returns the director named by the info sheet, or an empty string when the
     * payload does not credit one.
     */
    fun director(raw: String?): String {
        val text = raw.orEmpty()
        if (text.isBlank()) return ""

        for (line in text.lineSequence()) {
            val value = DIRECTOR_LINE.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (value.isNotBlank() && value.lowercase() !in PLACEHOLDERS) {
                return value.replace(Regex("\\s+"), " ")
            }
        }

        return ""
    }

    // The sheet names the title in both languages, but the wording of that label
    // is not stable: "نام اصلی سریال", "نام پارسی انیمه", "نام اثر", "نام فیلم"
    // and a bare "نام" all appear, and they are padded with characters Java's \s
    // does not treat as whitespace at all.
    private const val GAP =
        "[\\s\\u00A0\\u2000-\\u200A\\u202F\\u205F\\u200B\\u200C\\u200D\\u200E\\u200F\\u2066-\\u2069\\uFEFF]*"

    // "نام" also hides inside words such as "برنامه", so a label only counts when
    // no letter precedes it and at most one short word sits between it and the
    // colon. Otherwise a prose line like "وضعیت برنامه: ..." reads as a name.
    private const val NAME_HEAD = "(?<![\\p{L}])نام"

    private val PERSIAN_TITLE_LINE = Regex(
        "$NAME_HEAD$GAP(?:پارسی|فارسی)[^:：\\n]{0,24}[:：]$GAP(.+)"
    )
    private val ORIGINAL_TITLE_LINE = Regex(
        "$NAME_HEAD$GAP(?:اصلی|انگلیسی|لاتین)[^:：\\n]{0,24}[:：]$GAP(.+)"
    )
    private val PLAIN_TITLE_LINE = Regex(
        "$NAME_HEAD$GAP(?:[^\\s:：]{1,12}$GAP)?[:：]$GAP(.+)"
    )

    private val BIDI_CONTROLS = Regex("[\\u200B-\\u200F\\u2066-\\u2069\\uFEFF]")
    private val LOOSE_SPACES = Regex("[\\s\\u00A0\\u2000-\\u200A\\u202F\\u205F]+")

    /**
     * The Latin name the info sheet publishes, or an empty string when the entry
     * carries none. Together with [persianTitle] this is what lets the app switch
     * between the two spellings without the viewer retyping either one.
     */
    fun originalTitle(raw: String?): String =
        firstLabeled(ORIGINAL_TITLE_LINE, raw) { value ->
            value.any { it in 'A'..'Z' || it in 'a'..'z' }
        }

    /**
     * The Persian name the info sheet publishes, or an empty string. Most entries
     * label it outright; the rest write only "نام فیلم:" or "نام اثر:", where the
     * translated name still stands out by the script it is spelled in.
     */
    fun persianTitle(raw: String?): String =
        firstLabeled(PERSIAN_TITLE_LINE, raw, ::isPersianScript)
            .ifBlank { firstLabeled(PLAIN_TITLE_LINE, raw, ::isPersianScript) }

    private fun isPersianScript(value: String): Boolean = TextUtils.isRtl(value)

    /** First line matching [line], with its label removed and spaces collapsed. */
    private fun firstLabeled(
        line: Regex,
        raw: String?,
        valid: (String) -> Boolean = { true }
    ): String {
        val text = raw.orEmpty()
        if (text.isBlank()) return ""

        for (candidate in text.lineSequence()) {
            val value = line.find(candidate)
                ?.groupValues
                ?.getOrNull(1)
                .orEmpty()
                .replace(BIDI_CONTROLS, "")
                .replace(LOOSE_SPACES, " ")
                .trim()
            if (value.isNotBlank() && value.lowercase() !in PLACEHOLDERS && valid(value)) {
                return value
            }
        }
        return ""
    }

    /**
     * Returns the story summary with the metadata noise stripped out, or an
     * empty string when the payload carries no real synopsis.
     */
    fun synopsis(raw: String?): String {
        val text = raw?.trim().orEmpty()
        if (text.lowercase() in PLACEHOLDERS) return ""

        val heading = SYNOPSIS_HEADINGS.firstOrNull { text.contains(it, ignoreCase = true) }
        val body = if (heading != null) {
            text.substringAfter(heading).trim().removePrefix(":").trim()
        } else {
            firstStoryParagraph(text)
        }
        if (body.isBlank()) return ""

        // Some entries list nothing but the available resolutions; showing
        // "کیفیت 480----720----1080" as the story would be misleading.
        if (isMetadataNoise(body)) return ""

        // Cut the trailing promo lines that some entries append after the story.
        var cutoff = body.length
        for (marker in TRAILING_HEADINGS) {
            val index = body.indexOf(marker, ignoreCase = true)
            if (index in 0 until cutoff) cutoff = index
        }

        return body.substring(0, cutoff)
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim(':')
            .trim()
    }

    /**
     * True when the text carries no story at all and only repeats the
     * quality/size labels from the info sheet.
     */
    private fun isMetadataNoise(body: String): Boolean {
        val otherLetters = body.filter { it.isLetter() && it !in "کیفیتحجمزمانصوت" }
        return otherLetters.isEmpty() && body.any { it.isDigit() }
    }

    /**
     * Without a story heading, the first paragraph that is not a
     * "label: value" metadata line is the closest thing to a synopsis.
     */
    private fun firstStoryParagraph(text: String): String {
        return text.split(Regex("\\n\\s*\\n"))
            .map { it.trim() }
            .firstOrNull { paragraph ->
                paragraph.isNotEmpty() &&
                    !paragraph.contains(":") &&
                    !paragraph.contains("：") &&
                    paragraph.lowercase() !in PLACEHOLDERS
            }
            .orEmpty()
    }
}
