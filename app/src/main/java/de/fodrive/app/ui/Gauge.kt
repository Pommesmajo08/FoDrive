package de.fodrive.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import de.fodrive.app.ui.theme.Ember
import de.fodrive.app.ui.theme.RacingFont
import de.fodrive.app.ui.theme.Red
import de.fodrive.app.ui.theme.RedDeep
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val START = 150f
private const val SWEEP = 240f

/** Tacho mit leuchtendem rotem Bogen. Werte in Anzeige-Einheit (km/h oder mph). */
@Composable
fun SpeedGauge(
    speed: Float,
    maxSpeed: Float,
    scaleMax: Float,
    limit: Float?,
    speeding: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val anim by animateFloatAsState(speed, spring(dampingRatio = 0.85f, stiffness = 90f), label = "speed")
    val scale by animateFloatAsState(scaleMax, label = "scale")
    val tm = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.05f
            val radius = size.minDimension / 2f - stroke * 1.8f
            val c = center
            val tl = Offset(c.x - radius, c.y - radius)
            val arcSize = Size(radius * 2, radius * 2)
            fun point(deg: Float, r: Float): Offset {
                val a = Math.toRadians(deg.toDouble())
                return Offset(c.x + cos(a).toFloat() * r, c.y + sin(a).toFloat() * r)
            }

            // Hintergrund-Glühen
            drawCircle(
                Brush.radialGradient(listOf(Red.copy(alpha = if (speeding) 0.35f else 0.16f), Color.Transparent), c, radius * 1.2f),
                radius * 1.2f, c,
            )
            // Spur
            drawArc(Color(0xFF1C1C24), START, SWEEP, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))

            // Skala
            val major = niceStep(scale)
            val minor = major / 2f
            val labelStyle = TextStyle(fontSize = 12.sp, fontFamily = RacingFont, color = labelColor)
            var v = 0f
            while (v <= scale + 0.01f) {
                val isMajor = abs(v / major - (v / major).roundToInt()) < 1e-3
                val deg = START + SWEEP * v / scale
                val rOut = radius - stroke * 0.95f
                val rIn = rOut - if (isMajor) stroke * 0.8f else stroke * 0.4f
                val lit = v <= anim
                drawLine(
                    if (lit) Red else Color.White.copy(alpha = if (isMajor) 0.55f else 0.22f),
                    point(deg, rIn), point(deg, rOut),
                    strokeWidth = if (isMajor) 3.5f else 1.8f, cap = StrokeCap.Round,
                )
                if (isMajor) {
                    val t = tm.measure(v.roundToInt().toString(), labelStyle)
                    val p = point(deg, rIn - stroke * 0.9f)
                    drawText(t, topLeft = Offset(p.x - t.size.width / 2f, p.y - t.size.height / 2f))
                }
                v += minor
            }

            // Wertebogen mit Glow
            val frac = (anim / scale).coerceIn(0f, 1f)
            val sweep = SWEEP * frac
            if (sweep > 0.3f) {
                rotate(START, c) {
                    val brush = Brush.sweepGradient(
                        0f to RedDeep, 0.3f to Red, 0.62f to Ember, 0.96f to Ember, 1f to RedDeep, center = c,
                    )
                    drawArc(brush, 0f, sweep, false, tl, arcSize, alpha = 0.10f, style = Stroke(stroke * 3.4f, cap = StrokeCap.Round))
                    drawArc(brush, 0f, sweep, false, tl, arcSize, alpha = 0.18f, style = Stroke(stroke * 2.1f, cap = StrokeCap.Round))
                    drawArc(brush, 0f, sweep, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                val tip = point(START + sweep, radius)
                drawCircle(Color.White.copy(alpha = 0.22f), stroke * 1.25f, tip)
                drawCircle(Color.White, stroke * 0.42f, tip)
            }

            // Max-Markierung
            if (maxSpeed > 0.5f) {
                val deg = START + SWEEP * (maxSpeed / scale).coerceIn(0f, 1f)
                drawLine(Ember, point(deg, radius + stroke * 0.8f), point(deg, radius + stroke * 1.6f), 4f, cap = StrokeCap.Round)
            }
            // Limit-Markierung
            if (limit != null && limit > 0) {
                val deg = START + SWEEP * (limit / scale).coerceIn(0f, 1f)
                drawLine(Color.White, point(deg, radius - stroke * 0.75f), point(deg, radius + stroke * 0.75f), 5f, cap = StrokeCap.Round)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

private fun niceStep(max: Float): Float =
    listOf(10f, 20f, 25f, 40f, 50f, 100f).firstOrNull { max / it <= 8.01f } ?: 100f
