package com.example.chatlab

/**
 * Compares the words that were dictated with the words that stayed in the box, in order: which stayed, which were
 * removed, which were added by hand, and which were replaced by a word that looks like them ("gouffre" → "gaufre").
 * A word that is replaced by one that looks nothing like it counts as a removal and an addition: it is a change of mind,
 * not a mistake of the recognition.
 */
object WordDiff {
    data class Result(
        val kept: Int,
        val removed: List<String>,
        val typed: List<String>,
        val replaced: List<Pair<String, String>>,
    )

    /** The least resemblance (0 to 1) for two words to be taken for the same word heard wrong. */
    const val MIN_SIMILARITY = 0.5

    fun compare(spoken: String, finalText: String): Result =
        compareWords(VoiceRelevance.words(spoken), VoiceRelevance.words(finalText))

    fun compareWords(spoken: List<String>, final: List<String>): Result {
        val n = spoken.size
        val m = final.size
        // cost[i][j]: the cheapest way to turn the first i dictated words into the first j final words.
        val cost = Array(n + 1) { DoubleArray(m + 1) }
        for (i in 1..n) cost[i][0] = i.toDouble()
        for (j in 1..m) cost[0][j] = j.toDouble()
        for (i in 1..n) for (j in 1..m) {
            cost[i][j] = minOf(
                cost[i - 1][j] + 1,
                cost[i][j - 1] + 1,
                cost[i - 1][j - 1] + substitution(spoken[i - 1], final[j - 1]),
            )
        }
        var kept = 0
        val removed = mutableListOf<String>()
        val typed = mutableListOf<String>()
        val replaced = mutableListOf<Pair<String, String>>()
        var i = n
        var j = m
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && close(cost[i][j], cost[i - 1][j - 1] + substitution(spoken[i - 1], final[j - 1])) -> {
                    val a = spoken[i - 1]
                    val b = final[j - 1]
                    when {
                        a == b -> kept++
                        similar(a, b) -> replaced += a to b
                        else -> {
                            removed += a
                            typed += b
                        }
                    }
                    i--
                    j--
                }
                i > 0 && close(cost[i][j], cost[i - 1][j] + 1) -> removed += spoken[--i]
                else -> typed += final[--j]
            }
        }
        return Result(kept, removed.reversed(), typed.reversed(), replaced.reversed())
    }

    private fun close(a: Double, b: Double) = kotlin.math.abs(a - b) < 1e-9

    private fun substitution(a: String, b: String): Double = when {
        a == b -> 0.0
        similar(a, b) -> 1.0 - similarity(a, b)
        else -> 2.1 // more than removing and adding: the two words are not paired
    }

    /** Two different words that look alike: three letters or more, no digits, enough of the letters in common. */
    fun similar(a: String, b: String): Boolean =
        a != b && a.length >= 3 && b.length >= 3 && a.none { it.isDigit() } && b.none { it.isDigit() } &&
            similarity(a, b) >= MIN_SIMILARITY

    /** 1 for the same word (accents and case aside), towards 0 for words with nothing in common. */
    fun similarity(a: String, b: String): Double {
        val x = Library.fold(a)
        val y = Library.fold(b)
        if (x.isEmpty() || y.isEmpty()) return 0.0
        return 1.0 - levenshtein(x, y).toDouble() / maxOf(x.length, y.length)
    }

    private fun levenshtein(a: String, b: String): Int {
        var previous = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val current = IntArray(b.length + 1)
            current[0] = i
            for (j in 1..b.length) {
                current[j] = minOf(
                    previous[j] + 1,
                    current[j - 1] + 1,
                    previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1,
                )
            }
            previous = current
        }
        return previous[b.length]
    }
}
