package com.example.chatlab

import android.content.Context
import org.json.JSONObject
import kotlin.math.sqrt

/** How a short query (one to three words) becomes a vector: alone, wrapped in « une photo de », or both averaged. */
enum class ShortQueryMode(val label: String) {
    PLAIN("Mot seul"),
    PHOTO("« une photo de »"),
    BOTH("Les deux"),
}

object QueryTemplates {
    private const val KEY = "short_query_mode"
    private const val MAX_WORDS = 3

    fun isShort(query: String): Boolean {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.size in 1..MAX_WORDS
    }

    /** "chat" -> "une photo de chat", "arbre" -> "une photo d'arbre". */
    fun wrap(query: String): String {
        val text = query.trim().lowercase()
        val first = text.firstOrNull()?.lowercaseChar() ?: return text
        val elide = first in "aeiouyhàâäéèêëîïôöùûü"
        return if (elide) "une photo d'$text" else "une photo de $text"
    }

    /** The sum of two vectors, scaled back to length 1 so the scores stay comparable. */
    fun combine(a: FloatArray, b: FloatArray): FloatArray {
        val sum = FloatArray(a.size) { a[it] + b[it] }
        val norm = sqrt(sum.sumOf { (it * it).toDouble() }).toFloat()
        return if (norm == 0f) sum else FloatArray(sum.size) { sum[it] / norm }
    }

    fun parse(name: String?): ShortQueryMode =
        ShortQueryMode.entries.firstOrNull { it.name == name } ?: ShortQueryMode.PLAIN

    fun mode(context: Context): ShortQueryMode =
        parse(context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY, null))

    fun setMode(context: Context, mode: ShortQueryMode) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
    }

    /** The vector of a query for each variant; a long query is always plain. */
    fun variants(context: Context, query: String): Map<ShortQueryMode, FloatArray> {
        val plain = TextModels.vectorFor(context, query)
        if (!isShort(query)) return mapOf(ShortQueryMode.PLAIN to plain)
        val photo = TextModels.vectorFor(context, wrap(query))
        return mapOf(
            ShortQueryMode.PLAIN to plain,
            ShortQueryMode.PHOTO to photo,
            ShortQueryMode.BOTH to combine(plain, photo),
        )
    }

    fun vector(context: Context, query: String, mode: ShortQueryMode): FloatArray =
        variants(context, query)[mode] ?: variants(context, query).getValue(ShortQueryMode.PLAIN)

    /** Top-10 photo ids of a ranking. */
    fun topIds(scored: List<Match>, n: Int = 10): List<String> = scored.take(n).map { it.entry.id }

    fun overlap(a: List<String>, b: List<String>): Int = a.toSet().intersect(b.toSet()).size

    /** The journal line of a short query: how much the variants agree and what scores they give. */
    fun measure(entries: List<LibraryEntry>, variants: Map<ShortQueryMode, FloatArray>): JSONObject {
        val ranked = variants.mapValues { (_, v) -> Library.rankDescription(entries, v, Place.ALL, null) }
        val plainTop = topIds(ranked.getValue(ShortQueryMode.PLAIN))
        val out = JSONObject()
        ranked.forEach { (mode, list) ->
            val top = list.take(10)
            out.put(
                mode.name,
                JSONObject()
                    .put("overlapWithPlain", overlap(plainTop, topIds(list)))
                    .put("best", "%.3f".format(top.firstOrNull()?.score ?: 0f))
                    .put("meanTop10", "%.3f".format(if (top.isEmpty()) 0f else top.sumOf { (it.score ?: 0f).toDouble() }.toFloat() / top.size))
                    .put("aboveCloseFloor", Library.aboveThreshold(list, Resemblance.CLOSE.floor, Resemblance.CLOSE.margin).size)
                    .put("aboveNormalFloor", Library.aboveThreshold(list, Resemblance.NORMAL.floor, Resemblance.NORMAL.margin).size),
            )
        }
        return out
    }
}
