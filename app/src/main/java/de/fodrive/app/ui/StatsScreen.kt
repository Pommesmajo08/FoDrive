package de.fodrive.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fodrive.app.data.Graph
import de.fodrive.app.ui.theme.AccelColor
import de.fodrive.app.ui.theme.Accent
import de.fodrive.app.ui.theme.BrakeColor
import de.fodrive.app.ui.theme.LatColor
import de.fodrive.app.ui.theme.scoreColor
import de.fodrive.app.util.Fmt
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StatsScreen() {
    val tripsFlow = remember { Graph.db.tripDao().observeTrips() }
    val trips by tripsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by Graph.settings.flow.collectAsStateWithLifecycle()
    val mph = settings.useMph
    val de = Locale.GERMANY

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Statistik")

        val dist = trips.sumOf { it.distanceM }
        val dur = trips.sumOf { it.durationMs }
        val moving = trips.sumOf { it.movingTimeMs }
        val avgScore = if (trips.isNotEmpty()) trips.map { it.score }.average().roundToInt() else 0
        val liters = dist / 1000 * settings.consumptionL100 / 100

        SectionCard("Gesamt") {
            StatGrid(
                listOf(
                    "Fahrten" to "${trips.size}",
                    "Distanz" to Fmt.distance(dist, mph),
                    "Zeit" to Fmt.durationLong(dur),
                    "Ø Geschw." to Fmt.speedWithUnit(if (moving > 0) dist / (moving / 1000.0) else 0.0, mph),
                    "Ø Fahrstil" to if (trips.isEmpty()) "–" else "$avgScore/100",
                    "Sprit ~" to Fmt.money(liters * settings.fuelPrice),
                ),
                colors = if (trips.isEmpty()) emptyMap() else mapOf("Ø Fahrstil" to scoreColor(avgScore)),
            )
        }

        // km pro Tag, letzte 14 Tage
        val days = remember(trips) {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.DAY_OF_YEAR, -13)
            (0 until 14).map {
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 1)
                val end = cal.timeInMillis
                start to trips.filter { t -> t.startTime in start until end }.sumOf { t -> t.distanceM }
            }
        }
        SectionCard("Distanz der letzten 14 Tage (${if (mph) "mi" else "km"})") {
            BarChart(
                values = days.map { (it.second / if (mph) 1609.344 else 1000.0).toFloat() },
                labels = days.map { Fmt.dayShort(it.first) },
                color = Accent,
                modifier = Modifier.fillMaxWidth().height(170.dp),
            )
        }

        val best100 = trips.mapNotNull { it.best0to100Ms }.minOrNull()
        val best50 = trips.mapNotNull { it.best0to50Ms }.minOrNull()
        val longest = trips.maxByOrNull { it.distanceM }
        SectionCard("Rekorde") {
            StatGrid(
                listOf(
                    "Top-Speed" to Fmt.speedWithUnit(trips.maxOfOrNull { it.maxSpeedMs } ?: 0.0, mph),
                    "0–50 km/h" to Fmt.seconds(best50),
                    "0–100 km/h" to Fmt.seconds(best100),
                    "Max Beschl." to Fmt.g(trips.maxOfOrNull { it.maxAccelG } ?: 0.0),
                    "Max Bremsen" to Fmt.g(trips.maxOfOrNull { it.maxBrakeG } ?: 0.0),
                    "Max Quer" to Fmt.g(trips.maxOfOrNull { it.maxLatG } ?: 0.0),
                    "Längste Fahrt" to (longest?.let { Fmt.distance(it.distanceM, mph) } ?: "–"),
                    "Höhenmeter" to String.format(de, "%.0f m", trips.sumOf { it.elevationGainM }),
                    "Ereignisse" to "${trips.sumOf { it.harshTotal }}",
                ),
                colors = mapOf("Max Beschl." to AccelColor, "Max Bremsen" to BrakeColor, "Max Quer" to LatColor),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
