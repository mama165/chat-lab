package com.example.chatlab

import android.content.Context
import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chatlab.ui.Palette
import com.example.chatlab.ui.PrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The folders still to analyse, as the offers of view 1.1.6.2 show them: the highest folders with photos
 * to analyse, the most photos first. Read from the storage and the library, on a background thread.
 */
internal suspend fun loadOffers(context: Context): List<ChoiceOrder.Offer> = withContext(Dispatchers.IO) {
    val storage = Environment.getExternalStorageDirectory().absolutePath
    val roots = StorageTree.build(File(storage))
    val known = CompactLibrary(context).let { store ->
        try {
            KnownSummary.fromStore(store, ANALYSIS_VERSION)
        } finally {
            store.close()
        }
    }
    val scan = FolderScanner.scan(JavaDirNode(File(storage)), reusable = { known.reusableMime(it) })
    val pending = scan.candidates.filter { known.toAnalyse(it.file) }.map { it.file.id }
    ChoiceOrder.offersFor(roots, pending) { false }
}

private val SoftBlue = Color(0xFFF2F6FC)
private val Hairline = Color(0xFFE4E7EC)
private val Disabled = Color(0xFF9CA3AF)

/** A tick centred in its circle: no font padding, and a line as high as the letter, so it sits in the middle. */
@Composable
private fun Tick(size: androidx.compose.ui.unit.Dp, fontSize: TextUnit, color: Color) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Text(
            "✓",
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = color,
            lineHeight = fontSize,
            style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        )
    }
}

/**
 * View 1.1.6.2: one folder is chosen from the offers, as large cards. Nothing is selected at the start; the
 * launch bar under the list is greyed until a folder is chosen, and choosing starts nothing by itself. The
 * bar and the information appear only once the folders are shown. The folders analysed before are listed
 * greyed at the end, apart from the offers. When nothing is left to analyse, the end screen (view 1.1.6.3)
 * takes the place of the choice.
 */
@Composable
internal fun ChoiceScreen(
    analysed: List<ChoiceOrder.Analysed>,
    onLaunch: (path: String) -> Unit,
    onSearch: () -> Unit,
) {
    val context = LocalContext.current
    var offers by remember { mutableStateOf<List<ChoiceOrder.Offer>?>(null) }
    var selected by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        offers = try {
            loadOffers(context)
        } catch (e: Exception) {
            emptyList()
        }
    }
    val list = offers
    when (ChoiceOrder.stage(list)) {
        ChoiceOrder.Stage.LOADING -> Loading()
        ChoiceOrder.Stage.ALL_DONE -> AllDone(analysed, onSearch)
        ChoiceOrder.Stage.CHOOSING -> Choosing(list.orEmpty(), analysed, selected, { selected = it }, onLaunch)
    }
}

/** The wait while the folders are looked for: no bar and no information yet. */
@Composable
private fun Loading() {
    Text("Analyse terminée 🎉", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
    Text(
        "Choisis un dossier 👇",
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = Palette.Accent,
        modifier = Modifier.padding(top = 20.dp),
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Palette.Accent)
        Text("Veuillez patienter…", fontSize = 14.sp, color = Palette.Muted)
    }
}

/** The offers as cards, the launch bar under them, the information under the bar, then the greyed folders. */
@Composable
private fun Choosing(
    offers: List<ChoiceOrder.Offer>,
    analysed: List<ChoiceOrder.Analysed>,
    selected: String?,
    onSelect: (String) -> Unit,
    onLaunch: (String) -> Unit,
) {
    val chosen = selected != null
    Text("Analyse terminée 🎉", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
    Text(
        "Choisis un dossier 👇",
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = Palette.Accent,
        modifier = Modifier.padding(top = 20.dp),
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        offers.forEach { offer ->
            FolderCard(
                name = offer.name,
                line = ChoiceOrder.photosLine(offer.photos),
                selected = selected == offer.path,
                onClick = { onSelect(offer.path) },
            )
        }
    }
    SlideToStart(
        enabled = chosen,
        label = "Lancer l'analyse",
        onStart = { selected?.let(onLaunch) },
    )
    InfoLine(if (chosen) "Tu peux prendre un café en attendant ☕" else "Aucune de vos données n'est supprimée ni collectée.", big = chosen)
    AnalysedSection(ChoiceOrder.analysedBelow(analysed, offers))
}

/** The end: every folder with photos is analysed. What it means, and where to go from here. */
@Composable
private fun AllDone(analysed: List<ChoiceOrder.Analysed>, onSearch: () -> Unit) {
    Text("Tout est analysé 🎉", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
    Text(
        "Tous tes dossiers avec des photos sont déjà analysés. Tu peux chercher dans toutes tes photos.",
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = Palette.Muted,
        modifier = Modifier.padding(top = 8.dp),
    )
    PrimaryButton("Rechercher dans mes photos", onClick = onSearch, enabled = true, modifier = Modifier.fillMaxWidth())
    InfoLine("Tes nouvelles photos apparaîtront ici.", big = false)
    AnalysedSection(ChoiceOrder.analysedBelow(analysed, emptyList()))
}

/** The line with the info circle: its letter is centred by the shared component. */
@Composable
private fun InfoLine(text: String, big: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InfoDot()
        Text(text, fontSize = if (big) 13.sp else 12.sp, color = Color.Black)
    }
}

/** The folders analysed before, greyed and apart, under their own title. Nothing when there is none. */
@Composable
private fun AnalysedSection(folders: List<ChoiceOrder.Analysed>) {
    if (folders.isEmpty()) return
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("DÉJÀ ANALYSÉS", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Disabled)
        Box(Modifier.weight(1f).height(1.dp).background(Hairline))
    }
    folders.forEach { AnalysedCard(it) }
}

/** A folder to choose: its name and what is left to analyse, with a round box at the end. */
@Composable
private fun FolderCard(name: String, line: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (selected) SoftBlue else Color.White, shape)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) Palette.Accent else Hairline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).background(Palette.Soft, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Text("📂", fontSize = 20.sp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
            Text(line, fontSize = 13.sp, color = Palette.Muted)
        }
        Box(
            Modifier
                .size(24.dp)
                .background(if (selected) Palette.Accent else Color.White, CircleShape)
                .border(1.5.dp, if (selected) Palette.Accent else Color(0xFFC4C9D1), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Tick(24.dp, 13.sp, Color.White)
        }
    }
}

/** A folder analysed before: greyed, with no box and nothing to touch. */
@Composable
private fun AnalysedCard(folder: ChoiceOrder.Analysed) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF7F8FA), shape)
            .border(1.5.dp, Color(0xFFEEF0F3), shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).background(Color(0xFFEEF0F3), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Text("📂", fontSize = 20.sp, color = Disabled)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(folder.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Disabled)
            Text(ChoiceOrder.analysedLine(folder.photos), fontSize = 13.sp, color = Color(0xFFB4BAC4))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(20.dp).background(Hairline, CircleShape), contentAlignment = Alignment.Center) {
                Tick(20.dp, 11.sp, Disabled)
            }
            Text("Analysé", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Disabled)
        }
    }
}
