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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chatlab.ui.Palette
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
    ChoiceOrder.offersFor(roots, storage, pending) { false }
}

private val SoftBlue = Color(0xFFF2F6FC)
private val Hairline = Color(0xFFE4E7EC)
private val Disabled = Color(0xFF9CA3AF)

/**
 * View 1.1.6.2: one folder is chosen from the offers, as large cards. Nothing is selected at the start; the
 * launch bar under the list is greyed until a folder is chosen, and choosing starts nothing by itself. The
 * folders analysed before are listed greyed at the end, apart from the offers.
 */
@Composable
internal fun ChoiceScreen(analysed: List<ChoiceOrder.Analysed>, onLaunch: (path: String) -> Unit) {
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
    val chosen = selected != null
    val list = offers

    Text("Analyse terminée 🎉", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
    Text(
        "Choisis un dossier 👇",
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        color = Palette.Accent,
        modifier = Modifier.padding(top = 20.dp),
    )

    // The cards: one at a time.
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when {
            list == null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Palette.Accent)
                Text("Veuillez patienter…", fontSize = 14.sp, color = Palette.Muted)
            }
            list.isEmpty() -> Text(
                "Tous les dossiers avec des photos sont déjà analysés.",
                fontSize = 14.sp,
                color = Palette.Muted,
            )
            else -> list.forEach { offer ->
                FolderCard(
                    name = offer.name,
                    line = ChoiceOrder.photosLine(offer.photos),
                    selected = selected == offer.path,
                    onClick = { selected = offer.path },
                )
            }
        }
    }

    // The launch bar, right under the cards: greyed until a folder is chosen.
    SlideToStart(
        enabled = chosen,
        label = "Glisse pour lancer l'analyse",
        onStart = { selected?.let(onLaunch) },
    )

    // The information, under the bar: what happens to the data before a choice, then the wait after it.
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(16.dp).border(1.2.dp, Color.Black, CircleShape), contentAlignment = Alignment.Center) {
            Text("i", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        }
        Text(
            if (chosen) "Tu peux prendre un café en attendant ☕" else "Aucune de vos données n'est supprimée ni collectée.",
            fontSize = if (chosen) 13.sp else 12.sp,
            color = Color.Black,
        )
    }

    // The folders analysed before, greyed and apart.
    val before = ChoiceOrder.analysedBelow(analysed, list.orEmpty())
    if (list != null && before.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("DÉJÀ ANALYSÉS", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Disabled)
            Box(Modifier.weight(1f).height(1.dp).background(Hairline))
        }
        before.forEach { AnalysedCard(it) }
    }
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
            if (selected) Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                Text("✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Disabled)
            }
            Text("Analysé", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Disabled)
        }
    }
}
