package com.example.fetchy.prototype

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The colours of the prototypes: a night background, so the photos glow. */
object Proto {
    val Night = Color(0xFF0B0F1A)
    val Deep = Color(0xFF111729)
    val Card = Color(0xFF182036)
    val Line = Color(0x22FFFFFF)
    val Ink = Color(0xFFF4F1EA)
    val Muted = Color(0xFF9AA3B5)
    val Gold = Color(0xFFE9C46A)
    val Sky = Color(0xFF7FA6E8)
    val Coral = Color(0xFFF28482)
    val Mint = Color(0xFF6FD3A8)
    val Paper = Color(0xFFF6F0E4)
    val PaperInk = Color(0xFF2B2620)

    val Serif = FontFamily.Serif

    val background = Brush.verticalGradient(listOf(Deep, Night))
}

/** The bar of each view: back arrow, title, and the small level that shows the tilt. */
@Composable
fun ProtoBar(title: String, tilt: Tilt?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(Proto.Card).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) { Text("‹", color = Proto.Ink, fontSize = 24.sp) }
        Text(title, color = Proto.Ink, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (tilt != null) Level(tilt, onClick = { tilt.recenter() })
    }
}

/** A bubble level: the dot follows the tilt. A tap takes the current hold as flat. */
@Composable
fun Level(tilt: Tilt, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Proto.Card)
            .border(1.dp, Proto.Line, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(40.dp)) {
            val r = size.minDimension / 2
            drawCircle(Proto.Line, radius = r * 0.45f, style = Stroke(1.dp.toPx()))
            val dot = Offset(center.x + tilt.x * r * 0.6f, center.y + tilt.y * r * 0.6f)
            drawCircle(if (tilt.available) Proto.Gold else Proto.Muted, radius = r * 0.18f, center = dot)
        }
    }
}

/** A rounded button of the prototypes. */
@Composable
fun ProtoButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = false, enabled: Boolean = true) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) Proto.Gold else Proto.Card)
            .border(1.dp, if (filled) Color.Transparent else Proto.Line, RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = when {
                !enabled -> Proto.Muted
                filled -> Proto.Night
                else -> Proto.Ink
            },
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** A row of buttons at the bottom of a view. */
@Composable
fun ButtonRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** A short hint under a view. */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = Proto.Muted,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

/** A small tag, as the words the image model gives a photo. */
@Composable
fun Tag(text: String, color: Color = Proto.Sky, modifier: Modifier = Modifier) {
    Text(
        text,
        color = color,
        fontSize = 12.sp,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}
