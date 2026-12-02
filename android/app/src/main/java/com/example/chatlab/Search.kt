package com.example.chatlab

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Debug
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chatlab.ui.FilterTag
import com.example.chatlab.ui.PageHeader
import com.example.chatlab.ui.Palette
import com.example.chatlab.ui.PrimaryButton
import com.example.chatlab.ui.SectionLabel
import com.example.chatlab.ui.Segmented
import com.example.chatlab.ui.TabTitle
import com.example.chatlab.ui.TextDivider
import com.example.chatlab.ui.glow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius

/**
 * The state of the search, shared between the search screen and the Filtres page so that the
 * filters chosen there apply as soon as we come back.
 */
class SearchUiState {
    var query by mutableStateOf("")
    var filters by mutableStateOf(Filters())
    var shownExtra by mutableIntStateOf(0)
    /** How many photos per row: 1 to 4. */
    var perRow by mutableIntStateOf(PerRow.DEFAULT)
    /** Position, in the photos less close, of the last batch added (to highlight it). */
    var newFrom by mutableIntStateOf(-1)
    var ranked by mutableStateOf(emptyList<Match>())
    /** The filter sheet, which rises over the search. */
    var sheetOpen by mutableStateOf(false)
    /** The category the sheet opens on, and whether its calendar is open: set by each opening. */
    var sheetStart by mutableStateOf(SheetCategory.DATE)
    var sheetCalendar by mutableStateOf(false)
    /** The range the calendar starts on when it is not the one of the filters: a date typed in the search box. */
    var sheetRange by mutableStateOf<DateRange?>(null)
    /** Counts the openings, so that the sheet starts again on [sheetStart] each time. */
    var sheetRequest by mutableIntStateOf(0)

    /** Opens the sheet on a category. A tap on a pill opens its own category, the calendar on a date range. */
    fun openSheet(at: SheetCategory = SheetCategory.DATE, calendar: Boolean = false, range: DateRange? = null) {
        sheetStart = at
        sheetCalendar = calendar
        sheetRange = range
        sheetRequest++
        sheetOpen = true
    }
    /** Set when an analysis has just finished, until the user opens it. */
    var analysisDone by mutableStateOf(false)
    /** The list position and the last results, kept while the other tab is open. */
    val gridState = LazyGridState()
    var lastOutcome: SearchOutcome = SearchOutcome.EMPTY

    fun reset() {
        query = ""
        filters = Filters()
        sheetOpen = false
        shownExtra = 0
        newFrom = -1
        ranked = emptyList()
    }
}

