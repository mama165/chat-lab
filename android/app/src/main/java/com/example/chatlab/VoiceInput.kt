package com.example.chatlab

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.chatlab.ui.Palette

/**
 * Speech to text, kept on the phone: the on-device recogniser of Android, which never uses the network.
 * Where it is not available (before Android 12, or without the French pack), nothing is recognised and the
 * person is told why, rather than sending the voice elsewhere.
 * This is a stand-in until the Whisper model is measured on the phone.
 */
class OfflineDictation(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null

    fun available(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    fun start(onPartial: (String) -> Unit, onFinal: (String) -> Unit, onError: (String) -> Unit) {
        if (!available()) {
            onError("La dictée hors ligne n'est pas disponible sur ce téléphone.")
            return
        }
        release()
        val created = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        recognizer = created
        created.setRecognitionListener(object : RecognitionListener {
            override fun onPartialResults(results: Bundle?) {
                firstText(results)?.let(onPartial)
            }

            override fun onResults(results: Bundle?) {
                onFinal(firstText(results).orEmpty())
                release()
            }

            override fun onError(error: Int) {
                onError("Dictée interrompue, réessaie.")
                release()
            }

            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        created.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            },
        )
    }

    fun stop() {
        recognizer?.stopListening()
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
    }

    private fun firstText(results: Bundle?): String? =
        results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }

    companion object {
        fun hasPermission(context: Context): Boolean =
            context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

        const val PERMISSION = Manifest.permission.RECORD_AUDIO
    }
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
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "ring",
    )
    val breath by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(700), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
        label = "breath",
    )
    val background = if (listening) Palette.Accent else Palette.Soft
    val tint = if (listening) Color.White else Palette.Accent
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (listening) "Arrêter la dictée" else "Dicter la recherche" },
        contentAlignment = Alignment.Center,
    ) {
        if (listening) {
            Canvas(modifier = Modifier.size(44.dp)) {
                val radius = size.minDimension / 2f
                drawCircle(
                    color = Palette.Accent.copy(alpha = 0.35f * (1f - ring)),
                    radius = radius * (0.55f + 0.45f * ring),
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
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
