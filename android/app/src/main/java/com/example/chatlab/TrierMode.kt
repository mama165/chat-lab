package com.example.chatlab

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chatlab.ui.Palette

/** The time to undo an answer of « Trier »: the thin line goes all the way round in this time, then the answer is kept. */
const val UNDO_MS = 3000

/** An answer given on a photo in « Trier », kept for [UNDO_MS] while it can still be undone. */
enum class Answer { REMOVE, LOWER, UP }

data class PendingAnswer(val key: String, val answer: Answer, val word: String)

/** The count of results, then on the same line as the size controls, « Trier » at the left. */
@Composable
fun ResultsBar(count: Int, sorting: Boolean, onToggle: () -> Unit, hintVisible: Boolean, controls: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(if (count == 1) "1 résultat" else "$count résultats", fontSize = 13.sp, color = Palette.Muted)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (sorting) Palette.Accent else Color.White)
                    .border(1.dp, Palette.Accent, RoundedCornerShape(14.dp))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Text(
                    if (sorting) "Trier ✓" else "Trier",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sorting) Color.White else Palette.Accent,
                )
            }
            controls()
        }
        // The two answers, explained once when « Trier » is switched on; it goes by itself.
        AnimatedVisibility(visible = hintVisible, enter = fadeIn(), exit = fadeOut()) {
            Text(
                "✕ hors sujet pour ce mot  ·  ↓ moins pertinent, tout en bas",
                fontSize = 11.5.sp,
                color = Palette.Accent,
                maxLines = 1,
            )
        }
    }
}

/** The two answers on a photo of « Trier »: ✕ takes it out of this search, ↓ puts it last. */
@Composable
fun BoxScope.SortButtons(onRemove: () -> Unit, onLower: () -> Unit, onUp: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(6.dp)
            .size(26.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.5.dp, Palette.Accent, CircleShape)
            .clickable { android.widget.Toast.makeText(ctx, "↑ reçu", android.widget.Toast.LENGTH_SHORT).show(); onUp() }
            .semantics { contentDescription = "Plus pertinent" },
        contentAlignment = Alignment.Center,
    ) { Text("↑", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Palette.Accent) }
    Box(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .size(26.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.5.dp, Palette.Danger, CircleShape)
            .clickable(onClick = onRemove)
            .semantics { contentDescription = "Hors sujet pour ce mot" },
        contentAlignment = Alignment.Center,
    ) { Text("✕", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Palette.Danger) }
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(6.dp)
            .size(26.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.5.dp, Palette.Accent, CircleShape)
            .clickable { android.widget.Toast.makeText(ctx, "↓ reçu", android.widget.Toast.LENGTH_SHORT).show(); onLower() }
            .semantics { contentDescription = "Moins pertinent" },
        contentAlignment = Alignment.Center,
    ) { Text("↓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Palette.Accent) }
}

/**
 * The undo of an answer, over the photo, which stays visible: a veil, a thin line drawn round the photo from the top
 * middle, clockwise, while the time to undo runs, and « ↶ Annuler ». When the line is complete the answer is kept.
 */
@Composable
fun BoxScope.UndoOverlay(answer: PendingAnswer, onUndo: () -> Unit, onExpire: () -> Unit) {
    val progress = remember(answer.key) { Animatable(0f) }
    LaunchedEffect(answer.key) {
        progress.animateTo(1f, tween(UNDO_MS, easing = LinearEasing))
        onExpire()
    }
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A).copy(alpha = 0.35f)))
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val inset = 0.75.dp.toPx()
        val r = 16.dp.toPx()
        val cx = w / 2f
        // The outline of the photo, from the top middle, clockwise, back to the top middle.
        val outline = Path().apply {
            moveTo(cx, inset)
            lineTo(w - inset - r, inset)
            arcTo(Rect(w - inset - 2 * r, inset, w - inset, inset + 2 * r), -90f, 90f, false)
            lineTo(w - inset, h - inset - r)
            arcTo(Rect(w - inset - 2 * r, h - inset - 2 * r, w - inset, h - inset), 0f, 90f, false)
            lineTo(inset + r, h - inset)
            arcTo(Rect(inset, h - inset - 2 * r, inset + 2 * r, h - inset), 90f, 90f, false)
            lineTo(inset, inset + r)
            arcTo(Rect(inset, inset, inset + 2 * r, inset + 2 * r), 180f, 90f, false)
            lineTo(cx, inset)
        }
        val measure = PathMeasure()
        measure.setPath(outline, false)
        val part = Path()
        measure.getSegment(0f, measure.length * progress.value, part, true)
        drawPath(part, Palette.Accent, style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            when (answer.answer) {
                Answer.REMOVE -> "Hors sujet"
                Answer.LOWER -> "Moins pertinent"
                Answer.UP -> "Plus pertinent"
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .clickable(onClick = onUndo)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) { Text("↶ Annuler", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Accent) }
    }
}
