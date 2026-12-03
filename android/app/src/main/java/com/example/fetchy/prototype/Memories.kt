package com.example.fetchy.prototype

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One moment of the sample year: a photo, and what Fetchy would know about it.
 * The photos are real sample pictures; the dates, places and counts are made up for the prototype.
 */
data class Memory(
    val asset: String,
    val title: String,
    val date: Day,
    val hour: String,
    val place: String,
    /** The words the image model gives the photo. */
    val seen: List<String>,
    /** The photos taken that same day. */
    val sameDay: Int,
    /** The faces counted on the day. */
    val faces: Int,
    /** Why Fetchy would keep the photo, or set it aside, in the tray. */
    val verdict: Verdict,
    /** A short line written on the back, as a person would write it. */
    val note: String,
)

/** Fetchy's suggestion for the tray, with its reason. */
data class Verdict(val keep: Boolean, val reason: String)

/** The sample year, in the order of the dates. */
object SampleYear {
    const val YEAR = 2026

    /** The last day with photos: today in the sample, 3 December. */
    const val LAST_DAY = 337

    val memories: List<Memory> = listOf(
        Memory(
            "party.jpg", "Nouvel An chez Léa", Day(2026, 1, 1), "0 h 12", "Paris 11e",
            listOf("foule", "lumières", "danse"), 184, 23,
            Verdict(true, "Visages nets, lumière de scène"), "On a fini à 5 h, personne n'a dormi.",
        ),
        Memory(
            "cat.jpg", "Moka prend le canapé", Day(2026, 2, 14), "16 h 40", "Lyon, à la maison",
            listOf("chat", "canapé", "plante"), 63, 0,
            Verdict(true, "Regard vers l'objectif"), "Le canapé est à lui, c'est officiel.",
        ),
        Memory(
            "pianist.jpg", "Jules au piano", Day(2026, 3, 22), "18 h 05", "Lyon, chez Jules",
            listOf("piano", "salon", "musique"), 41, 2,
            Verdict(false, "Presque identique à 6 autres"), "Le Chopin qu'il travaillait depuis un an.",
        ),
        Memory(
            "golden-retriever.jpg", "Arrivée de Pixel", Day(2026, 4, 18), "11 h 30", "Annecy",
            listOf("chien", "herbe", "jardin"), 212, 4,
            Verdict(true, "Sujet net, fond flou"), "Premier jour à la maison, déjà chez lui.",
        ),
        Memory(
            "mother-and-stroller.jpg", "Balade au parc", Day(2026, 5, 24), "10 h 15", "Parc de la Tête d'Or, Lyon",
            listOf("poussette", "enfant", "parc"), 156, 9,
            Verdict(false, "Une photo plus nette existe"), "Sa première vraie balade sans pleurer.",
        ),
        Memory(
            "violinist.jpg", "Concert de Clara", Day(2026, 6, 21), "21 h 50", "Fête de la musique, Lyon",
            listOf("violon", "scène", "nuit"), 97, 3,
            Verdict(true, "Bon contraste malgré la nuit"), "Elle a joué sans partition.",
        ),
        Memory(
            "surfer.jpg", "Première vague", Day(2026, 7, 15), "9 h 20", "Hossegor",
            listOf("surf", "vague", "océan"), 412, 6,
            Verdict(true, "Action nette, rare dans la série"), "Après trois jours à boire la tasse.",
        ),
        Memory(
            "beach.jpg", "Biarritz, à deux", Day(2026, 8, 9), "15 h 45", "Plage de la Côte des Basques",
            listOf("plage", "parasol", "mer"), 288, 2,
            Verdict(true, "Ciel bleu, horizon droit"), "Le parasol s'est envolé dix minutes après.",
        ),
        Memory(
            "two-smiling-men.jpg", "Retrouvailles avec Karim", Day(2026, 9, 12), "19 h 30", "Bordeaux",
            listOf("amis", "sourires", "parc"), 74, 2,
            Verdict(false, "Yeux fermés sur 3 photos sur 4"), "Dix ans qu'on ne s'était pas vus.",
        ),
        Memory(
            "two-smiling-women.jpg", "Week-end à Lisbonne", Day(2026, 10, 17), "17 h 10", "Lisbonne, Alfama",
            listOf("amies", "soleil", "selfie"), 175, 2,
            Verdict(true, "Les deux visages sont nets"), "On s'est perdues dans l'Alfama, exprès.",
        ),
    )

