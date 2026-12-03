package com.example.fetchy.prototype

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private sealed interface AlbumPage {
    data object Cover : AlbumPage
    data class Moment(val memory: Memory, val number: Int) : AlbumPage
    data object End : AlbumPage
}

private sealed interface Export {
    data object Idle : Export
    data class Working(val progress: Float, val preview: ImageBitmap?) : Export
    data class Done(val uri: Uri?, val seconds: Float, val path: String) : Export
    data class Failed(val message: String) : Export
}

/**
 * 04 · The album. The moments kept on the tray (or all of them) become a paper album. Leaning the phone lifts the
 * corner of the page, and a clear lean turns it, to the left for the next page and to the right to go back.
 * A swipe or the buttons turn it too. The last page makes a short video of the album, drawn and encoded on the phone.
 */
@Composable
fun TiltAlbum(chosen: List<String>, onBack: () -> Unit) {
    val tilt = rememberTilt()
    val haptics = rememberHaptics()
    val photos = rememberAllPhotos()
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val memories = remember(chosen) {
        SampleYear.memories.filter { chosen.isEmpty() || it.asset in chosen }
    }
    val pages = remember(memories) {
        buildList {
            add(AlbumPage.Cover)
            memories.forEachIndexed { i, m -> add(AlbumPage.Moment(m, i + 1)) }
            add(AlbumPage.End)
        }
    }
    // [page] is the page lying open; [turn] is the angle of the page in movement, from 0 (flat) to -180 (turned).
    var page by remember { mutableIntStateOf(0) }
    var turning by remember { mutableIntStateOf(-1) }
    val turn = remember { Animatable(0f) }
    var busy by remember { mutableStateOf(false) }
    var export by remember { mutableStateOf<Export>(Export.Idle) }

    fun next() {
        if (busy || page >= pages.size - 1) return
        busy = true
        scope.launch {
            turning = page
            turn.animateTo(-180f, tween(620, easing = FastOutSlowInEasing))
            page++
            turning = -1
            turn.snapTo(0f)
            haptics.click()
            busy = false
        }
    }

    fun previous() {
        if (busy || page <= 0) return
        busy = true
        scope.launch {
            page--
            turning = page
            turn.snapTo(-180f)
            turn.animateTo(0f, tween(620, easing = FastOutSlowInEasing))
            turning = -1
            haptics.click()
            busy = false
        }
    }

    LaunchedEffect(Unit) {
        val latch = TiltLatch(fire = 0.55f, rearm = 0.2f)
        snapshotFlow { tilt.x }.collect {
            when (latch.update(it)) {
                -1 -> next()
                1 -> previous()
            }
        }
    }

    fun startExport() {
        if (export is Export.Working) return
        export = Export.Working(0f, null)
        view.keepScreenOn = true
        scope.launch {
            export = try {
                val result = withContext(Dispatchers.Default) {
                    val file = File(context.cacheDir, "fetchy-album-${SampleYear.YEAR}-${System.currentTimeMillis() / 1000}.mp4")
                    val video = AlbumVideo(context, memories)
                    var lastShown = 0f
                    val seconds = video.encode(file) { progress, frame ->
                        if (frame != null || progress - lastShown > 0.01f) {
                            lastShown = progress
                            val preview = frame?.let { Bitmap.createScaledBitmap(it, 180, 320, true).asImageBitmap() }
                            val current = export
                            export = Export.Working(progress, preview ?: (current as? Export.Working)?.preview)
                        }
                    }
                    val uri = AlbumVideo.publish(context, file)
                    val path = if (uri != null) "Films/Fetchy/${file.name}" else "Android/data/${context.packageName}/files/Movies/${file.name}"
                    if (uri != null) file.delete()
                    Export.Done(uri, seconds, path)
                }
                haptics.click()
                result
            } catch (e: Exception) {
                Export.Failed(e.message ?: e.toString())
            } finally {
                view.keepScreenOn = false
            }
        }
    }
    DisposableEffect(Unit) { onDispose { view.keepScreenOn = false } }

    Column(Modifier.fillMaxSize()) {
        ProtoBar("L'album", tilt, onBack)
        Text(
            if (chosen.isEmpty()) "Tous les moments · passe par le plateau pour choisir" else "${memories.size} moments choisis sur le plateau",
            color = Proto.Muted,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .pointerInput(Unit) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total < -60f) next()
                            if (total > 60f) previous()
                        },
                    ) { _, amount -> total += amount }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxWidth().aspectRatio(0.68f)) {
                // While a page turns, [turning] is the page in movement and the next one lies under it.
                // At rest, a small lean lifts the corner of the open page and shows a little of the next.
                val angle = if (turning >= 0) turn.value else liftAngle(tilt.x, page, pages.size)
                val top = if (turning >= 0) turning else page
                val under = if (angle < 0f) (top + 1).coerceAtMost(pages.size - 1) else top
                PageView(pages[under], photos, memories.size, onExport = ::startExport, modifier = Modifier.fillMaxSize())
                if (angle < 0f) {
                    // The shadow the lifted page casts on the one under it, darkest when it stands upright.
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f * (1f - abs(angle + 90f) / 90f).coerceIn(0f, 1f))))
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationY = angle
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                cameraDistance = 18f * density.density
                            },
                    ) {
                        if (angle > -90f) {
                            PageView(pages[top], photos, memories.size, onExport = ::startExport, modifier = Modifier.fillMaxSize())
                            // The light on the bending paper.
                            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = (-angle / 90f).coerceIn(0f, 1f) * 0.3f)))))
                        } else {
                            // Past the half turn, the back of the page: plain paper.
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(4.dp, 14.dp, 14.dp, 4.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFFE9E1D1), Proto.Paper))),
                            )
                        }
                    }
                }
            }
        }
        Text(
            "${page + 1} / ${pages.size}",
            color = Proto.Muted,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Hint(
            if (tilt.available) "Penche à gauche pour tourner la page, à droite pour revenir. Un petit penché soulève le coin."
            else "Glisse vers la gauche pour tourner la page, vers la droite pour revenir.",
        )
        ButtonRow {
            ProtoButton("‹", onClick = { previous() })
            ProtoButton("Créer la vidéo", onClick = { startExport() }, filled = true)
            ProtoButton("›", onClick = { next() })
        }
    }

    AnimatedVisibility(visible = export !is Export.Idle, enter = fadeIn(), exit = fadeOut()) {
        ExportPanel(
            export = export,
            onClose = { if (export !is Export.Working) export = Export.Idle },
            onOpen = { uri ->
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                    )
                }
            },
            onShare = { uri ->
                runCatching {
                    val send = Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM, uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    context.startActivity(Intent.createChooser(send, "Partager la vidéo"))
                }
            },
        )
    }
}

