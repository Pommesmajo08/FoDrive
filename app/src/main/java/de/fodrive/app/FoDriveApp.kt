package de.fodrive.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import de.fodrive.app.data.Graph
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

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_TRACKING, "Fahrtaufzeichnung", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Zeigt an, dass eine Fahrt aufgezeichnet wird"
            }
        )

        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = File(filesDir, "osmdroid")
            osmdroidTileCache = File(cacheDir, "osmdroid-tiles")
        }

        recoverInterruptedTrips()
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
                        name = t.name ?: "Fahrt (unterbrochen)",
                    )
                )
            }
        }
    }

    companion object {
        const val CHANNEL_TRACKING = "tracking"
    }
}
