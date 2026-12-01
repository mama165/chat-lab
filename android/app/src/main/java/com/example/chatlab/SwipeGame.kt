package com.example.chatlab

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.chatlab.ui.Palette
import kotlinx.coroutines.launch
import kotlin.math.abs

/** The answer given to a photo of the game. */
enum class Verdict { YES, NO, LOWER, SKIP }

/**
 * What the game decided. « Hors sujet » (NO) takes a photo out of this search; « moins pertinent » (LOWER) puts it last
 * of its results; « OK » (YES) puts it first when the search is made again.
 */
class GameResult(
    val refusedKeys: List<String>,
    val loweredKeys: List<String>,
    val keptKeys: List<String>,
    val wordedKeys: List<String>,
    val words: List<String>,
)

private val Green = Color(0xFF1F8A5B)
private val Red = Color(0xFFC2410C)

/** Ideas offered before the person has used any word of their own. */
private val StarterIdeas = listOf("portrait", "sourire", "amis", "famille", "fête", "selfie", "rire", "vacances", "soirée", "studio")

private enum class Stage { WORDS, DECK, SUMMARY }

private fun keyOf(entry: LibraryEntry) = entry.source.ifBlank { entry.path }

private fun plural(count: Int, one: String, many: String) = if (count > 1) many else one