/** Search tab: title and gear, field and filters, then the results. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: SearchUiState,
    entries: List<LibraryEntry>,
    loading: Boolean,
    onSettings: () -> Unit,
    onFilters: () -> Unit,
    modifier: Modifier = Modifier,
    onTop: Boolean = true,
    /** A photo of the results is not on the phone any more: told by its thumbnail or by the viewer. */
    onPhotoGone: (LibraryEntry) -> Unit = {},
) {
    val progress by AnalysisProgress.state.collectAsState()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    // The dictation: the box is the text. Each phrase heard is added at its end, so that what the person types
    // meanwhile is kept, and the listening goes on. The words being heard show under the field. Partial words do not
    // search: each search calls the text model.
    val dictation = remember { OfflineDictation(context) }
    val scope = rememberCoroutineScope()
    var listening by remember { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf("") }
    var heardAnything by remember { mutableStateOf(false) }
    var dictationNote by remember { mutableStateOf<String?>(null) }
    // The message about a cut (nothing heard, or an idle microphone) goes out by itself after a few seconds.
    var silenceNote by remember { mutableStateOf<String?>(null) }
    var keyboardNote by remember { mutableStateOf(false) }
    var dictated by remember { mutableStateOf("") }
    // The measures of the dictation in progress (memory, words heard), then those of the one that just ended, kept
    // until the search it led to has settled: its result goes to the journal too.
    var voice by remember { mutableStateOf<VoiceSession?>(null) }
    var voiceAwaiting by remember { mutableStateOf<VoiceSession?>(null) }
    var stopReason by remember { mutableStateOf("end") }
    // What the dictation has learned from the corrections made by hand (see CorrectionBook), kept on the phone.
    val corrections = remember { CorrectionStore.load(context) }
    // A word the book has just replaced: shown for a few seconds, with a way to put the heard word back.
    var correctionNote by remember { mutableStateOf<Pair<String, String>?>(null) }
    LaunchedEffect(correctionNote) {
        if (correctionNote != null) {
            delay(CORRECTION_NOTE_MS)
            correctionNote = null
        }
    }
    // The words typed that stand for a folder ("pris par moi") are explained for a few seconds, under the field.
    var explainNote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(explainNote) {
        if (explainNote != null) {
            delay(EXPLAIN_NOTE_MS)
            explainNote = null
        }
    }
    // The dictation is closed once: what the person changed by hand is learned, and the result goes to the journal.
    suspend fun closeVoice(session: VoiceSession, note: String) {
        if (!session.markClosed()) return
        withContext(Dispatchers.IO) {
            val learning = VoiceLearning.learn(
                corrections, session.written, session.appliedCorrections, session.textBefore, session.lastQuery,
            )
            if (learning.changed) CorrectionStore.save(context, corrections)
            VoiceJournal.writeResult(context, session, session.lastQuery, note, learning, corrections.list().size)
        }
    }
    fun finishVoice(reason: String) {
        val session = voice ?: return
        voice = null
        session.end(if (stopReason != "end") stopReason else reason, state.query)
        stopReason = "end"
        voiceAwaiting = session
        // Written off the main thread: the journal is a file.
        scope.launch(Dispatchers.IO) { VoiceJournal.write(context, session) }
    }
    DisposableEffect(Unit) { onDispose { dictation.release() } }
    // While the microphone is open, the text of the box is followed (the last one is what the dictation led to), and
    // the memory is measured every second, in the background.
    LaunchedEffect(state.query, listening, voiceAwaiting) { (voice ?: voiceAwaiting)?.text(state.query) }
    // After the dictation, the box is still followed for a while: a word changed by hand is what the book learns from.
    LaunchedEffect(voiceAwaiting) {
        val session = voiceAwaiting ?: return@LaunchedEffect
        var note = "left"
        try {
            delay(VOICE_FOLLOW_MS)
            note = "timeout"
        } finally {
            withContext(NonCancellable) { closeVoice(session, note) }
        }
    }
    LaunchedEffect(listening) {
        while (listening) {
            withContext(Dispatchers.Default) { voice?.tick() }
            delay(1000)
        }
    }
    // Only the search on top listens, and only while the app is in front: the microphone is never left open behind.
    LaunchedEffect(onTop) {
        if (!onTop) {
            stopReason = "leave"
            dictation.stop()
        }
    }
    DisposableEffect(context) {
        val lifecycle = (context as? androidx.lifecycle.LifecycleOwner)?.lifecycle
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                stopReason = "leave"
                dictation.stop()
            }
        }
        lifecycle?.addObserver(observer)
        onDispose { lifecycle?.removeObserver(observer) }
    }
    // The listening is stopped from the outside: by the search that a phrase has just started, or by the ✕ of the field.
    // With the ✕, the phrase still in flight is dropped, so that the cleared box stays empty.
    var dropPhrases by remember { mutableStateOf(false) }
    fun stopListening(reason: String) {
        if (!listening) return
        stopReason = reason
        dictation.stop()
    }
    fun startDictation() {
        scope.launch {
            preparing = true
            dictationNote = null
            silenceNote = null
            val problem = dictation.prepare()
            preparing = false
            if (problem != null) {
                dictationNote = problem
                return@launch
            }
            listening = true
            dropPhrases = false
            heard = ""
            heardAnything = false
            dictated = state.query
            stopReason = "end"
            // The dictation before this one is closed in the journal even if its search never settled.
            voiceAwaiting?.let { old -> scope.launch { closeVoice(old, "superseded") } }
            voice = VoiceJournal.newSession(state.query)
            voiceAwaiting = null
            dictation.start(
                onPartial = {
                    heard = it
                    voice?.partial()
                },
                onSegment = { phrase ->
                    if (!dropPhrases) {
                        // The words the person has already corrected by hand, often enough, are written the way they chose.
                        val fixed = corrections.apply(DictationText.normalize(phrase))
                        voice?.phrase(fixed.text, fixed.used)
                        fixed.used.lastOrNull()?.let { correctionNote = it }
                        heard = ""
                        heardAnything = true
                        val next = DictationText.append(state.query, fixed.text)
                        dictated = next
                        state.query = next
                        // The phrase has started a search: the listening ends here. To speak again, the microphone is tapped.
                        stopListening("search")
                    }
                },
                onEnd = {
                    listening = false
                    heard = ""
                    finishVoice("end")
                    if (!heardAnything && silenceNote == null) silenceNote = ListeningIdle.message(heardAnything = false)
                },
                onError = {
                    listening = false
                    heard = ""
                    finishVoice("error")
                    dictationNote = it
                },
            )
        }
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startDictation() else dictationNote = "Autorise le micro pour dicter la recherche."
    }
    // The listening is cut after a time without activity: the voice or the keyboard. Every word heard and every
    // correction by hand starts the count again, so the listening goes on while the person writes.
    LaunchedEffect(listening, heard, heardAnything, state.query) {
        if (listening) {
            delay(ListeningIdle.limitMs(heardAnything))
            silenceNote = ListeningIdle.message(heardAnything)
            stopReason = "idle"
            dictation.stop()
        }
    }
    LaunchedEffect(silenceNote) {
        if (silenceNote != null) {
            delay(ListeningIdle.NOTE_MS)
            silenceNote = null
        }
    }
    // A change of the box that the dictation did not make is a correction with the keyboard: the message says that
    // the listening goes on, then goes back to the words heard.
    LaunchedEffect(state.query) {
        if (listening && state.query != dictated) {
            keyboardNote = true
            delay(3500)
            keyboardNote = false
        }
    }
    // The results fade while words are being heard, until the phrase is finished and the new ones come.
    val resultsAlpha by animateFloatAsState(
        targetValue = if (listening && heard.isNotEmpty()) 0.35f else 1f,
        animationSpec = tween(200),
        label = "resultsAlpha",
    )
    val dictationMessage = when {
        preparing -> "Chargement de la dictée…"
        listening && keyboardNote -> "⌨️ Tu corriges au clavier, l'écoute continue"
        listening && heard.isNotEmpty() -> "« $heard »"
        correctionNote != null -> "« ${correctionNote!!.first} » corrigé en « ${correctionNote!!.second} »"
        explainNote != null -> explainNote
        listening -> "J'écoute…"
        else -> silenceNote ?: dictationNote
    }
    val query = state.query
    val queryKey = query.trim().lowercase()
    var queryVector by remember { mutableStateOf<FloatArray?>(null) }
    var modelError by remember { mutableStateOf<String?>(null) }
    var recents by remember { mutableStateOf(RecentStore.read(context)) }
    val time = remember(query, state.filters) { When(System.currentTimeMillis()) }
    // The place is chosen, but does not filter the results yet: see Filters.withoutPlace.
    val resultFilters = state.filters.withoutPlace()
    // A date typed in the box ("hier", "26 novembre 2026") filters the results; the rest is what gets compared.
    val typed = remember(query, time) { TypedQuery.parse(query, time) }
    val gridState = state.gridState

    // A new search or other filters start again from the beginning: neither photos less close, nor selection.
    LaunchedEffect(query, state.filters) {
        state.shownExtra = 0
        state.newFrom = -1
    }

    // The sentence becomes a vector once typing pauses, for the similar photos.
    LaunchedEffect(typed.rest) {
        queryVector = null
        modelError = null
        if (typed.rest.isNotBlank()) {
            SearchStages.begin()
            SearchStages.mark(context, "typed")
            delay(400)
            SearchStages.mark(context, "delay.end")
            try {
                queryVector = withContext(Dispatchers.Default) {
                    SearchStages.mark(context, "encode.start")
                    val variants = QueryTemplates.variants(context, typed.rest)
                    val mode = QueryTemplates.mode(context)
                    // The comparison of the variants goes to the journal, whichever one is used for the results.
                    if (variants.size > 1) {
                        Diagnostics.event(
                            context,
                            "queryTemplates",
                            JSONObject()
                                .put("query", typed.rest)
                                .put("mode", mode.name)
                                .put("variants", QueryTemplates.measure(entries, variants)),
                        )
                    }
                    (variants[mode] ?: variants.getValue(ShortQueryMode.PLAIN)).also { SearchStages.mark(context, "encode.end") }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                modelError = error.message ?: error.javaClass.simpleName
            }
        }
    }
    // The vector whose ranking is in state.ranked: until it matches the current vector, the search is still running.
    var rankedFor by remember { mutableStateOf<FloatArray?>(null) }
    // The photos already scored for rankedFor. While the sentence stays the same, a change of the library
    // scores only the new photos: the search does not start again, so it does not flicker during an analysis.
    var rankedIds by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(queryVector, entries) {
        val vector = queryVector
        val sameQuery = vector != null && rankedFor === vector
        if (!sameQuery) rankedFor = null
        if (vector == null) {
            state.ranked = emptyList()
            rankedIds = emptySet()
            return@LaunchedEffect
        }
        val fresh = IncrementalRanking.photosToScore(entries, rankedIds, sameQuery)
        if (sameQuery && fresh.isEmpty()) return@LaunchedEffect
        // The timing goes to the journal from the background thread: writing it on the main thread would be a violation.
        val found = withContext(Dispatchers.Default) {
            val started = System.currentTimeMillis()
            SearchStages.mark(context, "rank.start")
            val scored = Library.rankDescription(fresh, vector, Place.ALL, null)
            SearchStages.mark(context, "rank.end")
            Diagnostics.event(
                context,
                "searchRank",
                JSONObject()
                    .put("ms", System.currentTimeMillis() - started)
                    .put("photos", fresh.size)
                    .put("found", scored.size)
                    .put("incremental", sameQuery)
                    // The scores at the top of the ranking, and how many photos each bar lets through: what the
                    // threshold of the results is tuned with.
                    .put("best", scored.firstOrNull()?.score?.let { "%.3f".format(it) } ?: "")
                    .put("top", org.json.JSONArray(scored.take(12).map { "%.3f".format(it.score ?: 0f) }))
                    .put(
                        "aboveFloor",
                        JSONObject().also { counts ->
                            Resemblance.entries.forEach { level ->
                                counts.put(level.name, Library.aboveThreshold(scored, level.floor, level.margin).size)
                            }
                        },
                    )
                    // Memory at each search: the native part (models) and the Java part (the library).
                    .put("nativeMb", android.os.Debug.getNativeHeapAllocatedSize() / (1024 * 1024))
                    .put("javaMb", (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024))
                    // Thumbnails on screen: their pixels, in native memory, and how many there are.
                    .put("thumbMb", ThumbStats.megabytes())
                    .put("thumbs", ThumbStats.count()),
            )
            scored
        }
        state.ranked = if (sameQuery) IncrementalRanking.merge(state.ranked, found) else found
        rankedIds = if (sameQuery) rankedIds + fresh.map { it.id } else entries.map { it.id }.toSet()
        rankedFor = vector
    }
    val pending = rankingPending(typed.rest.isBlank(), modelError != null, queryVector, rankedFor)
    var timedOut by remember { mutableStateOf(false) }
    LaunchedEffect(pending, queryKey) {
        timedOut = false
        if (pending) {
            delay(SEARCH_LIMIT_MS)
            timedOut = true
            withContext(Dispatchers.IO) {
                Diagnostics.event(context, "searchTimeout", JSONObject().put("limitMs", SEARCH_LIMIT_MS).put("photos", entries.size))
            }
        }
    }
    val waiting = waitingFor(pending, timedOut)

    // The results follow the typing once it pauses, and they are computed off the main thread: the letters
    // appear at once, and typing does not wait for the whole library to be searched.
    var searchQuery by remember { mutableStateOf(query) }
    LaunchedEffect(query) {
        delay(250)
        searchQuery = query
    }
    val searchKey = searchQuery.trim().lowercase()
    // The folders of the library: « pris par moi » and « capture d'écran » count only if the library has the folder.
    val origins = remember(entries) { entries.map { Origin.of(it) }.toSet() }
    val searchTyped = remember(searchQuery, time, origins) { TypedQuery.parse(searchQuery, time, origins) }
    val searchFilters = resultFilters.withTypedDate(searchTyped.range).withTypedPeople(searchTyped.people)
        .withTypedFolder(searchTyped.folder)
    // A date typed replaces the date chosen before, for good: removing the words later restores no date.
    LaunchedEffect(searchTyped.range) {
        if (searchTyped.range != null) state.filters = state.filters.replacedByTyped(searchTyped.range)
    }
    // A date chosen in the sheet replaces the one typed: its words leave the search box.
    LaunchedEffect(state.filters.date) {
        state.query = queryAfterSheetDate(state.query, state.filters.date.isActive, time)
    }
    // The same for the people: typed, they replace the ones chosen before; chosen, they replace the ones typed.
    LaunchedEffect(searchTyped.people) {
        if (searchTyped.people != null) state.filters = state.filters.replacedByTypedPeople(searchTyped.people)
    }
    LaunchedEffect(state.filters.people) {
        state.query = queryAfterSheetPeople(state.query, state.filters.people != People.ANY)
    }
    // And for the folder: typed, it replaces the ones chosen before; chosen (in the sheet, or by the bubble), it replaces
    // the words typed.
    LaunchedEffect(searchTyped.folder) {
        if (searchTyped.folder != null) state.filters = state.filters.replacedByTypedFolder(searchTyped.folder)
        // Said once the folder is understood, and only when the words are not already its name.
        val found = TypedFolders.parse(searchQuery)
        if (searchTyped.folder != null && found.word != null && TypedFolders.needsExplaining(found.word, searchTyped.folder)) {
            explainNote = TypedFolders.explanation(found.word, searchTyped.folder)
        }
    }
    LaunchedEffect(state.filters.origin) {
        state.query = queryAfterSheetFolder(state.query, state.filters.origin != Origin.ANY)
    }
    // What the person taught the app: the words posed on photos, and the photos refused for a search (the swipe game).
    var book by remember { mutableStateOf(PhotoWordStore.read(context)) }
    var game by remember { mutableStateOf<LibraryEntry?>(null) }
    val outcome by produceState(state.lastOutcome, entries, searchTyped.rest, state.ranked, searchFilters, state.shownExtra, time, book) {
        value = withContext(Dispatchers.Default) {
            SearchStages.mark(context, "outcome.start")
            SearchResults.compute(entries, searchTyped.rest, state.ranked, searchFilters, state.shownExtra, time, book) {
                SearchStages.mark(context, it)
            }.also { SearchStages.mark(context, "outcome.end") }
        }
        state.lastOutcome = value
    }
    // « Aucune photo » comes only once the result has stayed empty for a moment: the ranking and the list of results are
    // not ready at the same instant, and a word typed halfway has no result. Until then, grey tiles stand in its place.
    val emptyNow = isEmptyNow(loading, query.isBlank(), waiting, outcome.isEmpty)
    var emptySettled by remember { mutableStateOf(false) }
    LaunchedEffect(emptyNow, queryKey) {
        emptySettled = false
        if (emptyNow) {
            delay(EMPTY_MESSAGE_DELAY_MS)
            emptySettled = true
        }
    }
    // What the voice search found: the number of photos is kept up to date while the search is stable, for the journal.
    LaunchedEffect(voiceAwaiting, listening, loading, waiting, outcome.total, queryKey, emptySettled) {
        val session = voiceAwaiting ?: return@LaunchedEffect
        if (listening || query.isBlank() || loading || waiting != Waiting.NONE) return@LaunchedEffect
        if (!outcome.isEmpty || emptySettled) session.result(outcome.total)
    }
    // The box is emptied: the dictation is over, whatever was changed by hand until then is learned.
    LaunchedEffect(voiceAwaiting, listening, query) {
        val session = voiceAwaiting ?: return@LaunchedEffect
        if (!listening && query.isBlank()) {
            voiceAwaiting = null
            closeVoice(session, "boxEmpty")
        }
    }
    // « Trier »: the answers on the grid itself. An answer waits for UNDO_MS, where it can be undone, then it is kept.
    var sorting by remember { mutableStateOf(false) }
    var sortHint by remember { mutableStateOf(false) }
    LaunchedEffect(sorting) {
        sortHint = sorting
        if (sorting) {
            delay(4000)
            sortHint = false
        }
    }
    val pendingAnswers = remember { mutableStateMapOf<String, PendingAnswer>() }
    // « Hors sujet » waits for the time to undo, then it is kept. « Moins » and « Plus pertinent » take effect at once,
    // so that the photo moves while « Annuler » is shown; undoing them takes them back.
    fun applyAnswer(answer: PendingAnswer) {
        book = when (answer.answer) {
            Answer.REMOVE -> book.withNotFor(answer.word, listOf(answer.key))
            Answer.LOWER -> book.withDown(answer.word, answer.key)
            Answer.UP -> book.withTop(answer.word, answer.key)
        }
        PhotoWordStore.write(context, book)
    }
    fun undoAnswer(answer: PendingAnswer) {
        pendingAnswers.remove(answer.key)
        if (answer.answer == Answer.REMOVE) return
        book = when (answer.answer) {
            Answer.LOWER -> book.withoutDown(answer.word, answer.key)
            Answer.UP -> book.withoutTop(answer.word, answer.key)
            Answer.REMOVE -> book
        }
        PhotoWordStore.write(context, book)
    }
    fun answerPhoto(entry: LibraryEntry, answer: Answer) {
        val key = entry.source.ifBlank { entry.path }
        val pending = PendingAnswer(key, answer, searchTyped.rest.trim())
        pendingAnswers[key] = pending
        if (answer != Answer.REMOVE) applyAnswer(pending)
    }
    // The time to undo has run out: « Hors sujet » is kept now; the others were already kept.
    fun expireAnswer(key: String) {
        val answer = pendingAnswers.remove(key) ?: return
        if (answer.answer == Answer.REMOVE) applyAnswer(answer)
    }
    val rows = remember(outcome, state.newFrom, searchQuery) { resultItems(outcome, searchQuery, state.newFrom) }
    val latestOutcome by rememberUpdatedState(outcome)

    // A search that gives results joins the recent searches after a pause ofrappe.
    LaunchedEffect(query) {
        if (query.isBlank()) return@LaunchedEffect
        delay(1500)
        if (!latestOutcome.isEmpty) recents = RecentStore.add(context, query)
    }

    // After "Voir des photos moins proches", the list slides down to the new photos.
    LaunchedEffect(state.shownExtra) {
        if (state.newFrom < 0) return@LaunchedEffect
        val index = rows.indexOfFirst { it is ResultItem.Tile && it.isNew }
        if (index >= 0) gridState.animateScrollToItem(index)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Palette.Page)
            .drawBehind { drawRect(Brush.verticalGradient(listOf(Color(0xFFF3F6FC), Color.White), endY = 260.dp.toPx())) }
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(16.dp))
        TabTitle(
            "Rechercher",
            onSettings = onSettings,
            onFilters = onFilters,
            // A date typed in the search box counts as a filter, in place of the date of the sheet.
            filtersCount = state.filters.withTypedDate(searchTyped.range).withTypedPeople(searchTyped.people)
                .withTypedFolder(searchTyped.folder).activeCount,
            subtitle = null,
            playful = true,
        )
        Spacer(Modifier.height(12.dp))
        SearchField(
            value = query,
            onChange = { state.query = it },
            onClear = {
                dropPhrases = true
                stopListening("clear")
            },
            lit = TypedFolders.parse(query).let { found ->
                if (TypedFolders.resolve(found.folder, origins) != null) found.range else null
            },
            onSearch = {
                focus.clearFocus()
                if (!outcome.isEmpty) recents = RecentStore.add(context, query)
            },
            listening = listening,
            message = dictationMessage,
            // The end of a recent search, in grey after what is typed: one tap on it completes the search.
            suggestion = if (listening) null else Autocomplete.suggest(query, recents),
            onAccept = { rest -> state.query = query + rest },
            // The book wrote another word than the one heard: one tap puts the heard word back, and the book forgets it.
            messageAction = correctionNote?.let { (heardWord, written) ->
                "Annuler" to {
                    state.query = state.query.replace(written, heardWord)
                    dictated = state.query
                    corrections.forget(heardWord)
                    scope.launch(Dispatchers.IO) { CorrectionStore.save(context, corrections) }
                    correctionNote = null
                }
            },
            onStop = {
                stopReason = "stop"
                dictation.stop()
            },
            onMic = {
                if (preparing) {
                    // The model is being loaded: nothing to do yet.
                } else if (listening) {
                    dictation.stop()
                } else if (OfflineDictation.hasPermission(context)) {
                    startDictation()
                } else {
                    micPermission.launch(OfflineDictation.PERMISSION)
                }
            },
        )
        // « Seulement mes photos »: offered when the results mix the camera with other folders.
        val hasCamera = Origin.CAMERA in origins
        val others = outcome.close.filter { Origin.of(it.entry) != Origin.CAMERA }
        val onlyScreens = others.isNotEmpty() && others.all { Origin.of(it.entry) == Origin.SCREENSHOTS }
        // The microphone stays open after a word, so it is not a reason to hold the bubble back: only a phrase being heard is.
        val hearing = listening && heard.isNotEmpty()
        val bubbleWanted = hasCamera && !hearing && !loading && waiting == Waiting.NONE && query.isNotBlank() &&
            state.filters.origin == Origin.ANY && searchTyped.folder == null && others.isNotEmpty()
        var bubbleShown by remember { mutableStateOf(false) }
        // After a short pause of the typing the bubble pops in; it goes by itself after a few seconds, once per search.
        // The journal says, for each search, why the bubble is offered or not: what the library holds by origin and by
        // folder, how many results are from elsewhere, and which condition stops it.
        LaunchedEffect(queryKey, bubbleWanted, others.size, waiting, loading, hearing) {
            if (query.isNotBlank() && !loading && waiting == Waiting.NONE) {
                val reasons = listOfNotNull(
                    "noCamera".takeIf { !hasCamera },
                    "hearing".takeIf { hearing },
                    "originFilter".takeIf { state.filters.origin != Origin.ANY },
                    "typedFolder".takeIf { searchTyped.folder != null },
                    "nothingElse".takeIf { others.isEmpty() },
                )
                withContext(Dispatchers.IO) {
                    Diagnostics.event(
                        context,
                        "bubbleCheck",
                        JSONObject()
                            .put("offered", bubbleWanted)
                            .put("blockedBy", org.json.JSONArray(reasons))
                            .put("results", outcome.close.size)
                            .put("fromElsewhere", others.size)
                            .put("libraryCamera", entries.count { Origin.of(it) == Origin.CAMERA })
                            .put("libraryScreenshots", entries.count { Origin.of(it) == Origin.SCREENSHOTS })
                            .put("libraryTotal", entries.size)
                            .put("folders", org.json.JSONArray(entries.map { it.folder }.distinct().take(8)))
                            .put("sampleAddress", entries.firstOrNull()?.let { it.source.ifBlank { it.path } }?.takeLast(80).orEmpty()),
                    )
                }
            }
            bubbleShown = false
            if (bubbleWanted) {
                delay(BUBBLE_DELAY_MS)
                bubbleShown = true
                delay(BUBBLE_SHOWN_MS)
                bubbleShown = false
            }
        }
        AnimatedVisibility(
            visible = bubbleShown && bubbleWanted,
            enter = fadeIn() + scaleIn(
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessMedium,
                ),
                initialScale = 0.4f,
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.1f, 0f),
            ),
            exit = fadeOut() + scaleOut(targetScale = 0.6f, transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.1f, 0f)),
        ) {
            OnlyMyPhotosBubble(
                removed = others.size,
                screenshots = onlyScreens,
                onTap = {
                    bubbleShown = false
                    state.filters = state.filters.copy(origin = Origin.CAMERA)
                },
            )
        }
        Spacer(Modifier.height(10.dp))

        // Recent searches, then the filters applied (on lines, never scrolled), then the results.
        val chips = state.filters.chips(time)
        if (query.isBlank() && entries.isNotEmpty()) {
            Recents(
                recents,
                onPick = { state.query = it },
                onRemove = { recents = RecentStore.remove(context, it) },
                onClearAll = {
                    RecentStore.clear(context)
                    recents = emptyList()
                },
            )
            Spacer(Modifier.height(18.dp))
        }
        // A date typed in the search box is shown as a filter too; its cross takes the words of the date out of the search.
        // The calendar icon, the date, then the word typed in brackets when it is a word ("hier"), not a date written out.
        val typedLabel = searchTyped.range?.let {
            val word = searchTyped.dateWord?.takeIf { w -> w.none { c -> c.isDigit() } }
            "📅 " + Dates.filterRangeLabel(it.from, it.to, time.today) + (word?.let { w -> " ($w)" } ?: "")
        }
        // The people typed are shown too: a tap makes them a filter of the sheet and opens it on the people.
        val typedPeopleLabel = searchTyped.people?.let { "$PEOPLE_ICON ${it.label}" }
        // The folder named in the box ("pris par moi") is shown as a filter too, with the name the app gives it.
        val typedFolderLabel = searchTyped.folder?.let { FolderNames.chipLabel(it) }
        if (chips.isNotEmpty() || typedLabel != null || typedPeopleLabel != null || typedFolderLabel != null) {
            Text("Filtres", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Muted)
            Spacer(Modifier.height(8.dp))
            if (typedLabel != null) {
                TypedDatePill(
                    typedLabel,
                    onOpen = { state.openSheet(SheetCategory.DATE, calendar = true, range = searchTyped.range) },
                    onRemove = { state.query = TypedDates.parse(state.query, time).rest },
                )
                if (chips.isNotEmpty() || typedPeopleLabel != null) Spacer(Modifier.height(8.dp))
            }
            if (typedPeopleLabel != null) {
                TypedDatePill(
                    typedPeopleLabel,
                    onOpen = {
                        state.filters = state.filters.copy(people = searchTyped.people ?: People.ANY)
                        state.openSheet(SheetCategory.PEOPLE)
                    },
                    onRemove = { state.query = TypedPeoples.parse(state.query).rest },
                )
                if (chips.isNotEmpty() || typedFolderLabel != null) Spacer(Modifier.height(8.dp))
            }
            if (typedFolderLabel != null) {
                TypedDatePill(
                    typedFolderLabel,
                    // Like the people: the folder typed becomes the filter of the sheet, which opens on the folders.
                    onOpen = {
                        state.filters = state.filters.copy(origin = searchTyped.folder ?: Origin.ANY)
                        state.openSheet(SheetCategory.FOLDER)
                    },
                    onRemove = { state.query = TypedFolders.parse(state.query).rest },
                )
                if (chips.isNotEmpty()) Spacer(Modifier.height(8.dp))
            }
            if (chips.isNotEmpty()) ActiveFilterPills(
                chips,
                onRemove = { state.filters = it.without },
                onOpen = { chip ->
                    chip.category?.let { category ->
                        state.openSheet(category, calendar = category == SheetCategory.DATE && state.filters.date.range != null)
                    }
                },
            )
            Spacer(Modifier.height(18.dp))
        }

        // The photo opened by a tap, shown in the application itself.
        var viewing by remember { mutableStateOf("") }
        if (viewing.isNotBlank()) {
            PhotoViewer(
                source = viewing,
                onClose = { viewing = "" },
                onOpenExternal = { openInGallery(context, viewing) },
                // The photo opened is not there any more: the viewer closes by itself, and the library forgets it.
                onGone = { entries.firstOrNull { it.source.ifBlank { it.path } == viewing }?.let(onPhotoGone) },
                onRefuse = if (searchTyped.rest.isNotBlank()) ({
                    game = entries.firstOrNull { it.source.ifBlank { it.path } == viewing }
                    viewing = ""
                }) else null,
            )
        }
        game?.let { chosen ->
            val word = searchTyped.rest.trim()
            val neighbours = remember(chosen.id) {
                gameNeighbours(chosen, (latestOutcome.close + latestOutcome.extra).map { it.entry })
            }
            SwipeGame(selected = chosen, word = word, neighbours = neighbours, book = book) { result ->
                game = null
                if (result != null) {
                    book = book.withNotFor(word, result.refusedKeys).withLowered(word, result.loweredKeys).withKept(word, result.keptKeys)
                        .withWords(result.wordedKeys, result.words)
                    PhotoWordStore.write(context, book)
                }
            }
        }
        if (perRowControlShown(query, hasResults = !outcome.isEmpty, loading = loading, ranking = waiting == Waiting.RANKING)) {
            ResultsBar(
                count = outcome.total,
                sorting = sorting,
                onToggle = { sorting = !sorting },
                hintVisible = sortHint,
                controls = { PerRowControl(selected = state.perRow, onSelect = { state.perRow = PerRow.clamp(it) }) },
            )
        }
        when {
            loading -> Loading("Veuillez patienter, la bibliothèque se charge…")
            entries.isEmpty() && progress.running -> Message(
                "L'analyse est en cours : ${progress.done} / ${progress.total} photos.",
                "La recherche sera disponible dès que les premières photos seront analysées. L'analyse continue même si l'app est fermée.",
            )
            entries.isEmpty() -> Message(
                "Aucune photo analysée pour l'instant.",
                "Ouvre l'onglet Photos pour lancer l'analyse.",
            )
            query.isBlank() -> Spacer(Modifier.weight(1f))
            waiting == Waiting.RANKING -> Searching(state.perRow)
            waiting == Waiting.TIMED_OUT -> Message("Recherche trop longue, essaie encore.", "Ajoute un mot, ou relance la recherche dans un instant.")
            outcome.isEmpty && !emptySettled -> Searching(state.perRow)
            outcome.isEmpty && chips.isNotEmpty() -> Message(
                "Aucune photo ne correspond à « $query ».",
                "Essaie de retirer un filtre.",
            )
            outcome.isEmpty && modelError != null -> Message(
                "Aucune photo ne correspond à « $query ».",
                "Recherche par description indisponible : $modelError",
            )
            outcome.isEmpty -> Message("Aucune photo ne correspond à « $query ».", "Essaie d'autres mots.")
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(state.perRow),
                state = gridState,
                modifier = Modifier.weight(1f).alpha(resultsAlpha),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    count = rows.size,
                    key = { rows[it].key },
                    span = { GridItemSpan(if (rows[it] is ResultItem.Tile) 1 else maxLineSpan) },
                ) { index ->
                    when (val item = rows[index]) {
                        is ResultItem.Label -> SectionLabel(item.text, Modifier.padding(top = 6.dp))
                        is ResultItem.Separator -> TextDivider(item.text)
                        is ResultItem.Tile -> {
                            ResultTile(
                                modifier = Modifier.animateItem(placementSpec = tween(1200, easing = FastOutSlowInEasing)),
                                match = item.match,
                                isNew = item.isNew,
                                highlightKey = state.shownExtra,
                                resetKey = state.perRow,
                                canRefuse = searchTyped.rest.isNotBlank(),
                                onRefuse = { game = it },
                                onTap = { viewing = item.match.entry.source.ifBlank { item.match.entry.path } },
                                onGone = onPhotoGone,
                                sorting = sorting,
                                pending = pendingAnswers[SearchResults.keyOf(item.match)],
                                onRemove = { answerPhoto(item.match.entry, Answer.REMOVE) },
                                onLower = { answerPhoto(item.match.entry, Answer.LOWER) },
                                onUp = { answerPhoto(item.match.entry, Answer.UP) },
                                onUndo = { pendingAnswers[SearchResults.keyOf(item.match)]?.let(::undoAnswer) },
                                onExpire = { expireAnswer(SearchResults.keyOf(item.match)) },
                            )
                        }
                        is ResultItem.Controls -> Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            item.more?.let { text ->
                                ControlPill(text) {
                                    state.newFrom = outcome.extra.size
                                    state.shownExtra = SearchResults.nextShown(outcome)
                                }
                            }
                            // « Voir moins » folds every less close photo and goes back to the first photos.
                            if (item.fold) {
                                ControlPill("－  Voir moins") {
                                    state.shownExtra = 0
                                    state.newFrom = -1
                                    scope.launch { gridState.animateScrollToItem(0) }
                                }
                            }
                        }
                        is ResultItem.End -> Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink, textAlign = TextAlign.Center)
                            Text(item.detail, fontSize = 13.sp, color = Palette.Muted, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    onSearch: () -> Unit,
    listening: Boolean,
    message: String?,
    messageAction: Pair<String, () -> Unit>? = null,
    suggestion: String? = null,
    onAccept: (String) -> Unit = {},
    /** The range of the words the app has understood as a filter ("pris par moi"): they are lit in blue. */
    lit: IntRange? = null,
    onMic: () -> Unit,
    onStop: () -> Unit,
    /** The ✕ of the field: it clears the box, and the listening (if any) is stopped with it. */
    onClear: () -> Unit = {},
) {
    // A rounded white field with a navy outline and a soft shadow, the microphone inside it, and a helper line under it.
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(27.dp), ambientColor = Palette.Accent, spotColor = Palette.Accent)
                .clip(RoundedCornerShape(27.dp))
                .background(Color.White)
                .border(1.5.dp, Palette.Accent, RoundedCornerShape(27.dp))
                // A fixed height: the "✕" that appears while typing must not move the field.
                .height(54.dp)
                .padding(start = 18.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(R.drawable.ic_loupe), contentDescription = null, tint = Palette.Muted, modifier = Modifier.size(20.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        "Dis ce que tu cherches",
                        fontSize = 17.sp,
                        color = Palette.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onChange,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 17.sp, color = Palette.Ink),
                    cursorBrush = SolidColor(Palette.Accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                    visualTransformation = remember(lit) { LitWords(lit) },
                    modifier = Modifier.fillMaxWidth(),
                )
                // The suggestion is drawn over the field, after the typed text: that text is transparent here, it only
                // gives the grey words their place. Only the grey words answer to a tap.
                if (suggestion != null) {
                    // BasicText with the same style as the field: the Material Text adds its own letter spacing and line
                    // height, which put the grey words out of line with the typed ones.
                    Row(modifier = Modifier.fillMaxWidth()) {
                        BasicText(value, style = TextStyle(fontSize = 17.sp, color = Color.Transparent), maxLines = 1, softWrap = false)
                        BasicText(
                            suggestion,
                            style = TextStyle(fontSize = 17.sp, color = Palette.Muted.copy(alpha = 0.7f)),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier
                                .clickable { onAccept(suggestion) }
                                .semantics { contentDescription = "Compléter la recherche : $value$suggestion" },
                        )
                    }
                }
            }
            if (value.isNotEmpty()) {
                Text(
                    "✕",
                    fontSize = 14.sp,
                    color = Palette.Muted,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            onChange("")
                            onClear()
                        }
                        .semantics { contentDescription = "Effacer la recherche" }
                        .padding(4.dp),
                )
            }
            MicButton(listening = listening, onClick = onMic)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (listening) ListeningDot()
            Text(
                message ?: "Par exemple « facture », « wifi » ou « une plage ».",
                fontSize = 13.sp,
                fontWeight = if (listening) FontWeight.SemiBold else FontWeight.Normal,
                color = if (listening) Palette.Accent else Palette.Muted,
            )
            messageAction?.let { (label, action) ->
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Palette.Accent,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = action).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Recents(recents: List<String>, onPick: (String) -> Unit, onRemove: (String) -> Unit, onClearAll: () -> Unit) {
    if (recents.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // « Tout effacer » empties the list at once; each pill has its own cross for one search.
        SectionLabel("Récentes", right = "Tout effacer", onRight = onClearAll)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The same pills as the filters: light blue, the label and its cross on one line.
            recents.forEach { recent -> TypedDatePill(recent, onOpen = { onPick(recent) }, onRemove = { onRemove(recent) }) }
        }
    }
}

