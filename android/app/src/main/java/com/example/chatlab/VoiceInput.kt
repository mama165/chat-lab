package com.example.chatlab

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.chatlab.ui.Palette
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.SpeechService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Speech to text with Vosk, on the phone only: the model is read from chatlab/models (copied once into the app),
 * and no network is used. Partial words come while the person speaks; the final text goes into the search box.
 * If the model is missing, nothing is recognised and the person is told where to put it.
 */
/**
 * Vosk reads the microphone on a thread of its own, and throws "error reading audio buffer" from it when Android takes the
 * microphone away (a call, another app, the screen locking) or when the recorder is released while it is being read. Nothing
 * in the library catches it, so the whole app used to stop. The error is recognised here, written to the journal, and the
 * dictation ends with a message instead.
 */
object VoiceAudioGuard {
    private const val MESSAGE = "error reading audio buffer"

    /** Called on the main thread when the microphone is lost; set while a dictation listens. */
    @Volatile var onLost: (() -> Unit)? = null

    fun isAudioReadError(error: Throwable): Boolean =
        error is RuntimeException && error.message == MESSAGE &&
            error.stackTrace.any { it.className.startsWith("org.vosk.") }

    /** True if the error was the lost microphone: it has been dealt with, the app goes on. */
    fun handle(error: Throwable): Boolean {
        if (!isAudioReadError(error)) return false
        val callback = onLost
        if (callback != null) android.os.Handler(android.os.Looper.getMainLooper()).post { callback() }
        return true
    }
}

class OfflineDictation(private val context: Context) {
    private var model: Model? = null
    private var service: SpeechService? = null

    /**
     * Loads the model, off the main thread (the first time, it is copied from chatlab/models). Gives the message to show
     * when it cannot be used, null when it is ready.
     */
    suspend fun prepare(): String? = withContext(Dispatchers.IO) {
        try {
            if (model == null) {
                val before = VoiceJournal.mbNow()
                val pssBefore = VoiceJournal.nativePssNow()
                val started = System.currentTimeMillis()
                model = loadModel()
                if (model != null) {
                    VoiceJournal.modelLoaded(context, System.currentTimeMillis() - started, before, ok = true, pssBeforeMb = pssBefore)
                }
            }
            if (model == null) "Le modèle de dictée n'est pas dans chatlab/models." else null
        } catch (error: Exception) {
            "Le modèle de dictée ne se charge pas (${error.message ?: error.javaClass.simpleName})."
        }
    }

    /**
     * Listens until [stop]. [onPartial] gets the words of the phrase being said, [onSegment] each phrase once it is
     * finished (the person has paused), and [onEnd] is called when the listening is over.
     */
    fun start(onPartial: (String) -> Unit, onSegment: (String) -> Unit, onEnd: () -> Unit, onError: (String) -> Unit) {
        val loaded = model
        if (loaded == null) {
            onError("Le modèle de dictée n'est pas chargé.")
            return
        }
        release()
        val speech = SpeechService(Recognizer(loaded, SAMPLE_RATE), SAMPLE_RATE)
        service = speech
        VoiceAudioGuard.onLost = {
            // The microphone is gone: the service is shut down and the person is told, as for any other error.
            release()
            onError("Le micro a été coupé. Touche-le pour réessayer.")
        }
        speech.startListening(object : org.vosk.android.RecognitionListener {
            override fun onPartialResult(hypothesis: String?) {
                text(hypothesis, "partial")?.let(onPartial)
            }

            override fun onResult(hypothesis: String?) {
                text(hypothesis, "text")?.let(onSegment)
            }

            override fun onFinalResult(hypothesis: String?) {
                text(hypothesis, "text")?.let(onSegment)
                onEnd()
                release()
            }

            override fun onError(exception: Exception?) {
                onError("Dictée interrompue, réessaie.")
                release()
            }

            override fun onTimeout() {
                onEnd()
                release()
            }
        })
    }

    /** Ends the listening: the last phrase comes through [start]'s callback. */
    fun stop() {
        service?.stop()
    }

    fun release() {
        VoiceAudioGuard.onLost = null
        val speech = service ?: return
        service = null
        // The listening thread is stopped and joined before the recorder is released: releasing it while the thread reads
        // is what makes the read fail.
        runCatching { speech.stop() }
        runCatching { speech.shutdown() }
    }

