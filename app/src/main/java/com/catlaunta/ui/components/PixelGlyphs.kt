package com.catlaunta.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Small line glyphs drawn in-app, for icons missing from material-icons-core. */

@Composable
fun ClockGlyphIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = size.minDimension * 0.09f
        val radius = size.minDimension / 2f - stroke
        drawCircle(color = tint, radius = radius, center = center, style = Stroke(width = stroke))
        // Hands at roughly 12:00 and 3:00.
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - radius * 0.62f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + radius * 0.45f, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun PaletteGlyphIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = size.minDimension * 0.09f
        val radius = size.minDimension / 2f - stroke
        drawCircle(color = tint, radius = radius, center = center, style = Stroke(width = stroke))
        val dotRadius = radius * 0.16f
        drawCircle(tint, dotRadius, Offset(center.x - radius * 0.38f, center.y - radius * 0.30f))
        drawCircle(tint, dotRadius, Offset(center.x + radius * 0.05f, center.y - radius * 0.52f))
        drawCircle(tint, dotRadius, Offset(center.x + radius * 0.42f, center.y - radius * 0.08f))
        drawCircle(tint, dotRadius, Offset(center.x - radius * 0.10f, center.y + radius * 0.38f))
    }
}

@Composable
fun MoreDotsGlyphIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val dotRadius = size.minDimension * 0.09f
        val y = center.y
        val xs = listOf(0.22f, 0.5f, 0.78f)
        xs.forEach { fraction ->
            drawCircle(tint, dotRadius, Offset(size.width * fraction, y))
        }
    }
}
