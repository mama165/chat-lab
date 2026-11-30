package com.example.chatlab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.chatlab.ui.Palette

/**
 * The small white disc on a photo that says where it comes from: a camera for the photos of the phone's camera, a screen
 * for the screenshots. The symbols are drawn, not written, so that each sits exactly in the middle of the disc. Other folders
 * have no disc.
 */
@Composable
fun FolderBadge(folder: String, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val camera = FolderNames.isCamera(folder)
    val screenshot = FolderNames.isScreenshots(folder)
    if (!camera && !screenshot) return
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f))
            .semantics { contentDescription = if (camera) "Photo de la caméra" else "Capture d'écran" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.55f)) {
            if (camera) drawCamera(Palette.Accent) else drawScreen(Palette.Accent)
        }
    }
}

/** A camera in a square: the body, a small bump on top, and the lens, the whole centred on the square. */
fun DrawScope.drawCamera(color: Color) {
    val w = size.width
    val h = size.height
    val line = w * 0.12f
    val bodyTop = h * 0.26f
    val bodyHeight = h * 0.58f
    // The bump and the body together are centred: the bump takes the top, so the body sits a little low in the square.
    drawRoundRect(color, Offset(w * 0.34f, h * 0.08f), Size(w * 0.32f, h * 0.2f), CornerRadius(w * 0.06f), style = Stroke(line))
    drawRoundRect(color, Offset(line / 2, bodyTop), Size(w - line, bodyHeight), CornerRadius(w * 0.14f), style = Stroke(line))
    drawCircle(color, radius = w * 0.17f, center = Offset(w / 2, bodyTop + bodyHeight / 2), style = Stroke(line))
}

/** A phone screen: a rounded rectangle with a small bar at the bottom, centred. */
fun DrawScope.drawScreen(color: Color) {
    val w = size.width
    val h = size.height
    val line = w * 0.12f
    drawRoundRect(color, Offset(w * 0.2f + line / 2, line / 2), Size(w * 0.6f - line, h - line), CornerRadius(w * 0.12f), style = Stroke(line))
    drawLine(color, Offset(w * 0.42f, h * 0.8f), Offset(w * 0.58f, h * 0.8f), strokeWidth = line, cap = StrokeCap.Round)
}
