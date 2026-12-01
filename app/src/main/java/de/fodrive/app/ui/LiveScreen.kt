package de.fodrive.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsNotFixed
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fodrive.app.data.Graph
import de.fodrive.app.tracking.LiveSnapshot
import de.fodrive.app.tracking.LiveState
import de.fodrive.app.tracking.TrackingService
import de.fodrive.app.ui.theme.AccelColor
import de.fodrive.app.ui.theme.BrakeColor
import de.fodrive.app.ui.theme.Ember
import de.fodrive.app.ui.theme.Good
import de.fodrive.app.ui.theme.LatColor
import de.fodrive.app.ui.theme.RacingFont
import de.fodrive.app.ui.theme.Red
import de.fodrive.app.ui.theme.RedDeep
import de.fodrive.app.ui.theme.Warn
import de.fodrive.app.ui.theme.scoreColor
import de.fodrive.app.util.Fmt
import de.fodrive.app.util.Geo
import kotlin.math.max

private fun hasFineLocation(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

@Composable
fun LiveScreen(onOpenTrip: (Long) -> Unit) {
    val ctx = LocalContext.current
    val live by LiveState.state.collectAsStateWithLifecycle()
    val settings by Graph.settings.flow.collectAsStateWithLifecycle()
    val mph = settings.useMph
    var permissionDenied by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (hasFineLocation(ctx)) {
            permissionDenied = false
            TrackingService.start(ctx)
        } else permissionDenied = true
    }

    fun startTrip() {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter { ContextCompat.checkSelfPermission(ctx, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) TrackingService.start(ctx) else launcher.launch(missing.toTypedArray())
    }

    KeepScreenOn(live.recording && settings.keepScreenOn)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Header(live)

        if (!live.recording) {
            IdleView(onStart = ::startTrip, permissionDenied = permissionDenied, lastTrip = live.lastFinishedTripId, onOpenTrip = onOpenTrip, mph = mph)
            return@Column
        }

        // ---------- Tacho ----------
        val speedV = Fmt.speedValue(live.speedMs, mph).toFloat()
        val maxV = Fmt.speedValue(live.maxSpeedMs, mph).toFloat()
        val step = if (mph) 20f else 40f
        val scaleMax = max(if (mph) 100f else 160f, ((max(speedV, maxV) / step).toInt() + 1) * step)
        val limitV = if (settings.speedLimitKmh > 0) (if (mph) settings.speedLimitKmh / 1.609344f else settings.speedLimitKmh.toFloat()) else null

        SpeedGauge(
            speed = speedV, maxSpeed = maxV, scaleMax = scaleMax, limit = limitV, speeding = live.speeding,
            modifier = Modifier.fillMaxWidth().aspectRatio(1.05f),
        ) {
            RecPill(live.elapsedMs)
            Text(
                Fmt.speed(live.speedMs, mph),
                fontFamily = RacingFont, fontStyle = FontStyle.Italic,
                fontSize = 92.sp, lineHeight = 92.sp,
                color = if (live.speeding) Red else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                Fmt.speedUnit(mph).uppercase(), fontFamily = RacingFont, fontSize = 16.sp, letterSpacing = 3.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text("MAX ${Fmt.speed(live.maxSpeedMs, mph)}", fontFamily = RacingFont, fontSize = 13.sp, color = Ember, letterSpacing = 1.sp)
        }

        // Schnellübersicht
        Row(Modifier.fillMaxWidth().racingCard().padding(vertical = 14.dp)) {
            QuickValue("Distanz", Fmt.distance(live.distanceM, mph), Modifier.weight(1f))
            Divider()
            QuickValue("Ø", Fmt.speedWithUnit(live.avgSpeedMs, mph), Modifier.weight(1f))
            Divider()
            QuickValue("Fahrstil", "${live.score}", Modifier.weight(1f), scoreColor(live.score))
        }

        SectionCard("Fahrdaten") {
            StatGrid(
                listOf(
                    "Dauer" to Fmt.duration(live.elapsedMs),
                    "Fahrzeit" to Fmt.duration(live.movingTimeMs),
                    "Ø Bewegung" to Fmt.speedWithUnit(live.movingAvgSpeedMs, mph),
                    "Höhe" to Fmt.meters(live.altitude),
                    "Anstieg" to Fmt.meters(live.elevationGain),
                    "Richtung" to Geo.compass(live.bearing),
                )
            )
        }

        SectionCard("G-Kräfte") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                GMeter(
                    gLong = live.gLong, gLat = live.gLat, trail = live.gTrail,
                    maxAccel = live.maxAccelG, maxBrake = live.maxBrakeG, maxLat = live.maxLatG,
                    modifier = Modifier.weight(1.15f).aspectRatio(1f),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GValue("Längs", live.gLong, if (live.gLong >= 0) AccelColor else BrakeColor)
                    GValue("Quer", live.gLat, LatColor)
                    GValue("Gesamt", kotlin.math.hypot(live.gLong, live.gLat), MaterialTheme.colorScheme.onSurface)
                }
            }
            if (!live.gCalibrated) {
                Text(
                    "Sensor kalibriert sich auf die Fahrtrichtung – einfach normal fahren. Bis dahin werden GPS-Werte angezeigt.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { live.gCalibrationProgress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                    color = Red, trackColor = Color(0xFF24242D),
                )
            }
            StatGrid(
                listOf(
                    "Max Beschl." to Fmt.g(live.maxAccelG),
                    "Max Bremsen" to Fmt.g(live.maxBrakeG),
                    "Max Quer" to Fmt.g(live.maxLatG),
                ),
                colors = mapOf("Max Beschl." to AccelColor, "Max Bremsen" to BrakeColor, "Max Quer" to LatColor),
            )
        }

        SectionCard("Performance") {
            val running = live.runningLaunchMs
            if (running != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("LAUNCH ", fontFamily = RacingFont, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 2.sp)
                    Text(Fmt.seconds(running), fontFamily = RacingFont, fontStyle = FontStyle.Italic, fontSize = 34.sp, color = Red)
                }
            }
            StatGrid(
                listOf(
                    "0–50 km/h" to Fmt.seconds(live.best50),
                    "0–100 km/h" to Fmt.seconds(live.best100),
                    "Starkes Beschl." to "${live.harshAccel}",
                    "Starkes Bremsen" to "${live.harshBrake}",
                    "Scharfe Kurven" to "${live.harshCorner}",
                    "Fahrstil" to "${live.score}/100",
                ),
                colors = mapOf("Fahrstil" to scoreColor(live.score)),
            )
        }

        RedButton("Fahrt beenden", Icons.Filled.Stop, onClick = { TrackingService.stop(ctx) })
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Header(live: LiveSnapshot) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) { append("FO") }
                withStyle(SpanStyle(color = Red)) { append("DRIVE") }
            },
            fontFamily = RacingFont, fontStyle = FontStyle.Italic, fontSize = 28.sp, letterSpacing = 1.5.sp,
            modifier = Modifier.weight(1f),
        )
        if (live.recording) {
            val color = if (live.hasFix) Good else Warn
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f))
                    .border(1.dp, color.copy(alpha = 0.35f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (live.hasFix) Icons.Filled.GpsFixed else Icons.Filled.GpsNotFixed, null, tint = color, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    if (live.hasFix) "±${live.accuracy?.toInt() ?: "–"} m · ${live.satellitesUsed} SAT" else "GPS…",
                    style = MaterialTheme.typography.labelSmall, color = color,
                )
            }
        }
    }
}

