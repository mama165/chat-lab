package com.example.chatlab

import android.Manifest
import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.expandVertically
import androidx.compose.foundation.Canvas
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.chatlab.ui.OutlineButton
import com.example.chatlab.ui.Palette
import com.example.chatlab.ui.PrimaryButton
import com.example.chatlab.ui.SectionLabel
import com.example.chatlab.ui.StopSquare
import com.example.chatlab.ui.TabTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight

/** Photos tab: the folders to analyse, the report of the last analysis, then the progress. */
@Composable
fun PhotosScreen(
    entries: List<LibraryEntry>,
    onSettings: () -> Unit,
    onAddFolders: () -> Unit,
    onAddMore: () -> Unit = onAddFolders,
    onHistory: () -> Unit = {},
    onSearch: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val progress by AnalysisProgress.state.collectAsState()
    var version by remember { mutableIntStateOf(0) }
    val pickers = rememberFolderPickers(onAddSource = onAddFolders) { version++ }
    val chatlab = remember(version) { folderName(context, KEY_FOLDER) }
    val sources = remember(version) { Sources.read(context) }
    val lastRun = remember(progress.running, version, entries) { ReportStore.readRun(context) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(progress.running) {
        while (progress.running) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        startFullAnalysis(context)
    }
    val start = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startFullAnalysis(context)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Palette.Page)
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(0.dp))
        when (photosTab(chatlabChosen = chatlab != null, folders = sources.size, running = progress.running)) {
            PhotosTab.EMPTY -> EmptyPhotos(onAdd = pickers.addSource)
            PhotosTab.RUNNING -> Running(progress, now, sources)
            PhotosTab.FOLDERS -> Idle(
                onSearch = onSearch,
                sources = sources,
                lastRun = lastRun,
                message = progress.message,
                onRemove = { uri ->
                    Sources.remove(context, uri)
                    version++
                },
                onStart = start,
                onHistory = onHistory,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

/**
 * The start screen (view 1.1.3) as the last step of the first launch: the folder is chosen here, and the
 * slide starts the analysis.
 */
@Composable
internal fun PhotosStartStep(showTrail: Boolean = true, onStarted: () -> Unit) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    val sources by produceState(initialValue = emptyList<SourceFolder>(), version) {
        value = withContext(Dispatchers.IO) { Sources.read(context) }
    }
    val pickers = rememberFolderPickers { version++ }
    Idle(
        showTrail = showTrail,
        onPick = pickers.addSource,
        sources = sources,
        lastRun = null,
        message = "",
        onRemove = { uri ->
            Sources.remove(context, uri)
            version++
        },
        onStart = {
            startFullAnalysis(context)
            onStarted()
        },
        onHistory = {},
    )
}

/** The empty library of view 1.1.3: a box that floats, with a ring that pulses around it. */
@Composable
private fun EmptyLibraryIllustration() {
    val transition = rememberInfiniteTransition(label = "empty library")
    val float by transition.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(animation = tween(1600, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "float",
    )
    val ring by transition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(animation = tween(2800, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "ring",
    )
    val ringAlpha by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(2800, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "ring alpha",
    )
    Box(modifier = Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(150.dp)
                .graphicsLayer { scaleX = ring; scaleY = ring; alpha = ringAlpha }
                .border(2.dp, Color(0xFFC7D2E6), CircleShape),
        )
        Box(
            modifier = Modifier
                .size(200.dp, 120.dp)
                .offset(y = (20f + float).dp),
        ) {
            Box(
                modifier = Modifier
                    .offset(x = 30.dp)
                    .size(140.dp, 28.dp)
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(Color(0xFFE6ECF6)),
            )
            Box(
                modifier = Modifier
                    .offset(y = 20.dp)
                    .size(200.dp, 100.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Palette.Accent),
            )
            Box(
                modifier = Modifier
                    .offset(x = 72.dp, y = 44.dp)
                    .size(56.dp)
                    .border(2.dp, Color(0xFF9FB3D6), RoundedCornerShape(12.dp)),
            )
        }
    }
}

/** View 1.1.6: the analysis is finished; the search opens from here. */
@Composable
private fun FinishedView(sources: List<SourceFolder>, onSearch: () -> Unit, onBack: () -> Unit) {
    StepTrail(labels = listOf("Accès", "Workspace", "Photos", "Analyse"), stage = 4)
    Text("Analyse terminée", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
    sources.firstOrNull()?.let { Text("📂 ${it.name}", fontSize = 15.sp, color = Palette.Muted) }
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoDot(size = 16.dp, borderWidth = 1.2.dp, fontSize = 11.sp)
        Text("Tout est prêt : tu peux chercher dans tes photos.", fontSize = 12.sp, color = Color.Black, lineHeight = 17.sp)
    }
    PrimaryButton("Rechercher", onClick = onSearch, enabled = true)
    Text(
        "Revenir aux dossiers",
        fontSize = 13.sp,
        color = Palette.Accent,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onBack).padding(8.dp),
    )
}

/**
 * View 1.1.5: the analysis was interrupted (paused and closed, or stopped without warning). Its own
 * screen, not a banner: the photos already read are kept, and it can be taken again.
 */
@Composable
private fun InterruptedView(sources: List<SourceFolder>, onResume: () -> Unit) {
    val context = LocalContext.current
    val saved = remember { Diagnostics.savedProgress(context) }
    val folder = saved.folder.ifEmpty { sources.firstOrNull()?.name.orEmpty() }
    val fraction = if (saved.total > 0) (saved.done.toFloat() / saved.total).coerceIn(0f, 1f) else 0f
    StepTrail(labels = listOf("Accès", "Workspace", "Photos", "Analyse"), stage = 3)
    Text("Analyse interrompue", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
    Text("📂 $folder · ${saved.done} photos sur ${saved.total}", fontSize = 15.sp, color = Palette.Muted)
    // The photos already read, always four places of the same size.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(4) { slot ->
            val id = saved.recent.getOrNull(slot)
            Box(modifier = Modifier.weight(1f).aspectRatio(1f)) {
                if (id != null) StoredThumb(id) else Box(
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Palette.Line),
                )
            }
        }
    }
    // The bar stays where the analysis stopped.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Palette.Soft),
    ) {
        Box(modifier = Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Palette.Accent))
    }
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoDot()
        Text(
            "L'app s'est arrêtée pendant l'analyse.\nRien n'est perdu : les ${saved.done} photos prêtes restent disponibles.",
            fontSize = 12.sp,
            color = Color.Black,
            lineHeight = 17.sp,
        )
    }
    PrimaryButton("Reprendre l'analyse", onClick = onResume, enabled = sources.isNotEmpty())
}

