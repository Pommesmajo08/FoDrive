package de.fodrive.app.ui

import androidx.compose.ui.res.stringResource
import de.fodrive.app.R
import de.fodrive.app.util.Fmt

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import de.fodrive.app.ui.theme.AccelColor
import de.fodrive.app.ui.theme.BrakeColor
import de.fodrive.app.ui.theme.LatColor
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max

private fun DrawScope.label(tm: TextMeasurer, text: String, style: TextStyle, x: Float, y: Float, alignRight: Boolean = false, center: Boolean = false) {
    val r = tm.measure(text, style)
    val dx = when {
        alignRight -> -r.size.width.toFloat()
        center -> -r.size.width / 2f
        else -> 0f
    }
    drawText(r, topLeft = Offset(x + dx, y - r.size.height / 2f))
}

/** Liniendiagramm mit Flächenfüllung */
@Composable
fun LineChart(
    xs: List<Float>,
    ys: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    yFormat: (Float) -> String = { String.format(Fmt.locale, "%.0f", it) },
    xFormat: (Float) -> String = { String.format(Fmt.locale, "%.0f", it) },
    zeroBased: Boolean = false,
) {
    val tm = rememberTextMeasurer()
    val style = TextStyle(fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        if (xs.size < 2 || ys.size != xs.size) return@Canvas
        val left = 40.sp.toPx()
        val bottom = 18.sp.toPx()
        val top = 8f
        val right = 8f
        val w = size.width - left - right
        val h = size.height - top - bottom
        var y0 = if (zeroBased) 0f else ys.min()
        var y1 = ys.max()
        if (y1 - y0 < 1f) y1 = y0 + 1f
        val pad = (y1 - y0) * 0.08f
        if (!zeroBased) y0 -= pad
        y1 += pad
        val x0 = xs.first()
        val x1 = max(xs.last(), x0 + 1e-3f)
        fun px(x: Float) = left + (x - x0) / (x1 - x0) * w
        fun py(y: Float) = top + h - (y - y0) / (y1 - y0) * h

        for (i in 0..4) {
            val v = y0 + (y1 - y0) * i / 4f
            val y = py(v)
            drawLine(grid, Offset(left, y), Offset(left + w, y), 1f)
            label(tm, yFormat(v), style, left - 6f, y, alignRight = true)
        }
        for (i in 0..2) {
            val v = x0 + (x1 - x0) * i / 2f
            label(tm, xFormat(v), style, px(v), top + h + bottom / 2f + 2f, center = i == 1, alignRight = i == 2)
        }

        val step = max(1, xs.size / 900)
        val line = Path()
        var first = true
        var lastX = 0f
        for (i in xs.indices step step) {
            val x = px(xs[i]); val y = py(ys[i])
            if (first) { line.moveTo(x, y); first = false } else line.lineTo(x, y)
            lastX = x
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(lastX, top + h)
            lineTo(px(xs.first()), top + h)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0.02f)), startY = top, endY = top + h))
        drawPath(line, color, style = Stroke(width = 2.5f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    }
}

/** Eine Linie für [MultiLineChart] */
class ChartSeries(val xs: List<Float>, val ys: List<Float>, val color: Color)

/** Mehrere Linien übereinander (z. B. Fahrtenvergleich), Y-Achse ab 0, mit leichtem Glow */
@Composable
fun MultiLineChart(
    series: List<ChartSeries>,
    modifier: Modifier = Modifier,
    yFormat: (Float) -> String = { String.format(Fmt.locale, "%.0f", it) },
    xFormat: (Float) -> String = { String.format(Fmt.locale, "%.0f", it) },
) {
    val tm = rememberTextMeasurer()
    val style = TextStyle(fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val valid = series.filter { it.xs.size >= 2 && it.xs.size == it.ys.size }
        if (valid.isEmpty()) return@Canvas
        val left = 40.sp.toPx()
        val bottom = 18.sp.toPx()
        val top = 8f
        val right = 8f
        val w = size.width - left - right
        val h = size.height - top - bottom
        val y0 = 0f
        val y1 = max(1f, valid.maxOf { it.ys.max() }) * 1.08f
        val x0 = 0f
        val x1 = max(1e-3f, valid.maxOf { it.xs.last() })
        fun px(x: Float) = left + (x - x0) / (x1 - x0) * w
        fun py(y: Float) = top + h - (y - y0) / (y1 - y0) * h

        for (i in 0..4) {
            val v = y0 + (y1 - y0) * i / 4f
            val y = py(v)
            drawLine(grid, Offset(left, y), Offset(left + w, y), 1f)
            label(tm, yFormat(v), style, left - 6f, y, alignRight = true)
        }
        for (i in 0..2) {
            val v = x0 + (x1 - x0) * i / 2f
            label(tm, xFormat(v), style, px(v), top + h + bottom / 2f + 2f, center = i == 1, alignRight = i == 2)
        }
        for (s in valid) {
            val step = max(1, s.xs.size / 900)
            val line = Path()
            var first = true
            for (i in s.xs.indices step step) {
                val x = px(s.xs[i]); val y = py(s.ys[i])
                if (first) { line.moveTo(x, y); first = false } else line.lineTo(x, y)
            }
            drawPath(line, s.color.copy(alpha = 0.18f), style = Stroke(width = 9f, join = StrokeJoin.Round, cap = StrokeCap.Round))
            drawPath(line, s.color, style = Stroke(width = 2.5f, join = StrokeJoin.Round, cap = StrokeCap.Round))
        }
    }
}

