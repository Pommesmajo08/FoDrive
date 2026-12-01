package de.fodrive.app.car

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.car.app.CarContext
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import de.fodrive.app.data.Graph
import de.fodrive.app.R
import de.fodrive.app.util.Lang
import de.fodrive.app.tracking.LiveSnapshot
import de.fodrive.app.tracking.LiveState
import de.fodrive.app.util.Fmt
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Zeichnet das FoDrive-Dashboard (Tacho, G-Meter, Werte) auf die Android-Auto-Fläche */
class DashboardRenderer(
    private val ctx: CarContext,
    private val onToggle: () -> Unit,
) : SurfaceCallback {

    private val res = Lang.Res(ctx)
    private fun up(id: Int) = res.str(id).uppercase(Fmt.locale)

    private val handler = Handler(Looper.getMainLooper())
    private var surface: Surface? = null
    private var width = 0
    private var height = 0
    private var density = 1f
    private var visible: Rect? = null

    // dauerhaft sichtbarer Start/Stopp-Button
    private val buttonRect = RectF()
    private var pressedUntil = 0L

    // geglättete Anzeigewerte
    private var shownSpeed = 0f
    private var shownScale = 160f
    private var shownGx = 0f
    private var shownGy = 0f

    private val frame = object : Runnable {
        override fun run() {
            draw()
            if (surface != null) handler.postDelayed(this, 33)
        }
    }

    // ---------- SurfaceCallback ----------
    override fun onSurfaceAvailable(container: SurfaceContainer) {
        surface = container.surface
        width = container.width
        height = container.height
        density = max(1f, container.dpi / 160f)
        handler.removeCallbacks(frame)
        handler.post(frame)
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        visible = Rect(visibleArea)
    }

    override fun onStableAreaChanged(stableArea: Rect) {}

    /** Tippen auf die Zeichenfläche (Android Auto ab Car-API-Level 5) */
    override fun onClick(x: Float, y: Float) {
        if (buttonRect.isEmpty) return
        val hit = RectF(buttonRect).apply { inset(-12f * density, -12f * density) }
        if (hit.contains(x, y)) {
            pressedUntil = System.currentTimeMillis() + 220
            onToggle()
        }
    }

    override fun onSurfaceDestroyed(container: SurfaceContainer) {
        stop()
    }

    fun stop() {
        surface = null
        handler.removeCallbacks(frame)
    }

    private fun draw() {
        val s = surface ?: return
        if (!s.isValid) return
        val canvas = try { s.lockCanvas(null) } catch (e: Exception) { return } ?: return
        try {
            render(canvas)
        } finally {
            runCatching { s.unlockCanvasAndPost(canvas) }
        }
    }

    // ---------- Farben & Stifte ----------
    private val red = 0xFFFF1E2D.toInt()
    private val redDeep = 0xFFA8000F.toInt()
    private val ember = 0xFFFF6A3D.toInt()
    private val ink = 0xFF07070A.toInt()
    private val surface2 = 0xFF1A1A21.toInt()
    private val track = 0xFF1C1C24.toInt()
    private val textHi = 0xFFF4F4F7.toInt()
    private val textLo = 0xFF8E8E9A.toInt()
    private val good = 0xFF2BD67B.toInt()
    private val warn = 0xFFFFB020.toInt()
    private val accel = 0xFFFF9F1C.toInt()
    private val lat = 0xFFFF4D8D.toInt()

    private val font = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    private val fontItalic = Typeface.create(font, Typeface.BOLD_ITALIC)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun alpha(color: Int, a: Int) = (color and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    private fun drawText(
        c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int,
        align: Paint.Align = Paint.Align.LEFT, italic: Boolean = false, spacing: Float = 0f,
    ): Float {
        text.textSize = size
        text.color = color
        text.typeface = if (italic) fontItalic else font
        text.textAlign = align
        text.letterSpacing = spacing
        c.drawText(s, x, y, text)
        return text.measureText(s)
    }

    // ---------- Layout ----------
    private fun render(c: Canvas) {
        val live = LiveState.state.value
        val settings = Graph.settings.current
        val mph = settings.useMph
        val d = density

        c.drawColor(ink)
        val area = visible?.takeIf { it.width() > 0 && it.height() > 0 } ?: Rect(0, 0, width, height)
        val pad = 14f * d

        // Alle Werte stammen vom Handy (GPS + Sensoren)
        val speedMs = if (live.recording) live.speedMs else 0.0
        val speedV = Fmt.speedValue(speedMs, mph).toFloat()
        val maxV = Fmt.speedValue(live.maxSpeedMs, mph).toFloat()
        val step = if (mph) 20f else 40f
        val targetScale = max(if (mph) 100f else 160f, ((max(speedV, maxV) / step).toInt() + 1) * step)
        shownSpeed += (speedV - shownSpeed) * 0.18f
        shownScale += (targetScale - shownScale) * 0.1f
        shownGx += (live.gLat.toFloat() - shownGx) * 0.35f
        shownGy += (live.gLong.toFloat() - shownGy) * 0.35f
        val limit = settings.speedLimitKmh.takeIf { it > 0 }?.let { if (mph) it / 1.609344f else it.toFloat() }

        // linke Hälfte: Tacho
        val gaugeSize = min(area.height() - pad * 2, area.width() * 0.5f)
        val gcx = area.left + pad + gaugeSize / 2f
        val gcy = area.exactCenterY()
        drawGauge(c, gcx, gcy, gaugeSize / 2f, shownSpeed, maxV, shownScale, limit, live.speeding, live, mph)

        // rechte Seite
        val rx = area.left + pad * 2.2f + gaugeSize
        val rw = area.right - pad - rx
        val btnH = 58f * d
        if (rw < 140f * d) {
            // schmales Display: Button unten mittig
            val bw = min(280f * d, area.width() * 0.6f)
            buttonRect.set(area.exactCenterX() - bw / 2f, area.bottom - pad - btnH, area.exactCenterX() + bw / 2f, area.bottom - pad)
            drawButton(c, live.recording)
            return
        }
        buttonRect.set(rx, area.bottom - pad - btnH, rx + rw, area.bottom - pad)
        var y = area.top + pad

        // Kopfzeile: Logo + Status
        val logoSize = 26f * d
        val wFo = drawText(c, "FO", rx, y + logoSize, logoSize, textHi, italic = true, spacing = 0.05f)
        drawText(c, "DRIVE", rx + wFo, y + logoSize, logoSize, red, italic = true, spacing = 0.05f)
        drawStatus(c, area.right - pad, y + logoSize * 0.82f, live)
        y += logoSize + pad * 0.9f
        stroke.shader = null
        fill.shader = LinearGradient(rx, 0f, rx + rw, 0f, intArrayOf(red, Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        c.drawRect(rx, y - pad * 0.45f, rx + rw, y - pad * 0.45f + 2f * d, fill)
        fill.shader = null

        val bottomReserve = btnH + pad * 0.8f
        val avail = area.bottom - pad - bottomReserve - y

        // G-Meter + Werte
        val gm = min(rw * 0.42f, avail * 0.52f)
        drawGMeter(c, rx + gm / 2f, y + gm / 2f, gm / 2f, live)
        val gxText = rx + gm + pad
        val gl = 14f * d
        val gv = 26f * d
        var ty = y + gm * 0.12f
        listOf(
            Triple(up(R.string.g_long), live.gLong, if (live.gLong >= 0) accel else red),
            Triple(up(R.string.g_lat), live.gLat, lat),
            Triple("MAX", max(live.maxAccelG, max(live.maxBrakeG, live.maxLatG)), textHi),
        ).forEach { (label, v, col) ->
            drawText(c, label, gxText, ty + gl, gl * 0.8f, textLo, spacing = 0.12f)
            drawText(c, Fmt.g(v), gxText, ty + gl + gv, gv, col)
            ty += gl + gv + 6f * d
        }
        y += gm + pad

        // Kacheln 2x2
        val scoreLabel = up(R.string.label_score)
        val tiles = if (live.recording) listOf(
            up(R.string.label_distance) to Fmt.distance(live.distanceM, mph),
            up(R.string.label_moving_time) to Fmt.duration(live.elapsedMs),
            up(R.string.label_avg) to Fmt.speedWithUnit(live.avgSpeedMs, mph),
            scoreLabel to "${live.score}/100",
        ) else emptyList()
        val tileH = min((area.bottom - pad - bottomReserve - y - pad * 0.6f) / 2f, 64f * d)
        if (tiles.isNotEmpty() && tileH > 34f * d) {
            val tileW = (rw - pad * 0.6f) / 2f
            tiles.forEachIndexed { i, (label, value) ->
                val tx = rx + (i % 2) * (tileW + pad * 0.6f)
                val tyy = y + (i / 2) * (tileH + pad * 0.6f)
                drawTile(c, tx, tyy, tileW, tileH, label, value, if (label == scoreLabel) scoreColor(live.score) else textHi)
            }
        } else if (!live.recording) {
            drawText(c, up(R.string.car_ready), rx, y + 28f * d, 28f * d, textHi, italic = true, spacing = 0.08f)
            res.str(R.string.car_hint).split('\n').forEachIndexed { i, line ->
                drawText(c, line, rx, y + (56f + 20f * i) * d, 16f * d, textLo)
            }
        }

        drawButton(c, live.recording)
    }

    private fun measure(s: String, size: Float, italic: Boolean, spacing: Float): Float {
        text.textSize = size
        text.typeface = if (italic) fontItalic else font
        text.letterSpacing = spacing
        return text.measureText(s)
    }

    private fun drawButton(c: Canvas, recording: Boolean) {
        val d = density
        val r = buttonRect
        val rad = 16f * d
        val now = System.currentTimeMillis()
        stroke.shader = null
        stroke.pathEffect = null
        if (!recording) {
            // pulsierendes Glühen
            val t = (now % 1600) / 1600f
            val glow = sin(t * 2 * Math.PI).toFloat() * 0.5f + 0.5f
            fill.color = alpha(red, (35 + 70 * glow).toInt())
            val g = RectF(r).apply { inset(-7f * d * glow, -7f * d * glow) }
            c.drawRoundRect(g, rad + 7f * d * glow, rad + 7f * d * glow, fill)
            fill.shader = LinearGradient(r.left, 0f, r.right, 0f, intArrayOf(redDeep, red, 0xFFFF3B3B.toInt()), null, Shader.TileMode.CLAMP)
            c.drawRoundRect(r, rad, rad, fill)
            fill.shader = null
            stroke.color = alpha(Color.WHITE, 50)
            stroke.strokeWidth = 1.5f * d
            c.drawRoundRect(r, rad, rad, stroke)
        } else {
            fill.color = surface2
            c.drawRoundRect(r, rad, rad, fill)
            stroke.color = red
            stroke.strokeWidth = 2.5f * d
            c.drawRoundRect(r, rad, rad, stroke)
        }
        if (now < pressedUntil) {
            fill.color = alpha(Color.WHITE, 70)
            c.drawRoundRect(r, rad, rad, fill)
        }

        val label = if (recording) up(R.string.btn_end_trip) else "START"
        val ts = min(24f * d, r.height() * 0.42f)
        val iconS = ts * 0.75f
        val gap = 12f * d
        val tw = measure(label, ts, true, 0.12f)
        val x = r.centerX() - (iconS + gap + tw) / 2f
        val cy = r.centerY()
        val fg = if (recording) red else Color.WHITE
        fill.color = fg
        if (recording) {
            c.drawRoundRect(RectF(x, cy - iconS / 2f, x + iconS, cy + iconS / 2f), 3f * d, 3f * d, fill)
        } else {
            val path = Path().apply {
                moveTo(x, cy - iconS / 2f)
                lineTo(x + iconS * 0.9f, cy)
                lineTo(x, cy + iconS / 2f)
                close()
            }
            c.drawPath(path, fill)
        }
        drawText(c, label, x + iconS + gap, cy + ts * 0.36f, ts, if (recording) textHi else Color.WHITE, italic = true, spacing = 0.12f)
    }

    private fun scoreColor(score: Int) = when {
        score >= 85 -> good
        score >= 65 -> warn
        else -> red
    }

    private fun drawStatus(c: Canvas, right: Float, baseline: Float, live: LiveSnapshot) {
        val d = density
        if (live.recording) {
            val on = System.currentTimeMillis() % 1000 < 600
            val label = "REC  ${Fmt.duration(live.elapsedMs)}"
            val w = drawText(c, label, right, baseline, 16f * d, red, Paint.Align.RIGHT, spacing = 0.1f)
            fill.color = if (on) red else alpha(red, 60)
            c.drawCircle(right - w - 10f * d, baseline - 5.5f * d, 5f * d, fill)
            val gps = if (live.hasFix) "GPS ±${live.accuracy?.toInt() ?: "–"} m" else "GPS…"
            drawText(c, gps, right, baseline + 18f * d, 12f * d, if (live.hasFix) good else warn, Paint.Align.RIGHT, spacing = 0.08f)
        } else {
            drawText(c, "STANDBY", right, baseline, 15f * d, textLo, Paint.Align.RIGHT, spacing = 0.15f)
        }
    }

    private fun drawTile(c: Canvas, x: Float, y: Float, w: Float, h: Float, label: String, value: String, valueColor: Int) {
        val d = density
        val r = RectF(x, y, x + w, y + h)
        fill.color = surface2
        c.drawRoundRect(r, 12f * d, 12f * d, fill)
        stroke.shader = null
        stroke.color = alpha(red, 70)
        stroke.strokeWidth = 1f * d
        c.drawRoundRect(r, 12f * d, 12f * d, stroke)
        val ls = min(12f * d, h * 0.22f)
        val vs = min(26f * d, h * 0.44f)
        drawText(c, label, x + 10f * d, y + ls + 8f * d, ls, textLo, spacing = 0.12f)
        drawText(c, value, x + 10f * d, y + h - 10f * d, vs, valueColor)
    }

    // ---------- Tacho ----------
    private fun point(cx: Float, cy: Float, deg: Float, r: Float): Pair<Float, Float> {
        val a = Math.toRadians(deg.toDouble())
        return (cx + cos(a).toFloat() * r) to (cy + sin(a).toFloat() * r)
    }

    private fun drawGauge(
        c: Canvas, cx: Float, cy: Float, radiusOuter: Float, speed: Float, maxV: Float, scale: Float,
        limit: Float?, speeding: Boolean, live: LiveSnapshot, mph: Boolean,
    ) {
        val start = 150f
        val sweepAll = 240f
        val sw = radiusOuter * 0.075f
        val r = radiusOuter - sw * 1.6f
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)

        // Glühen
        fill.shader = RadialGradient(
            cx, cy, radiusOuter * 1.15f,
            intArrayOf(alpha(red, if (speeding) 95 else 42), Color.TRANSPARENT), null, Shader.TileMode.CLAMP,
        )
        c.drawCircle(cx, cy, radiusOuter * 1.15f, fill)
        fill.shader = null

        // Spur
        stroke.shader = null
        stroke.color = track
        stroke.alpha = 255
        stroke.strokeWidth = sw
        c.drawArc(oval, start, sweepAll, false, stroke)

        // Skala
        val major = listOf(10f, 20f, 25f, 40f, 50f, 100f).firstOrNull { scale / it <= 8.01f } ?: 100f
        val minor = major / 2f
        var v = 0f
        while (v <= scale + 0.01f) {
            val isMajor = abs(v / major - (v / major).roundToInt()) < 1e-3
            val deg = start + sweepAll * v / scale
            val rOut = r - sw * 0.95f
            val rIn = rOut - if (isMajor) sw * 0.8f else sw * 0.4f
            val (x1, y1) = point(cx, cy, deg, rIn)
            val (x2, y2) = point(cx, cy, deg, rOut)
            stroke.color = if (v <= speed) red else alpha(Color.WHITE, if (isMajor) 140 else 56)
            stroke.strokeWidth = if (isMajor) 3.5f * density else 1.8f * density
            c.drawLine(x1, y1, x2, y2, stroke)
            if (isMajor) {
                val (lx, ly) = point(cx, cy, deg, rIn - sw * 1.0f)
                val ts = max(11f * density, radiusOuter * 0.065f)
                drawText(c, v.roundToInt().toString(), lx, ly + ts * 0.35f, ts, textLo, Paint.Align.CENTER)
            }
            v += minor
        }

        // Wertebogen
        val sweep = sweepAll * (speed / scale).coerceIn(0f, 1f)
        if (sweep > 0.3f) {
            val sg = SweepGradient(
                cx, cy, intArrayOf(redDeep, red, ember, ember, redDeep), floatArrayOf(0f, 0.3f, 0.62f, 0.96f, 1f),
            )
            sg.setLocalMatrix(Matrix().apply { setRotate(start, cx, cy) })
            stroke.shader = sg
            for ((wf, a) in listOf(3.4f to 28, 2.1f to 48, 1f to 255)) {
                stroke.strokeWidth = sw * wf
                stroke.alpha = a
                c.drawArc(oval, start, sweep, false, stroke)
            }
            stroke.shader = null
            stroke.alpha = 255
            val (tx, ty) = point(cx, cy, start + sweep, r)
            fill.color = alpha(Color.WHITE, 56)
            c.drawCircle(tx, ty, sw * 1.25f, fill)
            fill.color = Color.WHITE
            c.drawCircle(tx, ty, sw * 0.42f, fill)
        }

        // Max- und Limit-Markierung
        if (maxV > 0.5f) {
            val deg = start + sweepAll * (maxV / scale).coerceIn(0f, 1f)
            val (x1, y1) = point(cx, cy, deg, r + sw * 0.8f)
            val (x2, y2) = point(cx, cy, deg, r + sw * 1.5f)
            stroke.color = ember
            stroke.strokeWidth = 4f * density
            c.drawLine(x1, y1, x2, y2, stroke)
        }
        if (limit != null) {
            val deg = start + sweepAll * (limit / scale).coerceIn(0f, 1f)
            val (x1, y1) = point(cx, cy, deg, r - sw * 0.75f)
            val (x2, y2) = point(cx, cy, deg, r + sw * 0.75f)
            stroke.color = Color.WHITE
            stroke.strokeWidth = 5f * density
            c.drawLine(x1, y1, x2, y2, stroke)
        }

        // Zentrum
        val numSize = radiusOuter * 0.5f
        drawText(
            c, String.format(Fmt.locale, "%.0f", max(0f, speed)), cx, cy + numSize * 0.32f, numSize,
            if (speeding) red else textHi, Paint.Align.CENTER, italic = true,
        )
        drawText(c, Fmt.speedUnit(mph).uppercase(), cx, cy + numSize * 0.32f + radiusOuter * 0.14f, radiusOuter * 0.09f, textLo, Paint.Align.CENTER, spacing = 0.2f)
        if (live.recording) {
            drawText(
                c, "MAX ${Fmt.speed(live.maxSpeedMs, mph)}", cx, cy + numSize * 0.32f + radiusOuter * 0.28f,
                radiusOuter * 0.08f, ember, Paint.Align.CENTER, spacing = 0.08f,
            )
        }
        live.runningLaunchMs?.let {
            drawText(c, "LAUNCH ${Fmt.seconds(it)}", cx, cy - numSize * 0.75f, radiusOuter * 0.09f, red, Paint.Align.CENTER, italic = true)
        }
    }

    // ---------- G-Meter ----------
    private val dash = DashPathEffect(floatArrayOf(6f, 8f), 0f)

    private fun drawGMeter(c: Canvas, cx: Float, cy: Float, r: Float, live: LiveSnapshot) {
        fill.shader = RadialGradient(cx, cy, r, intArrayOf(surface2, 0xFF0A0A0E.toInt()), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, fill)
        fill.shader = null
        stroke.shader = null
        for (i in 1..4) {
            stroke.color = alpha(red, if (i == 4) 140 else 42)
            stroke.strokeWidth = if (i == 4) 2.5f * density else 1.2f * density
            stroke.pathEffect = if (i % 2 == 1) dash else null
            c.drawCircle(cx, cy, r * i / 4f, stroke)
        }
        stroke.pathEffect = null
        stroke.color = alpha(Color.WHITE, 22)
        stroke.strokeWidth = 1f
        c.drawLine(cx - r, cy, cx + r, cy, stroke)
        c.drawLine(cx, cy - r, cx, cy + r, stroke)

        fun clamp(nx: Float, ny: Float): Pair<Float, Float> {
            var dx = nx * r
            var dy = -ny * r
            val m = hypot(dx, dy)
            if (m > r) { dx = dx / m * r; dy = dy / m * r }
            return (cx + dx) to (cy + dy)
        }
        live.gTrail.forEachIndexed { i, (tx, ty) ->
            val a = (i + 1f) / live.gTrail.size
            val (px, py) = clamp(tx, ty)
            fill.color = alpha(ember, (15 + 90 * a).toInt())
            c.drawCircle(px, py, (2.5f + 3.5f * a) * density, fill)
        }
        val (px, py) = clamp(shownGx, shownGy)
        val glowR = 20f * density
        fill.shader = RadialGradient(px, py, glowR, intArrayOf(alpha(red, 150), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        c.drawCircle(px, py, glowR, fill)
        fill.shader = null
        fill.color = red
        c.drawCircle(px, py, 7f * density, fill)
        fill.color = Color.WHITE
        c.drawCircle(px, py, 2.5f * density, fill)
    }
}