internal fun startFullAnalysis(context: Context) {
    val chatlab = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY_FOLDER, null)
    if (chatlab != null && Sources.read(context).isNotEmpty()) AnalysisService.start(context, chatlab)
}

/** No folder of photos yet (view 1.1.3): what the tab is for, and the button that adds the folder. */
@Composable
private fun EmptyPhotos(onAdd: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Pas encore de photos 🙂", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
        Text(
            "Ajoutez le dossier où se trouvent vos photos pour commencer.",
            fontSize = 15.sp,
            color = Palette.Muted,
            textAlign = TextAlign.Center,
        )
        PrimaryButton("Mes photos", onClick = onAdd)
    }
}

/** At rest (view 1.5): the names of the folders, the performance, and the button to start. */
@Composable
internal fun Idle(
    showTrail: Boolean = true,
    onPick: (() -> Unit)? = null,
    onSearch: () -> Unit = {},
    sources: List<SourceFolder>,
    lastRun: RunReport?,
    message: String,
    onRemove: (String) -> Unit,
    onStart: () -> Unit,
    onHistory: () -> Unit,
) {
    val appContext = LocalContext.current
    var finished by remember { mutableStateOf(Diagnostics.finished(appContext)) }
    if (finished) {
        FinishedView(
            sources = sources,
            onSearch = {
                Diagnostics.clearFinished(appContext)
                onSearch()
            },
            onBack = {
                Diagnostics.clearFinished(appContext)
                finished = false
            },
        )
        return
    }
    if (Diagnostics.interrupted(appContext)) {
        InterruptedView(sources, onResume = {
            Diagnostics.clearInterrupted(appContext)
            onStart()
        })
        return
    }
    if (lastRun != null) RunBanner(lastRun, onHistory)
    val picked = sources.isNotEmpty()
    // The trail of view 1.1.3: the photos are the current step until a folder is chosen, then the analysis.
    if (showTrail) StepTrail(labels = listOf("Accès", "Workspace", "Photos", "Analyse"), stage = if (picked) 3 else 2)
    EmptyLibraryIllustration()
    Text(
        "Ta bibliothèque est vide 🙂",
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = Palette.Ink,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        "Pas de panique, l'app n'a encore rien lu. Dis-lui où sont tes photos, lance l'analyse, et tu pourras tout retrouver ensuite ✨",
        fontSize = 14.sp,
        lineHeight = 21.sp,
        color = Color(0xFF4B5563),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    // Step 1 of view 1.1.3: where the photos are. Tapped while empty, it opens the choice; once a folder
    // is chosen, the folder shows in a pill with its cross, and the cross takes it back out.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF7F8FA), RoundedCornerShape(14.dp))
            .then(if (!picked && onPick != null) Modifier.clickable(onClick = onPick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(26.dp).clip(CircleShape).background(if (picked) Palette.Accent else Palette.Soft),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (picked) "✓" else "1",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (picked) Color.White else Palette.Accent,
            )
        }
        Text("Où sont tes photos 🕵️?", fontSize = 14.sp, color = Palette.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (!picked && onPick != null) {
            // A large folder symbol on the right: tapping it opens the choice of the folder.
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Palette.Soft)
                    .clickable(onClick = onPick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_folder),
                    contentDescription = "Choisir le dossier",
                    tint = Palette.Accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        if (picked) {
            val names = sources.joinToString(", ") { it.name }
            Row(
                modifier = Modifier
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .border(1.dp, Palette.Line, RoundedCornerShape(12.dp))
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    names,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Palette.Accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 110.dp),
                )
                Box(
                    modifier = Modifier.size(22.dp).clip(CircleShape).clickable {
                        sources.forEach { onRemove(it.uri) }
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", fontSize = 12.sp, color = Palette.Muted)
                }
            }
        }
    }
    // Step 2 of view 1.1.3: the number in blue once a folder is chosen, the label, and the small slide.
    Row(
        modifier = Modifier.fillMaxWidth().background(Color(0xFFF7F8FA), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (picked) Palette.Accent else Color(0xFFE6ECF6)),
            contentAlignment = Alignment.Center,
        ) {
            Text("2", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (picked) Color.White else Palette.Accent)
        }
        Text("Lancer l'analyse", fontSize = 14.sp, color = Palette.Ink, modifier = Modifier.weight(1f))
        SlideToStart(enabled = picked, label = "Lancer l'analyse", onStart = onStart, compact = true)
    }
    // One message at a time: the privacy line first, then the wait message once a folder is chosen.
    Crossfade(targetState = picked, label = "info") { chosen ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InfoDot(size = 22.dp, borderWidth = 1.5.dp, fontSize = 14.sp)
            Text(
                text = if (chosen) "C'est parti pour un bon moment.\nTu peux aller prendre un café,\non s'occupe du reste. ☕"
                else "Aucune de vos données n'est supprimée ni collectée.",
                fontSize = if (chosen) 13.sp else 12.sp,
                color = if (chosen) Color.Black else Palette.Muted,
                textAlign = TextAlign.Center,
                lineHeight = 19.sp,
            )
        }
    }
    if (message.isNotBlank()) {
        Text(message, fontSize = 13.sp, color = Palette.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** A folder of the list, by its name only, with the cross that removes it (view 1.5). */
@Composable
private fun FolderNameRow(name: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The folder icon in a light square, as in the mockup.
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Palette.Soft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.ic_folder), contentDescription = null, tint = Palette.Accent, modifier = Modifier.size(20.dp))
        }
        Text(name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text("✕", fontSize = 16.sp, color = Palette.Muted, modifier = Modifier.clickable(onClick = onRemove).padding(4.dp))
    }
}

