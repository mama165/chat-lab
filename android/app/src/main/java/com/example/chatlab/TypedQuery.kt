package com.example.chatlab

/** A number of people read in the search box ("2 personnes", "sans personne"), and the text left once it is out. */
data class TypedPeople(val people: People?, val rest: String, val word: String?)

object TypedPeoples {
    private const val WORD = "(?<![a-z0-9])"
    private const val END = "(?![a-z0-9])"
    private val NONE = Regex("$WORD(?:sans|aucune|aucun|zero)\\s+(?:personne|personnes|visage|visages|gens)$END")
    private val ONE = Regex("$WORD(?:1|un|une)\\s+(?:personne|visage)$END")
    private val MANY = Regex("$WORD(?:[2-9]|[1-9]\\d+|deux|trois|quatre|cinq|six|sept|huit|neuf|dix|plusieurs)\\s+(?:personnes|visages|gens)$END")

    fun parse(text: String): TypedPeople {
        val folded = TypedDates.fold(text)
        for ((regex, people) in listOf(NONE to People.NONE, ONE to People.ONE, MANY to People.MANY)) {
            val found = regex.find(folded) ?: continue
            val word = text.substring(found.range.first, found.range.last + 1)
            return TypedPeople(people, tidy(text.removeRange(found.range.first, found.range.last + 1)), word)
        }
        return TypedPeople(null, tidy(text), null)
    }

    private fun tidy(text: String) = text.replace(Regex("\\s+"), " ").trim()
}

/** What the search box says: a date, a number of people, and the rest, which describes the photo. */
data class TypedQuery(
    val range: DateRange?,
    val dateWord: String?,
    val people: People?,
    val peopleWord: String?,
    val rest: String,
    /** The folder named ("pris par moi" → Camera), as the library calls it only once resolved; see [TypedFolders]. */
    val folder: Origin? = null,
) {
    companion object {
        /**
         * [folders] are the folders of the library: a folder named in the text counts only if the library has it, with the
         * name it gives it. Without them (null), the name is taken as it is read.
         */
        fun parse(text: String, time: When, folders: Collection<Origin>? = null): TypedQuery {
            val read = TypedFolders.parse(text)
            val named = if (folders == null) read else {
                val resolved = TypedFolders.resolve(read.folder, folders)
                if (resolved == null) TypedFolder(null, text, null, null) else read.copy(folder = resolved)
            }
            val date = TypedDates.parse(named.rest, time)
            val people = TypedPeoples.parse(date.rest)
            return TypedQuery(date.range, date.word, people.people, people.word, people.rest, named.folder)
        }
    }
}

/** The filters once a number of people is typed: the one chosen before is removed, and nothing comes back. */
fun Filters.replacedByTypedPeople(people: People?): Filters = if (people == null) this else copy(people = People.ANY)

/** The filters with the people typed in the search box, for the results. */
fun Filters.withTypedPeople(people: People?): Filters = if (people == null) this else copy(people = people)

/** The search box once the people are chosen in the sheet: the words typed leave it, since the choice replaces them. */
fun queryAfterSheetPeople(query: String, peopleChosen: Boolean): String {
    if (!peopleChosen) return query
    val typed = TypedPeoples.parse(query)
    return if (typed.people != null) typed.rest else query
}