/** While the library is read: the gauge turns, with a short line of text. */
@Composable
private fun Loading(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GaugeRing(fraction = null, size = 40.dp)
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
    }
}

/**
 * While the photos are ranked: grey tiles stand where the photos will be. They pulse gently, each a little after the
 * one before, so that the wave shows a search is going on, as a gauge would.
 */
@Composable
private fun Searching(perRow: Int) {
    val transition = rememberInfiniteTransition(label = "waiting")
    Column(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Recherche en cours" },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(2) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(perRow) { column ->
                    val index = row * perRow + column
                    val alpha by transition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 0.85f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse,
                            initialStartOffset = StartOffset((index * 140) % 900),
                        ),
                        label = "tile$index",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Palette.Line.copy(alpha = alpha)),
                    )
                }
            }
        }
    }
}

@Composable
private fun Message(title: String, detail: String?) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
        if (detail != null) Text(detail, fontSize = 13.sp, color = Palette.Muted)
    }
}

/** How long the information of a photo stays on screen, from the moment it appears. */
private const val INFO_SHOWN_MS = 2000L

/**
 * A similar photo: a square thumbnail. A tap opens it. Held for HOLD_MS, a flicker follows, then its name, folder and
 * date appear over the whole photo, one line after the other. They go away by themselves after two seconds, or at
 * once when the number of photos per row changes; a tap on them copies the name.
 */
