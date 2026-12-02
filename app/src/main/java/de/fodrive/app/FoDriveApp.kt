package de.fodrive.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import de.fodrive.app.data.Graph
import android.os.SystemClock
import de.fodrive.app.tracking.LiveState
import de.fodrive.app.util.Lang
import de.fodrive.app.widget.FoDriveWidget
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import java.io.File

class FoDriveApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        Graph.init(this)

        // Kanalname folgt der App-Sprache (createNotificationChannel aktualisiert Name/Beschreibung)
        appScope.launch {
            Graph.settings.flow.map { it.language }.distinctUntilChanged().collect { createChannel() }
        }

        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = File(filesDir, "osmdroid")
            osmdroidTileCache = File(cacheDir, "osmdroid-tiles")
        }

        recoverInterruptedTrips()
        keepWidgetUpdated()
    }

    /** Widget bei Start/Stopp sofort, während einer Fahrt alle 5 s und bei neuen/gelöschten Fahrten aktualisieren */
    private fun keepWidgetUpdated() {
        appScope.launch {
            var lastRecording: Boolean? = null
            var lastUpdate = 0L
            LiveState.state.collect { s ->
                val now = SystemClock.elapsedRealtime()
                if (s.recording != lastRecording || (s.recording && now - lastUpdate > 5_000)) {
                    lastRecording = s.recording
                    lastUpdate = now
                    FoDriveWidget.requestUpdate(this@FoDriveApp)
                }
            }
        }
        appScope.launch {
            Graph.db.tripDao().observeFinishedCount().distinctUntilChanged().collect {
                FoDriveWidget.requestUpdate(this@FoDriveApp)
            }
        }
        appScope.launch {
            Graph.settings.flow.map { it.language to it.useMph }.distinctUntilChanged().collect {
                FoDriveWidget.requestUpdate(this@FoDriveApp)
            }
        }
    }

    private fun createChannel() {
        val res = Lang.wrap(this)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_TRACKING, res.getString(R.string.channel_tracking), NotificationManager.IMPORTANCE_LOW).apply {
                description = res.getString(R.string.channel_tracking_desc)
            }
        )
    }

    /** Fahrten, deren Aufzeichnung durch einen Absturz/Kill unterbrochen wurde, abschließen */
    private fun recoverInterruptedTrips() = appScope.launch {
        val dao = Graph.db.tripDao()
        for (t in dao.unfinished()) {
            val count = dao.pointCount(t.id)
            if (count < 2) {
                dao.deleteTrip(t.id)
            } else {
                val end = dao.lastPointTime(t.id) ?: t.startTime
                dao.updateTrip(
                    t.copy(
                        finished = true,
                        endTime = end,
                        durationMs = end - t.startTime,
                        pointCount = count,
                        name = t.name ?: Lang.wrap(this@FoDriveApp).getString(R.string.trip_interrupted),
                    )
                )
            }
        }
    }

    companion object {
        const val CHANNEL_TRACKING = "tracking"
    }
}
