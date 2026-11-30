package com.example.chatlab

/** The last searches, from the most recent to the oldest, without duplicates. */
object RecentSearches {
    const val MAX = 8

    /**
     * Adds a search at the top. Searches that are too short are not kept, and neither is a file name: looking one
     * file up is a one-off search, and its long generated name would fill the list.
     */
    fun add(list: List<String>, query: String, max: Int = MAX): List<String> {
        val clean = query.trim().replace(Regex("\\s+"), " ")
        if (clean.length < 2 || SearchResults.isFileName(clean)) return list
        val key = Library.fold(clean)
        return (listOf(clean) + list.filter { Library.fold(it) != key }).take(max)
    }

    /** Removes a search from the list, exactly as it was kept. */
    fun remove(list: List<String>, query: String): List<String> = list.filter { it != query }

    fun encode(list: List<String>): String = list.joinToString("\n")

    /** Reads the saved list. File names saved by an older version are dropped here, so they leave the list at once. */
    fun decode(text: String?): List<String> =
        text.orEmpty().split("\n").map { it.trim() }.filter { it.isNotEmpty() && !SearchResults.isFileName(it) }
}