@Composable
private fun RecPill(elapsedMs: Long) {
    val inf = rememberInfiniteTransition(label = "rec")
    val a by inf.animateFloat(1f, 0.2f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    Row(
        Modifier
            .clip(CircleShape)
            .background(Red.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).background(Red.copy(alpha = a), CircleShape))
        Spacer(Modifier.width(6.dp))
        Text("REC  ${Fmt.duration(elapsedMs)}", fontFamily = RacingFont, fontSize = 12.sp, color = Red, letterSpacing = 1.5.sp)
    }
}

@Composable
private fun QuickValue(label: String, value: String, modifier: Modifier, color: Color = Color.Unspecified) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = RacingFont, fontSize = 22.sp, color = color, maxLines = 1)
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier.width(1.dp).height(36.dp)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Red.copy(alpha = 0.5f), Color.Transparent)))
    )
}

@Composable
private fun GValue(label: String, v: Double, color: Color) {
    Column {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(Fmt.g(v), fontFamily = RacingFont, fontSize = 26.sp, color = color)
    }
}

@Composable
private fun IdleView(onStart: () -> Unit, permissionDenied: Boolean, lastTrip: Long?, onOpenTrip: (Long) -> Unit, mph: Boolean) {
    val tripsFlow = remember { Graph.db.tripDao().observeTrips() }
    val trips by tripsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("READY TO DRIVE", fontFamily = RacingFont, color = Red, letterSpacing = 4.sp, fontSize = 13.sp)
        Text(
            "Zeit für eine Fahrt", fontFamily = RacingFont, fontStyle = FontStyle.Italic, fontSize = 30.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(20.dp))
        StartButton(onStart)
        Spacer(Modifier.height(20.dp))

        Row(Modifier.fillMaxWidth().racingCard().padding(vertical = 14.dp)) {
            QuickValue("Fahrten", "${trips.size}", Modifier.weight(1f))
            Divider()
            QuickValue("Gesamt", Fmt.distance(trips.sumOf { it.distanceM }, mph), Modifier.weight(1f))
            Divider()
            QuickValue("Top-Speed", Fmt.speed(trips.maxOfOrNull { it.maxSpeedMs } ?: 0.0, mph), Modifier.weight(1f), Ember)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Tipp: Handy fest in der Halterung befestigen – dann werden die G-Kräfte am genauesten.",
            textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (permissionDenied) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Ohne Standortberechtigung kann keine Fahrt aufgezeichnet werden. Bitte in den Android-Einstellungen erlauben.",
                color = Red, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
            )
        }
        if (lastTrip != null) {
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = { onOpenTrip(lastTrip) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Red.copy(alpha = 0.6f)),
            ) {
                Text("LETZTE FAHRT ANSEHEN", fontFamily = RacingFont, letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun StartButton(onStart: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "pulse")
    val pulse by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2000, easing = LinearEasing)), label = "p")
    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val outer = size.minDimension / 2f
            val base = outer * 0.6f
            for (k in 0..2) {
                val p = (pulse + k / 3f) % 1f
                drawCircle(Red.copy(alpha = (1f - p) * 0.4f), base + (outer - base) * p, c, style = Stroke(2.dp.toPx()))
            }
            drawCircle(Brush.radialGradient(listOf(Red.copy(alpha = 0.5f), Color.Transparent), c, base * 1.6f), base * 1.6f, c)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFF4A55), Red, RedDeep), Offset(c.x - base * 0.35f, c.y - base * 0.45f), base * 1.6f),
                base, c,
            )
            drawCircle(Color.White.copy(alpha = 0.22f), base, c, style = Stroke(2.dp.toPx()))
            drawCircle(Color.Black.copy(alpha = 0.25f), base * 0.82f, c, style = Stroke(1.dp.toPx()))
        }
        Box(
            Modifier.size(144.dp).clip(CircleShape).clickable(onClick = onStart),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(44.dp))
                Text("START", fontFamily = RacingFont, fontStyle = FontStyle.Italic, fontSize = 26.sp, color = Color.White, letterSpacing = 3.sp)
            }
        }
    }
}

@Composable
private fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}