/** A small lean lifts the corner of the page, before the latch turns it. Forward only, and not on the last page. */
private fun liftAngle(tiltX: Float, page: Int, pages: Int): Float =
    if (tiltX < 0f && page < pages - 1) (tiltX / 0.55f).coerceIn(-1f, 0f) * 28f else 0f

@Composable
private fun PageView(page: AlbumPage, photos: Map<String, ImageBitmap>, count: Int, onExport: () -> Unit, modifier: Modifier) {
    when (page) {
        AlbumPage.Cover -> Cover(photos, count, modifier)
        is AlbumPage.Moment -> MomentPage(page.memory, page.number, photos[page.memory.asset], modifier)
        AlbumPage.End -> EndPage(count, onExport, modifier)
    }
}

/** The cover: blue cloth, gold letters, three prints. */
@Composable
private fun Cover(photos: Map<String, ImageBitmap>, count: Int, modifier: Modifier) {
    Box(
        modifier
            .shadow(16.dp, RoundedCornerShape(4.dp, 14.dp, 14.dp, 4.dp))
            .clip(RoundedCornerShape(4.dp, 14.dp, 14.dp, 4.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF223A63), Color(0xFF15264A)))),
    ) {
        // The spine.
        Box(Modifier.fillMaxHeight().fillMaxWidth(0.06f).background(Color.Black.copy(alpha = 0.25f)))
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(20.dp))
            Text("MON ANNÉE", color = Proto.Gold, fontSize = 14.sp, letterSpacing = 6.sp, fontWeight = FontWeight.Bold)
            Text("${SampleYear.YEAR}", color = Proto.Gold, fontSize = 64.sp, fontFamily = Proto.Serif)
            Box(Modifier.size(60.dp, 1.dp).background(Proto.Gold.copy(alpha = 0.6f)))
            Spacer(Modifier.height(24.dp))
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                listOf("beach.jpg", "golden-retriever.jpg", "two-smiling-women.jpg").forEachIndexed { k, asset ->
                    val image = photos[asset] ?: return@forEachIndexed
                    Box(
                        Modifier
                            .size(96.dp, 128.dp)
                            .graphicsLayer {
                                rotationZ = (k - 1) * 9f
                                translationX = (k - 1) * 70.dp.toPx()
                                translationY = if (k == 1) -10.dp.toPx() else 6.dp.toPx()
                            }
                            .shadow(8.dp)
                            .background(Proto.Paper)
                            .padding(5.dp),
                    ) { Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                }
            }
            Text("$count moments", color = Proto.Paper.copy(alpha = 0.8f), fontSize = 14.sp)
        }
    }
}

