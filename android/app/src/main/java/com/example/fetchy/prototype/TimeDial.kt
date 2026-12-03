package com.example.fetchy.prototype

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 01 · The time dial. The whole year is a ring of days, each bar as long as the photos of that day.
 * Tilting moves the cursor through the days, faster the more the phone leans; it slows down and settles on
 * a moment when the hand is almost still. Dragging round the dial or the two buttons do the same without tilting.
 */
@Composable
fun TimeDial(onBack: () -> Unit) {
    val tilt = rememberTilt()
    val haptics = rememberHaptics()
    val photos = rememberAllPhotos()
    val memories = SampleYear.memories
    val momentDays = remember { memories.map { it.date.dayOfYear - 1 } }
    val counts = SampleYear.photosPerDay
    val maxCount = remember { counts.max().toFloat() }
    val lastDay = SampleYear.LAST_DAY
    val days = Day.daysIn(SampleYear.YEAR)

    var cursor by remember { mutableFloatStateOf((lastDay - 1).toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    // The last whole day and moment the cursor was on, to tick once per notch.
    var lastTickDay by remember { mutableStateOf(cursor.roundToInt()) }
    var lastMoment by remember { mutableStateOf(-1) }

    LaunchedEffect(Unit) {
        var previous = 0L
        while (true) {
            withFrameNanos { now ->
                val seconds = if (previous == 0L) 0f else ((now - previous) / 1e9f).coerceAtMost(0.05f)
                previous = now
                if (!dragging) cursor = DialMath.step(cursor, tilt.x, seconds, momentDays, lastDay)
            }
        }
    }

    val day = cursor.roundToInt().coerceIn(0, lastDay - 1)
    val nearest = DialMath.nearest(cursor, momentDays)
    val onMoment = abs(momentDays[nearest] - cursor) < 2.5f
    LaunchedEffect(day) {
        if (day != lastTickDay) {
            val month = Day.ofYearDay(SampleYear.YEAR, day + 1).month
            if (month != Day.ofYearDay(SampleYear.YEAR, lastTickDay + 1).month) haptics.tick()
            lastTickDay = day
        }
    }
    LaunchedEffect(onMoment, nearest) {
        if (onMoment && nearest != lastMoment) {
            haptics.click()
            lastMoment = nearest
        }
        if (!onMoment) lastMoment = -1
    }

    val measurer = rememberTextMeasurer()
    Column(Modifier.fillMaxSize()) {
        ProtoBar("La roue du temps", tilt, onBack)
        Spacer(Modifier.weight(0.5f))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .aspectRatio(1f)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ ->
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val p = change.position - c
                        // 0 at the top, clockwise.
                        var a = atan2(p.y, p.x) + PI.toFloat() / 2f
                        if (a < 0) a += 2 * PI.toFloat()
                        cursor = (a / (2 * PI.toFloat()) * days).coerceIn(0f, (lastDay - 1).toFloat())
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2)
                val outer = size.minDimension / 2 * 0.96f
                val inner = outer * 0.60f
                val barMax = outer * 0.30f
                fun at(dayIndex: Float, radius: Float): Offset {
                    val a = (dayIndex / days) * 2 * PI.toFloat() - PI.toFloat() / 2
                    return Offset(center.x + cos(a) * radius, center.y + sin(a) * radius)
                }
                // The faint ring of the year.
                drawCircle(Proto.Line, radius = inner, center = center, style = Stroke(1.dp.toPx()))
                // One bar per day: the photos of that day, brighter for the days the cursor has passed.
                for (d in 0 until days) {
                    val count = counts[d]
                    if (d >= lastDay) {
                        drawCircle(Proto.Line, radius = 1.2.dp.toPx(), center = at(d.toFloat(), inner + 4.dp.toPx()))
                        continue
                    }
                    val share = sqrt(count / maxCount)
                    val length = 3.dp.toPx() + barMax * share
                    val passed = d <= cursor
                    val color = lerp(Proto.Sky, Proto.Gold, share.coerceIn(0f, 1f))
                    drawLine(
                        color.copy(alpha = if (passed) 0.95f else 0.28f),
                        start = at(d.toFloat(), inner + 2.dp.toPx()),
                        end = at(d.toFloat(), inner + 2.dp.toPx() + length),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                // The months, on the outside.
                var start = 0
                for (m in 1..12) {
                    val length = Day.monthLength(SampleYear.YEAR, m)
                    val mid = start + length / 2f
                    val label = measurer.measure(Day.shortMonths[m - 1], TextStyle(color = Proto.Muted, fontSize = 11.sp))
                    val pos = at(mid, outer - 2.dp.toPx())
                    drawText(label, topLeft = Offset(pos.x - label.size.width / 2f, pos.y - label.size.height / 2f))
                    drawLine(Proto.Line, at(start.toFloat(), inner - 6.dp.toPx()), at(start.toFloat(), inner - 1.dp.toPx()), 1.dp.toPx())
                    start += length
                }
                // The moments: a gold point each.
                momentDays.forEachIndexed { i, d ->
                    val hit = i == nearest && onMoment
                    drawCircle(Proto.Gold.copy(alpha = if (hit) 1f else 0.7f), radius = (if (hit) 5f else 3.2f).dp.toPx(), center = at(d.toFloat(), inner - 5.dp.toPx()))
                }
                // The cursor: a hand from the photo to the edge, with a glow.
                val tip = at(cursor, inner + barMax + 8.dp.toPx())
                drawLine(
                    Brush.linearGradient(listOf(Proto.Gold.copy(alpha = 0f), Proto.Gold), start = at(cursor, inner - 4.dp.toPx()), end = tip),
                    start = at(cursor, inner - 4.dp.toPx()),
                    end = tip,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(Proto.Gold.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = tip)
                drawCircle(Proto.Gold, radius = 4.5.dp.toPx(), center = tip)
                // A soft arc that shows the speed and side of the tilt.
                if (abs(tilt.x) > 0.02f) {
                    rotate(cursor / days * 360f - 90f, center) {
                        drawArc(
                            Proto.Gold.copy(alpha = 0.35f),
                            startAngle = if (tilt.x > 0) 0f else -abs(tilt.x) * 40f,
                            sweepAngle = abs(tilt.x) * 40f,
                            useCenter = false,
                            topLeft = Offset(center.x - inner + 10.dp.toPx(), center.y - inner + 10.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size((inner - 10.dp.toPx()) * 2, (inner - 10.dp.toPx()) * 2),
                            style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }
            // The photo of the nearest moment, in the middle, clear when the cursor is on it.
            val distance = abs(momentDays[nearest] - cursor)
            Crossfade(targetState = nearest, animationSpec = tween(350), label = "moment") { index ->
                val image = photos[memories[index].asset]
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .border(2.dp, Proto.Gold.copy(alpha = if (onMoment) 0.9f else 0.2f), CircleShape)
                        .alpha((1f - distance / 30f).coerceIn(0.25f, 1f)),
                ) {
                    if (image != null) Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        // What the cursor points at.
        val date = Day.ofYearDay(SampleYear.YEAR, day + 1)
        val memory = memories[nearest]
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(date.long(), color = Proto.Ink, fontSize = 22.sp, fontFamily = Proto.Serif)
            Spacer(Modifier.height(4.dp))
            // The month around the cursor: its photos, and the share of the year.
            val monthStart = Day(SampleYear.YEAR, date.month, 1).dayOfYear - 1
            val monthEnd = minOf(monthStart + Day.monthLength(SampleYear.YEAR, date.month), lastDay)
            val monthTotal = (monthStart until monthEnd).sumOf { counts[it] }
            Text(
                "${counts[day]} photo${if (counts[day] > 1) "s" else ""} ce jour-là · " +
                    "${Day.months[date.month - 1].replaceFirstChar { it.uppercase() }} : $monthTotal photos",
                color = if (onMoment) Proto.Gold else Proto.Muted,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.height(54.dp), contentAlignment = Alignment.Center) {
                if (onMoment) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(memory.title, color = Proto.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("${memory.place} · ${memory.seen.joinToString(", ")}", color = Proto.Muted, fontSize = 13.sp)
                    }
                } else {
                    Text(
                        if (memory.date.dayOfYear - 1 > cursor) "Prochain moment : ${memory.title}, le ${memory.date.short()}"
                        else "Dernier moment : ${memory.title}, le ${memory.date.short()}",
                        color = Proto.Muted,
                        fontSize = 13.sp,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Hint(
            if (tilt.available) "Penche à gauche pour remonter le temps, à droite pour avancer. Plus tu penches, plus ça défile."
            else "Pas de capteur d'inclinaison : tourne le doigt autour du cadran.",
        )
        ButtonRow {
            ProtoButton("‹ Moment", onClick = {
                val before = momentDays.lastOrNull { it < cursor - 1 } ?: momentDays.first()
                cursor = before.toFloat()
            })
            ProtoButton("Aujourd'hui", onClick = { cursor = (lastDay - 1).toFloat() })
            ProtoButton("Moment ›", onClick = {
                val after = momentDays.firstOrNull { it > cursor + 1 } ?: momentDays.last()
                cursor = after.toFloat()
            })
        }
    }
}
