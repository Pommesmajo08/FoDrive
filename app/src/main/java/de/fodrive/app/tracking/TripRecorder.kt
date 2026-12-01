package de.fodrive.app.tracking

import de.fodrive.app.data.TrackPoint
import de.fodrive.app.data.Trip
import de.fodrive.app.util.G
import de.fodrive.app.util.Geo
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class Fix(
    val time: Long,
    val lat: Double,
    val lon: Double,
    val alt: Double?,
    val speed: Double?,
    val bearing: Float?,
    val accuracy: Float,
)

class FixResult(
    val point: TrackPoint?,
    val speed: Double,
    val gpsLongG: Double,
    val gpsLatG: Double,
    val yawRateDeg: Double,
)

/** Reine Berechnungslogik einer Fahrt (ohne Android-Abhängigkeiten) */
class TripRecorder(
    val tripId: Long,
    val startTime: Long,
    private val speedLimitMs: Double,
) {
    var distanceM = 0.0; private set
    var movingTimeMs = 0L; private set
    var maxSpeed = 0.0; private set
    var currentSpeed = 0.0; private set
    var currentAlt: Double? = null; private set
    var currentBearing: Float? = null; private set
    var elevationGain = 0.0; private set
    var minAlt: Double? = null; private set
    var maxAlt: Double? = null; private set
    var maxAccelG = 0.0; private set
    var maxBrakeG = 0.0; private set
    var maxLatG = 0.0; private set
    var best50: Long? = null; private set
    var best100: Long? = null; private set
    var harshAccel = 0; private set
    var harshBrake = 0; private set
    var harshCorner = 0; private set
    var speedingMs = 0L; private set
    var pointCount = 0; private set
    var lastFixTime = 0L; private set
    var lastGpsG: Pair<Double, Double> = 0.0 to 0.0; private set

    private var prev: Fix? = null
    private var prevSpeed = 0.0
    private var refAlt: Double? = null

    // Sensor-Fenster zwischen zwei GPS-Fixes
    private var wN = 0
    private var wSumL = 0.0
    private var wSumT = 0.0
    private var wPeakL = 0.0
    private var wPeakT = 0.0
    private var wPeakMag = -1.0

    // 0-50 / 0-100 Messung
    private var restTime: Long? = null
    private var launchActive = false
    private var launchMax = 0.0
    private var got50 = false

    // Ereignis-Hysterese
    private var accelOn = false
    private var brakeOn = false
    private var cornerOn = false

    fun addSensorG(long: Double, lat: Double) {
        wN++
        wSumL += long
        wSumT += lat
        val mag = long * long + lat * lat
        if (mag > wPeakMag) {
            wPeakMag = mag; wPeakL = long; wPeakT = lat
        }
    }

    /** Laufende Beschleunigungsmessung aus dem Stand (ms) */
    fun runningLaunchMs(now: Long): Long? {
        val r = restTime ?: return null
        return if (launchActive && currentSpeed > REST_SPEED && now - r < 60_000) now - r else null
    }

    fun onFix(f: Fix): FixResult {
        if (f.accuracy > MAX_ACCURACY) {
            return FixResult(null, currentSpeed, 0.0, 0.0, 0.0)
        }
        val p = prev
        val dt = if (p != null) (f.time - p.time) / 1000.0 else 0.0
        val d = if (p != null) Geo.haversine(p.lat, p.lon, f.lat, f.lon) else 0.0
        val speed = f.speed ?: if (dt > 0) d / dt else 0.0

        if (p != null && dt > 0) {
            // Stillstands-Jitter ignorieren
            if (speed > 0.7 || d > max(f.accuracy.toDouble(), 8.0)) distanceM += d
            if (dt < 10) {
                if (speed > 1.0) movingTimeMs += (dt * 1000).toLong()
                if (speedLimitMs > 0 && speed > speedLimitMs) speedingMs += (dt * 1000).toLong()
            }
        }

        // aus GPS abgeleitete Beschleunigungen
        var gpsLong = 0.0
        var gpsLat = 0.0
        var yaw = 0.0
        if (p != null && dt in 0.3..3.0) {
            gpsLong = (speed - prevSpeed) / dt / G
            if (speed > 3 && f.bearing != null && p.bearing != null) {
                yaw = Geo.angleDiff(p.bearing, f.bearing) / dt
                gpsLat = speed * Math.toRadians(yaw) / G
            }
        }
        lastGpsG = gpsLong to gpsLat

        val useSensor = wN >= 3
        val meanL = if (useSensor) wSumL / wN else gpsLong
        val meanT = if (useSensor) wSumT / wN else gpsLat
        val peakL = if (useSensor) wPeakL else gpsLong
        val peakT = if (useSensor) wPeakT else gpsLat
        wN = 0; wSumL = 0.0; wSumT = 0.0; wPeakMag = -1.0; wPeakL = 0.0; wPeakT = 0.0

        val moving = speed > 1.5 || prevSpeed > 1.5
        if (p != null && moving) {
            maxAccelG = max(maxAccelG, peakL)
            maxBrakeG = max(maxBrakeG, -peakL)
            maxLatG = max(maxLatG, abs(peakT))
            detectEvents(meanL, meanT)
        }

        detectLaunch(f, speed)

        if (f.accuracy < 25) maxSpeed = max(maxSpeed, speed)

        f.alt?.let { alt ->
            currentAlt = alt
            minAlt = minAlt?.let { minOf(it, alt) } ?: alt
            maxAlt = maxAlt?.let { maxOf(it, alt) } ?: alt
            val ref = refAlt
            if (ref == null) refAlt = alt
            else if (alt - ref > 4) { elevationGain += alt - ref; refAlt = alt }
            else if (ref - alt > 4) refAlt = alt
        }

        currentBearing = if (speed > 1.5) f.bearing else currentBearing
        prev = f
        prevSpeed = speed
        currentSpeed = speed
        lastFixTime = f.time
        pointCount++

        val point = TrackPoint(
            tripId = tripId, time = f.time, lat = f.lat, lon = f.lon, alt = f.alt,
            speedMs = speed, bearing = f.bearing, accuracy = f.accuracy,
            gLong = peakL, gLat = peakT,
        )
        return FixResult(point, speed, gpsLong, gpsLat, yaw)
    }

    private fun detectEvents(l: Double, t: Double) {
        if (l > HARSH_ACCEL && !accelOn) { harshAccel++; accelOn = true }
        if (l < HARSH_ACCEL * 0.6) accelOn = false
        if (l < -HARSH_BRAKE && !brakeOn) { harshBrake++; brakeOn = true }
        if (l > -HARSH_BRAKE * 0.6) brakeOn = false
        if (abs(t) > HARSH_CORNER && !cornerOn) { harshCorner++; cornerOn = true }
        if (abs(t) < HARSH_CORNER * 0.7) cornerOn = false
    }

    private fun detectLaunch(f: Fix, speed: Double) {
        if (speed < REST_SPEED) {
            restTime = f.time
            launchActive = true
            launchMax = 0.0
            got50 = false
            return
        }
        val start = restTime ?: return
        if (!launchActive) return
        if (f.time - start > 60_000) { launchActive = false; return }
        launchMax = max(launchMax, speed)
        if (speed < launchMax - 3.0) { launchActive = false; return }
        val p = prev ?: return
        fun crossTime(target: Double): Long {
            val frac = if (speed > prevSpeed) (target - prevSpeed) / (speed - prevSpeed) else 1.0
            return p.time + ((f.time - p.time) * frac.coerceIn(0.0, 1.0)).toLong()
        }
        if (!got50 && prevSpeed < V50 && speed >= V50) {
            got50 = true
            val ms = crossTime(V50) - start
            if (ms in 1500..30_000) best50 = best50?.let { minOf(it, ms) } ?: ms
        }
        if (prevSpeed < V100 && speed >= V100) {
            launchActive = false
            val ms = crossTime(V100) - start
            if (ms in 2500..60_000) best100 = best100?.let { minOf(it, ms) } ?: ms
        }
    }

    fun score(): Int {
        val km = max(distanceM / 1000.0, 5.0)
        val events = harshBrake * 4.0 + harshAccel * 3.0 + harshCorner * 3.0
        val speedingFrac = if (movingTimeMs > 0) speedingMs.toDouble() / movingTimeMs else 0.0
        val penalty = events * 10.0 / km + speedingFrac * 40.0
        return (100 - penalty).roundToInt().coerceIn(0, 100)
    }

    fun buildTrip(endTime: Long, finished: Boolean) = Trip(
        id = tripId,
        startTime = startTime,
        endTime = endTime,
        distanceM = distanceM,
        durationMs = endTime - startTime,
        movingTimeMs = movingTimeMs,
        maxSpeedMs = maxSpeed,
        maxAccelG = maxAccelG,
        maxBrakeG = maxBrakeG,
        maxLatG = maxLatG,
        best0to50Ms = best50,
        best0to100Ms = best100,
        harshAccel = harshAccel,
        harshBrake = harshBrake,
        harshCorner = harshCorner,
        elevationGainM = elevationGain,
        minAltM = minAlt,
        maxAltM = maxAlt,
        speedingMs = speedingMs,
        score = score(),
        pointCount = pointCount,
        finished = finished,
    )

    companion object {
        const val MAX_ACCURACY = 40f
        const val REST_SPEED = 0.8
        const val V50 = 50 / 3.6
        const val V100 = 100 / 3.6
        const val HARSH_ACCEL = 0.30
        const val HARSH_BRAKE = 0.35
        const val HARSH_CORNER = 0.40
    }
}
