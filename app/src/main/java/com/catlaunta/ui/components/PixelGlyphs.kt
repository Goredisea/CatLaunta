package com.catlaunta.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.catlaunta.model.AppCategory
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
fun FolderGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(38.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.075f
        val left = stroke
        val right = size.width - stroke
        val top = size.height * 0.30f
        val bottom = size.height - stroke
        val tabTop = size.height * 0.16f
        val tabRight = size.width * 0.40f
        val path = Path().apply {
            moveTo(left, top)
            lineTo(left, tabTop)
            lineTo(tabRight, tabTop)
            lineTo(tabRight, top)
            lineTo(right, top)
            lineTo(right, bottom)
            lineTo(left, bottom)
            close()
        }
        drawPath(path = path, color = tint, style = Stroke(width = stroke))
        // Inner shelf line, echoing the reference folder glyph.
        drawLine(
            color = tint.copy(alpha = 0.55f),
            start = Offset(left + stroke, size.height * 0.52f),
            end = Offset(right - stroke, size.height * 0.52f),
            strokeWidth = stroke * 0.8f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun CategoryGlyphIcon(category: AppCategory, tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        val w = size.width
        val h = size.height
        when (category) {
            AppCategory.AUDIO -> {
                // Eighth note: stem, flag and head.
                drawLine(tint, Offset(w * 0.62f, h * 0.18f), Offset(w * 0.62f, h * 0.72f), stroke)
                drawLine(tint, Offset(w * 0.62f, h * 0.18f), Offset(w * 0.82f, h * 0.28f), stroke)
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.22f, h * 0.62f),
                    size = androidx.compose.ui.geometry.Size(w * 0.42f, h * 0.26f),
                )
            }
            AppCategory.MEDIA -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.08f, h * 0.28f),
                    size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.48f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f),
                    style = Stroke(width = stroke),
                )
                val path = Path().apply {
                    moveTo(w * 0.42f, h * 0.40f)
                    lineTo(w * 0.42f, h * 0.64f)
                    lineTo(w * 0.66f, h * 0.52f)
                    close()
                }
                drawPath(path, tint)
            }
            AppCategory.TOOLS -> {
                // Wrench: open ring at the top, diagonal handle.
                drawCircle(
                    color = tint,
                    radius = size.minDimension * 0.20f,
                    center = Offset(w * 0.68f, h * 0.32f),
                    style = Stroke(width = stroke),
                )
                drawLine(
                    tint,
                    Offset(w * 0.56f, h * 0.44f),
                    Offset(w * 0.24f, h * 0.78f),
                    stroke * 1.6f,
                    StrokeCap.Round,
                )
            }
            AppCategory.INTERNET -> {
                val radius = size.minDimension * 0.42f
                drawCircle(tint, radius, center, style = Stroke(width = stroke))
                drawOval(
                    color = tint,
                    topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2),
                    style = Stroke(width = stroke * 0.8f),
                )
                drawLine(
                    tint,
                    Offset(center.x - radius, center.y),
                    Offset(center.x + radius, center.y),
                    stroke * 0.8f,
                )
            }
            AppCategory.SYSTEM -> {
                // Gear: hub with six spokes.
                drawCircle(tint, size.minDimension * 0.14f, center)
                for (i in 0 until 6) {
                    val angle = (i * 60.0 * PI / 180.0)
                    val inner = size.minDimension * 0.22f
                    val outer = size.minDimension * 0.42f
                    drawLine(
                        tint,
                        Offset(center.x + (inner * cos(angle)).toFloat(), center.y + (inner * sin(angle)).toFloat()),
                        Offset(center.x + (outer * cos(angle)).toFloat(), center.y + (outer * sin(angle)).toFloat()),
                        stroke * 1.5f,
                        StrokeCap.Round,
                    )
                }
            }
            AppCategory.GAMES -> {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.06f, h * 0.32f),
                    size = androidx.compose.ui.geometry.Size(w * 0.88f, h * 0.40f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.20f),
                    style = Stroke(width = stroke),
                )
                // D-pad cross on the left, two buttons on the right.
                drawRect(tint, Offset(w * 0.20f, h * 0.46f), androidx.compose.ui.geometry.Size(w * 0.22f, h * 0.10f))
                drawRect(tint, Offset(w * 0.26f, h * 0.40f), androidx.compose.ui.geometry.Size(w * 0.10f, h * 0.22f))
                drawCircle(tint, w * 0.045f, Offset(w * 0.68f, h * 0.46f))
                drawCircle(tint, w * 0.045f, Offset(w * 0.80f, h * 0.58f))
            }
        }
    }
}

