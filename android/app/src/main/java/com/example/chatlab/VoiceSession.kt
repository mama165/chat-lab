package com.example.chatlab

import android.content.Context
import org.json.JSONObject

/**
 * What happened during one dictation, for the diagnostics: how long it took, what the memory did (native heap and
 * process), what was heard, what the person corrected by hand, and what the search found with the final text. It
 * writes nothing itself: [summary] gives the numbers, [VoiceJournal] puts them in the journal.
 *
 * The relevance cannot be known for sure (nobody tells the app what was meant); it is read from signs: words kept as
 * they were heard, words changed by hand, and whether the final search found photos.
 */
class VoiceSession(
    private val nativeMb: () -> Long,
    private val processMb: () -> Long,
    private val now: () -> Long = System::currentTimeMillis,
    /** The text model's calls begun so far, and whether it is in memory: its load and first call weigh hundreds of MB. */
    private val encodes: () -> Int = { 0 },
    private val textModelLoaded: () -> Boolean = { false },
    /** The text of the box when the listening began: what was there before is not the dictation's. */
    val textBefore: String = "",
) {
    private val startedAt = now()
    private val nativeAtStart = nativeMb()
    private var nativePeak = nativeAtStart
    private var processPeak = processMb()
    private var firstWordAt = 0L
    private var partials = 0
    private val phrases = mutableListOf<String>()
    private var endedAt = 0L
    private var endReason = ""
    private var finalText = ""
    private var nativeAtEnd = nativeAtStart
    private var found: Int? = null
    private val encodesAtStart = encodes()
    private val textLoadedAtStart = textModelLoaded()
    private var lastText = ""
    private val applied = mutableListOf<Pair<String, String>>()
    private var closed = false
    private val quiet = mutableListOf<Long>()
    private val allNative = mutableListOf<Long>()
    private val timeline = mutableListOf<Triple<Long, Long, Int>>()

    /** A sample of the memory, taken at each event of the dictation: the highest values are kept. */
    @Synchronized
    private fun sample() {
        val native = nativeMb()
        val calls = encodes() - encodesAtStart
        nativePeak = maxOf(nativePeak, native)
        processPeak = maxOf(processPeak, processMb())
        allNative += native
        // Without any call of the text model since the start, what the memory does belongs to the dictation alone.
        // The median is kept, not the peak: the search that follows each phrase makes short peaks of its own.
        if (calls == 0 && textLoadedAtStart) quiet += native
        // One line of the timeline: when, the native memory, the text model's calls. At most 60, one every second or so.
        if (timeline.size < MAX_POINTS) timeline += Triple(now() - startedAt, native, calls)
    }

    /** A measure taken on a timer while the microphone is open, so that the memory is seen even when nothing is said. */
    fun tick() = sample()

    /** The text of the search box, as long as it is not blank: the last one seen is what the dictation led to. */
    fun text(current: String) {
        if (current.isNotBlank()) lastText = current
    }

    val lastQuery: String get() = lastText

    fun partial() {
        partials++
        sample()
    }

    /** A phrase was added to the box. [used] are the words the book of corrections changed in it (heard, written). */
    fun phrase(text: String, used: List<Pair<String, String>> = emptyList()) {
        if (phrases.isEmpty()) firstWordAt = now()
        phrases += text
        applied += used
        sample()
    }

    /** What the dictation wrote in the box, in order. */
    val written: String get() = phrases.joinToString(" ")

    /** The corrections of the book that were used during this dictation: (heard, written). */
    val appliedCorrections: List<Pair<String, String>> get() = applied.toList()

    /** True the first time, false afterwards: a dictation is closed (learned from, written to the journal) once. */
    @Synchronized
    fun markClosed(): Boolean = if (closed) false else { closed = true; true }

    /** The listening is over: [reason] is "stop", "idle", "error", "leave" or "end"; [text] is the box at that moment. */
    fun end(reason: String, text: String) {
        sample()
        endedAt = now()
        endReason = reason
        // The box can be empty at the end (the person cleared it, or left the screen): the last text seen counts then.
        if (text.isNotBlank()) lastText = text
        finalText = lastText
        nativeAtEnd = nativeMb()
    }

    /** The number of photos the search found with the final text, once known. */
    fun result(count: Int) {
        found = count
    }

    val spoken: String get() = phrases.joinToString(" ")

    fun summary(): JSONObject {
        val spokenWords = words(spoken)
        val kept = VoiceRelevance.kept(spoken, finalText)
        return JSONObject()
            .put("reason", endReason)
            .put("ms", endedAt - startedAt)
            .put("firstWordMs", if (firstWordAt == 0L) -1L else firstWordAt - startedAt)
            .put("phrases", phrases.size)
            .put("partials", partials)
            .put("spoken", spoken)
            .put("finalText", finalText)
            .put("spokenWords", spokenWords.size)
            .put("keptWords", kept)
            .put("keptPercent", VoiceRelevance.percent(spoken, finalText))
            .put("editedByHand", spokenWords.isNotEmpty() && kept < spokenWords.size)
            .put("found", found ?: -1)
            .put("nativeStartMb", nativeAtStart)
            .put("nativePeakMb", nativePeak)
            .put("nativeEndMb", nativeAtEnd)
            .put("nativeGrowthMb", nativeAtEnd - nativeAtStart)
            .put("processPeakMb", processPeak)
            // The dictation's own weight: only when the text model was already loaded and was not called meanwhile.
            .put("textModelLoadedAtStart", textLoadedAtStart)
            .put("textEncodes", encodes() - encodesAtStart)
            .put("nativeQuietGrowthMb", if (textLoadedAtStart && quiet.isNotEmpty()) median(quiet) - nativeAtStart else -1L)
            .put("nativeMedianMb", if (allNative.isEmpty()) -1L else median(allNative))
            .put("timeline", org.json.JSONArray().also { array ->
                timeline.forEach { (ms, native, calls) -> array.put(org.json.JSONArray().put(ms).put(native).put(calls)) }
            })
    }

    private companion object {
        const val MAX_POINTS = 60

        fun median(values: List<Long>): Long = values.sorted().let { it[it.size / 2] }
    }

    private fun words(text: String) = VoiceRelevance.words(text)
}

