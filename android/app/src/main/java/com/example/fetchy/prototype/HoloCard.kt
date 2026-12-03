package com.example.fetchy.prototype

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 05 · The moment of the year. The days the person took the most photos, found by counting alone, become
 * collectible cards: the photo sits deeper than the frame and the words, and a holographic foil and a glare
 * move with the phone. Purely for the pleasure of it; a finger on the card does the same as the tilt.
 */
@Composable
fun HoloCard(onBack: () -> Unit) {
    val tilt = rememberTilt()
    val photos = rememberAllPhotos()
    val ranking = remember { SampleYear.memories.sortedByDescending { it.sameDay }.take(3) }
    var rank by remember { mutableIntStateOf(0) }
    // A finger on the card replaces the tilt while it touches.
    var touch by remember { mutableStateOf<Offset?>(null) }
    var touchX by remember { mutableFloatStateOf(0f) }
    var touchY by remember { mutableFloatStateOf(0f) }
    val tx = if (touch != null) touchX else tilt.x
    val ty = if (touch != null) touchY else tilt.y

    Column(Modifier.fillMaxSize()) {
        ProtoBar("Le moment de l'année", tilt, onBack)
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = rank,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(200)) },
                label = "card",
            ) { r ->
                val memory = ranking[r]
                Card(
                    memory = memory,
                    rank = r + 1,
                    image = photos[memory.asset],
                    tx = tx,
                    ty = ty,
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .aspectRatio(0.69f)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { touch = it },
                                onDragEnd = { touch = null },
                                onDragCancel = { touch = null },
                            ) { change, _ ->
                                touchX = (change.position.x / size.width * 2 - 1).coerceIn(-1f, 1f)
                                touchY = (change.position.y / size.height * 2 - 1).coerceIn(-1f, 1f)
                            }
                        },
                )
            }
        }
        val memory = ranking[rank]
        Text(
            when (rank) {
                0 -> "Ton jour le plus photographié de l'année"
                1 -> "Ton deuxième jour le plus photographié"
                else -> "Ton troisième jour le plus photographié"
            },
            color = Proto.Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        Hint(
            "${memory.sameDay} photos ce jour-là, contre ${SampleYear.totalPhotos / SampleYear.LAST_DAY} un jour ordinaire. " +
                "Fetchy le trouve tout seul, en comptant. " +
                if (tilt.available) "Bouge le téléphone pour faire briller la carte." else "Glisse le doigt sur la carte pour la faire briller.",
        )
        ButtonRow {
            ranking.indices.forEach { i ->
                ProtoButton("N° ${i + 1}", onClick = { rank = i }, filled = i == rank)
            }
        }
    }
}

@Composable
private fun Card(memory: Memory, rank: Int, image: ImageBitmap?, tx: Float, ty: Float, modifier: Modifier) {
    val density = LocalDensity.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .graphicsLayer {
                rotationY = tx * 18f
                rotationX = -ty * 14f
                cameraDistance = 16f * density.density
            }
            .shadow(28.dp, shape)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF2B2140), Color(0xFF0F1A33))))
            .border(3.dp, Brush.linearGradient(listOf(Proto.Gold, Color(0xFFFFF1C7), Proto.Gold, Color(0xFF9C7A2B))), shape)
            .padding(10.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("MOMENT DE L'ANNÉE", color = Proto.Gold, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("N° $rank", color = Proto.Gold, fontSize = 13.sp, fontFamily = Proto.Serif)
            }
            // The photo window: the picture is set deeper, so it slides the other way from the frame.
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .holoFoil(tx, ty)
                    .border(1.dp, Proto.Gold.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
            ) {
                if (image != null) {
                    Image(
                        image,
                        null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.14f
                                scaleY = 1.14f
                                translationX = -tx * 14.dp.toPx()
                                translationY = -ty * 14.dp.toPx()
                            },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            // The words sit above the photo: they move a little with the card.
            Column(
                Modifier
                    .padding(horizontal = 8.dp)
                    .graphicsLayer {
                        translationX = tx * 4.dp.toPx()
                        translationY = ty * 4.dp.toPx()
                    },
            ) {
                Text(memory.title, color = Proto.Ink, fontSize = 24.sp, fontFamily = Proto.Serif)
                Text("${memory.date.long()} · ${memory.place}", color = Proto.Muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Stat("${memory.sameDay}", "photos")
                    Stat("${memory.faces}", "visages")
                    Stat(memory.hour, "1re photo")
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        // The glare over the whole card.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val c = Offset(size.width * (0.5f + tx * 0.6f), size.height * (0.35f + ty * 0.6f))
                    drawRect(
                        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), center = c, radius = size.maxDimension * 0.55f),
                        blendMode = BlendMode.Screen,
                    )
                },
        )
    }
}

/** The foil: bands of colour that slide across with the tilt, blended over the photo, and fine printed lines. */
private fun Modifier.holoFoil(tx: Float, ty: Float): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val shift = (tx + ty) * size.width * 0.8f
        val colors = listOf(
            Color(0x00FF5F6D), Color(0x66FF5F6D), Color(0x66FFC371), Color(0x6647E5BC),
            Color(0x6636D1DC), Color(0x668E7CFF), Color(0x00FF5F6D),
        )
        drawRect(
            Brush.linearGradient(colors, start = Offset(-size.width + shift, 0f), end = Offset(size.width + shift, size.height)),
            blendMode = BlendMode.Overlay,
        )
        val step = 9.dp.toPx()
        var x = -size.height
        while (x < size.width) {
            drawLine(
                Color.White.copy(alpha = 0.05f + 0.05f * kotlin.math.abs(tx)),
                Offset(x, size.height),
                Offset(x + size.height, 0f),
                strokeWidth = 1f,
            )
            x += step
        }
    }

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Proto.Gold, fontSize = 18.sp, fontFamily = Proto.Serif)
        Text(label, color = Proto.Muted, fontSize = 11.sp)
    }
}