@Composable
fun GestureGlyphIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = size.minDimension * 0.09f
        val cx = size.width / 2f
        // Up arrow.
        drawLine(tint, Offset(cx, size.height * 0.62f), Offset(cx, size.height * 0.10f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(cx, size.height * 0.10f), Offset(cx - size.width * 0.18f, size.height * 0.28f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(cx, size.height * 0.10f), Offset(cx + size.width * 0.18f, size.height * 0.28f), stroke, StrokeCap.Round)
        // Down arrow.
        drawLine(tint, Offset(cx, size.height * 0.38f), Offset(cx, size.height * 0.90f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(cx, size.height * 0.90f), Offset(cx - size.width * 0.18f, size.height * 0.72f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(cx, size.height * 0.90f), Offset(cx + size.width * 0.18f, size.height * 0.72f), stroke, StrokeCap.Round)
    }
}

@Composable
fun EyeGlyphIcon(tint: Color, slashed: Boolean = false) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = size.minDimension * 0.09f
        drawOval(
            color = tint,
            topLeft = Offset(size.width * 0.06f, size.height * 0.28f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.88f, size.height * 0.44f),
            style = Stroke(width = stroke),
        )
        drawCircle(tint, size.minDimension * 0.11f, center)
        if (slashed) {
            drawLine(
                tint,
                Offset(size.width * 0.14f, size.height * 0.86f),
                Offset(size.width * 0.88f, size.height * 0.14f),
                stroke,
                StrokeCap.Round,
            )
        }
    }
}

@Composable
fun MountainGlyphIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val stroke = size.minDimension * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.08f, size.height * 0.14f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.84f, size.height * 0.72f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.08f),
            style = Stroke(width = stroke),
        )
        drawCircle(tint, size.minDimension * 0.07f, Offset(size.width * 0.30f, size.height * 0.34f))
        val path = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.76f)
            lineTo(size.width * 0.42f, size.height * 0.46f)
            lineTo(size.width * 0.58f, size.height * 0.62f)
            lineTo(size.width * 0.68f, size.height * 0.52f)
            lineTo(size.width * 0.84f, size.height * 0.76f)
        }
        drawPath(path, tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
    }
}

@Composable
fun GlobeGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        val radius = size.minDimension * 0.42f
        drawCircle(tint, radius, center, style = Stroke(width = stroke))
        drawOval(
            color = tint,
            topLeft = Offset(center.x - radius * 0.45f, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 0.9f, radius * 2),
            style = Stroke(width = stroke * 0.8f),
        )
        drawLine(tint, Offset(center.x - radius, center.y), Offset(center.x + radius, center.y), stroke * 0.8f)
    }
}

@Composable
fun PersonGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        drawCircle(tint, size.minDimension * 0.16f, Offset(center.x, size.height * 0.34f))
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(size.width * 0.18f, size.height * 0.52f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.64f, size.height * 0.52f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun SparkleGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.05f)
            lineTo(w * 0.62f, h * 0.38f)
            lineTo(w * 0.95f, h * 0.5f)
            lineTo(w * 0.62f, h * 0.62f)
            lineTo(w * 0.5f, h * 0.95f)
            lineTo(w * 0.38f, h * 0.62f)
            lineTo(w * 0.05f, h * 0.5f)
            lineTo(w * 0.38f, h * 0.38f)
            close()
        }
        drawPath(path, tint)
    }
}

@Composable
fun CalculatorGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.20f, size.height * 0.08f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.60f, size.height * 0.84f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.10f),
            style = Stroke(width = stroke),
        )
        drawRect(tint, Offset(size.width * 0.32f, size.height * 0.18f), androidx.compose.ui.geometry.Size(size.width * 0.36f, size.height * 0.12f))
        val dotR = size.minDimension * 0.045f
        for (row in 0..2) {
            for (col in 0..2) {
                drawCircle(
                    tint,
                    dotR,
                    Offset(size.width * (0.34f + col * 0.16f), size.height * (0.46f + row * 0.16f)),
                )
            }
        }
    }
}