@Composable
private fun ResultTile(
    modifier: Modifier = Modifier,
    match: Match,
    isNew: Boolean,
    highlightKey: Int,
    resetKey: Int,
    onTap: () -> Unit,
    onGone: (LibraryEntry) -> Unit = {},
    /** « Trier »: the two answers show on the photo, the folder does not. */
    sorting: Boolean = false,
    pending: PendingAnswer? = null,
    onRemove: () -> Unit = {},
    onLower: () -> Unit = {},
    onUp: () -> Unit = {},
    onUndo: () -> Unit = {},
    onExpire: () -> Unit = {},
    /** The photo does not belong to the search: « Pas pour … » opens the game of words and swipes. */
    canRefuse: Boolean = false,
    onRefuse: (LibraryEntry) -> Unit = {},
) {
    val entry = match.entry
    val context = LocalContext.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    // The photos that have just arrived are briefly outlined.
    val glow = remember { Animatable(0f) }
    LaunchedEffect(isNew, highlightKey) {
        if (isNew) {
            glow.snapTo(1f)
            delay(600)
            glow.animateTo(0f, tween(900))
        } else {
            glow.snapTo(0f)
        }
    }
    var infoShown by remember(entry.id) { mutableStateOf(false) }
    val flash = remember(entry.id) { Animatable(0f) }
    val reveal = remember(entry.id) { Animatable(0f) }
    // A change of the number of photos per row clears the information at once.
    LaunchedEffect(resetKey) { infoShown = false }
    LaunchedEffect(infoShown) {
        if (infoShown) {
            repeat(2) {
                flash.snapTo(0.5f)
                flash.animateTo(0f, tween(150))
            }
            reveal.snapTo(0f)
            reveal.animateTo(3f, tween(900, easing = LinearEasing))
            // Two seconds once the text is complete, so that it can be read before a copy.
            delay(INFO_SHOWN_MS)
            infoShown = false
        }
    }
    Box(
        modifier = modifier
            .glow(glow.value)
            .semantics { contentDescription = entry.name }
            .pointerInput(entry.id, touchSlop, sorting, pending == null) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        when (withTimeoutOrNull(HOLD_MS) { trackPress(down, touchSlop) }) {
                            // While the information is shown, a tap is for it, not for the photo.
                            PressOutcome.TAP -> if (!infoShown && !sorting && pending == null) onTap()
                            PressOutcome.MOVED -> Unit
                            null -> {
                                infoShown = true
                                waitForRelease(down.id)
                            }
                        }
                    }
                }
            },
    ) {
        // The square of the photo: the overlays of « Trier » are drawn inside it, so they follow its edges.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))

        ) {
            GridThumb(
                location = entry.source.ifBlank { entry.path },
                onGone = { onGone(entry) },
                modifier = Modifier.fillMaxSize(),
            )
            // Where the photo comes from: a camera, or a screen for the screenshots.
            if (!sorting && pending == null) FolderBadge(Origin.of(entry), Modifier.align(Alignment.BottomStart).padding(8.dp))
            if (sorting && pending == null) SortButtons(onRemove = onRemove, onLower = onLower, onUp = onUp)
            pending?.let { answer -> UndoOverlay(answer, onUndo = onUndo, onExpire = onExpire) }
        }
        if (infoShown) {
            ResultInfo(
                entry = entry,
                flash = flash.value,
                reveal = reveal.value,
                onCopy = { copyName(context, entry.name) },
                onRefuse = if (canRefuse) ({ infoShown = false; onRefuse(entry) }) else null,
            )
        }
    }
}