/** Signs of the relevance of what was heard: how much of it is still in the box after the person's own edits. */
object VoiceRelevance {
    fun words(text: String): List<String> =
        text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

    /** The number of spoken words that are still in the final text (each word counted once per occurrence). */
    fun kept(spoken: String, finalText: String): Int {
        val left = words(finalText).toMutableList()
        var count = 0
        for (word in words(spoken)) {
            if (left.remove(word)) count++
        }
        return count
    }

    /** The share of the spoken words that are kept, 0 to 100; 100 when nothing was spoken. */
    fun percent(spoken: String, finalText: String): Int {
        val total = words(spoken).size
        return if (total == 0) 100 else kept(spoken, finalText) * 100 / total
    }
}

/** Puts the dictation's measures in the journal, next to the search and memory events. */
object VoiceJournal {
    private fun mb() = android.os.Debug.getNativeHeapAllocatedSize() / (1024 * 1024)

    private fun processMb(): Long {
        val info = android.os.Debug.MemoryInfo()
        android.os.Debug.getMemoryInfo(info)
        return info.totalPss / 1024L
    }

    fun newSession(textBefore: String = ""): VoiceSession = VoiceSession(
        ::mb, ::processMb, encodes = TextModels::encodeStartCount, textModelLoaded = TextModels::isLoaded, textBefore = textBefore,
    )

    private fun nativePssMb(): Long {
        val info = android.os.Debug.MemoryInfo()
        android.os.Debug.getMemoryInfo(info)
        return info.nativePss / 1024L
    }

    fun nativePssNow(): Long = nativePssMb()

    /** The model read from the folder and loaded: how long, and the native memory it added. */
    fun modelLoaded(context: Context, ms: Long, nativeBeforeMb: Long, ok: Boolean, pssBeforeMb: Long = -1L) {
        Diagnostics.event(
            context,
            "voiceModelLoad",
            JSONObject()
                .put("ok", ok)
                .put("ms", ms)
                .put("nativeBeforeMb", nativeBeforeMb)
                .put("nativeAfterMb", mb())
                .put("addedMb", (mb() - nativeBeforeMb).coerceAtLeast(0L))
                .put("processMb", processMb())
                // The same, as Android counts it for the process (what the memory screen shows), and whether the text
                // model was in memory: while it loads, the native heap grows for another reason than Vosk.
                .put("nativePssBeforeMb", pssBeforeMb)
                .put("nativePssAfterMb", nativePssMb())
                .put("textModelLoaded", TextModels.isLoaded())
                .put("textEncodes", TextModels.encodeCount()),
        )
    }

    fun mbNow(): Long = mb()

    /** The search the dictation led to: the final text, the photos found, and the signs of the relevance. */
    fun writeResult(
        context: Context,
        session: VoiceSession,
        query: String,
        note: String = "",
        learning: VoiceLearning.Result? = null,
        bookSize: Int = -1,
    ) {
        Diagnostics.event(
            context,
            "voiceResult",
            JSONObject()
                .put("query", query)
                // What became of the words: kept, removed, added by hand, replaced by a word that looks alike.
                .put("typed", org.json.JSONArray(learning?.diff?.typed.orEmpty()))
                .put("removed", org.json.JSONArray(learning?.diff?.removed.orEmpty()))
                .put("replaced", org.json.JSONArray(learning?.diff?.replaced.orEmpty().map { "${it.first} → ${it.second}" }))
                .put("learned", org.json.JSONArray(learning?.learned.orEmpty().map { "${it.first} → ${it.second}" }))
                .put("forgotten", org.json.JSONArray(learning?.forgotten.orEmpty()))
                .put("appliedByBook", org.json.JSONArray(session.appliedCorrections.map { "${it.first} → ${it.second}" }))
                .put("bookSize", bookSize)
                .put("lastDictatedText", session.lastQuery)
                .put("note", note)
                .put("found", session.summary().getInt("found"))
                .put("keptPercent", session.summary().getInt("keptPercent"))
                .put("editedByHand", session.summary().getBoolean("editedByHand")),
        )
    }

    fun write(context: Context, session: VoiceSession) {
        Diagnostics.event(context, "voiceSession", session.summary())
    }
}
