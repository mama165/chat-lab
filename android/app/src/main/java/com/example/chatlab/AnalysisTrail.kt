package com.example.chatlab

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chatlab.ui.Palette

/**
 * The steps of the first launch and of the analysis (the trail of the views 1.1 to 1.1.6): the done
 * stages are filled with a check, the current one is outlined, the others are grey.
 */
@Composable
fun StepTrail(labels: List<String>, stage: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // The line between the circles: navy up to the current stage, grey after it.
            .drawBehind {
                val y = 17.dp.toPx()
                val left = size.width / (2f * labels.size)
                val right = size.width * (2f * labels.size - 1f) / (2f * labels.size)
                val step = (right - left) / (labels.size - 1).coerceAtLeast(1)
                val reached = (left + step * stage.coerceIn(0, labels.size - 1)).coerceAtMost(right)
                drawLine(color = Color(0xFFD1D5DB), start = Offset(left, y), end = Offset(right, y), strokeWidth = 2.dp.toPx())
                if (reached > left) {
                    drawLine(color = Palette.Accent, start = Offset(left, y), end = Offset(reached, y), strokeWidth = 2.dp.toPx())
                }
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { index, label ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val done = index < stage
                val current = index == stage
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (done) Palette.Accent else Color.White)
                        .border(1.5.dp, if (done || current) Palette.Accent else Color(0xFFD1D5DB), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (done) "✓" else "${index + 1}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (done) Color.White else if (current) Palette.Accent else Color(0xFF9AA3AF),
                    )
                }
                Text(label, fontSize = 12.sp, color = Palette.Muted)
            }
        }
    }
}

