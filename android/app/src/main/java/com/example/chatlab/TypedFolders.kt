package com.example.chatlab

/**
 * A folder named in the search box ("pris par moi", "capture d'écran"): it filters the photos to that folder, like a date
 * or a number of people typed there. The words stay in the box; [rest] is the text left for the comparison with the photos.
 */
data class TypedFolder(val folder: String?, val rest: String, val word: String?, val range: IntRange?)

object TypedFolders {
    private const val WORD = "(?<![a-z0-9])"
    private const val END = "(?![a-z0-9])"

    /** The expressions of each folder, read without accents and in lower case. */
    private val CAMERA = Regex("$WORD(?:prise?s? par moi|mes photos|avec mon telephone|de mon telephone|camera)$END")
    private val SCREENSHOTS = Regex("$WORD(?:captures? d'ecrans?|screenshots?|copies? d'ecrans?)$END")

    const val CAMERA_FOLDER = "Camera"
    const val SCREENSHOTS_FOLDER = "Screenshots"

    /** The first folder named in [text], and the text without its words. */
    fun parse(text: String): TypedFolder {
        val folded = TypedDates.fold(text)
        for ((regex, folder) in listOf(CAMERA to CAMERA_FOLDER, SCREENSHOTS to SCREENSHOTS_FOLDER)) {
            val found = regex.find(folded) ?: continue
            val range = found.range.first..found.range.last
            return TypedFolder(folder, tidy(text.removeRange(range)), text.substring(range), range)
        }
        return TypedFolder(null, tidy(text), null, null)
    }

    private fun tidy(text: String) = text.replace(Regex("\\s+"), " ").trim()

    /** The name the library gives to that folder ("Camera"), when it has it; null when no photo comes from there. */
    fun resolve(folder: String?, available: Collection<String>): String? =
        folder?.let { wanted -> available.firstOrNull { it.equals(wanted, ignoreCase = true) } }
}

/** How a folder is called on screen, and its icon: « 📷 Caméra », « 🖼 Captures d'écran ». */
object FolderNames {
    fun isCamera(name: String) = name.equals(TypedFolders.CAMERA_FOLDER, ignoreCase = true)
    fun isScreenshots(name: String) = name.equals(TypedFolders.SCREENSHOTS_FOLDER, ignoreCase = true)

    fun display(name: String): String = when {
        isCamera(name) -> "Caméra"
        isScreenshots(name) -> "Captures d'écran"
        else -> name
    }

    fun chipLabel(name: String): String = when {
        isCamera(name) -> "$CAMERA_ICON Caméra"
        isScreenshots(name) -> "$SCREENSHOT_ICON Captures d'écran"
        else -> "$FOLDER_ICON $name"
    }

    const val CAMERA_ICON = "📷"
    const val SCREENSHOT_ICON = "🖼"
}

/** The filters once a folder is typed: the one chosen before is removed, and nothing comes back. */
fun Filters.replacedByTypedFolder(folder: String?): Filters = if (folder == null) this else copy(folders = emptySet())

/** The filters with the folder typed in the search box, for the results. */
fun Filters.withTypedFolder(folder: String?): Filters = if (folder == null) this else copy(folders = setOf(folder))

/** The search box once a folder is chosen in the sheet: the words typed leave it, since the choice replaces them. */
fun queryAfterSheetFolder(query: String, folderChosen: Boolean): String {
    if (!folderChosen) return query
    val typed = TypedFolders.parse(query)
    return if (typed.folder != null) typed.rest else query
}