/** The name, folder and date of a photo, centred over the whole photo: each line appears after the previous one. */
@Composable
private fun BoxScope.ResultInfo(entry: LibraryEntry, flash: Float, reveal: Float, onCopy: () -> Unit, onRefuse: (() -> Unit)? = null) {
    val lines = listOfNotNull(
        entry.name,
        entry.folder.takeIf { it.isNotBlank() },
        Dates.long(entry.taken),
    )
    // matchParentSize: the panel is exactly the size of the photo, whatever the number of photos per row.
    Box(
        modifier = Modifier
            .matchParentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = flash.coerceIn(0f, 1f))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF111827).copy(alpha = 0.6f * reveal.coerceIn(0f, 1f)))
                .clickable(onClick = onCopy)
                .padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            lines.forEachIndexed { index, line ->
                Text(
                    line,
                    fontSize = if (index == 0) 12.sp else 11.sp,
                    fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                    color = Color.White.copy(alpha = (reveal - index).coerceIn(0f, 1f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        // The photo has nothing to do in this search: a pill, at the bottom of the photo, opens the game.
        if (onRefuse != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = (reveal - 1f).coerceIn(0f, 1f)))
                    .clickable(onClick = onRefuse)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Text("✕  Retirer", fontSize = 12.sp, maxLines = 1, fontWeight = FontWeight.SemiBold, color = Palette.Accent.copy(alpha = (reveal - 1f).coerceIn(0f, 1f)))
            }
        }
    }
}