/** A page of the album: the print, slightly askew, its title, date, place and the note. */
@Composable
private fun MomentPage(memory: Memory, number: Int, image: ImageBitmap?, modifier: Modifier) {
    Box(
        modifier
            .shadow(16.dp, RoundedCornerShape(4.dp, 14.dp, 14.dp, 4.dp))
            .clip(RoundedCornerShape(4.dp, 14.dp, 14.dp, 4.dp))
            .background(Proto.Paper),
    ) {
        // The fold, on the left edge.
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color.Black.copy(alpha = 0.18f), 0.08f to Color.Transparent)))
        Column(Modifier.fillMaxSize().padding(22.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(memory.date.monthYear().uppercase(), color = Proto.PaperInk.copy(alpha = 0.55f), fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("N° $number", color = Proto.PaperInk.copy(alpha = 0.4f), fontSize = 11.sp)
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxSize(0.92f)
                        .graphicsLayer { rotationZ = if (number % 2 == 0) 1.6f else -1.8f }
                        .shadow(6.dp)
                        .background(Color.White)
                        .padding(7.dp),
                ) {
                    if (image != null) Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                // A bit of tape on the corner.
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(64.dp, 18.dp)
                        .graphicsLayer { rotationZ = -4f }
                        .background(Color(0x66E9C46A)),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(memory.title, color = Proto.PaperInk, fontSize = 24.sp, fontFamily = Proto.Serif)
            Text("${memory.date.long()} · ${memory.place}", color = Proto.PaperInk.copy(alpha = 0.6f), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text(memory.note, color = Color(0xFF3D5A80), fontSize = 17.sp, fontFamily = FontFamily.Cursive)
        }
    }
}

/** The last page: the count, and the video. */
@Composable
private fun EndPage(count: Int, onExport: () -> Unit, modifier: Modifier) {
    Box(
        modifier
            .shadow(16.dp, RoundedCornerShape(4.dp, 14.dp, 14.dp, 4.dp))
            .clip(RoundedCornerShape(4.dp, 14.dp, 14.dp, 4.dp))
            .background(Proto.Paper),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            Text("Fin", color = Proto.PaperInk, fontSize = 44.sp, fontFamily = Proto.Serif)
            Spacer(Modifier.height(6.dp))
            Text("$count moments, une année", color = Proto.PaperInk.copy(alpha = 0.6f), fontSize = 14.sp)
            Spacer(Modifier.height(28.dp))
            Text(
                "Fais-en une vidéo de ${VideoPlan(count).totalSeconds.toInt()} secondes, au format story, sans rien envoyer sur internet.",
                color = Proto.PaperInk.copy(alpha = 0.75f),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Proto.Night)
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onExport)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) { Text("Créer la vidéo", color = Proto.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
}

/** The video being made, then made: a ring of progress over the frame being drawn, then open and share. */
@Composable
private fun ExportPanel(export: Export, onClose: () -> Unit, onOpen: (Uri) -> Unit, onShare: (Uri) -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Proto.Night.copy(alpha = 0.92f))
            .clickable(remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(28.dp)) {
            when (export) {
                is Export.Working -> {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(180.dp, 320.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Proto.Card)
                                .border(1.dp, Proto.Line, RoundedCornerShape(18.dp)),
                        ) {
                            export.preview?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                        }
                        Canvas(Modifier.size(230.dp)) {
                            drawArc(Proto.Line, -90f, 360f, false, style = Stroke(4.dp.toPx()))
                            drawArc(Proto.Gold, -90f, 360f * export.progress, false, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                    Spacer(Modifier.height(22.dp))
                    Text("Montage en cours · ${(export.progress * 100).toInt()} %", color = Proto.Ink, fontSize = 17.sp)
                    Text("Tout se fait sur le téléphone", color = Proto.Muted, fontSize = 13.sp)
                }
                is Export.Done -> {
                    Text("La vidéo est prête", color = Proto.Ink, fontSize = 26.sp, fontFamily = Proto.Serif)
                    Spacer(Modifier.height(6.dp))
                    Text("${export.seconds.toInt()} secondes · 720 × 1280 · ${export.path}", color = Proto.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(22.dp))
                    val uri = export.uri
                    if (uri != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProtoButton("Regarder", onClick = { onOpen(uri) }, filled = true)
                            ProtoButton("Partager", onClick = { onShare(uri) })
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    ProtoButton("Fermer", onClick = onClose)
                }
                is Export.Failed -> {
                    Text("La vidéo n'a pas pu être créée", color = Proto.Coral, fontSize = 20.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(export.message, color = Proto.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    ProtoButton("Fermer", onClick = onClose)
                }
                Export.Idle -> Unit
            }
        }
    }
}
