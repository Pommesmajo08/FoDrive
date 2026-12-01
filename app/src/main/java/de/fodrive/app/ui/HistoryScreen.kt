package de.fodrive.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import de.fodrive.app.ui.theme.RacingFont
import de.fodrive.app.ui.theme.Red
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fodrive.app.data.Graph
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import de.fodrive.app.R
import de.fodrive.app.data.Trip
import de.fodrive.app.util.Fmt

@Composable
fun HistoryScreen(onOpenTrip: (Long) -> Unit) {
    val tripsFlow = remember { Graph.db.tripDao().observeTrips() }
    val trips by tripsFlow.collectAsStateWithLifecycle(initialValue = null)
    val settings by Graph.settings.flow.collectAsStateWithLifecycle()
    val list = trips

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) { ScreenTitle(stringResource(R.string.tab_history)) }
        if (list != null && list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.History, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.padding(6.dp))
                    Text(
                        stringResource(R.string.history_empty),
                        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Column
        }
        val grouped = list.orEmpty().groupBy { Fmt.month(it.startTime) }
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            grouped.forEach { (month, monthTrips) ->
                item(key = "h_$month") {
                    val km = monthTrips.sumOf { it.distanceM }
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Text(month.uppercase(), style = MaterialTheme.typography.titleSmall, letterSpacing = 1.5.sp, color = Red, modifier = Modifier.weight(1f))
                        Text(
                            "${pluralStringResource(R.plurals.trips_count, monthTrips.size, monthTrips.size)} · ${Fmt.distance(km, settings.useMph)}",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(monthTrips, key = { it.id }) { trip ->
                    TripCard(trip, settings.useMph) { onOpenTrip(trip.id) }
                }
            }
        }
    }
}

@Composable
private fun TripCard(trip: Trip, mph: Boolean, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().racingCard().clickable(onClick = onClick)) {
        Box(
            Modifier.align(Alignment.CenterStart).width(4.dp).height(56.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Red, Color.Transparent)))
        )
        Row(Modifier.padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    (trip.name ?: Fmt.dateTime(trip.startTime)).uppercase(),
                    style = MaterialTheme.typography.titleMedium, letterSpacing = 0.5.sp, maxLines = 1,
                )
                if (trip.name != null) {
                    Text(Fmt.dateTime(trip.startTime), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.padding(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Mini(Fmt.distance(trip.distanceM, mph), stringResource(R.string.label_distance))
                    Mini(Fmt.duration(trip.durationMs), stringResource(R.string.label_duration))
                    Mini(Fmt.speedWithUnit(trip.avgSpeedMs, mph), stringResource(R.string.label_avg))
                    Mini(Fmt.speedWithUnit(trip.maxSpeedMs, mph), stringResource(R.string.label_max))
                }
            }
            Spacer(Modifier.width(10.dp))
            ScoreBadge(trip.score)
        }
    }
}

@Composable
private fun Mini(value: String, label: String) {
    Column {
        Text(value, fontFamily = RacingFont, fontSize = 16.sp, maxLines = 1)
        Text(label.uppercase(), fontSize = 9.sp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
