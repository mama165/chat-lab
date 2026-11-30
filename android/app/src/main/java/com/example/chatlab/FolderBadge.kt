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
import androidx.compose.ui.graphics.drawscope.scale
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
fun FolderBadge(origin: Origin, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    val camera = origin == Origin.CAMERA
    val screenshot = origin == Origin.SCREENSHOTS
    val whatsapp = origin == Origin.WHATSAPP
    if (!camera && !screenshot && !whatsapp) return
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f))
            .semantics { contentDescription = if (camera) "Photo de la caméra" else if (whatsapp) "Photo WhatsApp" else "Capture d'écran" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size * 0.55f)) {
            if (camera) drawCamera(Palette.Accent) else if (whatsapp) drawWhatsApp(WHATSAPP_GREEN) else drawScreen(Palette.Accent)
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

/** The green of WhatsApp. */
val WHATSAPP_GREEN = Color(0xFF25D366)

/** The outline of the WhatsApp logo (a speech bubble and a handset), drawn from a 640 by 640 square. */
private const val WHATSAPP_PATH = "M476.9 161.1C435 119.1 379.2 96 319.9 96C197.5 96 97.9 195.6 97.9 318C97.9 357.1 108.1 395.3 127.5 429L96 544L213.7 513.1C246.1 530.8 282.6 540.1 319.8 540.1L319.9 540.1C442.2 540.1 544 440.5 544 318.1C544 258.8 518.8 203.1 476.9 161.1zM319.9 502.7C286.7 502.7 254.2 493.8 225.9 477L219.2 473L149.4 491.3L168 423.2L163.6 416.2C145.1 386.8 135.4 352.9 135.4 318C135.4 216.3 218.2 133.5 320 133.5C369.3 133.5 415.6 152.7 450.4 187.6C485.2 222.5 506.6 268.8 506.5 318.1C506.5 419.9 421.6 502.7 319.9 502.7zM421.1 364.5C415.6 361.7 388.3 348.3 383.2 346.5C378.1 344.6 374.4 343.7 370.7 349.3C367 354.9 356.4 367.3 353.1 371.1C349.9 374.8 346.6 375.3 341.1 372.5C308.5 356.2 287.1 343.4 265.6 306.5C259.9 296.7 271.3 297.4 281.9 276.2C283.7 272.5 282.8 269.3 281.4 266.5C280 263.7 268.9 236.4 264.3 225.3C259.8 214.5 255.2 216 251.8 215.8C248.6 215.6 244.9 215.6 241.2 215.6C237.5 215.6 231.5 217 226.4 222.5C221.3 228.1 207 241.5 207 268.8C207 296.1 226.9 322.5 229.6 326.2C232.4 329.9 268.7 385.9 324.4 410C359.6 425.2 373.4 426.5 391 423.9C401.7 422.3 423.8 410.5 428.4 397.5C433 384.5 433 373.4 431.6 371.1C430.3 368.6 426.6 367.2 421.1 364.5z"

private val whatsAppPath: androidx.compose.ui.graphics.Path by lazy {
    androidx.compose.ui.graphics.vector.PathParser().parsePathString(WHATSAPP_PATH).toPath()
}

/** The WhatsApp logo, filled, scaled to the square it is drawn in. */
fun DrawScope.drawWhatsApp(color: Color) {
    scale(size.width / 640f, size.height / 640f, pivot = Offset.Zero) {
        drawPath(whatsAppPath, color)
    }
}
