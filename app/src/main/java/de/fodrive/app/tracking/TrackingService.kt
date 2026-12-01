package de.fodrive.app.tracking

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import de.fodrive.app.FoDriveApp
import de.fodrive.app.MainActivity
import de.fodrive.app.R
import de.fodrive.app.data.Graph
import de.fodrive.app.data.TrackPoint
import de.fodrive.app.util.Fmt
import de.fodrive.app.util.Lang
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TrackingService : Service(), LocationListener, SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val io = Dispatchers.IO.limitedParallelism(1)

    private lateinit var locationManager: LocationManager
    private lateinit var sensorManager: SensorManager
    private var recorder: TripRecorder? = null
    private var estimator = GForceEstimator()
    private val pending = mutableListOf<TrackPoint>()
    private val trail = ArrayDeque<Pair<Float, Float>>()
    private var lastUi = 0L
    private var lastBeep = 0L
    private var starting = false
    private var ticker: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var tone: ToneGenerator? = null
    private var gnssCallback: GnssStatus.Callback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Lang.wrap(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopTracking()
            else -> if (recorder == null && !starting) startTracking()
        }
        return START_NOT_STICKY
    }

    private fun hasLocationPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun startTracking() {
        if (!hasLocationPermission()) {
            stopSelf(); return
        }
        starting = true
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(getString(R.string.notif_waiting_gps)), type)

        wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FoDrive:tracking").apply { acquire(12 * 60 * 60 * 1000L) }

        val settings = Graph.settings.current
        if (settings.alertSound && settings.speedLimitKmh > 0) {
            tone = runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90) }.getOrNull()
        }

        scope.launch {
            val start = System.currentTimeMillis()
            val id = withContext(io) { Graph.db.tripDao().insertTrip(de.fodrive.app.data.Trip(startTime = start)) }
            recorder = TripRecorder(id, start, settings.speedLimitKmh / 3.6)
            estimator = GForceEstimator()
            trail.clear()
            LiveState.update { LiveSnapshot(recording = true, tripId = id, startTime = start, lastFinishedTripId = it.lastFinishedTripId) }
            registerListeners()
            starting = false
            ticker = scope.launch {
                var n = 0
                while (isActive) {
                    delay(1000)
                    val r = recorder ?: break
                    val now = System.currentTimeMillis()
                    LiveState.update {
                        it.copy(
                            elapsedMs = now - r.startTime,
                            hasFix = now - r.lastFixTime < 5000,
                            runningLaunchMs = r.runningLaunchMs(now),
                        )
                    }
                    if (++n % 5 == 0) updateNotification()
                    if (n % 30 == 0) persist(final = false)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerListeners() {
        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper())
            val cb = object : GnssStatus.Callback() {
                override fun onSatelliteStatusChanged(status: GnssStatus) {
                    var used = 0
                    for (i in 0 until status.satelliteCount) if (status.usedInFix(i)) used++
                    LiveState.update { it.copy(satellitesUsed = used, satellitesTotal = status.satelliteCount) }
                }
            }
            locationManager.registerGnssStatusCallback(cb, Handler(Looper.getMainLooper()))
            gnssCallback = cb
        } catch (e: SecurityException) {
            stopTracking()
            return
        }
        val gravity = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val linear = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        if (gravity != null && linear != null) {
            sensorManager.registerListener(this, gravity, SensorManager.SENSOR_DELAY_GAME)
            sensorManager.registerListener(this, linear, SensorManager.SENSOR_DELAY_GAME)
        } else {
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    private fun unregisterListeners() {
        runCatching { locationManager.removeUpdates(this) }
        gnssCallback?.let { runCatching { locationManager.unregisterGnssStatusCallback(it) } }
        gnssCallback = null
        sensorManager.unregisterListener(this)
    }

    override fun onLocationChanged(location: Location) {
        val r = recorder ?: return
        val now = System.currentTimeMillis()
        val res = r.onFix(
            Fix(
                time = now,
                lat = location.latitude,
                lon = location.longitude,
                alt = if (location.hasAltitude()) location.altitude else null,
                speed = if (location.hasSpeed()) location.speed.toDouble() else null,
                bearing = if (location.hasBearing()) location.bearing else null,
                accuracy = location.accuracy,
            )
        )
        estimator.learn(res.gpsLongG, res.gpsLatG, res.speed, res.yawRateDeg)
        res.point?.let { pending += it }
        if (pending.size >= 10) persist(final = false)

        val limit = Graph.settings.current.speedLimitKmh
        val speeding = limit > 0 && res.speed * 3.6 > limit
        if (speeding && tone != null && now - lastBeep > 8000) {
            lastBeep = now
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
        }

        val calibrated = estimator.calibrated
        LiveState.update {
            it.copy(
                hasFix = true,
                accuracy = location.accuracy,
                speedMs = res.speed,
                maxSpeedMs = r.maxSpeed,
                distanceM = r.distanceM,
                movingTimeMs = r.movingTimeMs,
                altitude = r.currentAlt,
                bearing = r.currentBearing,
                elevationGain = r.elevationGain,
                maxAccelG = r.maxAccelG,
                maxBrakeG = r.maxBrakeG,
                maxLatG = r.maxLatG,
                best50 = r.best50,
                best100 = r.best100,
                runningLaunchMs = r.runningLaunchMs(now),
                harshAccel = r.harshAccel,
                harshBrake = r.harshBrake,
                harshCorner = r.harshCorner,
                speeding = speeding,
                score = r.score(),
                gCalibrated = calibrated,
                gCalibrationProgress = estimator.calibrationProgress,
                // ohne Kalibrierung GPS-basierte Werte anzeigen
                gLong = if (calibrated) it.gLong else res.gpsLongG,
                gLat = if (calibrated) it.gLat else res.gpsLatG,
            )
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {
        LiveState.update { it.copy(hasFix = false) }
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GRAVITY -> { estimator.onGravity(event.values); return }
            Sensor.TYPE_LINEAR_ACCELERATION -> estimator.onLinear(event.values)
            Sensor.TYPE_ACCELEROMETER -> estimator.onRawAccel(event.values)
        }
        val g = estimator.current() ?: return
        val r = recorder ?: return
        r.addSensorG(g.first, g.second)
        val now = System.currentTimeMillis()
        if (now - lastUi >= 100) {
            lastUi = now
            trail.addLast(g.second.toFloat() to g.first.toFloat())
            while (trail.size > 40) trail.removeFirst()
            val t = trail.toList()
            LiveState.update { it.copy(gLong = g.first, gLat = g.second, gTrail = t, gCalibrated = true) }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun persist(final: Boolean) {
        val r = recorder ?: return
        val batch = pending.toList()
        pending.clear()
        val trip = r.buildTrip(System.currentTimeMillis(), finished = final)
        scope.launch(io) {
            val dao = Graph.db.tripDao()
            if (batch.isNotEmpty()) dao.insertPoints(batch)
            dao.updateTrip(trip)
        }
    }

    private fun stopTracking() {
        val r = recorder
        if (r == null) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        ticker?.cancel()
        unregisterListeners()
        val batch = pending.toList()
        pending.clear()
        val trip = r.buildTrip(System.currentTimeMillis(), finished = true)
        recorder = null
        scope.launch {
            val kept = withContext(io) {
                val dao = Graph.db.tripDao()
                if (batch.isNotEmpty()) dao.insertPoints(batch)
                if (dao.pointCount(trip.id) < 2) {
                    dao.deleteTrip(trip.id); false
                } else {
                    dao.updateTrip(trip); true
                }
            }
            LiveState.update { LiveSnapshot(lastFinishedTripId = if (kept) trip.id else it.lastFinishedTripId) }
            ServiceCompat.stopForeground(this@TrackingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        unregisterListeners()
        tone?.release()
        tone = null
        wakeLock?.let { if (it.isHeld) it.release() }
        if (recorder != null) {
            // unerwartet beendet: Zustand zurücksetzen, die Fahrt wird beim nächsten Start repariert
            LiveState.update { LiveSnapshot(lastFinishedTripId = it.lastFinishedTripId) }
        }
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(text: String): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, TrackingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, FoDriveApp.CHANNEL_TRACKING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .addAction(0, getString(R.string.btn_end_trip), stop)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    @SuppressLint("MissingPermission")
    private fun updateNotification() {
        val s = LiveState.state.value
        val mph = Graph.settings.current.useMph
        val text = "${Fmt.distance(s.distanceM, mph)} · ${Fmt.duration(s.elapsedMs)} · ${Fmt.speedWithUnit(s.speedMs, mph)}"
        runCatching { NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification(text)) }
    }

    companion object {
        const val ACTION_START = "de.fodrive.START"
        const val ACTION_STOP = "de.fodrive.STOP"
        private const val NOTIFICATION_ID = 42

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, TrackingService::class.java).setAction(ACTION_START))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, TrackingService::class.java).setAction(ACTION_STOP))
        }
    }
}
