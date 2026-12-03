package com.example.fetchy.prototype

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Entry(val view: ProtoView, val number: String, val title: String, val line: String, val gesture: String, val asset: String)

private val entries = listOf(
    Entry(ProtoView.DIAL, "01", "La roue du temps", "Ton année sur un cadran. Penche pour remonter les jours, plus vite si tu penches plus.", "Pencher ↔", "party.jpg"),
    Entry(ProtoView.FLIP, "02", "Le verso", "Retourne une photo comme une carte postale : date, lieu, ce que Fetchy y voit.", "Pencher franc", "beach.jpg"),
    Entry(ProtoView.TRAY, "03", "Le plateau", "La photo roule comme une bille : à gauche dans l'album, à droite écartée.", "Pencher ↔", "golden-retriever.jpg"),
    Entry(ProtoView.ALBUM, "04", "L'album", "Feuillette tes moments en penchant, puis exporte-les en petite vidéo.", "Pencher + vidéo", "violinist.jpg"),
    Entry(ProtoView.HOLO, "05", "Le moment de l'année", "Ton jour le plus photographié, en carte à collectionner qui brille quand tu bouges.", "Bouger", "surfer.jpg"),
)

/** The entry of the prototypes: the sample year, then one card per idea. */
@Composable
fun PrototypeHome(kept: Int, onOpen: (ProtoView) -> Unit, onClose: () -> Unit) {
    val photos = rememberAllPhotos()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ProtoBar(title = "Prototypes", tilt = null, onBack = onClose)
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text("Ton année ${SampleYear.YEAR}", color = Proto.Ink, fontSize = 34.sp, fontFamily = Proto.Serif)
            Spacer(Modifier.height(6.dp))
            Text(
                "${"%,d".format(SampleYear.totalPhotos).replace(',', ' ')} photos · ${SampleYear.memories.size} moments · " +
                    "${SampleYear.memories.map { it.place.substringAfterLast(", ") }.distinct().size} lieux",
                color = Proto.Gold,
                fontSize = 14.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Cinq façons de revivre ses photos en bougeant le téléphone. Chaque geste a aussi un bouton : rien n'oblige à pencher.",
                color = Proto.Muted,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
            if (kept > 0) {
                Spacer(Modifier.height(10.dp))
                Tag("$kept photos choisies sur le plateau pour l'album", Proto.Mint)
            }
        }
        Spacer(Modifier.height(8.dp))
        entries.forEach { entry ->
            EntryCard(entry, photos[entry.asset]) { onOpen(entry.view) }
        }
        Spacer(Modifier.height(12.dp))
        Hint("Prototype isolé : photos d'exemple, dates et lieux inventés. Rien n'est lu ni modifié dans ta bibliothèque.")
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun EntryCard(entry: Entry, image: androidx.compose.ui.graphics.ImageBitmap?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Proto.Card)
            .border(1.dp, Proto.Line, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .height(132.dp),
    ) {
        Box(Modifier.width(96.dp).fillMaxHeight()) {
            if (image != null) {
                Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(listOf(Color.Transparent, Proto.Card.copy(alpha = 0.9f))),
                ),
            )
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 12.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(entry.number, color = Proto.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(entry.title, color = Proto.Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(entry.line, color = Proto.Muted, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 3, modifier = Modifier.weight(1f))
            Tag(entry.gesture, Proto.Gold)
        }
        Box(Modifier.size(1.dp))
    }
}