/** G-G-Diagramm: alle Messpunkte einer Fahrt als Streudiagramm */
@Composable
fun GGDiagram(longs: List<Double>, lats: List<Double>, modifier: Modifier = Modifier) {
    val accelLabel = stringResource(R.string.chart_accel)
    val brakeLabel = stringResource(R.string.chart_brake)
    val tm = rememberTextMeasurer()
    val style = TextStyle(fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val maxMag = remember(longs, lats) {
        var m = 0.0
        for (i in longs.indices) m = max(m, hypot(longs[i], lats[i]))
        max(0.5, ceil(m * 4) / 4).toFloat().coerceAtMost(1.5f)
    }
    Canvas(modifier) {
        val r = size.minDimension / 2f - 14f
        val c = Offset(size.width / 2f, size.height / 2f)
        val rings = (maxMag / 0.25f).toInt()
        for (i in 1..rings) {
            val rr = r * (i * 0.25f) / maxMag
            drawCircle(grid, rr, c, style = Stroke(1.2f, pathEffect = if (i % 2 == 1) PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) else null))
            if (i % 2 == 0 || rings <= 2) label(tm, String.format(Fmt.locale, "%.2fg", i * 0.25f), style, c.x + 4f, c.y - rr - 7f)
        }
        drawLine(grid, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
        drawLine(grid, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)
        for (i in longs.indices) {
            val lo = longs[i].toFloat(); val la = lats[i].toFloat()
            val col = when {
                abs(la) > abs(lo) -> LatColor
                lo >= 0 -> AccelColor
                else -> BrakeColor
            }
            drawCircle(col.copy(alpha = 0.55f), 3.2f, Offset(c.x + la / maxMag * r, c.y - lo / maxMag * r))
        }
        label(tm, accelLabel, style, c.x, 6f, center = true)
        label(tm, brakeLabel, style, c.x, size.height - 6f, center = true)
    }
}

/** Einfaches Balkendiagramm */
@Composable
fun BarChart(values: List<Float>, labels: List<String>, color: Color, modifier: Modifier = Modifier, valueFormat: (Float) -> String = { String.format(Fmt.locale, "%.0f", it) }) {
    val tm = rememberTextMeasurer()
    val style = TextStyle(fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val bottom = 16.sp.toPx()
        val top = 14.sp.toPx()
        val h = size.height - bottom - top
        val slot = size.width / values.size
        val bw = slot * 0.62f
        val mx = max(values.max(), 1e-3f)
        values.forEachIndexed { i, v ->
            val x = i * slot + (slot - bw) / 2f
            drawRoundRect(track, Offset(x, top), Size(bw, h), androidx.compose.ui.geometry.CornerRadius(6f))
            val bh = h * v / mx
            if (v > 0) {
                drawRoundRect(
                    Brush.verticalGradient(listOf(color, color.copy(alpha = 0.35f)), startY = top + h - bh, endY = top + h),
                    Offset(x, top + h - bh), Size(bw, bh), androidx.compose.ui.geometry.CornerRadius(6f),
                )
                label(tm, valueFormat(v), style, x + bw / 2f, top + h - bh - 8f, center = true)
            }
            if (values.size <= 14 || i % 2 == 0) label(tm, labels[i], style, x + bw / 2f, size.height - bottom / 2f, center = true)
        }
    }
}