@Composable
fun SwipeUpGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.10f
        val cx = size.width / 2f
        drawLine(tint, Offset(cx, size.height * 0.88f), Offset(cx, size.height * 0.16f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(cx, size.height * 0.16f), Offset(cx - size.width * 0.20f, size.height * 0.36f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(cx, size.height * 0.16f), Offset(cx + size.width * 0.20f, size.height * 0.36f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(size.width * 0.18f, size.height * 0.92f), Offset(size.width * 0.82f, size.height * 0.92f), stroke, StrokeCap.Round)
    }
}

@Composable
fun KeyboardGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(26.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.08f
        drawRoundRect(
            color = tint,
            topLeft = Offset(size.width * 0.06f, size.height * 0.22f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.88f, size.height * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.09f),
            style = Stroke(width = stroke),
        )
        val dotR = size.minDimension * 0.04f
        for (row in 0..1) {
            for (col in 0..6) {
                drawCircle(
                    tint,
                    dotR,
                    Offset(size.width * (0.20f + col * 0.10f), size.height * (0.38f + row * 0.14f)),
                )
            }
        }
        drawLine(
            tint,
            Offset(size.width * 0.32f, size.height * 0.68f),
            Offset(size.width * 0.68f, size.height * 0.68f),
            stroke,
            StrokeCap.Round,
        )
    }
}

@Composable
fun StarOutlineGlyph(
    tint: Color,
    modifier: Modifier = Modifier.size(15.dp),
    strokeDp: Float = 1.8f,
) {
    val stroke = with(androidx.compose.ui.platform.LocalDensity.current) { strokeDp.dp.toPx() }
    Canvas(modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outer = size.minDimension / 2f - stroke / 2f
        val inner = outer * 0.48f
        val path = Path()
        for (i in 0 until 10) {
            val radius = if (i % 2 == 0) outer else inner
            val angle = -Math.PI / 2.0 + i * Math.PI / 5.0
            val x = cx + (radius * kotlin.math.cos(angle)).toFloat()
            val y = cy + (radius * kotlin.math.sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = tint, style = Stroke(width = stroke))
    }
}

@Composable
fun HourglassGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        val path = Path().apply {
            moveTo(size.width * 0.22f, size.height * 0.10f)
            lineTo(size.width * 0.78f, size.height * 0.10f)
            lineTo(size.width * 0.56f, size.height * 0.50f)
            lineTo(size.width * 0.78f, size.height * 0.90f)
            lineTo(size.width * 0.22f, size.height * 0.90f)
            lineTo(size.width * 0.44f, size.height * 0.50f)
            close()
        }
        drawPath(path = path, color = tint, style = Stroke(width = stroke))
    }
}

@Composable
fun SwapGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.10f
        val upX = size.width * 0.36f
        val downX = size.width * 0.64f
        drawLine(tint, Offset(upX, size.height * 0.82f), Offset(upX, size.height * 0.24f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(upX, size.height * 0.24f), Offset(upX - size.width * 0.14f, size.height * 0.42f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(upX, size.height * 0.24f), Offset(upX + size.width * 0.14f, size.height * 0.42f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(downX, size.height * 0.18f), Offset(downX, size.height * 0.76f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(downX, size.height * 0.76f), Offset(downX - size.width * 0.14f, size.height * 0.58f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(downX, size.height * 0.76f), Offset(downX + size.width * 0.14f, size.height * 0.58f), stroke, StrokeCap.Round)
    }
}

@Composable
fun DragDotsGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(20.dp)) {
    Canvas(modifier) {
        val dotR = size.minDimension * 0.07f
        for (row in 0..2) {
            for (col in 0..1) {
                drawCircle(
                    tint,
                    dotR,
                    Offset(
                        size.width * (0.36f + col * 0.28f),
                        size.height * (0.24f + row * 0.26f),
                    ),
                )
            }
        }
    }
}

@Composable
fun GearGlyphIcon(tint: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.10f
        val center = Offset(size.width / 2f, size.height / 2f)
        val innerR = size.minDimension * 0.20f
        val outerR = size.minDimension * 0.36f
        val toothR = size.minDimension * 0.50f
        for (i in 0 until 8) {
            val angle = i * kotlin.math.PI.toFloat() / 4f
            val dx = kotlin.math.cos(angle)
            val dy = kotlin.math.sin(angle)
            drawLine(
                tint,
                Offset(center.x + dx * innerR, center.y + dy * innerR),
                Offset(center.x + dx * toothR, center.y + dy * toothR),
                stroke,
                StrokeCap.Round,
            )
        }
        drawCircle(tint, outerR, center, style = Stroke(width = stroke))
        drawCircle(tint, innerR * 0.55f, center)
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