/**
 * The performance, chosen before the analysis (view 1.5): four choices, the chosen one in blue with
 * its check, and under them how many photos are read at once.
 */
@Composable
private fun ModeChoice() {
    val context = LocalContext.current
    var chosen by remember { mutableStateOf(AnalysisMode.read(context)) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Moteur de calcul")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Palette.Line, RoundedCornerShape(50))
                .background(Color(0xFFF7F8FA), RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AnalysisMode.entries.forEach { mode ->
                val selected = mode == chosen
                Text(
                    text = mode.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) Color.White else Palette.Accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Palette.Accent else Color.White, RoundedCornerShape(50))
                        .clickable {
                            chosen = mode
                            AnalysisMode.write(context, mode)
                        }
                        .padding(vertical = 10.dp),
                )
            }
        }
        Text(
            text = if (chosen == AnalysisMode.CPU) {
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("CPU") }
                    append(" · calcul sur le processeur. Le réglage sûr, celui de référence.")
                }
            } else {
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("GPU") }
                    append(" · calcul sur la carte graphique. Peut être plus rapide.")
                }
            },
            fontSize = 14.sp,
            color = Palette.Ink,
        )
    }
}

@Composable
private fun PerformanceChoice() {
    val context = LocalContext.current
    var chosen by remember { mutableStateOf(LevelStore.read(context)) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel("Performance")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AnalysisLevel.entries.forEach { level ->
                val selected = level == chosen
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            chosen = level
                            LevelStore.write(context, level)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                        if (selected) {
                            CheckMark(16.dp)
                        } else {
                            Box(modifier = Modifier.size(16.dp).border(1.dp, Color(0xFFD0D5DD), CircleShape))
                        }
                    }
                    Text(
                        level.label,
                        fontSize = 13.sp,
                        color = if (selected) Palette.Accent else Palette.Ink,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Text(chosen.photosAtOnce(), fontSize = 12.sp, color = Palette.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** A tick in a light circle: the folder is done or has nothing new. */
@Composable
internal fun CheckMark(dimension: androidx.compose.ui.unit.Dp = 20.dp) {
    Canvas(modifier = Modifier.size(dimension)) {
        drawCircle(Palette.Soft, radius = size.minDimension / 2)
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tick = Path().apply {
            moveTo(w * 0.28f, h * 0.52f)
            lineTo(w * 0.44f, h * 0.68f)
            lineTo(w * 0.72f, h * 0.36f)
        }
        drawPath(tick, Palette.Accent, style = stroke)
    }
}

/** A grey hourglass: the folder is waiting its turn. */
@Composable
internal fun Hourglass(dimension: androidx.compose.ui.unit.Dp = 20.dp) {
    Canvas(modifier = Modifier.size(dimension)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val glass = Path().apply {
            moveTo(w * 0.22f, h * 0.10f); lineTo(w * 0.78f, h * 0.10f)
            moveTo(w * 0.22f, h * 0.90f); lineTo(w * 0.78f, h * 0.90f)
            moveTo(w * 0.30f, h * 0.10f); lineTo(w * 0.30f, h * 0.28f); lineTo(w * 0.50f, h * 0.50f)
            lineTo(w * 0.30f, h * 0.72f); lineTo(w * 0.30f, h * 0.90f)
            moveTo(w * 0.70f, h * 0.10f); lineTo(w * 0.70f, h * 0.28f); lineTo(w * 0.50f, h * 0.50f)
            lineTo(w * 0.70f, h * 0.72f); lineTo(w * 0.70f, h * 0.90f)
        }
        drawPath(glass, Palette.Muted, style = stroke)
    }
}

/**
 * A circular gauge: a share of the circle that follows the progress, or a continuous turn if
 * the progress is not known (null).
 */
@Composable
internal fun GaugeRing(fraction: Float?, size: androidx.compose.ui.unit.Dp = 20.dp) {
    if (fraction == null) {
        CircularProgressIndicator(modifier = Modifier.size(size), color = Palette.Accent, strokeWidth = 2.dp)
    } else {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            val inset = 1.dp.toPx()
            val arc = Size(this.size.width - 2 * inset, this.size.height - 2 * inset)
            drawArc(Palette.Field, 0f, 360f, false, Offset(inset, inset), arc, style = stroke)
            drawArc(Palette.Accent, -90f, 360f * fraction, false, Offset(inset, inset), arc, style = stroke)
        }
    }
}

/** The summary box: analysis finished, photos analysed, files not read. */
@Composable
private fun RunBanner(run: RunReport, onHistory: () -> Unit) {
    val clock = Dates.formatTaken(run.finishedAt, java.util.TimeZone.getDefault()).substringAfter(' ')
    val day = Dates.short(SimpleDate.of(run.finishedAt))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Palette.Field)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { contentDescription = "Bilan de la dernière analyse" },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            if (run.stopped) "Analyse arrêtée · $day, $clock" else "Analyse terminée · $day, $clock",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Palette.Ink,
        )
        BannerLine("✓", GREEN, "${run.analyzed}", if (run.analyzed > 1) "photos analysées" else "photo analysée")
        if (run.unread > 0) BannerLine("!", Palette.Danger, "${run.unread}", if (run.unread > 1) "fichiers non lus" else "fichier non lu")
        if (run.refusedFolders > 0) {
            BannerLine("!", Palette.Danger, "${run.refusedFolders}", if (run.refusedFolders > 1) "dossiers refusés par Android" else "dossier refusé par Android")
        }
        Text(
            "Voir l'historique des analyses ›",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Palette.Accent,
            modifier = Modifier.clickable(onClick = onHistory).padding(top = 4.dp),
        )
    }
}

