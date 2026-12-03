package com.example.fetchy.prototype

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 03 · The tray. The photo rests on a tray and rolls like a ball where the phone leans: to the left it goes into
 * the album, to the right it is set aside. Fetchy says above each photo what it would do and why, and the end
 * shows how often the person agreed with it. The card can also be thrown by hand, or sent with the buttons.
 */
@Composable
fun TiltTray(onBack: () -> Unit, onDone: (List<String>) -> Unit) {
    val tilt = rememberTilt()
    val haptics = rememberHaptics()
    val photos = rememberAllPhotos()
    val memories = SampleYear.memories
    val scope = rememberCoroutineScope()

    var index by remember { mutableIntStateOf(0) }
    val kept = remember { mutableStateListOf<String>() }
    val aside = remember { mutableStateListOf<String>() }
    var agreed by remember { mutableIntStateOf(0) }
    var ball by remember { mutableStateOf(TrayMath.Ball(0f, 0f)) }
    // A new photo waits for the phone to come back near flat, so it does not fall at once into the same bin.
    var waitingFlat by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    val arrival = remember { Animatable(1f) }

    fun decide(side: Int) {
        if (index >= memories.size) return
        val memory = memories[index]
        if (side < 0) kept += memory.asset else aside += memory.asset
        if ((side < 0) == memory.verdict.keep) agreed++
        haptics.click()
        index++
        ball = TrayMath.Ball(0f, 0f)
        waitingFlat = abs(tilt.x) > 0.2f
        scope.launch {
            arrival.snapTo(0f)
            arrival.animateTo(1f, tween(320))
        }
    }

    LaunchedEffect(Unit) {
        var previous = 0L
        while (true) {
            withFrameNanos { now ->
                val seconds = if (previous == 0L) 0f else ((now - previous) / 1e9f).coerceAtMost(0.05f)
                previous = now
                if (waitingFlat && abs(tilt.x) < 0.15f) waitingFlat = false
                if (!dragging && !waitingFlat && index < memories.size) {
                    ball = TrayMath.step(ball, tilt.x, seconds)
                    val landed = TrayMath.landed(ball)
                    if (landed != 0) decide(landed)
                }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        ProtoBar("Le plateau", tilt, onBack)
        if (index >= memories.size) {
            TraySummary(
                kept = kept.size,
                aside = aside.size,
                agreed = agreed,
                total = memories.size,
                photos = photos,
                keptAssets = kept,
                onAlbum = { onDone(kept.toList()) },
                onAgain = {
                    kept.clear(); aside.clear(); agreed = 0; index = 0
                    ball = TrayMath.Ball(0f, 0f)
                },
            )
            return@Column
        }
        val memory = memories[index]
        // Fetchy's suggestion for the photo on the tray.
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${index + 1} / ${memories.size} · ${memory.title}", color = Proto.Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Tag(
                (if (memory.verdict.keep) "Fetchy la garderait : " else "Fetchy l'écarterait : ") + memory.verdict.reason,
                if (memory.verdict.keep) Proto.Mint else Proto.Coral,
            )
        }
        Spacer(Modifier.height(10.dp))
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.radialGradient(listOf(Color(0xFF1E2A47), Color(0xFF121A2E))))
                .border(1.dp, Proto.Line, RoundedCornerShape(28.dp)),
        ) {
            val density = LocalDensity.current
            val width = maxWidth
            val cardWidth = width * 0.42f
            val binWidth = width * 0.2f
            // From -1..1 to the offset of the card: at ±1 the centre of the card reaches the edge of a bin.
            val travel = (width / 2) - binWidth
            val near = ball.x
            Bin("Dans l'album", Proto.Mint, kept, photos, glow = (-near).coerceIn(0f, 1f), Modifier.align(Alignment.CenterStart).width(binWidth).fillMaxHeight())
            Bin("Pas cette fois", Proto.Coral, aside, photos, glow = near.coerceIn(0f, 1f), Modifier.align(Alignment.CenterEnd).width(binWidth).fillMaxHeight())
            val image = photos[memory.asset]
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = travel * ball.x)
                    .width(cardWidth)
                    .height(cardWidth * 1.45f)
                    .graphicsLayer {
                        rotationZ = ball.v * 9f
                        val s = 0.6f + 0.4f * arrival.value
                        scaleX = s
                        scaleY = s
                        alpha = arrival.value
                    }
                    .shadow(18.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Proto.Paper)
                    .padding(6.dp)
                    .pointerInput(index) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragging = true },
                            onDragEnd = {
                                dragging = false
                                val landed = TrayMath.landed(ball)
                                if (landed != 0) decide(landed)
                            },
                            onDragCancel = { dragging = false },
                        ) { _, amount ->
                            val perPx = 1f / with(density) { travel.toPx() }
                            ball = TrayMath.Ball((ball.x + amount * perPx).coerceIn(-1.2f, 1.2f), amount * perPx * 30f)
                        }
                    },
            ) {
                if (image != null) Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)))
            }
            if (waitingFlat) {
                Text(
                    "Remets à plat",
                    color = Proto.Gold,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Hint(
            if (tilt.available) "Penche à gauche pour la garder, à droite pour l'écarter. Tu peux aussi la lancer du doigt."
            else "Lance la photo du doigt vers un côté, ou utilise les boutons.",
        )
        ButtonRow {
            ProtoButton("‹ Garder", onClick = { decide(-1) })
            ProtoButton("Écarter ›", onClick = { decide(1) })
        }
    }
}

