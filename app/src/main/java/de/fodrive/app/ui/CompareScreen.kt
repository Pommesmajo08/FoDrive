package de.fodrive.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fodrive.app.R
import de.fodrive.app.data.Graph
import de.fodrive.app.data.TrackPoint
import de.fodrive.app.data.Trip
import de.fodrive.app.ui.theme.Ink
import de.fodrive.app.ui.theme.RacingFont
import de.fodrive.app.ui.theme.Red
import de.fodrive.app.ui.theme.RedDeep
import de.fodrive.app.ui.theme.Surface2
import de.fodrive.app.ui.theme.TextHi
import de.fodrive.app.ui.theme.TitleStyle
import de.fodrive.app.util.Fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max

/** Farbe von Fahrt A (rot) und B (weiß) – überall im Vergleich gleich */
private val ColorA = Red
private val ColorB = TextHi

private class CompareData(val a: Trip, val pa: List<TrackPoint>, val b: Trip, val pb: List<TrackPoint>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(aId: Long, bId: Long, onBack: () -> Unit) {
    val dao = Graph.db.tripDao()
    val settings by Graph.settings.flow.collectAsStateWithLifecycle()
    var missing by remember { mutableStateOf(false) }
    val data by produceState<CompareData?>(null, aId, bId) {
        val loaded = withContext(Dispatchers.IO) {
            val a = dao.getTrip(aId)
            val b = dao.getTrip(bId)
            if (a == null || b == null) null else CompareData(a, dao.points(aId), b, dao.points(bId))
        }
        if (loaded == null) missing = true else value = loaded
    }
    LaunchedEffect(missing) { if (missing) onBack() }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = { Text(stringResource(R.string.compare_title).uppercase(), style = TitleStyle, fontSize = 22.sp, maxLines = 1) },
            navigationIcon = {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        val d = data
        if (d == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Red) }
        } else {
            CompareContent(d, settings.useMph, settings.consumptionL100, settings.fuelPrice)
        }
    }
}

@Composable
private fun CompareContent(d: CompareData, mph: Boolean, consumption: Double, price: Double) {
    val a = d.a
    val b = d.b
    fun cost(t: Trip) = t.distanceM / 1000.0 * consumption / 100.0 * price

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        VersusHeader(a, b)

        if (d.pa.size >= 2 || d.pb.size >= 2) {
            SectionCard(stringResource(R.string.compare_routes)) {
                RoutesMap(
                    listOf(d.pa to 0xFFFF1E2D.toInt(), d.pb to 0xFFF4F4F7.toInt()),
                    Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(14.dp)),
                )
                Legend(a, b)
            }

            val unit = if (mph) "mi" else "km"
            val sa = remember(d, mph) { speedByDistance(d.pa, mph, ColorA) }
            val sb = remember(d, mph) { speedByDistance(d.pb, mph, ColorB) }
            SectionCard(stringResource(R.string.compare_speed_by_distance, Fmt.speedUnit(mph))) {
                MultiLineChart(
                    listOf(sb, sa), Modifier.fillMaxWidth().height(200.dp),
                    xFormat = { String.format(Fmt.locale, "%.0f %s", it, unit) },
                )
                Legend(a, b)
            }
        }

        SectionCard(stringResource(R.string.section_overview)) {
            CompareRow(stringResource(R.string.label_distance), a.distanceM, b.distanceM, 0) { Fmt.distance(it, mph) }
            CompareRow(stringResource(R.string.label_duration), a.durationMs.toDouble(), b.durationMs.toDouble(), 0) { Fmt.duration(it.toLong()) }
            CompareRow(stringResource(R.string.label_moving_time), a.movingTimeMs.toDouble(), b.movingTimeMs.toDouble(), 0) { Fmt.duration(it.toLong()) }
            CompareRow(stringResource(R.string.label_avg_total), a.avgSpeedMs, b.avgSpeedMs, +1) { Fmt.speedWithUnit(it, mph) }
            CompareRow(stringResource(R.string.label_avg_while_moving), a.movingAvgSpeedMs, b.movingAvgSpeedMs, +1) { Fmt.speedWithUnit(it, mph) }
            CompareRow(stringResource(R.string.label_max), a.maxSpeedMs, b.maxSpeedMs, +1) { Fmt.speedWithUnit(it, mph) }
            CompareRow(stringResource(R.string.label_climb), a.elevationGainM, b.elevationGainM, 0) { Fmt.meters(it) }
        }

        SectionCard(stringResource(R.string.section_perf_style)) {
            CompareRow(stringResource(R.string.label_0_50), a.best0to50Ms?.toDouble(), b.best0to50Ms?.toDouble(), -1) { Fmt.seconds(it.toLong()) }
            CompareRow(stringResource(R.string.label_0_100), a.best0to100Ms?.toDouble(), b.best0to100Ms?.toDouble(), -1) { Fmt.seconds(it.toLong()) }
            CompareRow(stringResource(R.string.label_max_accel), a.maxAccelG, b.maxAccelG, +1) { Fmt.g(it) }
            CompareRow(stringResource(R.string.label_max_brake), a.maxBrakeG, b.maxBrakeG, +1) { Fmt.g(it) }
            CompareRow(stringResource(R.string.label_max_lat), a.maxLatG, b.maxLatG, +1) { Fmt.g(it) }
            CompareRow(stringResource(R.string.label_score), a.score.toDouble(), b.score.toDouble(), +1) { it.toInt().toString() }
            CompareRow(stringResource(R.string.label_events), a.harshTotal.toDouble(), b.harshTotal.toDouble(), -1) { it.toInt().toString() }
            CompareRow(stringResource(R.string.label_speeding), a.speedingMs.toDouble(), b.speedingMs.toDouble(), -1) { Fmt.duration(it.toLong()) }
            CompareRow(stringResource(R.string.label_fuel_cost), cost(a), cost(b), -1) { Fmt.money(it) }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** Tempo über die gefahrene Strecke (Strecke aus Tempo × Zeit integriert) */
private fun speedByDistance(points: List<TrackPoint>, mph: Boolean, color: Color): ChartSeries {
    val unit = if (mph) 1609.344 else 1000.0
    val xs = ArrayList<Float>(points.size)
    val ys = ArrayList<Float>(points.size)
    var dist = 0.0
    for (i in points.indices) {
        if (i > 0) {
            val dt = (points[i].time - points[i - 1].time) / 1000.0
            if (dt in 0.0..10.0) dist += points[i].speedMs * dt
        }
        xs += (dist / unit).toFloat()
        ys += Fmt.speedValue(points[i].speedMs, mph).toFloat()
    }
    return ChartSeries(xs, ys, color)
}

@Composable
private fun VersusHeader(a: Trip, b: Trip) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TripTag(a, "A", ColorA, Modifier.weight(1f))
        Box(
            Modifier
                .padding(horizontal = 8.dp)
                .size(46.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFFF4A55), Red, RedDeep))),
            contentAlignment = Alignment.Center,
        ) {
            Text("VS", fontFamily = RacingFont, fontStyle = FontStyle.Italic, fontSize = 18.sp, color = Color.White)
        }
        TripTag(b, "B", ColorB, Modifier.weight(1f))
    }
}