private val GREEN = Color(0xFF1F7A4D)

@Composable
private fun BannerLine(icon: String, color: Color, number: String, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 13.sp, color = color, fontWeight = FontWeight.Bold, modifier = Modifier.width(14.dp))
        Text("$number $label", fontSize = 13.sp, color = Palette.Ink)
    }
}

/**
 * During the analysis: the running list (view 2.1), the pause (view 2.2), or the reprise after a
 * pause (view 2.3). The "Plus de détails" control is at the top, and only when running.
 */
@Composable
private fun Running(running: Progress, now: Long, sources: List<SourceFolder>) {
    // A folder added while the analysis runs is shown as waiting: the analysis does not read it.
    val progress = running.copy(
        folders = running.folders + sources
            .filter { source -> running.folders.none { it.name == source.name } }
            .map { FolderProgress(it.name, done = 0, total = 0, later = true) },
    )
    var reprise by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    LaunchedEffect(progress.loadingModels > 0) {
        if (progress.loadingModels > 0) reprise = true
    }
    // View 1.1.4: the trail on the analysis step, the folder, the photos being read, and what to expect.
    StepTrail(labels = listOf("Accès", "Workspace", "Photos", "Analyse"), stage = 3)
    Text("Analyse en cours", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
    progress.folders.firstOrNull()?.let { Text("📂 ${it.name}", fontSize = 15.sp, color = Palette.Muted) }
    if (!progress.paused) RecentPhotos(progress.recent, progress.done, progress.total)
    if (!progress.paused) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoDot(size = 16.dp, borderWidth = 1.2.dp, fontSize = 11.sp)
            Text(
                "Ça peut prendre du temps. Tu peux quitter l’app : on te préviendra quand ce sera terminé.",
                fontSize = 12.sp,
                color = Color.Black,
                lineHeight = 17.sp,
            )
        }
    }
    when {
        // A pause shows the interrupted view (1.1.5): the analysis can be resumed from there.
        progress.paused -> InterruptedView(sources, onResume = { AnalysisService.resume() })
        reprise -> RepriseScreen(progress, now, showDetails)
        else -> PrimaryButton("Mettre en pause", onClick = { AnalysisService.pause() }, modifier = Modifier.fillMaxWidth())
    }
}

