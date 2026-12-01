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
import androidx.compose.ui.res.stringResource
import de.fodrive.app.R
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
                .onFailure { Toast.makeText(ctx, ctx.getString(R.string.export_failed), Toast.LENGTH_SHORT).show() }
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = { Text((trip?.name ?: stringResource(R.string.trip_details)).uppercase(), maxLines = 1, style = TitleStyle, fontSize = 22.sp) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back)) }
            },
            actions = {
                IconButton(onClick = { showRename = true }) { Icon(Icons.Filled.Edit, stringResource(R.string.cd_rename)) }
                Box {
                    IconButton(onClick = { showExport = true }) { Icon(Icons.Filled.Share, stringResource(R.string.cd_export)) }
                    DropdownMenu(expanded = showExport, onDismissRequest = { showExport = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.export_gpx)) }, onClick = { showExport = false; export(Exporter.Format.GPX) })
                        DropdownMenuItem(text = { Text(stringResource(R.string.export_csv)) }, onClick = { showExport = false; export(Exporter.Format.CSV) })
                    }
                }
                IconButton(onClick = { showDelete = true }) { Icon(Icons.Filled.Delete, stringResource(R.string.btn_delete)) }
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
            title = { Text(stringResource(R.string.rename_title)) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, placeholder = { Text(stringResource(R.string.rename_hint)) }) },
            confirmButton = {
                TextButton(onClick = {
                    showRename = false
                    scope.launch(Dispatchers.IO) { dao.rename(tripId, name.trim().ifEmpty { null }) }
                }) { Text(stringResource(R.string.btn_save)) }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text(stringResource(R.string.btn_cancel)) } },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    scope.launch {
                        withContext(Dispatchers.IO) { dao.deleteTrip(tripId) }
                        deleted = true
                    }
                }) { Text(stringResource(R.string.btn_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.btn_cancel)) } },
        )
    }
}

@Composable
private fun TripContent(t: Trip, p: List<TrackPoint>, mph: Boolean, consumption: Double, price: Double) {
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
                    stringResource(R.string.time_range, Fmt.time(t.startTime), Fmt.time(t.endTime)),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ScoreBadge(t.score, 52)
                Text(stringResource(R.string.label_score), style = MaterialTheme.typography.labelSmall, color = scoreColor(t.score))
            }
        }

        if (p.size >= 2) {
            SectionCard {
                TripMap(p, Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(14.dp)))
                SpeedLegend(t.maxSpeedMs, mph)
            }
        }

        SectionCard(stringResource(R.string.section_overview)) {
            StatGrid(
                listOf(
                    stringResource(R.string.label_distance) to Fmt.distance(t.distanceM, mph),
                    stringResource(R.string.label_duration) to Fmt.duration(t.durationMs),
                    stringResource(R.string.label_moving_time) to Fmt.duration(t.movingTimeMs),
                    stringResource(R.string.label_avg_total) to Fmt.speedWithUnit(t.avgSpeedMs, mph),
                    stringResource(R.string.label_avg_while_moving) to Fmt.speedWithUnit(t.movingAvgSpeedMs, mph),
                    stringResource(R.string.label_max) to Fmt.speedWithUnit(t.maxSpeedMs, mph),
                    stringResource(R.string.label_stopped_time) to Fmt.duration((t.durationMs - t.movingTimeMs).coerceAtLeast(0)),
                    stringResource(R.string.label_climb) to Fmt.meters(t.elevationGainM),
                    stringResource(R.string.label_altitude) to if (t.minAltM != null && t.maxAltM != null) "${t.minAltM.toInt()}–${t.maxAltM.toInt()} m" else "–",
                )
            )
        }

        val liters = t.distanceM / 1000.0 * consumption / 100.0
        SectionCard(stringResource(R.string.section_costs)) {
            StatGrid(
                listOf(
                    stringResource(R.string.label_fuel_used) to Fmt.liters(liters),
                    stringResource(R.string.label_fuel_cost) to Fmt.money(liters * price),
                    stringResource(R.string.label_per_km) to Fmt.money(if (t.distanceM > 0) liters * price / (t.distanceM / 1000) else 0.0),
                )
            )
        }

        if (p.size >= 2) {
            val xs = remember(p) { p.map { (it.time - t.startTime) / 60000f } }
            SectionCard(stringResource(R.string.section_speed, Fmt.speedUnit(mph))) {
                val ys = remember(p, mph) { p.map { Fmt.speedValue(it.speedMs, mph).toFloat() } }
                LineChart(xs, ys, Accent, Modifier.fillMaxWidth().height(180.dp), zeroBased = true, xFormat = { Fmt.minutes(it) })
            }
            val alts = remember(p) { p.filter { it.alt != null } }
            if (alts.size >= 2) {
                SectionCard(stringResource(R.string.section_elevation)) {
                    LineChart(
                        alts.map { (it.time - t.startTime) / 60000f }, alts.map { it.alt!!.toFloat() },
                        Ember, Modifier.fillMaxWidth().height(150.dp),
                        xFormat = { Fmt.minutes(it) },
                    )
                }
            }
            SectionCard(stringResource(R.string.section_gforces)) {
                GGDiagram(p.map { it.gLong }, p.map { it.gLat }, Modifier.fillMaxWidth().aspectRatio(1f))
                val lAccel = stringResource(R.string.label_max_accel)
                val lBrake = stringResource(R.string.label_max_brake)
                val lLat = stringResource(R.string.label_max_lat)
                StatGrid(
                    listOf(
                        lAccel to Fmt.g(t.maxAccelG),
                        lBrake to Fmt.g(t.maxBrakeG),
                        lLat to Fmt.g(t.maxLatG),
                    ),
                    colors = mapOf(lAccel to AccelColor, lBrake to BrakeColor, lLat to LatColor),
                )
                LineChart(
                    xs, remember(p) { p.map { it.gLong.toFloat() } }, AccelColor, Modifier.fillMaxWidth().height(120.dp),
                    yFormat = { Fmt.num(it.toDouble(), 2) }, xFormat = { Fmt.minutes(it) },
                )
                Text(stringResource(R.string.chart_long_accel), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SectionCard(stringResource(R.string.section_perf_style)) {
            StatGrid(
                listOf(
                    stringResource(R.string.label_0_50) to Fmt.seconds(t.best0to50Ms),
                    stringResource(R.string.label_0_100) to Fmt.seconds(t.best0to100Ms),
                    stringResource(R.string.label_speeding) to Fmt.duration(t.speedingMs),
                    stringResource(R.string.label_harsh_accel) to "${t.harshAccel}",
                    stringResource(R.string.label_harsh_brake) to "${t.harshBrake}",
                    stringResource(R.string.label_harsh_corner) to "${t.harshCorner}",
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
