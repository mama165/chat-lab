package com.example.chatlab

/**
 * A folder named in the search box ("pris par moi", "capture d'écran"): it filters the photos to that folder, like a date
 * or a number of people typed there. The words stay in the box; [rest] is the text left for the comparison with the photos.
 */
data class TypedFolder(val folder: Origin?, val rest: String, val word: String?, val range: IntRange?)

object TypedFolders {
    private const val WORD = "(?<![a-z0-9])"
    private const val END = "(?![a-z0-9])"

    /** The expressions of each folder, read without accents and in lower case. */
    private val CAMERA = Regex("$WORD(?:prise?s? par moi|mes photos|avec mon telephone|de mon telephone|camera)$END")
    private val SCREENSHOTS = Regex("$WORD(?:captures? d'ecrans?|screenshots?|copies? d'ecrans?)$END")

    /** The first folder named in [text], and the text without its words. */
    fun parse(text: String): TypedFolder {
        val folded = TypedDates.fold(text)
        for ((regex, folder) in listOf(CAMERA to Origin.CAMERA, SCREENSHOTS to Origin.SCREENSHOTS)) {
            val found = regex.find(folded) ?: continue
            val range = found.range.first..found.range.last
            return TypedFolder(folder, tidy(text.removeRange(range)), text.substring(range), range)
        }
        return TypedFolder(null, tidy(text), null, null)
    }

    private fun tidy(text: String) = text.replace(Regex("\\s+"), " ").trim()

    /** The origin named, if the library has photos from there; null otherwise: then the words are left in the search. */
    fun resolve(folder: Origin?, available: Collection<Origin>): Origin? = folder?.takeIf { it in available }
}

/** How a folder is called on screen, and its icon: « 📷 Caméra », « 🖼 Captures d'écran ». */
object FolderNames {
    fun chipLabel(origin: Origin): String = when (origin) {
        Origin.CAMERA -> "$CAMERA_ICON Caméra"
        Origin.SCREENSHOTS -> "$SCREENSHOT_ICON Captures d'écran"
        Origin.ANY -> ""
    }

    /** A folder of the library, in the folder filter: its icon when it is the camera or the screenshots. */
    fun chipLabel(name: String): String = when (Origin.fromName(name)) {
        Origin.CAMERA -> chipLabel(Origin.CAMERA)
        Origin.SCREENSHOTS -> chipLabel(Origin.SCREENSHOTS)
        Origin.ANY -> "$FOLDER_ICON $name"
    }

    const val CAMERA_ICON = "📷"
    const val SCREENSHOT_ICON = "🖼"
}

/** The filters once an origin is typed: the one chosen before is removed, and nothing comes back. */
fun Filters.replacedByTypedFolder(folder: Origin?): Filters = if (folder == null) this else copy(origin = Origin.ANY)

/** The filters with the origin typed in the search box, for the results. */
fun Filters.withTypedFolder(folder: Origin?): Filters = if (folder == null) this else copy(origin = folder)

/** The search box once a folder is chosen in the sheet: the words typed leave it, since the choice replaces them. */
fun queryAfterSheetFolder(query: String, folderChosen: Boolean): String {
    if (!folderChosen) return query
    val typed = TypedFolders.parse(query)
    return if (typed.folder != null) typed.rest else query
}
