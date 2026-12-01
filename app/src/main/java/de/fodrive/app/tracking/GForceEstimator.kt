package de.fodrive.app.tracking

import de.fodrive.app.util.G
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Bestimmt Längs- und Querbeschleunigung des Fahrzeugs unabhängig davon,
 * wie das Handy im Auto liegt/hängt.
 *
 * 1. Mit dem Schwerkraftvektor wird die lineare Beschleunigung in die horizontale Ebene projiziert.
 * 2. Die Fahrtrichtung innerhalb dieser Ebene wird automatisch gelernt, indem beim geradeaus
 *    Beschleunigen/Bremsen (aus GPS erkannt) die Richtung des Sensor-Vektors gemittelt wird.
 * 3. Das Vorzeichen der Querbeschleunigung wird über Korrelation mit der GPS-Kurvenbeschleunigung bestimmt.
 */
class GForceEstimator {
    private val grav = DoubleArray(3)
    private var hasGrav = false
    private val lin = DoubleArray(3)

    // aktueller horizontaler Vektor (m/s²) in Handy-Basis e1/e2
    private var hx = 0.0
    private var hy = 0.0

    // Mittelwert seit letztem GPS-Fix
    private var sumX = 0.0
    private var sumY = 0.0
    private var sumN = 0

    // gelernte Vorwärtsrichtung
    private var fwdX = 0.0
    private var fwdY = 0.0
    var samples = 0
        private set
    private var latSign = 1.0
    private var signScore = 0.0

    val calibrated: Boolean get() = samples >= CALIBRATION_SAMPLES
    val calibrationProgress: Float get() = (samples.toFloat() / CALIBRATION_SAMPLES).coerceAtMost(1f)

    fun onGravity(v: FloatArray) {
        for (i in 0..2) grav[i] = v[i].toDouble()
        hasGrav = true
    }

    fun onLinear(v: FloatArray) {
        for (i in 0..2) lin[i] = lin[i] + ALPHA * (v[i] - lin[i])
        recompute()
    }

    /** Fallback für Geräte ohne virtuellen Schwerkraft-/Linear-Sensor */
    fun onRawAccel(v: FloatArray) {
        if (!hasGrav) {
            for (i in 0..2) grav[i] = v[i].toDouble()
            hasGrav = true
        }
        for (i in 0..2) {
            grav[i] = 0.97 * grav[i] + 0.03 * v[i]
            val l = v[i] - grav[i]
            lin[i] = lin[i] + ALPHA * (l - lin[i])
        }
        recompute()
    }

    private fun recompute() {
        if (!hasGrav) return
        val gl = sqrt(grav[0] * grav[0] + grav[1] * grav[1] + grav[2] * grav[2])
        if (gl < 1e-3) return
        val gn = doubleArrayOf(grav[0] / gl, grav[1] / gl, grav[2] / gl)
        // Referenzachse: Y (Handy-Längsachse), außer das Handy steht aufrecht -> Z
        val ref = if (abs(gn[1]) < 0.8) doubleArrayOf(0.0, 1.0, 0.0) else doubleArrayOf(0.0, 0.0, 1.0)
        val d = ref[0] * gn[0] + ref[1] * gn[1] + ref[2] * gn[2]
        val e1 = doubleArrayOf(ref[0] - d * gn[0], ref[1] - d * gn[1], ref[2] - d * gn[2])
        val e1l = sqrt(e1[0] * e1[0] + e1[1] * e1[1] + e1[2] * e1[2])
        for (i in 0..2) e1[i] /= e1l
        // e2 = gn x e1
        val e2 = doubleArrayOf(
            gn[1] * e1[2] - gn[2] * e1[1],
            gn[2] * e1[0] - gn[0] * e1[2],
            gn[0] * e1[1] - gn[1] * e1[0],
        )
        hx = lin[0] * e1[0] + lin[1] * e1[1] + lin[2] * e1[2]
        hy = lin[0] * e2[0] + lin[1] * e2[1] + lin[2] * e2[2]
        sumX += hx; sumY += hy; sumN++
    }

    /** Wird bei jedem GPS-Fix aufgerufen, um die Fahrtrichtung zu lernen */
    fun learn(gpsLongG: Double, gpsLatG: Double, speedMs: Double, yawRateDeg: Double) {
        val n = sumN
        val mx = if (n > 0) sumX / n else hx
        val my = if (n > 0) sumY / n else hy
        sumX = 0.0; sumY = 0.0; sumN = 0
        if (speedMs < 3.0) return
        val mag = hypot(mx, my)
        if (abs(gpsLongG) > 0.07 && abs(yawRateDeg) < 4.0 && mag > 0.5) {
            val s = sign(gpsLongG)
            val sx = mx / mag * s
            val sy = my / mag * s
            if (samples == 0) {
                fwdX = sx; fwdY = sy
            } else {
                val w = if (samples < CALIBRATION_SAMPLES) 0.25 else 0.08
                val nx = fwdX * (1 - w) + sx * w
                val ny = fwdY * (1 - w) + sy * w
                val nl = hypot(nx, ny)
                if (nl > 1e-6) { fwdX = nx / nl; fwdY = ny / nl }
            }
            samples++
        }
        if (calibrated && abs(gpsLatG) > 0.1) {
            val lat = (mx * fwdY - my * fwdX) / G
            if (abs(lat) > 0.06) {
                signScore = 0.85 * signScore + 0.15 * sign(lat * gpsLatG)
                latSign = if (signScore >= 0) 1.0 else -1.0
            }
        }
    }

    /** (längs, quer) in g oder null, solange nicht kalibriert */
    fun current(): Pair<Double, Double>? {
        if (!calibrated) return null
        val long = (hx * fwdX + hy * fwdY) / G
        val lat = (hx * fwdY - hy * fwdX) / G * latSign
        return long to lat
    }

    companion object {
        private const val ALPHA = 0.12
        const val CALIBRATION_SAMPLES = 6
    }
}
