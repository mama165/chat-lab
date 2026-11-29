package com.example.chatlab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chatlab.ui.Palette
import kotlin.math.roundToInt

/** Share of the track the thumb must cover before the start is validated. */
const val SLIDE_THRESHOLD = 0.85f

/** True once the thumb has gone far enough to the end of the track. Pure, so it can be tested. */
fun slideReached(offsetPx: Float, maxPx: Float): Boolean = maxPx > 0f && offsetPx >= maxPx * SLIDE_THRESHOLD

/**
 * The start of the analysis is a slide, not a tap: the thumb starts at the left end of the track and
 * [onStart] is called only when it reaches the right end. Released before, it goes back to the left.
 */
@Composable
fun SlideToStart(enabled: Boolean, label: String, onStart: () -> Unit, compact: Boolean = false) {
    val density = LocalDensity.current
    val thumbDp = if (compact) 24.dp else 44.dp
    val thumbPx = with(density) { thumbDp.toPx() }
    val padPx = with(density) { 4.dp.toPx() }
    var trackPx by remember { mutableStateOf(0f) }
    var offsetPx by remember { mutableStateOf(0f) }
    val maxPx = (trackPx - thumbPx - 2 * padPx).coerceAtLeast(0f)
    Box(
        modifier = (if (compact) Modifier.width(88.dp).height(32.dp) else Modifier.fillMaxWidth().height(52.dp))
            .clip(RoundedCornerShape(if (compact) 16.dp else 26.dp))
            .background(if (enabled) Palette.Soft else Palette.Line)
            .onSizeChanged { trackPx = it.width.toFloat() }
            .pointerInput(enabled, maxPx) {
                if (enabled) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val reached = slideReached(offsetPx, maxPx)
                            offsetPx = 0f
                            if (reached) onStart()
                        },
                        onDragCancel = { offsetPx = 0f },
                    ) { change, drag ->
                        change.consume()
                        offsetPx = (offsetPx + drag).coerceIn(0f, maxPx)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (!compact) Text(
            label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) Palette.Accent else Palette.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 56.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp)
                .offset { IntOffset(offsetPx.roundToInt(), 0) },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(thumbDp)
                    .clip(CircleShape)
                    .background(Palette.Accent),
                contentAlignment = Alignment.Center,
            ) {
                if (compact) LoupeCheck(Modifier.size(18.dp)) else Loupe(Modifier.size(22.dp))
            }
        }
    }
}

/** The loupe with a check, the symbol of the analysis in the blue thumb (view 1.1.3). Drawn in a 60-unit frame. */
@Composable
fun LoupeCheck(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val k = size.minDimension / 60f
        drawCircle(color = color, radius = 16f * k, center = Offset(26f * k, 26f * k), style = Stroke(width = 5f * k))
        drawLine(color = color, start = Offset(38f * k, 38f * k), end = Offset(52f * k, 52f * k), strokeWidth = 5f * k, cap = StrokeCap.Round)
        val check = Path().apply {
            moveTo(18f * k, 26f * k)
            lineTo(24f * k, 32f * k)
            lineTo(34f * k, 22f * k)
        }
        drawPath(check, color = color, style = Stroke(width = 4f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** The plain loupe, without a check: the symbol of the launch bar of the folder choice (view 1.1.6.2). */
@Composable
fun Loupe(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
        val k = size.minDimension / 60f
        drawCircle(color = color, radius = 16f * k, center = Offset(26f * k, 26f * k), style = Stroke(width = 5f * k))
        drawLine(color = color, start = Offset(38f * k, 38f * k), end = Offset(52f * k, 52f * k), strokeWidth = 5f * k, cap = StrokeCap.Round)
    }
}
