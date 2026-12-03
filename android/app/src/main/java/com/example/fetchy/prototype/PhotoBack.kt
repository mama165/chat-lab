package com.example.fetchy.prototype

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 02 · The back of the photo. Each photo is a print: a clear tilt turns it over, like a real card in the hand,
 * and the back reads as a postcard written by the app (date and hour, place, what the image model sees, the
 * photos of the same day). A small tilt only sways it. A tap turns it too; a swipe goes to the next photo.
 */
@Composable
fun PhotoBack(onBack: () -> Unit) {
    val tilt = rememberTilt()
    val haptics = rememberHaptics()
    val memories = SampleYear.memories
    var index by remember { mutableIntStateOf(6) }
    val turn = remember { Animatable(0f) }
    var showingBack by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    fun flip() {
        showingBack = !showingBack
        haptics.click()
        scope.launch { turn.animateTo(if (showingBack) 180f else 0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)) }
    }

    fun go(step: Int) {
        val next = (index + step).mod(memories.size)
        scope.launch {
            if (showingBack) {
                showingBack = false
                turn.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            }
            index = next
            haptics.tick()
        }
    }

    LaunchedEffect(Unit) {
        val latch = TiltLatch(fire = 0.6f, rearm = 0.2f)
        snapshotFlow { tilt.x }.collect { if (latch.update(it) != 0) flip() }
    }

    val memory = memories[index]
    val image = rememberPhoto(memory.asset)
    Column(Modifier.fillMaxSize()) {
        ProtoBar("Le verso", tilt, onBack)
        Text(
            "${index + 1} / ${memories.size}",
            color = Proto.Muted,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = { if (abs(total) > 80f) go(if (total < 0) 1 else -1) },
                    ) { _, amount -> total += amount }
                },
            contentAlignment = Alignment.Center,
        ) {
            val angle = turn.value
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .aspectRatio(0.66f)
                    .graphicsLayer {
                        rotationY = angle + tilt.x * 14f
                        rotationX = -tilt.y * 8f
                        cameraDistance = 14f * density.density
                    }
                    .shadow(24.dp, RoundedCornerShape(6.dp))
                    .clickable(remember { MutableInteractionSource() }, indication = null) { flip() },
            ) {
                // The front until the card is edge-on, then the back, drawn mirrored so it reads the right way.
                val front = (angle + tilt.x * 14f).let { a -> val m = a.mod(360f); m < 90f || m > 270f }
                if (front) {
                    Box(Modifier.fillMaxSize().background(Proto.Paper).padding(10.dp)) {
                        if (image != null) Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        // A glare that moves with the tilt, as on glossy paper.
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.linearGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.18f), Color.Transparent),
                                    start = Offset(300f * (tilt.x + 0.2f), 0f),
                                    end = Offset(300f * (tilt.x + 1.2f), 900f),
                                ),
                            ),
                        )
                    }
                } else {
                    Postcard(memory, image, Modifier.fillMaxSize().graphicsLayer { rotationY = 180f })
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(memory.title, color = Proto.Ink, fontSize = 20.sp, fontFamily = Proto.Serif)
            Text(memory.date.long(), color = Proto.Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(8.dp))
        Hint(
            if (tilt.available) "Penche franchement puis reviens : la photo se retourne. Glisse pour changer de photo."
            else "Touche la photo pour la retourner. Glisse pour changer de photo.",
        )
        ButtonRow {
            ProtoButton("‹", onClick = { go(-1) })
            ProtoButton(if (showingBack) "Voir la photo" else "Retourner", onClick = { flip() }, filled = true)
            ProtoButton("›", onClick = { go(1) })
        }
    }
}

/** The back of the print: a postcard, with what the app knows about the photo. */
@Composable
private fun Postcard(memory: Memory, image: androidx.compose.ui.graphics.ImageBitmap?, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    Box(modifier.background(Proto.Paper).padding(16.dp)) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                // The postmark: a double ring with the place and the date.
                Canvas(Modifier.size(96.dp)) {
                    val r = size.minDimension / 2
                    val ink = Proto.PaperInk.copy(alpha = 0.55f)
                    drawCircle(ink, r * 0.96f, style = Stroke(1.5.dp.toPx()))
                    drawCircle(ink, r * 0.70f, style = Stroke(1.dp.toPx()))
                    val place = memory.place.substringBefore(",").uppercase().take(16)
                    val top = measurer.measure(place, TextStyle(color = ink, fontSize = 8.sp, fontWeight = FontWeight.Bold))
                    drawText(top, topLeft = Offset(center.x - top.size.width / 2f, center.y - r * 0.5f))
                    val d = memory.date
                    val mid = measurer.measure("${d.day}·${d.month}·${d.year % 100}", TextStyle(color = ink, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    drawText(mid, topLeft = Offset(center.x - mid.size.width / 2f, center.y - mid.size.height / 2f))
                    val bottom = measurer.measure(memory.hour, TextStyle(color = ink, fontSize = 8.sp))
                    drawText(bottom, topLeft = Offset(center.x - bottom.size.width / 2f, center.y + r * 0.28f))
                    // The wavy cancel lines.
                    for (k in 0..3) {
                        val y = center.y - r * 0.3f + k * r * 0.2f
                        drawLine(ink, Offset(center.x + r * 0.98f, y), Offset(center.x + r * 1.9f, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 5f)))
                    }
                }
                // The stamp: the photo itself, small, with a perforated edge.
                Box(
                    Modifier
                        .width(64.dp)
                        .height(80.dp)
                        .background(Color.White)
                        .padding(4.dp),
                ) {
                    if (image != null) Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Color.White, style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(memory.note, color = Proto.PaperInk, fontSize = 22.sp, lineHeight = 28.sp, fontFamily = FontFamily.Cursive)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth().weight(1f)) {
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Quand", "${memory.date.long()}, ${memory.hour}")
                    Field("Où", "${memory.place} · ${SampleYear.distance(memory).replaceFirstChar { it.lowercase() }}")
                    Field("Prise avec", SampleYear.camera(memory))
                    Field("Ce jour-là", "${memory.sameDay} photos · ${memory.faces} visage${if (memory.faces > 1) "s" else ""}")
                    Text("CE QUE FETCHY Y VOIT", color = Proto.PaperInk.copy(alpha = 0.5f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        memory.seen.forEach { Tag(it, Color(0xFF3D5A80)) }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).clip(RoundedCornerShape(1.dp)).background(Proto.PaperInk.copy(alpha = 0.15f)))
            Spacer(Modifier.height(6.dp))
            Text("Date, lieu et mots trouvés par Fetchy dans la photo", color = Proto.PaperInk.copy(alpha = 0.45f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun Field(label: String, value: String) {
    Column {
        Text(label.uppercase(), color = Proto.PaperInk.copy(alpha = 0.5f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Proto.PaperInk, fontSize = 13.sp, lineHeight = 17.sp)
    }
}