/** The small circle with an "i", the letter centred in it (no font padding, so it sits in the middle). */
@Composable
private fun InfoDot(size: Dp = 16.dp, borderWidth: Dp = 1.2.dp, fontSize: TextUnit = 11.sp) {
    Box(
        modifier = Modifier.size(size).border(borderWidth, Color.Black, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "i",
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = Color.Black,
            lineHeight = fontSize,
            style = androidx.compose.ui.text.TextStyle(
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
            ),
        )
    }
}

/** Copies what the run has done so far (the progress and the journal), without stopping it. */
@Composable
private fun CopyInProgress(progress: Progress) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var phase by remember { mutableStateOf(InProgressCopy.IDLE) }
    // The name of the journal, when the last copy was too big for the clipboard.
    var tooLargeFile by remember { mutableStateOf<String?>(null) }
    var tooLarge by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .border(1.dp, Palette.Accent, shape)
                .clickable(enabled = phase == InProgressCopy.IDLE) {
                    phase = InProgressCopy.COPYING
                    val now = System.currentTimeMillis()
                    val snapshot = progress.snapshotJson(now)
                    scope.launch {
                        val plan = withContext(Dispatchers.IO) {
                            runCatching {
                                ClipboardLimit.plan(
                                    Diagnostics.inProgressText(context, snapshot),
                                    Diagnostics.currentRunName(context),
                                )
                            }.getOrNull()
                        }
                        when (plan) {
                            null -> {
                                tooLarge = false
                                phase = InProgressCopy.FAILED
                            }
                            is ClipboardPlan.Copy -> {
                                // The system can still refuse a text: that is a failed copy, not a closed app.
                                phase = try {
                                    context.getSystemService(ClipboardManager::class.java)
                                        .setPrimaryClip(ClipData.newPlainText("Analyse ChatLab en cours", plan.text))
                                    tooLarge = false
                                    InProgressCopy.COPIED
                                } catch (e: Exception) {
                                    tooLarge = false
                                    InProgressCopy.FAILED
                                }
                            }
                            is ClipboardPlan.TooLarge -> {
                                tooLargeFile = plan.fileName
                                tooLarge = true
                                phase = InProgressCopy.IDLE
                            }
                        }
                        delay(2_000)
                        phase = InProgressCopy.IDLE
                    }
                }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (phase == InProgressCopy.COPYING) GaugeRing(fraction = null, size = 12.dp)
            Text(
                when (phase) {
                    InProgressCopy.IDLE -> "Copier le résultat en cours"
                    InProgressCopy.COPYING -> "Copie en cours…"
                    InProgressCopy.COPIED -> "Copié dans le presse-papier"
                    InProgressCopy.FAILED -> "Copie impossible"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Palette.Accent,
            )
        }
        if (tooLarge) {
            // Too big for the clipboard: the journal is in its file, named in full so that it can be found.
            val where = Diagnostics.folderLabel()
            val name = tooLargeFile
            Text(
                buildAnnotatedString {
                    append("Trop volumineux pour le presse-papier. Le fichier est dans $where")
                    if (name != null) {
                        append(" : ")
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(name) }
                    }
                    append(".")
                },
                fontSize = 12.sp,
                color = Palette.Accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        Text(
            "Le journal jusqu'à maintenant. L'analyse continue.",
            fontSize = 11.sp,
            color = Palette.Muted,
        )
    }
}