@Composable
private fun TripTag(t: Trip, letter: String, color: Color, modifier: Modifier) {
    Column(modifier.racingCard().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LetterBadge(letter, color)
            Spacer(Modifier.weight(1f))
            ScoreBadge(t.score, 34)
        }
        Text(
            (t.name ?: Fmt.dateTime(t.startTime)).uppercase(),
            style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        if (t.name != null) {
            Text(Fmt.dateTime(t.startTime), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
fun LetterBadge(letter: String, color: Color, size: Int = 26) {
    Box(Modifier.size(size.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text(letter, fontFamily = RacingFont, fontSize = (size * 0.55).sp, color = Ink)
    }
}

@Composable
private fun Legend(a: Trip, b: Trip) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        LegendItem("A", ColorA, a, Modifier.weight(1f))
        LegendItem("B", ColorB, b, Modifier.weight(1f))
    }
}

@Composable
private fun LegendItem(letter: String, color: Color, t: Trip, modifier: Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(18.dp).height(4.dp).background(color, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(6.dp))
        Text(
            "$letter · ${t.name ?: Fmt.dateTime(t.startTime)}",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Eine Kennzahl im Duell: Wert A links, Wert B rechts, gespiegelte Balken in der Mitte.
 * [better] = +1 höher ist besser, −1 niedriger ist besser, 0 neutral (kein Gewinner).
 */
@Composable
private fun CompareRow(label: String, a: Double?, b: Double?, better: Int, fmt: (Double) -> String) {
    val winner = when {
        a == null || b == null || better == 0 || a == b -> 0
        (a > b) == (better > 0) -> 1
        else -> 2
    }
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    val hi = MaterialTheme.colorScheme.onSurface
    val colA = when (winner) { 1 -> ColorA; 2 -> dim; else -> hi }
    val colB = when (winner) { 2 -> ColorB; 1 -> dim; else -> hi }
    val top = max(abs(a ?: 0.0), abs(b ?: 0.0)).takeIf { it > 0 } ?: 1.0
    val fa = (abs(a ?: 0.0) / top).toFloat().coerceIn(0f, 1f)
    val fb = (abs(b ?: 0.0) / top).toFloat().coerceIn(0f, 1f)

    Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(a?.let(fmt) ?: "–", Modifier.weight(1f), fontFamily = RacingFont, fontSize = 18.sp, color = colA, maxLines = 1)
            Text(
                label.uppercase(), Modifier.weight(1.1f), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp,
                color = dim, textAlign = TextAlign.Center, maxLines = 2,
            )
            Text(b?.let(fmt) ?: "–", Modifier.weight(1f), fontFamily = RacingFont, fontSize = 18.sp, color = colB, maxLines = 1, textAlign = TextAlign.End)
        }
        Spacer(Modifier.height(3.dp))
        Row(Modifier.fillMaxWidth().height(5.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Surface2)) {
                if (a != null && fa > 0f) {
                    Box(
                        Modifier.align(Alignment.CenterEnd).fillMaxWidth(fa).fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(Brush.horizontalGradient(listOf(ColorA.copy(alpha = if (winner == 2) 0.25f else 0.5f), ColorA.copy(alpha = if (winner == 2) 0.45f else 1f))))
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Surface2)) {
                if (b != null && fb > 0f) {
                    Box(
                        Modifier.align(Alignment.CenterStart).fillMaxWidth(fb).fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(Brush.horizontalGradient(listOf(ColorB.copy(alpha = if (winner == 1) 0.45f else 1f), ColorB.copy(alpha = if (winner == 1) 0.25f else 0.5f))))
                    )
                }
            }
        }
    }
}
