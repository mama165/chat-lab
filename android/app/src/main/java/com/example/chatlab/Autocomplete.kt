package com.example.chatlab

/** The end of a recent search offered in grey after what is typed: « gau » → « fre hier » for « gaufre hier ». */
object Autocomplete {
    /** The fewest letters typed before a suggestion is offered. */
    const val MIN_TYPED = 2

    /**
     * The rest of the most recent search that starts with [typed] (case aside), or null: nothing typed yet, a single letter,
     * a search that is already complete, or no recent search that begins this way. [recents] is the most recent first.
     */
    fun suggest(typed: String, recents: List<String>): String? {
        if (typed.trim().length < MIN_TYPED) return null
        val start = typed.trimStart()
        val hit = recents.firstOrNull { it.length > start.length && it.startsWith(start, ignoreCase = true) } ?: return null
        return hit.substring(start.length)
    }
}