private enum class InProgressCopy { IDLE, COPYING, COPIED, FAILED }

/** "Plus de détails ›", or "Moins de détails" once they are open. Blue text, no background. */
@Composable
private fun DetailsToggle(open: Boolean, onToggle: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Text(
            if (open) "Moins de détails" else "Plus de détails ›",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Palette.Accent,
            modifier = Modifier.clickable(onClick = onToggle).padding(vertical = 4.dp),
        )
    }
}

/** A small clock in the accent colour, for the time left. */
@Composable
private fun ClockMark(dimension: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(dimension)) {
        val line = 1.8.dp.toPx()
        val centre = Offset(size.width / 2, size.height / 2)
        drawCircle(Palette.Accent, radius = size.minDimension / 2 - line / 2, center = centre, style = Stroke(width = line))
        drawLine(Palette.Accent, centre, Offset(centre.x, size.height * 0.27f), strokeWidth = line, cap = StrokeCap.Round)
        drawLine(Palette.Accent, centre, Offset(size.width * 0.72f, size.height * 0.6f), strokeWidth = line, cap = StrokeCap.Round)
    }
}

/** The ring of the progress: the blue part only, the percentage in its middle, the time left under it. */
@Composable
private fun ProgressRing(progress: Progress, now: Long, showTime: Boolean = true) {
    Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(150.dp)) {
            val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
            val inset = 6.dp.toPx()
            val arcSize = Size(size.width - 2 * inset, size.height - 2 * inset)
            drawArc(Palette.Accent, -90f, 360f * progress.fraction, false, Offset(inset, inset), arcSize, style = stroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(progress.fraction * 100).toInt()} %", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
            if (showTime) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ClockMark(13.dp)
                    Text(remainingText(progress.remaining(now)), fontSize = 12.sp, color = Palette.Muted)
                }
            }
        }
    }
}