/** One side of the tray: its label, and the photos already dropped there, stacked. */
@Composable
private fun Bin(label: String, color: Color, assets: List<String>, photos: Map<String, ImageBitmap>, glow: Float, modifier: Modifier) {
    Box(
        modifier.background(
            Brush.horizontalGradient(
                if (color == Proto.Mint) listOf(color.copy(alpha = 0.10f + glow * 0.30f), Color.Transparent)
                else listOf(Color.Transparent, color.copy(alpha = 0.10f + glow * 0.30f)),
            ),
        ),
    ) {
        Column(
            Modifier.fillMaxSize().padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text("${assets.size}", color = color, fontSize = 22.sp, fontFamily = Proto.Serif)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().weight(1f)) {
                assets.takeLast(5).forEachIndexed { i, asset ->
                    val image = photos[asset] ?: return@forEachIndexed
                    Image(
                        image,
                        null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (i * 14).dp)
                            .graphicsLayer { rotationZ = if (i % 2 == 0) -6f else 5f }
                            .size(44.dp, 58.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(2.dp, Proto.Paper, RoundedCornerShape(6.dp)),
                    )
                }
            }
        }
    }
}

/** The end of the tray: the counts, the agreement with Fetchy, and the way to the album. */
@Composable
private fun TraySummary(
    kept: Int,
    aside: Int,
    agreed: Int,
    total: Int,
    photos: Map<String, ImageBitmap>,
    keptAssets: List<String>,
    onAlbum: () -> Unit,
    onAgain: () -> Unit,
) {
    AnimatedVisibility(visible = true, enter = fadeIn(tween(400))) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            Text("Tri terminé", color = Proto.Ink, fontSize = 30.sp, fontFamily = Proto.Serif)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Stat("$kept", "dans l'album", Proto.Mint)
                Stat("$aside", "écartées", Proto.Coral)
                Stat("$agreed/$total", "comme Fetchy", Proto.Gold)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                when {
                    agreed == total -> "Vous êtes d'accord sur tout : Fetchy pourrait trier la prochaine série tout seul, en te laissant vérifier."
                    agreed >= total * 0.7 -> "Vous êtes d'accord sur l'essentiel. Les désaccords servent à apprendre tes goûts."
                    else -> "Tu ne tries pas comme Fetchy : tes choix lui apprendraient ce qui compte pour toi."
                },
                color = Proto.Muted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy((-18).dp)) {
                keptAssets.take(7).forEachIndexed { i, asset ->
                    val image = photos[asset] ?: return@forEachIndexed
                    Image(
                        image,
                        null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .graphicsLayer { rotationZ = (i - 3) * 4f }
                            .size(56.dp, 76.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(2.dp, Proto.Paper, RoundedCornerShape(8.dp)),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            ProtoButton("Feuilleter l'album", onClick = onAlbum, filled = true, enabled = kept > 0)
            Spacer(Modifier.height(10.dp))
            ProtoButton("Recommencer", onClick = onAgain)
        }
    }
}

@Composable
private fun Stat(value: String, label: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 30.sp, fontFamily = Proto.Serif)
        Text(label, color = Proto.Muted, fontSize = 12.sp)
    }
}
