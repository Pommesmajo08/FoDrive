package de.fodrive.app.ui

import de.fodrive.app.util.Fmt

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import de.fodrive.app.ui.theme.Ember
import de.fodrive.app.ui.theme.RacingFont
import de.fodrive.app.ui.theme.Red
import de.fodrive.app.ui.theme.Surface2
import kotlin.math.hypot

/**
 * Live-G-Meter. Punkt oben = Beschleunigen, unten = Bremsen, rechts/links = Kurve.
 * trail: (quer, längs) in g
 */
@Composable
fun GMeter(
    gLong: Double,
    gLat: Double,
    trail: List<Pair<Float, Float>>,
    maxAccel: Double,
    maxBrake: Double,
    maxLat: Double,
    modifier: Modifier = Modifier,
    scale: Float = 1.0f,
) {
    val tm = rememberTextMeasurer()
    val style = TextStyle(fontSize = 10.sp, fontFamily = RacingFont, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val x by animateFloatAsState(gLat.toFloat(), tween(90), label = "x")
    val y by animateFloatAsState(gLong.toFloat(), tween(90), label = "y")
    Canvas(modifier) {
        val r = size.minDimension / 2f - 4f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Brush.radialGradient(listOf(Surface2, Color(0xFF0A0A0E)), c, r), r, c)
        for (i in 1..4) {
            val rr = r * i / 4f
            drawCircle(
                Red.copy(alpha = if (i == 4) 0.55f else 0.16f), rr, c,
                style = Stroke(if (i == 4) 2.5f else 1.2f, pathEffect = if (i % 2 == 1) PathEffect.dashPathEffect(floatArrayOf(5f, 7f)) else null),
            )
        }
        val axis = Color.White.copy(alpha = 0.08f)
        drawLine(axis, Offset(c.x - r, c.y), Offset(c.x + r, c.y), 1f)
        drawLine(axis, Offset(c.x, c.y - r), Offset(c.x, c.y + r), 1f)
        listOf(0.5f, 1.0f).forEach { g ->
            val t = tm.measure(String.format(Fmt.locale, "%.1f", g * scale), style)
            drawText(t, topLeft = Offset(c.x + 4f, c.y - r * g + 2f))
        }

        // Spitzenwerte
        val peak = Color.White.copy(alpha = 0.45f)
        fun mark(dx: Float, dy: Float) = drawCircle(peak, 4f, Offset(c.x + dx, c.y - dy), style = Stroke(2f))
        mark(0f, (maxAccel / scale * r).toFloat().coerceAtMost(r))
        mark(0f, (-maxBrake / scale * r).toFloat().coerceAtLeast(-r))
        mark((maxLat / scale * r).toFloat().coerceAtMost(r), 0f)
        mark((-maxLat / scale * r).toFloat().coerceAtLeast(-r), 0f)

        trail.forEachIndexed { i, (tx, ty) ->
            val a = (i + 1f) / trail.size
            drawCircle(Ember.copy(alpha = 0.05f + 0.35f * a), 2.5f + 3.5f * a, clamp(c, r, tx / scale, ty / scale))
        }
        val p = clamp(c, r, x / scale, y / scale)
        drawCircle(Brush.radialGradient(listOf(Red.copy(alpha = 0.6f), Color.Transparent), p, 34f), 34f, p)
        drawCircle(Red, 11f, p)
        drawCircle(Color.White, 4f, p)
    }
}

private fun clamp(c: Offset, r: Float, nx: Float, ny: Float): Offset {
    var dx = nx * r
    var dy = -ny * r
    val m = hypot(dx, dy)
    if (m > r) { dx = dx / m * r; dy = dy / m * r }
    return Offset(c.x + dx, c.y + dy)
}