/** Copies the file name to the clipboard, so that it can be used elsewhere or searched again. */
private fun copyName(context: Context, name: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Nom du fichier", name))
    Toast.makeText(context, "Nom copié : $name", Toast.LENGTH_SHORT).show()
}

@Composable
fun GridThumb(location: String, modifier: Modifier, onGone: () -> Unit = {}) {
    val context = LocalContext.current
    var gone by remember(location) { mutableStateOf(false) }
    val image by produceState<ImageBitmap?>(initialValue = null, location) {
        value = withContext(Dispatchers.IO) {
            try {
                Diagnostics.native(context, "thumb") { ThumbStats.decoding { decodeThumbnail(context, location) } }?.asImageBitmap()
                    ?.also { ThumbStats.decoded(it.asAndroidBitmap().allocationByteCount.toLong()) }
            } catch (e: PhotoGoneException) {
                gone = true
                null
            } catch (e: Exception) {
                null
            }
        }
    }
    // The photo is not there any more: the library is told once, and the tile leaves the results.
    LaunchedEffect(gone) { if (gone) onGone() }
    // The pixels of a thumbnail are counted while it is shown, and removed when it leaves the screen.
    DisposableEffect(image) {
        val bytes = image?.asAndroidBitmap()?.allocationByteCount?.toLong()
        if (bytes != null) ThumbStats.show(bytes)
        onDispose { if (bytes != null) ThumbStats.hide(bytes) }
    }
    Box(modifier = modifier.background(Palette.Field), contentAlignment = Alignment.Center) {
        image?.let {
            Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}


/** Opens the original photo in the gallery application of the phone. */
private fun openInGallery(context: Context, source: String) {
    if (source.isBlank()) {
        Toast.makeText(context, "Photo d'origine introuvable.", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(Uri.parse(source), imageMimeOf(source))
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Aucune application pour afficher cette photo.", Toast.LENGTH_SHORT).show()
    }
}

/** Decodes the image at a small size, so that the list stays smooth. */
private fun decodeThumbnail(context: Context, location: String): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openImage(context, location)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= 200 && bounds.outHeight / (sample * 2) >= 200) {
        sample *= 2
    }
    return openImage(context, location)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}

/** An original photo (content:// address) or a file of the application. */
private fun openImage(context: Context, location: String): java.io.InputStream? =
    if (location.startsWith("content:")) {
        try {
            context.contentResolver.openInputStream(Uri.parse(location))
        } catch (e: java.io.FileNotFoundException) {
            // The system says the photo is not there (deleted, moved, put in the bin): only this answer is passed on.
            throw PhotoGoneException()
        }
    } else {
        java.io.File(location).takeIf { it.exists() }?.inputStream() ?: throw PhotoGoneException()
    }

/** Pixels of the thumbnails currently shown, in bytes, and their number. For the journal only. */
object ThumbStats {
    private val bytes = AtomicLong()
    private val count = AtomicInteger()
    private val running = AtomicInteger()
    private val peak = AtomicInteger()
    private val decodedBytes = AtomicLong()

    /** Runs one decoding, counting how many run at the same time (peak) and the bytes decoded in all. */
    fun <T> decoding(block: () -> T): T {
        val now = running.incrementAndGet()
        peak.accumulateAndGet(now) { a, b -> maxOf(a, b) }
        try {
            return block()
        } finally {
            running.decrementAndGet()
        }
    }

    fun decoded(size: Long) {
        decodedBytes.addAndGet(size)
    }

    fun running(): Int = running.get()

    fun peak(): Int = peak.get()

    fun decodedMb(): Long = decodedBytes.get() / (1024 * 1024)

    fun show(size: Long) {
        bytes.addAndGet(size)
        count.incrementAndGet()
    }

    fun hide(size: Long) {
        bytes.addAndGet(-size)
        count.decrementAndGet()
    }

    fun megabytes(): Long = bytes.get() / (1024 * 1024)

    fun count(): Int = count.get()
}

/**
 * Marks each step of a search in the journal ("searchStage"): the native and Java memory at that moment,
 * and the time since the search was typed. The steps are: typed, delay.end, encode.start/end (the model, or
 * the cache), rank.start/end (the ranking over the library), outcome.start/end (filters, candidates, thresholds).
 */
object SearchStages {
    @Volatile private var startedAt = 0L

    fun begin() {
        startedAt = System.currentTimeMillis()
    }

    fun mark(context: Context, stage: String) {
        val mb = 1024L * 1024L
        Diagnostics.event(
            context,
            "searchStage",
            JSONObject()
                .put("stage", stage)
                .put("sinceMs", System.currentTimeMillis() - startedAt)
                .put("nativeMb", Debug.getNativeHeapAllocatedSize() / mb)
                .put("javaMb", (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / mb),
        )
    }
}

/** A photo full screen in the application: a back button at the top, the photo fitted on black. */
@Composable
private fun PhotoViewer(source: String, onClose: () -> Unit, onOpenExternal: () -> Unit, onGone: () -> Unit = {}, onRefuse: (() -> Unit)? = null) {
    val context = LocalContext.current
    var gone by remember(source) { mutableStateOf(false) }
    val image by produceState<ImageBitmap?>(initialValue = null, source) {
        value = withContext(Dispatchers.IO) {
            try {
                decodeLarge(context, source)?.asImageBitmap()
            } catch (e: PhotoGoneException) {
                gone = true
                null
            }
        }
    }
    LaunchedEffect(gone) {
        if (gone) {
            onGone()
            onClose()
        }
    }
    // The zoom and the position of the photo: from 1 (the normal size) up to 4 times.
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    // The photo stays inside its frame: no empty space appears around it when it is zoomed.
    fun keepInside(move: Offset, zoom: Float): Offset {
        val maxX = viewSize.width * (zoom - 1f) / 2f
        val maxY = viewSize.height * (zoom - 1f) / 2f
        return Offset(move.x.coerceIn(-maxX, maxX), move.y.coerceIn(-maxY, maxY))
    }
    // Pinch to zoom, and drag to move the zoomed photo.
    val transform = rememberTransformableState { zoomChange, pan, _ ->
        val next = (scale * zoomChange).coerceIn(1f, 4f)
        scale = next
        offset = if (next <= 1f) Offset.Zero else keepInside(offset + pan, next)
    }
    // The system back gesture closes the dialog as well (onDismissRequest).
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            image?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewSize = it }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                        .transformable(state = transform)
                        // A double tap zooms to the place touched, or back to the normal size.
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = { point ->
                                if (scale > 1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    scale = 2.5f
                                    offset = keepInside(-(point - center) * 1.5f, 2.5f)
                                }
                            })
                        },
                )
            }
            if (image == null) CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color.White)
            Text(
                "‹ Retour",
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(onClick = onClose)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
            // The photo has nothing to do in the search: the same game as the pill of the tile, from the full photo.
            if (onRefuse != null) {
                Text(
                    "✕  Retirer",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFFC2410C))
                        .clickable(onClick = onRefuse)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            Text(
                "Ouvrir dans la galerie",
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .clickable(onClick = onOpenExternal),
            )
        }
    }
}

