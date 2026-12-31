package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PitchAccentInfo

@Composable
fun PitchAccentContour(
    pitchAccent: PitchAccentInfo,
    reading: String,
    modifier: Modifier = Modifier
) {
    val levels = remember(pitchAccent.moraContour, pitchAccent.pattern) {
        if (pitchAccent.moraContour.isNotEmpty()) {
            pitchAccent.moraContour.mapNotNull { tone ->
                when (tone.uppercase()) {
                    "H" -> true
                    "L" -> false
                    else -> null
                }
            }
        } else {
            pitchAccent.pattern.uppercase().mapNotNull { ch ->
                when (ch) {
                    'H', '1', '↑' -> true
                    'L', '0', '↓' -> false
                    else -> null
                }
            }
        }
    }
    if (levels.isEmpty() && pitchAccent.pattern.isBlank() && pitchAccent.note.isBlank()) return

    val lineColor = MaterialTheme.colorScheme.secondary
    val highColor = MaterialTheme.colorScheme.secondary
    val lowColor = MaterialTheme.colorScheme.primary
    val guideColor = MaterialTheme.colorScheme.outlineVariant

    val displayUnits = remember(reading, levels.size) {
        if (levels.isEmpty()) emptyList()
        else {
            val clean = reading.replace("-", "").replace(" ", "")
            when {
                clean.isEmpty() -> levels.map { if (it) "H" else "L" }
                clean.length == levels.size -> clean.map { it.toString() }
                else -> List(levels.size) { idx ->
                    clean.getOrNull(idx)?.toString() ?: "·"
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pitch_accent_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.pitch_accent_title).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                val badgeText = pitchAccent.pattern.ifBlank { pitchAccent.contourString }
                if (badgeText.isNotBlank()) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = highColor
                    )
                }
            }

            if (levels.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    val count = levels.size
                    val highY = 7.dp.toPx()
                    val lowY = size.height - 7.dp.toPx()

                    drawLine(
                        color = guideColor.copy(alpha = 0.6f),
                        start = Offset(0f, highY),
                        end = Offset(size.width, highY),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = guideColor.copy(alpha = 0.6f),
                        start = Offset(0f, lowY),
                        end = Offset(size.width, lowY),
                        strokeWidth = 1.dp.toPx()
                    )

                    val stepWidth = size.width / count.toFloat()
                    val points = levels.mapIndexed { idx, isHigh ->
                        Offset(
                            x = stepWidth * idx + stepWidth / 2f,
                            y = if (isHigh) highY else lowY
                        )
                    }

                    if (points.size > 1) {
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) {
                                lineTo(points[i].x, points[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    points.forEachIndexed { idx, pt ->
                        drawCircle(
                            color = if (levels[idx]) highColor else lowColor,
                            radius = 4.5.dp.toPx(),
                            center = pt
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    displayUnits.forEachIndexed { idx, unit ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = unit,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (levels[idx]) stringResource(R.string.pitch_accent_high)
                                else stringResource(R.string.pitch_accent_low),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (levels[idx]) highColor else lowColor
                            )
                        }
                    }
                }
            }

            if (pitchAccent.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = pitchAccent.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("pitch_accent_note")
                )
            }
        }
    }
}
