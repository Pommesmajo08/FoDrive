package de.fodrive.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fodrive.app.data.Graph
import de.fodrive.app.data.TrackPoint
import de.fodrive.app.data.Trip
import de.fodrive.app.ui.theme.AccelColor
import de.fodrive.app.ui.theme.Accent
import de.fodrive.app.ui.theme.Ember
import de.fodrive.app.ui.theme.TitleStyle
import de.fodrive.app.ui.theme.BrakeColor
import de.fodrive.app.ui.theme.LatColor
import de.fodrive.app.ui.theme.scoreColor
import de.fodrive.app.util.Exporter
import de.fodrive.app.util.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailScreen(tripId: Long, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dao = Graph.db.tripDao()
    val scope = rememberCoroutineScope()
    val tripFlow = remember(tripId) { dao.observeTrip(tripId) }
    val trip by tripFlow.collectAsStateWithLifecycle(initialValue = null)
    val points by produceState<List<TrackPoint>?>(null, tripId) {
        value = withContext(Dispatchers.IO) { dao.points(tripId) }
    }
    val settings by Graph.settings.flow.collectAsStateWithLifecycle()
    val mph = settings.useMph

    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var showExport by remember { mutableStateOf(false) }
    var deleted by remember { mutableStateOf(false) }

    LaunchedEffect(deleted) { if (deleted) onBack() }

    fun export(format: Exporter.Format) {
        val t = trip ?: return
        val p = points ?: return
        scope.launch {
            val file = withContext(Dispatchers.IO) { Exporter.writeFile(ctx, t, p, format) }
            runCatching { Exporter.share(ctx, file, format) }
                .onFailure { Toast.makeText(ctx, "Export fehlgeschlagen", Toast.LENGTH_SHORT).show() }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = { Text((trip?.name ?: "Fahrtdetails").uppercase(), maxLines = 1, style = TitleStyle, fontSize = 22.sp) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") }
            },
            actions = {
                IconButton(onClick = { showRename = true }) { Icon(Icons.Filled.Edit, "Umbenennen") }
                Box {
                    IconButton(onClick = { showExport = true }) { Icon(Icons.Filled.Share, "Exportieren") }
                    DropdownMenu(expanded = showExport, onDismissRequest = { showExport = false }) {
                        DropdownMenuItem(text = { Text("Als GPX exportieren") }, onClick = { showExport = false; export(Exporter.Format.GPX) })
                        DropdownMenuItem(text = { Text("Als CSV exportieren") }, onClick = { showExport = false; export(Exporter.Format.CSV) })
                    }
                }
                IconButton(onClick = { showDelete = true }) { Icon(Icons.Filled.Delete, "Löschen") }
            },
        )

        val t = trip
        val p = points
        if (t == null || p == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            TripContent(t, p, mph, settings.consumptionL100, settings.fuelPrice)
        }
    }

    if (showRename) {
        var name by remember { mutableStateOf(trip?.name ?: "") }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Fahrt benennen") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, placeholder = { Text("z. B. Arbeitsweg") }) },
            confirmButton = {
                TextButton(onClick = {
                    showRename = false
                    scope.launch(Dispatchers.IO) { dao.rename(tripId, name.trim().ifEmpty { null }) }
                }) { Text("Speichern") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Abbrechen") } },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Fahrt löschen?") },
            text = { Text("Die Fahrt und alle Messpunkte werden dauerhaft gelöscht.") },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    scope.launch {
                        withContext(Dispatchers.IO) { dao.deleteTrip(tripId) }
                        deleted = true
                    }
                }) { Text("Löschen", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Abbrechen") } },
        )
    }
}

