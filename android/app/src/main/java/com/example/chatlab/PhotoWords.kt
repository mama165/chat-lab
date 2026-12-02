package com.example.chatlab

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * What the person taught the app about their photos:
 * - [words]: the words posed on a photo ("amies", "intérieur"), found by the search like the words of its description;
 * - [notFor]: the photos refused for a search ("gaufre"): they do not come back in its results.
 * A photo is known by its key (its address, or its path).
 */
data class PhotoWordBook(
    val words: Map<String, List<String>> = emptyMap(),
    val notFor: Map<String, Set<String>> = emptyMap(),
    /** The photos moved to the end of the results for a search (« Plus bas »): still there, but not before the others. */
    val lowered: Map<String, Set<String>> = emptyMap(),
    /** The photos said « OK » for a search: they come first when that search is made again. */
    val kept: Map<String, Set<String>> = emptyMap(),
    /** The photos put first by hand for a search (« Plus pertinent »): the last one put first comes first. */
    val top: Map<String, List<String>> = emptyMap(),
    /** The notches a photo was moved down by hand for a search (« Moins pertinent » of the Trier mode): one notch per press. */
    val down: Map<String, Map<String, Int>> = emptyMap(),
) {
    fun downSteps(query: String): Map<String, Int> = down[queryKey(query)].orEmpty()

    /** Moves a photo one notch down for this search. */
    fun withDown(query: String, key: String): PhotoWordBook {
        val k = queryKey(query)
        if (k.isEmpty()) return this
        val steps = down[k].orEmpty()
        return copy(down = down + (k to (steps + (key to (steps[key] ?: 0) + 1))))
    }

    /** Takes back one notch down. */
    fun withoutDown(query: String, key: String): PhotoWordBook {
        val k = queryKey(query)
        val steps = down[k].orEmpty()
        val left = (steps[key] ?: 0) - 1
        val rest = if (left > 0) steps + (key to left) else steps - key
        return copy(down = if (rest.isEmpty()) down - k else down + (k to rest))
    }

    /** Takes back a photo put first by hand, the way it was before. */
    fun withoutTop(query: String, key: String): PhotoWordBook {
        val k = queryKey(query)
        val left = top[k].orEmpty().filter { it != key }
        return copy(top = if (left.isEmpty()) top - k else top + (k to left))
    }

    /** Takes back a photo put last, the way it was before. */
    fun withoutLowered(query: String, key: String): PhotoWordBook {
        val k = queryKey(query)
        val left = lowered[k].orEmpty() - key
        return copy(lowered = if (left.isEmpty()) lowered - k else lowered + (k to left))
    }

    val isEmpty: Boolean get() = words.isEmpty() && notFor.isEmpty() && lowered.isEmpty() && kept.isEmpty() && top.isEmpty() && down.isEmpty()

    fun topKeys(query: String): List<String> = top[queryKey(query)].orEmpty()

    /** Puts a photo first for this search; the others keep their order behind it. */
    fun withTop(query: String, key: String): PhotoWordBook {
        val k = queryKey(query)
        if (k.isEmpty()) return this
        val list = listOf(key) + top[k].orEmpty().filter { it != key }
        return copy(top = top + (k to list))
    }

    fun keptKeys(query: String): Set<String> = kept[queryKey(query)].orEmpty()

    fun withKept(query: String, keys: Collection<String>): PhotoWordBook {
        val k = queryKey(query)
        if (k.isEmpty() || keys.isEmpty()) return this
        return copy(kept = kept + (k to (kept[k].orEmpty() + keys)))
    }

    fun loweredKeys(query: String): Set<String> = lowered[queryKey(query)].orEmpty()

    fun withLowered(query: String, keys: Collection<String>): PhotoWordBook {
        val k = queryKey(query)
        if (k.isEmpty() || keys.isEmpty()) return this
        return copy(lowered = lowered + (k to (lowered[k].orEmpty() + keys)))
    }

    private fun queryKey(query: String) = Library.fold(query).trim()

    fun wordsOf(key: String): List<String> = words[key].orEmpty()

    /** The photos refused for these words. */
    fun refusedKeys(query: String): Set<String> = notFor[queryKey(query)].orEmpty()

    fun isNotFor(query: String, key: String): Boolean = notFor[queryKey(query)]?.contains(key) == true

    /** True when every word of the query is found in a word of the photo. */
    fun matches(query: String, key: String): Boolean {
        val wanted = WordSearch.words(query)
        val own = words[key].orEmpty().map { Library.fold(it) }
        if (wanted.isEmpty() || own.isEmpty()) return false
        return wanted.all { word -> own.any { it.contains(word) } }
    }

    fun withNotFor(query: String, keys: Collection<String>): PhotoWordBook {
        val k = queryKey(query)
        if (k.isEmpty() || keys.isEmpty()) return this
        return copy(notFor = notFor + (k to (notFor[k].orEmpty() + keys)))
    }

    fun withWords(keys: Collection<String>, added: List<String>): PhotoWordBook {
        val clean = added.map { it.trim() }.filter { it.isNotEmpty() }
        if (keys.isEmpty() || clean.isEmpty()) return this
        var next = words
        for (key in keys) {
            val known = next[key].orEmpty()
            val merged = known + clean.filter { word -> known.none { Library.fold(it) == Library.fold(word) } }
            next = next + (key to merged)
        }
        return copy(words = next)
    }

    /** A photo takes back its place in a search it was refused for (the « Annuler » of the game). */
    fun withoutNotFor(query: String, keys: Collection<String>): PhotoWordBook {
        val k = queryKey(query)
        val left = notFor[k].orEmpty() - keys.toSet()
        return copy(notFor = if (left.isEmpty()) notFor - k else notFor + (k to left))
    }

    /** The words already used, the most used first: they come back as ideas in the card of words. */
    fun popularWords(max: Int = 12): List<String> =
        words.values.flatten().groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }.take(max)

    val wordCount: Int get() = words.values.flatten().map { Library.fold(it) }.toSet().size

    fun encode(): String {
        val w = JSONObject()
        words.forEach { (key, list) -> w.put(key, JSONArray(list)) }
        val n = JSONObject()
        notFor.forEach { (query, keys) -> n.put(query, JSONArray(keys.toList())) }
        val l = JSONObject()
        lowered.forEach { (query, keys) -> l.put(query, JSONArray(keys.toList())) }
        val kp = JSONObject()
        kept.forEach { (query, keys) -> kp.put(query, JSONArray(keys.toList())) }
        val tp = JSONObject()
        top.forEach { (query, keys) -> tp.put(query, JSONArray(keys)) }
        val dn = JSONObject()
        down.forEach { (query, steps) -> dn.put(query, JSONObject().also { o -> steps.forEach { (key, n) -> o.put(key, n) } }) }
        return JSONObject().put("words", w).put("notFor", n).put("lowered", l).put("kept", kp).put("top", tp).put("down", dn).toString()
    }

    companion object {
        fun decode(text: String?): PhotoWordBook {
            if (text.isNullOrBlank()) return PhotoWordBook()
            return try {
                val root = JSONObject(text)
                val w = root.optJSONObject("words") ?: JSONObject()
                val n = root.optJSONObject("notFor") ?: JSONObject()
                PhotoWordBook(
                    words = w.keys().asSequence().associateWith { key -> w.getJSONArray(key).let { a -> List(a.length()) { a.getString(it) } } },
                    notFor = n.keys().asSequence().associateWith { key -> n.getJSONArray(key).let { a -> List(a.length()) { a.getString(it) }.toSet() } },
                    lowered = root.optJSONObject("lowered")?.let { l ->
                        l.keys().asSequence().associateWith { key -> l.getJSONArray(key).let { a -> List(a.length()) { a.getString(it) }.toSet() } }
                    } ?: emptyMap(),
                    top = root.optJSONObject("top")?.let { t ->
                        t.keys().asSequence().associateWith { key -> t.getJSONArray(key).let { a -> List(a.length()) { a.getString(it) } } }
                    } ?: emptyMap(),
                    down = root.optJSONObject("down")?.let { d ->
                        d.keys().asSequence().associateWith { key -> d.getJSONObject(key).let { o -> o.keys().asSequence().associateWith { o.getInt(it) } } }
                    } ?: emptyMap(),
                    kept = root.optJSONObject("kept")?.let { k ->
                        k.keys().asSequence().associateWith { key -> k.getJSONArray(key).let { a -> List(a.length()) { a.getString(it) }.toSet() } }
                    } ?: emptyMap(),
                )
            } catch (e: Exception) {
                PhotoWordBook()
            }
        }
    }
}

/** The book, kept in the preferences of the application. */
object PhotoWordStore {
    private const val KEY = "photo_words"

    fun read(context: Context): PhotoWordBook =
        PhotoWordBook.decode(context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY, null))

    fun write(context: Context, book: PhotoWordBook) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putString(KEY, book.encode()).apply()
    }
}