/** The photo at a size where its longest side is about [maxSide] pixels: enough for the screen, not more. */
private fun decodeLarge(context: Context, location: String, maxSide: Int = 1600): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    openImage(context, location)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    return openImage(context, location)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}

/** The number of photos per row: four choices, the chosen one in navy. The colour and the grid icon change smoothly. */
@Composable
private fun PerRowControl(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.padding(bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, Color(0xFFE4E7EC), CircleShape)
                .background(Color(0xFFF7F8FA), CircleShape)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            listOf(1, 2, 3, 4).forEach { count ->
                val on = count == selected
                val background by animateColorAsState(if (on) Palette.Accent else Color.White, tween(600), label = "background")
                val foreground by animateColorAsState(if (on) Color.White else Palette.Accent, tween(600), label = "foreground")
                Box(
                    modifier = Modifier
                        .size(width = 44.dp, height = 34.dp)
                        .clip(CircleShape)
                        .background(background)
                        .clickable { onSelect(count) },
                    contentAlignment = Alignment.Center,
                ) {
                    GridIcon(count, foreground)
                }
            }
        }
    }
}

/** A square of squares: 1 big square, or a grid of 2 x 2, 3 x 3, 4 x 4 small ones. */
@Composable
private fun GridIcon(count: Int, color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val side = size.minDimension
        if (count == 1) {
            drawRoundRect(color, topLeft = Offset(side * 0.15f, side * 0.15f), size = Size(side * 0.7f, side * 0.7f), cornerRadius = CornerRadius(side * 0.12f))
            return@Canvas
        }
        val gap = side * 0.06f
        val cell = (side - gap * (count - 1)) / count
        for (row in 0 until count) for (col in 0 until count) {
            drawRoundRect(
                color,
                topLeft = Offset(col * (cell + gap), row * (cell + gap)),
                size = Size(cell, cell),
                cornerRadius = CornerRadius(cell * 0.15f),
            )
        }
    }
}