    /** The model folder of chatlab/models, copied into the app the first time: Vosk reads files, not documents. */
    private fun loadModel(): Model? {
        val target = File(context.filesDir, "vosk-model")
        val models = runCatching { ModelFiles.folder(context) }.getOrNull() ?: return null
        val source = models.listFiles().firstOrNull { it.isDirectory && it.name?.startsWith("vosk-model") == true }
            ?: return null
        // The copy is made again whenever the folder of chatlab/models changes: an older model is never kept.
        val marker = File(target, ".source")
        // Vosk looks for lowercase names (am, graph, conf, ivector): a copy made with other capitals is redone.
        fun complete() = listOf("am", "graph", "conf", "ivector").all { File(target, it).isDirectory }
        if (!marker.exists() || marker.readText() != source.name || !complete()) {
            target.deleteRecursively()
            copyTree(source, target)
            marker.writeText(source.name.orEmpty())
        }
        if (!complete()) throw IOException("dossier du modèle incomplet")
        return Model(target.absolutePath).also { model = it }
    }

    private fun copyTree(source: DocumentFile, target: File) {
        target.mkdirs()
        for (child in source.listFiles()) {
            val name = child.name ?: continue
            if (child.isDirectory) {
                // Only the folders are put in lowercase: Vosk reads files such as graph/HCLr.fst with their own names.
                copyTree(child, File(target, name.lowercase()))
            } else if (child.isFile) {
                context.contentResolver.openInputStream(child.uri)?.use { input ->
                    File(target, name).outputStream().use { input.copyTo(it) }
                }
            }
        }
    }

    private fun text(json: String?, key: String): String? =
        json?.let { runCatching { JSONObject(it).optString(key) }.getOrNull() }?.trim()?.takeIf { it.isNotEmpty() }

    companion object {
        const val SAMPLE_RATE = 16000f

        fun hasPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

        const val PERMISSION = Manifest.permission.RECORD_AUDIO
    }
}

/**
 * When the listening is cut. Any gesture counts as activity: the voice, but also a correction with the keyboard. Until
 * a first word is heard, 5 seconds without activity cut it; once words have been heard, the microphone stays open for
 * much longer (a microphone is never left open for good), and the person can go on correcting by hand.
 */
object ListeningIdle {
    const val FIRST_WORD_MS = 5000L
    const val AFTER_WORD_MS = 30_000L

    /** How long a message about the cut stays under the field. */
    const val NOTE_MS = 3000L

    const val NOTHING_HEARD = "Je n'ai rien entendu. Touche le micro pour réessayer."
    const val STOPPED = "L'écoute s'est arrêtée."

    fun limitMs(heardAnything: Boolean): Long = if (heardAnything) AFTER_WORD_MS else FIRST_WORD_MS

    fun message(heardAnything: Boolean): String = if (heardAnything) STOPPED else NOTHING_HEARD
}

/** The stop button, on the left of the microphone while it listens. */
@Composable
fun StopButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Palette.Accent, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Arrêter la dictée" },
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(Palette.Accent))
    }
}

/** The small dot before the listening message: it pulses while the microphone is open. */
@Composable
fun ListeningDot() {
    val transition = rememberInfiniteTransition(label = "dot")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500), repeatMode = RepeatMode.Reverse),
        label = "dotAlpha",
    )
    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Palette.Accent.copy(alpha = alpha)))
}

/**
 * The microphone button of the search field. While listening, rings spread out from it and it breathes, so that
 * the person sees the app is listening.
 */
@Composable
fun MicButton(listening: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "mic")
    val ring by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "ring",
    )
    val breath by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(700), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
        label = "breath",
    )
    // Navy with a white symbol, as in the design; while listening the rings and the stop button tell it is open.
    val background = Palette.Accent
    val tint = Color.White
    // Two rings, half a turn apart, spread out from the button to about twice its size and fade: they are drawn behind
    // it and are not clipped, so that they leave the button.
    Box(
        modifier = Modifier
            .size(44.dp)
            .drawBehind {
                if (listening) {
                    val base = size.minDimension / 2f
                    for (phase in listOf(ring, (ring + 0.5f) % 1f)) {
                        drawCircle(
                            color = Palette.Accent.copy(alpha = 0.5f * (1f - phase)),
                            radius = base * (1f + 0.9f * phase),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(background)
                .clickable(onClick = onClick)
                .semantics { contentDescription = if (listening) "Arrêter la dictée" else "Dicter la recherche" },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(20.dp).scale(breath)) {
                val w = size.width
                val h = size.height
                val stroke = w * 0.14f
                // The capsule of the microphone, its stand, and its base.
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.3f, 0f),
                    size = Size(w * 0.4f, h * 0.6f),
                    cornerRadius = CornerRadius(w * 0.2f, w * 0.2f),
                )
                drawArc(
                    color = tint,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.22f),
                    size = Size(w * 0.64f, h * 0.56f),
                    style = Stroke(width = stroke),
                )
                drawLine(tint, Offset(w / 2f, h * 0.78f), Offset(w / 2f, h), strokeWidth = stroke)
                drawLine(tint, Offset(w * 0.3f, h), Offset(w * 0.7f, h), strokeWidth = stroke)
            }
        }
    }
}
