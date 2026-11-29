package com.example.chatlab

import android.content.Context
import android.os.Environment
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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

/**
 * View 1.1.6.2: the folder is chosen from the offers, one at a time. Nothing is selected at the start;
 * the launch step is greyed until a folder is chosen. Choosing does not start anything by itself.
 */
@Composable
internal fun ChoiceScreen(subtitle: String, onLaunch: (path: String) -> Unit) {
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

    Text("Analyse terminée 🎉", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Palette.Ink)
    Text(subtitle, fontSize = 15.sp, color = Palette.Muted)

    // The steps: 1 choose a folder (checked once one is chosen), 2 launch the analysis (greyed until then).
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
            .background(Palette.Field, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (chosen) {
                Box(Modifier.size(26.dp).background(Palette.Accent, CircleShape), contentAlignment = Alignment.Center) {
                    Text("✓", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Text("Dossier choisi", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
            } else {
                Box(Modifier.size(26.dp).border(2.dp, Palette.Accent, CircleShape), contentAlignment = Alignment.Center) {
                    Text("1", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Palette.Accent)
                }
                Text("Choisis un dossier 👇", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(26.dp).background(if (chosen) Palette.Accent else Palette.Soft, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("2", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (chosen) Color.White else Palette.Accent)
            }
            Text(
                "Lancer l'analyse",
                fontSize = 14.sp,
                color = if (chosen) Palette.Ink else Palette.Muted,
                modifier = Modifier.weight(1f),
            )
            SlideToStart(
                enabled = chosen,
                label = "Lancer l'analyse",
                onStart = { selected?.let(onLaunch) },
                compact = true,
            )
        }
    }

    // The folders to choose from: one at a time.
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        val list = offers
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
                val isSelected = selected == offer.path
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selected = offer.path }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .border(1.5.dp, if (isSelected) Palette.Accent else Color(0xFFC4C9D1), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) Box(Modifier.size(10.dp).background(Palette.Accent, CircleShape))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(offer.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Palette.Ink)
                        Text(ChoiceOrder.photosLine(offer.photos), fontSize = 12.sp, color = Palette.Muted)
                    }
                }
            }
        }
    }
}