@Composable
private fun TripContent(t: Trip, p: List<TrackPoint>, mph: Boolean, consumption: Double, price: Double) {
    val de = Locale.GERMANY
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Fmt.dateTime(t.startTime).uppercase(), style = MaterialTheme.typography.titleLarge, letterSpacing = 0.5.sp)
                Text(
                    "${Fmt.time(t.startTime)} – ${Fmt.time(t.endTime)} Uhr",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ScoreBadge(t.score, 52)
                Text("Fahrstil", style = MaterialTheme.typography.labelSmall, color = scoreColor(t.score))
            }
        }

        if (p.size >= 2) {
            SectionCard {
                TripMap(p, Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(14.dp)))
                SpeedLegend(t.maxSpeedMs, mph)
            }
        }

        SectionCard("Übersicht") {
            StatGrid(
                listOf(
                    "Distanz" to Fmt.distance(t.distanceM, mph),
                    "Dauer" to Fmt.duration(t.durationMs),
                    "Fahrzeit" to Fmt.duration(t.movingTimeMs),
                    "Ø gesamt" to Fmt.speedWithUnit(t.avgSpeedMs, mph),
                    "Ø in Bewegung" to Fmt.speedWithUnit(t.movingAvgSpeedMs, mph),
                    "Max" to Fmt.speedWithUnit(t.maxSpeedMs, mph),
                    "Standzeit" to Fmt.duration((t.durationMs - t.movingTimeMs).coerceAtLeast(0)),
                    "Anstieg" to Fmt.meters(t.elevationGainM),
                    "Höhe" to if (t.minAltM != null && t.maxAltM != null) "${t.minAltM.toInt()}–${t.maxAltM.toInt()} m" else "–",
                )
            )
        }

        val liters = t.distanceM / 1000.0 * consumption / 100.0
        SectionCard("Kosten (geschätzt)") {
            StatGrid(
                listOf(
                    "Verbrauch" to String.format(de, "%.1f l", liters),
                    "Spritkosten" to Fmt.money(liters * price),
                    "pro km" to Fmt.money(if (t.distanceM > 0) liters * price / (t.distanceM / 1000) else 0.0),
                )
            )
        }

        if (p.size >= 2) {
            val xs = remember(p) { p.map { (it.time - t.startTime) / 60000f } }
            SectionCard("Geschwindigkeit (${Fmt.speedUnit(mph)})") {
                val ys = remember(p, mph) { p.map { Fmt.speedValue(it.speedMs, mph).toFloat() } }
                LineChart(xs, ys, Accent, Modifier.fillMaxWidth().height(180.dp), zeroBased = true, xFormat = { String.format(de, "%.0f min", it) })
            }
            val alts = remember(p) { p.filter { it.alt != null } }
            if (alts.size >= 2) {
                SectionCard("Höhenprofil (m)") {
                    LineChart(
                        alts.map { (it.time - t.startTime) / 60000f }, alts.map { it.alt!!.toFloat() },
                        Ember, Modifier.fillMaxWidth().height(150.dp),
                        xFormat = { String.format(de, "%.0f min", it) },
                    )
                }
            }
            SectionCard("G-Kräfte") {
                GGDiagram(p.map { it.gLong }, p.map { it.gLat }, Modifier.fillMaxWidth().aspectRatio(1f))
                StatGrid(
                    listOf(
                        "Max Beschl." to Fmt.g(t.maxAccelG),
                        "Max Bremsen" to Fmt.g(t.maxBrakeG),
                        "Max Quer" to Fmt.g(t.maxLatG),
                    ),
                    colors = mapOf("Max Beschl." to AccelColor, "Max Bremsen" to BrakeColor, "Max Quer" to LatColor),
                )
                LineChart(
                    xs, remember(p) { p.map { it.gLong.toFloat() } }, AccelColor, Modifier.fillMaxWidth().height(120.dp),
                    yFormat = { String.format(de, "%.2f", it) }, xFormat = { String.format(de, "%.0f min", it) },
                )
                Text("Längsbeschleunigung über die Zeit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SectionCard("Performance & Fahrstil") {
            StatGrid(
                listOf(
                    "0–50 km/h" to Fmt.seconds(t.best0to50Ms),
                    "0–100 km/h" to Fmt.seconds(t.best0to100Ms),
                    "Zu schnell" to Fmt.duration(t.speedingMs),
                    "Starkes Beschl." to "${t.harshAccel}",
                    "Starkes Bremsen" to "${t.harshBrake}",
                    "Scharfe Kurven" to "${t.harshCorner}",
                )
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SpeedLegend(maxSpeedMs: Double, mph: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("0", style = MaterialTheme.typography.labelSmall)
        Box(
            Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .height(8.dp)
                .background(
                    Brush.horizontalGradient((0..8).map { Color(speedColor(it / 8f)) }),
                    RoundedCornerShape(4.dp),
                )
        )
        Text(Fmt.speedWithUnit(maxSpeedMs, mph), style = MaterialTheme.typography.labelSmall)
    }
}
