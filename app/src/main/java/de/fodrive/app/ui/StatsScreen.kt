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
import androidx.compose.ui.res.stringResource
import de.fodrive.app.R
import de.fodrive.app.ui.theme.AccelColor
import de.fodrive.app.ui.theme.Accent
import de.fodrive.app.ui.theme.BrakeColor
import de.fodrive.app.ui.theme.LatColor
import de.fodrive.app.ui.theme.scoreColor
import de.fodrive.app.util.Fmt
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun StatsScreen() {
    val tripsFlow = remember { Graph.db.tripDao().observeTrips() }
    val trips by tripsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by Graph.settings.flow.collectAsStateWithLifecycle()
    val mph = settings.useMph

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(stringResource(R.string.tab_stats))

        val dist = trips.sumOf { it.distanceM }
        val dur = trips.sumOf { it.durationMs }
        val moving = trips.sumOf { it.movingTimeMs }
        val avgScore = if (trips.isNotEmpty()) trips.map { it.score }.average().roundToInt() else 0
        val liters = dist / 1000 * settings.consumptionL100 / 100

        SectionCard(stringResource(R.string.section_total)) {
            val lAvgScore = stringResource(R.string.label_avg_score)
            StatGrid(
                listOf(
                    stringResource(R.string.label_trips) to "${trips.size}",
                    stringResource(R.string.label_distance) to Fmt.distance(dist, mph),
                    stringResource(R.string.label_time) to Fmt.durationLong(dur),
                    stringResource(R.string.label_avg_speed) to Fmt.speedWithUnit(if (moving > 0) dist / (moving / 1000.0) else 0.0, mph),
                    lAvgScore to if (trips.isEmpty()) "–" else "$avgScore/100",
                    stringResource(R.string.label_fuel_approx) to Fmt.money(liters * settings.fuelPrice),
                ),
                colors = if (trips.isEmpty()) emptyMap() else mapOf(lAvgScore to scoreColor(avgScore)),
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
        SectionCard(stringResource(R.string.section_last_14_days, if (mph) "mi" else "km")) {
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
        SectionCard(stringResource(R.string.section_records)) {
            val lAccel = stringResource(R.string.label_max_accel)
            val lBrake = stringResource(R.string.label_max_brake)
            val lLat = stringResource(R.string.label_max_lat)
            StatGrid(
                listOf(
                    stringResource(R.string.label_top_speed) to Fmt.speedWithUnit(trips.maxOfOrNull { it.maxSpeedMs } ?: 0.0, mph),
                    stringResource(R.string.label_0_50) to Fmt.seconds(best50),
                    stringResource(R.string.label_0_100) to Fmt.seconds(best100),
                    lAccel to Fmt.g(trips.maxOfOrNull { it.maxAccelG } ?: 0.0),
                    lBrake to Fmt.g(trips.maxOfOrNull { it.maxBrakeG } ?: 0.0),
                    lLat to Fmt.g(trips.maxOfOrNull { it.maxLatG } ?: 0.0),
                    stringResource(R.string.label_longest_trip) to (longest?.let { Fmt.distance(it.distanceM, mph) } ?: "–"),
                    stringResource(R.string.label_elevation_total) to Fmt.meters(trips.sumOf { it.elevationGainM }),
                    stringResource(R.string.label_events) to "${trips.sumOf { it.harshTotal }}",
                ),
                colors = mapOf(lAccel to AccelColor, lBrake to BrakeColor, lLat to LatColor),
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
