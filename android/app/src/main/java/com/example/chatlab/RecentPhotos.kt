package com.example.chatlab

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.chatlab.ui.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Small copies of the photos, read from the file itself: a photo is decoded at a sixteenth of its size. */
object Thumbnails {
    private val cache = LruCache<String, Bitmap>(12)

    /** Frees the thumbnails: called when the run ends, they are not needed any more. */
    fun clear() = cache.evictAll()

    /** The same small copy, read from an address: a content address or a file path. */
    fun loadId(context: android.content.Context, id: String): Bitmap? {
        cache.get(id)?.let { return it }
        return try {
            val options = BitmapFactory.Options().apply {
                inSampleSize = 16
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val stream = if (id.startsWith("content://")) {
                context.contentResolver.openInputStream(android.net.Uri.parse(id))
            } else {
                java.io.File(id).takeIf { it.exists() }?.inputStream()
            }
            val bitmap = stream?.use { BitmapFactory.decodeStream(it, null, options) }
            if (bitmap != null) cache.put(id, bitmap)
            bitmap
        } catch (e: Exception) {
            null
        }
    }

    fun load(file: FileNode): Bitmap? {
        cache.get(file.id)?.let { return it }
        return try {
            val options = BitmapFactory.Options().apply {
                inSampleSize = 16
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = file.open()?.use { BitmapFactory.decodeStream(it, null, options) }
            if (bitmap != null) cache.put(file.id, bitmap)
            bitmap
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * The last photos analysed, as thumbnails. They move on every [STEP_MS]: the window of photos shown
 * slides one photo to the left, so the person sees the analysis reading their own photos.
 */
/** A thumbnail read from the address of a photo (a file path or a content address), for the interrupted view. */
@Composable
fun StoredThumb(id: String) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, id) {
        value = withContext(Dispatchers.IO) { Thumbnails.loadId(context, id) }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Palette.Line),
    ) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * The photos shown at one turn: at most [slots] of the recent ones, rotated by one each turn.
 * Pure, so the rotation can be tested without the phone.
 */
fun <T> recentWindow(recent: List<T>, turn: Int, slots: Int = 4): List<T> {
    val shown = recent.take(slots)
    if (shown.isEmpty()) return emptyList()
    return List(shown.size) { slot -> shown[(turn + slot) % shown.size] }
}

@Composable
fun RecentPhotos(recent: List<FileNode>, done: Int, total: Int) {
    var turn by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(STEP_MS)
            turn++
        }
    }
    val newest = recent.firstOrNull()
    // The newest photo lights up for a moment when it arrives.
    var lit by remember(newest) { mutableStateOf(false) }
    LaunchedEffect(newest) {
        if (newest != null) {
            lit = true
            delay(GLOW_MS)
            lit = false
        }
    }
    val glow by animateFloatAsState(targetValue = if (lit) 1f else 0f, animationSpec = tween(900), label = "glow")
    // Always four places of the same size: an empty grey one while there are not yet enough photos.
    val window = recentWindow(recent, turn)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        repeat(4) { slot ->
            val file = window.getOrNull(slot)
            if (file != null) {
                Crossfade(targetState = file, modifier = Modifier.weight(1f).aspectRatio(1f), label = "recent") { node ->
                    Thumb(node, if (node == newest) glow else 0f)
                }
            } else {
                Box(
                    modifier = Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp)).background(Palette.Line),
                )
            }
        }
    }
    // A thin bar, not a gauge: how far the run has got.
    val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Palette.Soft),
    ) {
        Box(modifier = Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Palette.Accent))
    }
}

@Composable
private fun Thumb(file: FileNode, glowAlpha: Float) {
    val bitmap by produceState<Bitmap?>(initialValue = null, file) {
        value = withContext(Dispatchers.IO) { Thumbnails.load(file) }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(10.dp))
            .background(Palette.Line),
    ) {
        bitmap?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // The scintillement: a light veil that flashes over the newest photo, at the same moment as before. No border.
        if (glowAlpha > 0f) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = glowAlpha * 0.7f)))
        }
    }
}

private const val STEP_MS = 3000L
private const val GLOW_MS = 1200L