/**
 * The game that follows « Retirer » on a photo: the card of words (what the app saw, ideas, a word of one's own), then the
 * photos that look like it, to answer by a swipe (left: hors sujet, up: moins pertinent, right: OK), then a summary.
 * [onDone] gets the result, or null when the person leaves without keeping anything.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwipeGame(
    selected: LibraryEntry,
    word: String,
    neighbours: List<LibraryEntry>,
    book: PhotoWordBook,
    onDone: (GameResult?) -> Unit,
) {
    var stage by remember { mutableStateOf(Stage.WORDS) }
    val chosen = remember { mutableStateListOf<String>() }
    var spread by remember { mutableStateOf(true) }
    val verdicts = remember { mutableStateMapOf<String, Verdict>() }

    fun result(): GameResult {
        val byVerdict = { v: Verdict -> neighbours.filter { verdicts[keyOf(it)] == v }.map { keyOf(it) } }
        val refusedNeighbours = byVerdict(Verdict.NO)
        return GameResult(
            refusedKeys = listOf(keyOf(selected)) + refusedNeighbours,
            loweredKeys = byVerdict(Verdict.LOWER),
            keptKeys = byVerdict(Verdict.YES),
            wordedKeys = listOf(keyOf(selected)) + if (spread) refusedNeighbours else emptyList(),
            words = chosen.toList(),
        )
    }

    Dialog(onDismissRequest = { onDone(null) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Palette.Page)) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 36.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "‹  ${word.replaceFirstChar { it.uppercase() }}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Palette.Ink,
                        modifier = Modifier.clickable { onDone(null) },
                    )
                    // Leaving on purpose: the answers given so far are kept, and the photos not answered stay as they are.
                    if (stage == Stage.DECK) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, Palette.Accent, RoundedCornerShape(16.dp))
                                .clickable { onDone(result()) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) { Text("Arrêter ici", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Palette.Accent) }
                    }
                }
                when (stage) {
                    Stage.WORDS -> WordsCard(
                        selected = selected,
                        word = word,
                        book = book,
                        chosen = chosen,
                        spread = spread,
                        onSpread = { spread = it },
                        hasNeighbours = neighbours.isNotEmpty(),
                        onNext = { stage = if (neighbours.isEmpty()) Stage.SUMMARY else Stage.DECK },
                    )
                    Stage.DECK -> Deck(
                        word = word,
                        neighbours = neighbours,
                        verdicts = verdicts,
                        onFinished = { stage = Stage.SUMMARY },
                    )
                    Stage.SUMMARY -> Summary(
                        word = word,
                        selected = selected,
                        neighbours = neighbours,
                        verdicts = verdicts,
                        words = chosen.toList(),
                        before = book.wordCount,
                        onDone = { keep -> onDone(if (keep) result() else null) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, dashed: Boolean = false, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(16.dp)
    val base = Modifier
        .height(32.dp)
        .clip(shape)
        .background(if (on) Palette.Soft else if (dashed) Color.White else Palette.Field)
        .then(
            when {
                on -> Modifier.border(1.5.dp, Palette.Accent, shape)
                dashed -> Modifier.border(1.5.dp, Color(0xFFB6C2D9), shape)
                else -> Modifier
            },
        )
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 11.dp)
    Box(modifier = base, contentAlignment = Alignment.Center) {
        Text(
            (if (on) "✓  " else "") + label,
            fontSize = 13.sp,
            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
            color = if (on) Palette.Accent else Palette.Ink,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordsCard(
    selected: LibraryEntry,
    word: String,
    book: PhotoWordBook,
    chosen: MutableList<String>,
    spread: Boolean,
    onSpread: (Boolean) -> Unit,
    hasNeighbours: Boolean,
    onNext: () -> Unit,
) {
    var typed by remember { mutableStateOf("") }
    fun toggle(w: String) {
        if (chosen.any { Library.fold(it) == Library.fold(w) }) chosen.removeAll { Library.fold(it) == Library.fold(w) } else chosen.add(w)
    }
    fun add() {
        val w = typed.trim()
        if (w.isNotEmpty() && chosen.none { Library.fold(it) == Library.fold(w) }) chosen.add(w)
        typed = ""
    }
    val ideas = (book.popularWords(6) + StarterIdeas).distinctBy { Library.fold(it) }
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = Palette.Accent, spotColor = Palette.Accent)
            .clip(shape)
            .background(Color.White)
            .border(1.dp, Palette.Line, shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box {
                GridThumb(keyOf(selected), Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)))
                Box(
                    Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(Red).border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("✕", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold) }
            }
            Column {
                Text("Alors, c'est quoi ?", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
                Text("Retirée de « $word ». Aide-moi à la reconnaître.", fontSize = 12.sp, color = Palette.Muted)
            }
        }
        Text("Vu sur la photo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Palette.Muted, modifier = Modifier.padding(top = 4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (selected.faces > 0) Chip("✦ ${selected.faces} personne" + if (selected.faces > 1) "s" else "", on = false, dashed = true)
            for (place in listOf("intérieur", "extérieur")) {
                val other = if (place == "intérieur") "extérieur" else "intérieur"
                Chip(place.replaceFirstChar { it.uppercase() }, on = chosen.contains(place)) {
                    chosen.remove(other)
                    toggle(place)
                }
            }
        }
        Text("Des idées", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Palette.Muted)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ideas.forEach { idea -> Chip(idea, on = chosen.any { Library.fold(it) == Library.fold(idea) }) { toggle(idea) } }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(20.dp)).border(1.5.dp, Palette.Line, RoundedCornerShape(20.dp)).padding(start = 14.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (typed.isEmpty()) Text("Choisis un mot qui le décrit…", fontSize = 14.sp, color = Palette.Muted)
                BasicTextField(
                    value = typed,
                    onValueChange = { typed = it.take(30) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = Palette.Ink),
                    cursorBrush = SolidColor(Palette.Accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (typed.isNotBlank()) {
                Box(
                    Modifier.clip(RoundedCornerShape(15.dp)).background(Palette.Accent).clickable { add() }.padding(horizontal = 12.dp, vertical = 6.dp),
                ) { Text("Ajouter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White) }
            }
        }
        if (chosen.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                chosen.toList().forEach { w -> Chip("$w  ✕", on = true) { chosen.remove(w) } }
            }
            Text(
                "Elle sortira quand tu cherches " + chosen.joinToString(", ") { "« $it »" },
                fontSize = 12.5.sp,
                color = Palette.Ink,
            )
        }
        if (hasNeighbours) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Switch(
                    checked = spread && chosen.isNotEmpty(),
                    enabled = chosen.isNotEmpty(),
                    onCheckedChange = onSpread,
                    colors = SwitchDefaults.colors(checkedTrackColor = Palette.Accent, checkedThumbColor = Color.White),
                )
                Column {
                    Text("Mettre ces mots aux voisines retirées", fontSize = 12.5.sp, color = Palette.Ink)
                    if (chosen.isEmpty()) Text("Choisis d'abord un mot", fontSize = 11.5.sp, color = Palette.Muted)
                }
            }
        }
        val count = chosen.size
        Box(
            modifier = Modifier
                .align(Alignment.End)
                .width(250.dp)
                .height(46.dp)
                .clip(RoundedCornerShape(23.dp))
                .then(if (count == 0) Modifier.border(1.5.dp, Palette.Line, RoundedCornerShape(23.dp)) else Modifier.background(Palette.Accent))
                .clickable(onClick = onNext),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (count == 0) "Continuer" else "Ajouter $count " + plural(count, "mot", "mots") + " et continuer  ›",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (count == 0) Palette.Muted else Color.White,
            )
        }
    }
}

@Composable
private fun Deck(word: String, neighbours: List<LibraryEntry>, verdicts: MutableMap<String, Verdict>, onFinished: () -> Unit) {
    var index by remember { mutableStateOf(0) }
    var command by remember { mutableStateOf<Verdict?>(null) }
    fun answer(entry: LibraryEntry, verdict: Verdict) {
        verdicts[keyOf(entry)] = verdict
        command = null
        if (index + 1 >= neighbours.size) onFinished() else index += 1
    }
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            neighbours.forEachIndexed { i, _ ->
                Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (i <= index) Palette.Accent else Palette.Line))
            }
            Text(
                "  ${index + 1} / ${neighbours.size}",
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Accent,
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.TopCenter) {
            // The next two cards wait behind, a little smaller; the first one follows the finger.
            for (depth in 2 downTo 0) {
                val entry = neighbours.getOrNull(index + depth) ?: continue
                val modifier = Modifier
                    .padding(top = (depth * 14).dp)
                    .scale(1f - depth * 0.05f)
                if (depth == 0) {
                    SwipeCard(entry, word, command, { answer(entry, it) }, modifier, onSkip = { answer(entry, Verdict.SKIP) })
                } else {
                    PhotoCard(entry, word, modifier)
                }
            }
        }
        Text(
            "Glisse la photo dans une direction",
            fontSize = 12.sp, color = Palette.Muted, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        // The three answers on one line, equally spaced: hors sujet, moins pertinent (the upward swipe), OK.
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 20.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RoundButton("✕", Red, 52) { command = Verdict.NO }
                Text("Hors sujet", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Red)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Moins pertinent", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Palette.Accent)
                SwipeUpIcon(Modifier.size(46.dp).clickable { command = Verdict.LOWER })
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RoundButton("✓", Green, 52) { command = Verdict.YES }
                Text("OK", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Green)
            }
        }
    }
}

/** A phone with a finger that moves up, and an arrow on the screen that pulses: the gesture of « moins pertinent ». */
@Composable
private fun SwipeUpIcon(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "swipe-up")
    val lift by transition.animateFloat(
        initialValue = 0f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "lift",
    )
    Canvas(modifier = modifier) {
        val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        // the phone
        drawRoundRect(
            color = Palette.Accent,
            topLeft = Offset(w * 0.28f, h * 0.04f),
            size = Size(w * 0.44f, h * 0.92f),
            cornerRadius = CornerRadius(w * 0.1f),
            style = stroke,
        )
        // the arrow on the screen
        drawLine(Palette.Accent, Offset(w * 0.5f, h * 0.70f), Offset(w * 0.5f, h * 0.34f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(Palette.Accent, Offset(w * 0.42f, h * 0.42f), Offset(w * 0.5f, h * 0.33f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        drawLine(Palette.Accent, Offset(w * 0.58f, h * 0.42f), Offset(w * 0.5f, h * 0.33f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        // the finger, moving up and down
        drawCircle(
            color = Palette.Accent,
            radius = w * 0.09f,
            center = Offset(w * 0.66f, h * 0.62f + lift.dp.toPx()),
        )
    }
}

@Composable
private fun RoundButton(label: String, color: Color, size: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .shadow(6.dp, CircleShape, ambientColor = Palette.Accent, spotColor = Palette.Accent)
            .clip(CircleShape)
            .background(Color.White)
            .border(2.dp, color, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = (size / 2.5).sp, fontWeight = FontWeight.Bold, color = color) }
}

@Composable
private fun PhotoCard(entry: LibraryEntry, word: String, modifier: Modifier = Modifier, onSkip: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth(0.88f)
            .fillMaxSize(0.92f)
            .shadow(12.dp, shape, ambientColor = Palette.Accent, spotColor = Palette.Accent)
            .clip(shape)
            .background(Color.White),
    ) {
        GridThumb(keyOf(entry), Modifier.weight(1f).fillMaxWidth())
        Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
            Text("Un(e) $word ?", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Ressemble à ta photo", fontSize = 12.sp, color = Palette.Muted)
                if (onSkip != null) {
                    Text(
                        "Je ne sais pas",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Palette.Accent,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(onClick = onSkip).padding(4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeCard(
    entry: LibraryEntry,
    word: String,
    command: Verdict?,
    onVerdict: (Verdict) -> Unit,
    modifier: Modifier = Modifier,
    onSkip: () -> Unit = {},
) {
    val width = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val height = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val threshold = width * 0.28f
    val x = remember(entry.id) { Animatable(0f) }
    val y = remember(entry.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    fun fling(verdict: Verdict) {
        scope.launch {
            val (tx, ty) = when (verdict) {
                Verdict.YES -> width * 1.5f to -40f
                Verdict.NO -> -width * 1.5f to -40f
                // « moins pertinent » goes up, with the finger
                Verdict.LOWER -> 0f to -height * 1.5f
                Verdict.SKIP -> 0f to 0f
            }
            launch { y.animateTo(ty, tween(260)) }
            x.animateTo(tx, tween(260))
            onVerdict(verdict)
        }
    }
    LaunchedEffect(command) { command?.let { fling(it) } }
    val progress = (x.value / threshold).coerceIn(-1f, 1f)
    val up = (-y.value / threshold).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = x.value
                translationY = y.value
                rotationZ = x.value / width * 18f
            }
            .pointerInput(entry.id) {
                detectDragGestures(
                    onDragEnd = {
                        when {
                            x.value > threshold -> fling(Verdict.YES)
                            x.value < -threshold -> fling(Verdict.NO)
                            y.value < -threshold && abs(x.value) < threshold -> fling(Verdict.LOWER)
                            else -> scope.launch {
                                launch { y.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
                                x.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        }
                    },
                    onDragCancel = { scope.launch { x.snapTo(0f); y.snapTo(0f) } },
                ) { change, drag ->
                    change.consume()
                    scope.launch {
                        x.snapTo(x.value + drag.x)
                        // Only the upward drag counts: a drag down springs back.
                        y.snapTo((y.value + drag.y).coerceAtMost(0f))
                    }
                }
            },
    ) {
        PhotoCard(entry, word, onSkip = onSkip)
        // The stamp grows with the drag: « OK » to the right, « HORS SUJET » to the left, « MOINS PERTINENT » upward.
        if (progress != 0f) {
            val yes = progress > 0
            Box(
                modifier = Modifier
                    .align(if (yes) Alignment.TopStart else Alignment.TopEnd)
                    .padding(28.dp)
                    .graphicsLayer { alpha = abs(progress); rotationZ = if (yes) -12f else 12f }
                    .border(4.dp, if (yes) Green else Red, RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) { Text(if (yes) "OK" else "HORS SUJET", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = if (yes) Green else Red) }
        }
        if (up > 0.3f && abs(progress) < 0.3f) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer { alpha = up }
                    .border(4.dp, Palette.Accent, RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) { Text("MOINS PERTINENT", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Palette.Accent) }
        }
    }
}

@Composable
private fun Summary(
    word: String,
    selected: LibraryEntry,
    neighbours: List<LibraryEntry>,
    verdicts: Map<String, Verdict>,
    words: List<String>,
    before: Int,
    onDone: (keep: Boolean) -> Unit,
) {
    val removed = 1 + neighbours.count { verdicts[keyOf(it)] == Verdict.NO }
    val lowered = neighbours.count { verdicts[keyOf(it)] == Verdict.LOWER }
    val kept = neighbours.count { verdicts[keyOf(it)] == Verdict.YES }
    val scale = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)) }
    val added = words.size
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 60.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(96.dp).scale(scale.value).shadow(14.dp, CircleShape, ambientColor = Palette.Accent, spotColor = Palette.Accent).clip(CircleShape).background(Palette.Accent),
            contentAlignment = Alignment.Center,
        ) { Text("✦", fontSize = 44.sp, color = Color.White) }
        Text("Bien joué !", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Palette.Ink, modifier = Modifier.padding(top = 22.dp))
        Text("Ta recherche « $word » est plus propre", fontSize = 15.sp, color = Palette.Muted, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            (listOf(selected to Verdict.NO) + neighbours.map { it to (verdicts[keyOf(it)] ?: Verdict.SKIP) }).forEach { (entry, verdict) ->
                Box {
                    GridThumb(keyOf(entry), Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)))
                    val (mark, color) = when (verdict) {
                        Verdict.NO -> "✕" to Red
                        Verdict.YES -> "✓" to Green
                        Verdict.LOWER -> "◐" to Palette.Accent
                        Verdict.SKIP -> "?" to Palette.Muted
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(color).border(2.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text(mark, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold) }
                }
            }
        }
        val parts = buildList {
            add("$removed " + plural(removed, "retirée", "retirées"))
            if (lowered > 0) add("$lowered " + plural(lowered, "moins pertinente", "moins pertinentes"))
            if (kept > 0) add("$kept " + plural(kept, "gardée", "gardées"))
        }
        Text(parts.joinToString(" · ") + " de « $word »", fontSize = 13.sp, color = Palette.Muted, modifier = Modifier.padding(top = 14.dp))
        if (added > 0) {
            Row(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, Palette.Line, RoundedCornerShape(22.dp))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("✦", fontSize = 14.sp, color = Palette.Accent)
                Text("Tes mots : $before → ${before + added}", fontSize = 14.sp, color = Palette.Ink)
                Text("+$added", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Green)
            }
        }
        Spacer(Modifier.height(30.dp))
        Box(
            modifier = Modifier.width(240.dp).height(48.dp).clip(RoundedCornerShape(24.dp)).background(Palette.Accent).clickable { onDone(true) },
            contentAlignment = Alignment.Center,
        ) { Text("Voir mes résultats", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White) }
        Text("Annuler", fontSize = 13.sp, color = Palette.Muted, modifier = Modifier.padding(top = 14.dp).clickable { onDone(false) }.padding(8.dp))
    }
}

/**
 * The photos offered after a refusal: the ones of the search that look most like the photo (the same vectors as the search,
 * photo against photo), the closest first. None when the photo has no vector, or when nothing looks enough like it.
 */
fun gameNeighbours(selected: LibraryEntry, pool: List<LibraryEntry>, max: Int = 3, floor: Float = 0.5f): List<LibraryEntry> {
    val vector = selected.vector ?: return emptyList()
    val key = keyOf(selected)
    return pool
        .asSequence()
        .filter { keyOf(it) != key }
        .distinctBy { keyOf(it) }
        .mapNotNull { other -> other.vector?.let { other to Library.dot(vector, it) } }
        .filter { it.second >= floor }
        .sortedByDescending { it.second }
        .take(max)
        .map { it.first }
        .toList()
}