/** The running list (view 2.1): the ring, the performance, the folders with their marks. */
@Composable
private fun RunningDetail(progress: Progress, now: Long, showDetails: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = showDetails,
            enter = fadeIn(tween(250)) + expandVertically(tween(250)),
            exit = fadeOut(tween(250)) + shrinkVertically(tween(250)),
        ) {
            Text(countLine(progress), fontSize = 16.sp, color = Palette.Ink)
        }
        if (progress.levelLabel.isNotBlank()) {
            Text("Performance : ${progress.levelLabel}", fontSize = 12.sp, color = Palette.Accent)
        }
        if (progress.message == "Arrêt en cours…") {
            Text("Arrêt en cours, ce qui est fait est enregistré…", fontSize = 12.sp, color = Palette.Muted, textAlign = TextAlign.Center)
        }
    }
    if (progress.folders.isNotEmpty()) {
        SectionLabel("Par dossier")
        progress.folders.forEach { FolderProgressRow(it, showDetails) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (progress.paused) {
            PrimaryButton("▶ Reprendre", onClick = { AnalysisService.resume() }, modifier = Modifier.weight(1f))
        } else {
            PrimaryButton("❚❚ Pause", onClick = { AnalysisService.pause() }, modifier = Modifier.weight(1f))
        }
        OutlineButton("Arrêter", onClick = { AnalysisService.stop() }, modifier = Modifier.weight(1f), leading = { StopSquare() })
    }
    Text(
        "Une jauge qui tourne : le dossier est en cours. Un sablier : il attend son tour. Une coche : il est fini ou il n'est pas relu.",
        fontSize = 12.sp,
        color = Palette.Muted,
    )
}

/** What the count line says: photos done out of the total, or why there is nothing to read. */
private fun countLine(progress: Progress): String = when {
    progress.total > 0 -> "${progress.done} sur ${progress.total} nouvelles photos"
    progress.message == "Rien de nouveau" -> "Rien de nouveau à analyser"
    else -> progress.message.ifBlank { "Préparation…" }
}

/** Pause (view 2.2): the ring frozen in grey, what is done, Reprendre and Arrêter. */
@Composable
private fun PausedScreen(progress: Progress) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(150.dp)) {
                val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                val inset = 6.dp.toPx()
                val arcSize = Size(size.width - 2 * inset, size.height - 2 * inset)
                val topLeft = Offset(inset, inset)
                drawArc(Palette.Field, 0f, 360f, false, topLeft, arcSize, style = stroke)
                drawArc(Color(0xFF9AA3AF), -90f, 360f * progress.fraction, false, topLeft, arcSize, style = stroke)
            }
            Text("En pause", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
        }
        Text("${progress.done} sur ${progress.total} photos", fontSize = 16.sp, color = Palette.Ink)
        Text(
            "Rien ne tourne · ${Formats.photos(progress.done)} déjà faite${if (progress.done > 1) "s" else ""}, rien n'est perdu",
            fontSize = 13.sp,
            color = Palette.Muted,
            textAlign = TextAlign.Center,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PrimaryButton("▶ Reprendre", onClick = { AnalysisService.resume() }, modifier = Modifier.weight(1f))
        OutlineButton("Arrêter", onClick = { AnalysisService.stop() }, modifier = Modifier.weight(1f), leading = { StopSquare() })
    }
}

/** The steps of the reprise sequence (view 2.3), in order. */
private const val STEP_LOADING = 0
private const val STEP_READY = 1
private const val STEP_FOLDING = 2
private const val STEP_CALC = 3
private const val STEP_REMAINING = 4
private const val STEP_FOLDERS = 5
private const val STEP_BUTTONS = 6

/** What the line under the figure says during the sequence. */
private enum class Subline { LOADING, SUMMARY, CALC, PERFORMANCE }

/**
 * Reprise (view 2.3). While the models reload: a turning ring and the three model rows. Once they
 * are ready: the summary of the reload, the rows fold away, the remaining time is calculated, then
 * the folders come back one by one and the buttons appear. The timing is cosmetic; the models and
 * the photos are real.
 */
