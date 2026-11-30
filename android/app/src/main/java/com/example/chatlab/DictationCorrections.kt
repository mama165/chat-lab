package com.example.chatlab

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * What the dictation has learned from the person's own corrections: a word the recognition writes wrong, and the word it
 * was changed into by hand ("gouffre" → "gaufre"). A correction becomes automatic only once it has been made
 * [THRESHOLD] times the same way, so a single change of mind teaches nothing. The book stays on the phone.
 */
class CorrectionBook(initial: Map<String, Entry> = emptyMap()) {
    data class Entry(val to: String, val count: Int)

    /** What [apply] changed: the new text, and each word replaced as (word heard, word written). */
    data class Applied(val text: String, val used: List<Pair<String, String>>)

    private val entries = LinkedHashMap(initial)

    /** The correction made once more, by hand. Gives true when the word is now corrected by itself. */
    @Synchronized
    fun learn(from: String, to: String): Boolean {
        val a = from.lowercase()
        val b = to.lowercase()
        if (!WordDiff.similar(a, b)) return false
        val known = entries[a]
        val entry = if (known != null && known.to == b) Entry(b, known.count + 1) else Entry(b, 1)
        entries[a] = entry
        return entry.count >= THRESHOLD
    }

    /** The person has put the heard word back, or asks to forget it: it is no longer corrected. */
    @Synchronized
    fun forget(from: String) {
        entries.remove(from.lowercase())
    }

    @Synchronized
    fun clear() = entries.clear()

    /** The word written instead of [word], if the correction is sure enough. */
    @Synchronized
    fun target(word: String): String? = entries[word.lowercase()]?.takeIf { it.count >= THRESHOLD }?.to

    /** Replaces, in a phrase that was just dictated, the words that were corrected by hand often enough. */
    @Synchronized
    fun apply(phrase: String): Applied {
        val used = mutableListOf<Pair<String, String>>()
        val text = phrase.split(" ").joinToString(" ") { word ->
            val to = target(word)
            if (to != null) {
                used += word to to
                to
            } else {
                word
            }
        }
        return Applied(text, used)
    }

    /** What is known, the most sure first, to show and to forget. */
    @Synchronized
    fun list(): List<Triple<String, String, Int>> =
        entries.map { (from, entry) -> Triple(from, entry.to, entry.count) }.sortedByDescending { it.third }

    @Synchronized
    fun toJson(): String {
        val array = JSONArray()
        entries.forEach { (from, e) -> array.put(JSONObject().put("from", from).put("to", e.to).put("count", e.count)) }
        return array.toString()
    }

    companion object {
        const val THRESHOLD = 2

        fun fromJson(json: String?): CorrectionBook {
            val map = LinkedHashMap<String, Entry>()
            runCatching {
                val array = JSONArray(json ?: "[]")
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    map[o.getString("from")] = Entry(o.getString("to"), o.getInt("count"))
                }
            }
            return CorrectionBook(map)
        }
    }
}

/** The book, on the phone. */
object CorrectionStore {
    private const val PREFS = "dictation_corrections"
    private const val KEY = "book"

    fun load(context: Context): CorrectionBook =
        CorrectionBook.fromJson(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

    fun save(context: Context, book: CorrectionBook) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, book.toJson()).apply()
    }
}

/** What a dictation teaches once it is over: compared with the text that stayed in the box. */
object VoiceLearning {
    data class Result(
        val diff: WordDiff.Result,
        /** Corrections made by hand, now (or still) counted: "gouffre → gaufre". */
        val learned: List<Pair<String, String>>,
        /** Corrections that were made by the book and put back by hand: forgotten. */
        val forgotten: List<String>,
    ) {
        val changed: Boolean get() = learned.isNotEmpty() || forgotten.isNotEmpty()
    }

    /**
     * [written] is the text added to the box by the dictation, [applied] the words the book had replaced (heard, written),
     * [textBefore] what the box held before, which is not the dictation's, and [final] what is in the box now.
     */
    fun learn(book: CorrectionBook, written: String, applied: List<Pair<String, String>>, textBefore: String, final: String): Result {
        val before = VoiceRelevance.words(textBefore).toMutableList()
        val remaining = VoiceRelevance.words(final).filter { !before.remove(it) }
        val diff = WordDiff.compareWords(VoiceRelevance.words(written), remaining)
        val learned = mutableListOf<Pair<String, String>>()
        val forgotten = mutableListOf<String>()
        for ((from, to) in diff.replaced) {
            val wasApplied = applied.firstOrNull { it.second.equals(from, ignoreCase = true) }
            if (wasApplied != null) {
                // The word the book wrote was changed again by hand: the book was wrong.
                book.forget(wasApplied.first)
                forgotten += wasApplied.first
            } else {
                book.learn(from, to)
                learned += from to to
            }
        }
        // A corrected word that has gone from the box without a replacement does not count against the book.
        return Result(diff, learned, forgotten)
    }
}