/** The date typed in the search box, shown as a filter pill, with its cross. */
@Composable
private fun TypedDatePill(label: String, onOpen: () -> Unit, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .shadow(2.dp, RoundedCornerShape(20.dp), ambientColor = Palette.Accent, spotColor = Palette.Accent)
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.Soft)
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // A tap on the label opens the calendar on the date typed; only the cross removes it.
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Palette.Accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 240.dp).clickable(onClick = onOpen),
        )
        Text(
            "✕",
            fontSize = 13.sp,
            color = Palette.Muted,
            modifier = Modifier
                .clip(RoundedCornerShape(11.dp))
                .clickable(onClick = onRemove)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
    }
}

/** The words the app has understood as a filter, lit in blue in the search box: they stay written, but show they count. */
private class LitWords(private val range: IntRange?) : androidx.compose.ui.text.input.VisualTransformation {
    override fun filter(text: androidx.compose.ui.text.AnnotatedString): androidx.compose.ui.text.input.TransformedText {
        val styled = androidx.compose.ui.text.buildAnnotatedString {
            append(text.text)
            if (range != null && range.first >= 0 && range.last < text.text.length) {
                addStyle(
                    androidx.compose.ui.text.SpanStyle(color = Palette.Accent, background = Palette.Soft),
                    range.first,
                    range.last + 1,
                )
            }
        }
        return androidx.compose.ui.text.input.TransformedText(styled, androidx.compose.ui.text.input.OffsetMapping.Identity)
    }
}

/** How long after the typing stops the bubble appears, and how long it stays. */
private const val BUBBLE_DELAY_MS = 1000L
private const val BUBBLE_SHOWN_MS = 7000L

/**
 * « Seulement mes photos »: a bubble under the field that pops in with a bounce when the results mix the camera with other
 * folders. One tap keeps the camera only. It says how many photos leave, and a small pointer joins it to the field.
 */
@Composable
private fun OnlyMyPhotosBubble(removed: Int, screenshots: Boolean, onTap: () -> Unit) {
    // The camera wiggles once as the bubble arrives.
    val wiggle = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(250)
        for (angle in listOf(-16f, 14f, -8f, 0f)) wiggle.animateTo(angle, tween(110))
    }
    Column(modifier = Modifier.padding(start = 14.dp, top = 6.dp)) {
        // The pointer: a small triangle, white inside and outlined in navy, that touches the field.
        Canvas(modifier = Modifier.padding(start = 16.dp).size(width = 14.dp, height = 7.dp).offset(y = 1.dp)) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, size.height)
                lineTo(size.width / 2, 0f)
                lineTo(size.width, size.height)
            }
            drawPath(path, Color.White)
            drawPath(path, Palette.Accent, style = Stroke(1.5.dp.toPx()))
        }
        Row(
            modifier = Modifier
                .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = Palette.Accent, spotColor = Palette.Accent)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White)
                .border(1.5.dp, Palette.Accent, RoundedCornerShape(22.dp))
                .clickable(onClick = onTap)
                .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
                .semantics { contentDescription = "Garder seulement mes photos" },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = wiggle.value }) { drawCamera(Palette.Accent) }
            Text("Seulement mes photos", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Accent)
            Text(
                "· −$removed ${if (screenshots) (if (removed > 1) "captures" else "capture") else (if (removed > 1) "autres" else "autre")}",
                fontSize = 14.sp,
                color = Palette.Muted,
            )
        }
    }
}

/** A pill under the photos: light blue, a soft shadow, like the pills of the filters. */
@Composable
private fun ControlPill(text: String, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = Palette.Accent,
        maxLines = 1,
        modifier = Modifier
            .shadow(2.dp, RoundedCornerShape(20.dp), ambientColor = Palette.Accent, spotColor = Palette.Accent)
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.Soft)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
    )
}