@Composable
private fun RepriseScreen(progress: Progress, now: Long, showDetails: Boolean) {
    var step by remember { mutableIntStateOf(STEP_LOADING) }
    var foldersShown by remember { mutableIntStateOf(0) }
    LaunchedEffect(progress.reloadDone) {
        if (!progress.reloadDone) {
            step = STEP_LOADING
            foldersShown = 0
            return@LaunchedEffect
        }
        step = STEP_READY
        delay(RepriseTimeline.FOLDING)
        step = STEP_FOLDING
        delay(RepriseTimeline.CALC - RepriseTimeline.FOLDING)
        step = STEP_CALC
        delay(RepriseTimeline.REMAINING - RepriseTimeline.CALC)
        step = STEP_REMAINING
        delay(RepriseTimeline.FOLDERS - RepriseTimeline.REMAINING)
        step = STEP_FOLDERS
        for (i in 1..progress.folders.size) {
            foldersShown = i
            delay(RepriseTimeline.FOLDER_STEP)
        }
        step = STEP_BUTTONS
    }
    val loading = step == STEP_LOADING
    val subline = when (step) {
        STEP_LOADING -> Subline.LOADING
        STEP_READY, STEP_FOLDING -> Subline.SUMMARY
        STEP_CALC -> Subline.CALC
        else -> Subline.PERFORMANCE
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (loading) {
            Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(150.dp), color = Palette.Accent, strokeWidth = 10.dp)
            }
        } else {
            ProgressRing(progress, now, showTime = step >= STEP_REMAINING)
        }
        if (loading) {
            Text("Chargement des modèles", fontSize = 16.sp, color = Palette.Ink)
        } else {
            AnimatedVisibility(
                visible = showDetails,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250)),
            ) {
                Text("${progress.done} sur ${progress.total} nouvelles photos", fontSize = 16.sp, color = Palette.Ink)
            }
        }
        Crossfade(targetState = subline, label = "subline") { line ->
            when (line) {
                Subline.LOADING -> Text(
                    "Les photos reprendront une fois les modèles prêts.",
                    fontSize = 13.sp,
                    color = Palette.Muted,
                    textAlign = TextAlign.Center,
                )
                Subline.SUMMARY -> Text(reloadSummary(progress.modelSteps), fontSize = 13.sp, color = Palette.Muted)
                Subline.CALC -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Hourglass(14.dp)
                    Spacer(Modifier.width(6.dp))
                    Text("Calcul du temps restant", fontSize = 13.sp, color = Palette.Accent)
                }
                Subline.PERFORMANCE -> Text(
                    if (progress.levelLabel.isBlank()) "" else "Performance : ${progress.levelLabel}",
                    fontSize = 12.sp,
                    color = Palette.Accent,
                )
            }
        }
    }
    AnimatedVisibility(
        visible = step < STEP_FOLDING,
        exit = shrinkVertically(tween(900)) + fadeOut(tween(900)),
    ) {
        ModelRows(progress)
    }
    AnimatedVisibility(visible = step >= STEP_FOLDERS, enter = fadeIn(tween(300))) {
        SectionLabel("Par dossier")
    }
    progress.folders.forEachIndexed { index, folder ->
        AnimatedVisibility(
            visible = foldersShown > index,
            enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 4 },
        ) {
            FolderProgressRow(folder, showDetails)
        }
    }
    AnimatedVisibility(visible = step >= STEP_BUTTONS, enter = fadeIn(tween(400))) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("❚❚ Pause", onClick = { AnalysisService.pause() }, modifier = Modifier.weight(1f))
            OutlineButton("Arrêter", onClick = { AnalysisService.stop() }, modifier = Modifier.weight(1f), leading = { StopSquare() })
        }
    }
}

/** The three models, each waiting, loading (turning) or done with its real loading time. */
@Composable
private fun ModelRows(progress: Progress) {
    val loading = progress.loadingModels > 0
    Column(modifier = Modifier.fillMaxWidth()) {
        reloadRows(progress.modelSteps, loading).forEachIndexed { index, (name, state) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                    when (state) {
                        ModelRowState.DONE -> CheckMark(22.dp)
                        ModelRowState.LOADING -> GaugeRing(null, 22.dp)
                        ModelRowState.WAITING -> Hourglass(22.dp)
                    }
                }
                Text(name, fontSize = 15.sp, color = Palette.Ink, modifier = Modifier.weight(1f))
                if (state == ModelRowState.DONE) {
                    Text(secondsLabel(progress.modelSteps.getValue(name)), fontSize = 13.sp, color = Palette.Muted)
                }
            }
            if (index < 2) Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Line))
        }
    }
}

@Composable
private fun FolderProgressRow(folder: FolderProgress, showDetails: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The mark says the state of the folder, and sits on the middle of its text.
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            when (folder.mark()) {
                FolderMark.FINISHED -> CheckMark(24.dp)
                // Started but no photo finished yet: the ring turns; then it follows the real count.
                FolderMark.RUNNING -> GaugeRing(folder.gaugeFraction(), 24.dp)
                FolderMark.WAITING -> Hourglass(24.dp)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(folder.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
            AnimatedVisibility(
                visible = showDetails,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250)),
            ) {
                Text(folderDetail(folder), fontSize = 12.sp, color = Palette.Muted)
            }
        }
    }
}
