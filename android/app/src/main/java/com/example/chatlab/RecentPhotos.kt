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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
@Composable
fun RecentPhotos(recent: List<FileNode>) {
    if (recent.isEmpty()) return
    val shown = recent.take(4)
    var turn by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(STEP_MS)
            turn++
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        shown.indices.forEach { slot ->
            val file = shown[(turn + slot) % shown.size]
            Crossfade(targetState = file, modifier = Modifier.weight(1f).aspectRatio(1f), label = "recent") { node ->
                Thumb(node)
            }
        }
    }
}

@Composable
private fun Thumb(file: FileNode) {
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
    }
}

private const val STEP_MS = 3000L
