package com.example.chatlab

/** The text of the dictation: what the recogniser writes is put in the shape the search reads. */
object DictationText {
    private val NUMBERS = mapOf(
        "deux" to "2", "trois" to "3", "quatre" to "4", "cinq" to "5", "six" to "6", "sept" to "7", "huit" to "8",
        "neuf" to "9", "dix" to "10",
    )
    private val BEFORE_PEOPLE = Regex("(?<![\\p{L}\\p{N}])(deux|trois|quatre|cinq|six|sept|huit|neuf|dix)(\\s+(?:personnes|visages|gens))(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)

    // The recogniser often hears "2" as "de": « de personnes » is read as « 2 personnes ».
    private val MISHEARD = Regex("(?<![\\p{L}\\p{N}])de(\\s+(?:personnes|visages))(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)

    /** "gaufre deux personnes" becomes "gaufre 2 personnes". */
    fun normalize(text: String): String {
        val digits = BEFORE_PEOPLE.replace(text) { NUMBERS.getValue(it.groupValues[1].lowercase()) + it.groupValues[2] }
        return MISHEARD.replace(digits) { "2" + it.groupValues[1] }.trim()
    }

    /** The box with a phrase added at its end: what the person typed meanwhile is kept. */
    fun append(box: String, phrase: String): String =
        if (phrase.isBlank()) box else (box.trimEnd() + " " + phrase.trim()).trim()
}