    /** What the photo file tells: the phone and its settings. */
    private val cameras = mapOf(
        "party.jpg" to "Pixel 8 · f/1,7 · 1/60 s · ISO 2500",
        "cat.jpg" to "Pixel 8 · f/1,7 · 1/120 s · ISO 400",
        "pianist.jpg" to "Pixel 8 · f/1,7 · 1/90 s · ISO 800",
        "golden-retriever.jpg" to "Pixel 8 · f/1,7 · 1/1000 s · ISO 50",
        "mother-and-stroller.jpg" to "Pixel 8 · f/1,7 · 1/800 s · ISO 50",
        "violinist.jpg" to "Pixel 8 · f/1,7 · 1/50 s · ISO 3200",
        "surfer.jpg" to "Pixel 8 · zoom ×5 · 1/2000 s · ISO 64",
        "beach.jpg" to "Pixel 8 · f/1,7 · 1/1600 s · ISO 50",
        "two-smiling-men.jpg" to "Pixel 8 · selfie · 1/250 s · ISO 100",
        "two-smiling-women.jpg" to "Pixel 8 · selfie · 1/500 s · ISO 64",
    )

    /** How far from home, from the position in the photo (home is Lyon in the sample). */
    private val distances = mapOf(
        "party.jpg" to "À 390 km de chez toi",
        "cat.jpg" to "À la maison",
        "pianist.jpg" to "À 3 km de chez toi",
        "golden-retriever.jpg" to "À 110 km de chez toi",
        "mother-and-stroller.jpg" to "À 2 km de chez toi",
        "violinist.jpg" to "À 1 km de chez toi",
        "surfer.jpg" to "À 590 km de chez toi",
        "beach.jpg" to "À 610 km de chez toi",
        "two-smiling-men.jpg" to "À 440 km de chez toi",
        "two-smiling-women.jpg" to "À 1 390 km de chez toi",
    )

    fun camera(memory: Memory): String = cameras[memory.asset].orEmpty()
    fun distance(memory: Memory): String = distances[memory.asset].orEmpty()

    /** The most photographed day of the year. */
    val busiest: Memory get() = memories.maxBy { it.sameDay }

    /** How many photos per day of the year, made up around the moments: a quiet baseline and a bump at each moment. */
    val photosPerDay: IntArray by lazy { DayCounts.build(YEAR, memories.map { it.date.dayOfYear to it.sameDay }, LAST_DAY) }

    val totalPhotos: Int get() = photosPerDay.sum()
}

/** The sample photos, decoded once. */
object SamplePhotos {
    private val cache = HashMap<String, Bitmap>()

    @Synchronized
    fun bitmap(context: Context, asset: String): Bitmap = cache.getOrPut(asset) {
        context.assets.open("prototype/$asset").use { BitmapFactory.decodeStream(it) }
    }
}

/** The image of a sample photo, decoded away from the main thread. Null while it loads. */
@Composable
fun rememberPhoto(asset: String): ImageBitmap? {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, asset) {
        value = withContext(Dispatchers.IO) { SamplePhotos.bitmap(context, asset).asImageBitmap() }
    }
    return image
}

/** All the sample photos, once they are all decoded. */
@Composable
fun rememberAllPhotos(): Map<String, ImageBitmap> {
    val context = LocalContext.current
    val images by produceState(emptyMap<String, ImageBitmap>()) {
        value = withContext(Dispatchers.IO) {
            SampleYear.memories.associate { it.asset to SamplePhotos.bitmap(context, it.asset).asImageBitmap() }
        }
    }
    return images
}
