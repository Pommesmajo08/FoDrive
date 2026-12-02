package de.fodrive.app.util

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import de.fodrive.app.data.AppSettings
import de.fodrive.app.data.Graph
import de.fodrive.app.data.TrackPoint
import de.fodrive.app.data.Trip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Backup & Wiederherstellung aller Fahrten und Einstellungen.
 *
 * Format: GZIP-komprimiertes JSON (Endung .fodrive), wird gestreamt geschrieben/gelesen.
 * ```
 * { "format": "fodrive-backup", "version": 1, "created": <ms>,
 *   "settings": { ... },
 *   "trips": [ { <Trip-Felder>, "points": [[time, lat, lon, alt|null, speed, bearing|null, accuracy, gLong, gLat], ...] } ] }
 * ```
 * Beim Import werden Fahrten mit identischer Startzeit übersprungen (keine Duplikate).
 */
object Backup {
    private const val FORMAT = "fodrive-backup"
    private const val VERSION = 1

    data class Result(val trips: Int, val skipped: Int = 0)

    fun suggestedFileName(): String =
        "fodrive-backup-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".fodrive"

    // ------------------------------------------------------------ Export

    suspend fun export(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        val dao = Graph.db.tripDao()
        val trips = dao.allFinished()
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("cannot open output")
        JsonWriter(OutputStreamWriter(GZIPOutputStream(BufferedOutputStream(out)), Charsets.UTF_8)).use { w ->
            w.beginObject()
            w.name("format").value(FORMAT)
            w.name("version").value(VERSION.toLong())
            w.name("created").value(System.currentTimeMillis())
            w.name("settings")
            writeSettings(w, Graph.settings.current)
            w.name("trips").beginArray()
            for (t in trips) writeTrip(w, t, dao.points(t.id))
            w.endArray()
            w.endObject()
        }
        Result(trips.size)
    }

    private fun JsonWriter.num(v: Double) = if (v.isNaN() || v.isInfinite()) value(0.0) else value(v)
    private fun JsonWriter.opt(name: String, v: Double?) {
        name(name); if (v == null || v.isNaN()) nullValue() else value(v)
    }
    private fun JsonWriter.opt(name: String, v: Long?) {
        name(name); if (v == null) nullValue() else value(v)
    }

    private fun writeSettings(w: JsonWriter, s: AppSettings) {
        w.beginObject()
        w.name("useMph").value(s.useMph)
        w.name("speedLimitKmh").value(s.speedLimitKmh.toLong())
        w.name("alertSound").value(s.alertSound)
        w.name("keepScreenOn").value(s.keepScreenOn)
        w.name("consumptionL100").num(s.consumptionL100)
        w.name("fuelPrice").num(s.fuelPrice)
        w.name("autoStartCar").value(s.autoStartCar)
        w.endObject()
    }

    private fun writeTrip(w: JsonWriter, t: Trip, points: List<TrackPoint>) {
        w.beginObject()
        w.name("name"); if (t.name == null) w.nullValue() else w.value(t.name)
        w.name("startTime").value(t.startTime)
        w.name("endTime").value(t.endTime)
        w.name("distanceM").num(t.distanceM)
        w.name("durationMs").value(t.durationMs)
        w.name("movingTimeMs").value(t.movingTimeMs)
        w.name("maxSpeedMs").num(t.maxSpeedMs)
        w.name("maxAccelG").num(t.maxAccelG)
        w.name("maxBrakeG").num(t.maxBrakeG)
        w.name("maxLatG").num(t.maxLatG)
        w.opt("best0to50Ms", t.best0to50Ms)
        w.opt("best0to100Ms", t.best0to100Ms)
        w.name("harshAccel").value(t.harshAccel.toLong())
        w.name("harshBrake").value(t.harshBrake.toLong())
        w.name("harshCorner").value(t.harshCorner.toLong())
        w.name("elevationGainM").num(t.elevationGainM)
        w.opt("minAltM", t.minAltM)
        w.opt("maxAltM", t.maxAltM)
        w.name("speedingMs").value(t.speedingMs)
        w.name("score").value(t.score.toLong())
        w.name("points").beginArray()
        for (p in points) {
            w.beginArray()
            w.value(p.time)
            w.value(p.lat)
            w.value(p.lon)
            if (p.alt == null) w.nullValue() else w.num(p.alt)
            w.num(p.speedMs)
            if (p.bearing == null) w.nullValue() else w.value(p.bearing.toDouble())
            w.value(p.accuracy.toDouble())
            w.num(p.gLong)
            w.num(p.gLat)
            w.endArray()
        }
        w.endArray()
        w.endObject()
    }

    // ------------------------------------------------------------ Import

    suspend fun import(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        val dao = Graph.db.tripDao()
        var added = 0
        var skipped = 0
        var restored: AppSettings? = null
        val raw = context.contentResolver.openInputStream(uri) ?: error("cannot open input")
        val input = BufferedInputStream(raw)
        // GZIP erkennen (Magic Bytes 1F 8B), unkomprimiertes JSON wird ebenfalls akzeptiert
        input.mark(2)
        val b1 = input.read()
        val b2 = input.read()
        input.reset()
        val stream = if (b1 == 0x1f && b2 == 0x8b) GZIPInputStream(input) else input
        JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { r ->
            var formatOk = false
            r.beginObject()
            while (r.hasNext()) {
                when (r.nextName()) {
                    "format" -> formatOk = r.nextString() == FORMAT
                    "settings" -> restored = readSettings(r, Graph.settings.current)
                    "trips" -> {
                        require(formatOk) { "not a FoDrive backup" }
                        r.beginArray()
                        while (r.hasNext()) {
                            val (trip, pts) = readTrip(r)
                            if (dao.countByStart(trip.startTime) > 0) skipped++
                            else { dao.insertTripWithPoints(trip, pts); added++ }
                        }
                        r.endArray()
                    }
                    else -> r.skipValue()
                }
            }
            r.endObject()
            require(formatOk) { "not a FoDrive backup" }
        }
        // Einstellungen übernehmen – die aktuell gewählte App-Sprache bleibt erhalten
        restored?.let { s -> Graph.settings.update { cur -> s.copy(language = cur.language) } }
        Result(added, skipped)
    }

    private fun JsonReader.optDouble(): Double? = if (peek() == JsonToken.NULL) { nextNull(); null } else nextDouble()
    private fun JsonReader.optLong(): Long? = if (peek() == JsonToken.NULL) { nextNull(); null } else nextLong()
    private fun JsonReader.optString(): String? = if (peek() == JsonToken.NULL) { nextNull(); null } else nextString()

    private fun readSettings(r: JsonReader, base: AppSettings): AppSettings {
        var s = base
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "useMph" -> s = s.copy(useMph = r.nextBoolean())
                "speedLimitKmh" -> s = s.copy(speedLimitKmh = r.nextInt())
                "alertSound" -> s = s.copy(alertSound = r.nextBoolean())
                "keepScreenOn" -> s = s.copy(keepScreenOn = r.nextBoolean())
                "consumptionL100" -> s = s.copy(consumptionL100 = r.nextDouble())
                "fuelPrice" -> s = s.copy(fuelPrice = r.nextDouble())
                "autoStartCar" -> s = s.copy(autoStartCar = r.nextBoolean())
                else -> r.skipValue()
            }
        }
        r.endObject()
        return s
    }

    private fun readTrip(r: JsonReader): Pair<Trip, List<TrackPoint>> {
        var t = Trip(startTime = 0, finished = true)
        val points = ArrayList<TrackPoint>()
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "name" -> t = t.copy(name = r.optString())
                "startTime" -> t = t.copy(startTime = r.nextLong())
                "endTime" -> t = t.copy(endTime = r.nextLong())
                "distanceM" -> t = t.copy(distanceM = r.nextDouble())
                "durationMs" -> t = t.copy(durationMs = r.nextLong())
                "movingTimeMs" -> t = t.copy(movingTimeMs = r.nextLong())
                "maxSpeedMs" -> t = t.copy(maxSpeedMs = r.nextDouble())
                "maxAccelG" -> t = t.copy(maxAccelG = r.nextDouble())
                "maxBrakeG" -> t = t.copy(maxBrakeG = r.nextDouble())
                "maxLatG" -> t = t.copy(maxLatG = r.nextDouble())
                "best0to50Ms" -> t = t.copy(best0to50Ms = r.optLong())
                "best0to100Ms" -> t = t.copy(best0to100Ms = r.optLong())
                "harshAccel" -> t = t.copy(harshAccel = r.nextInt())
                "harshBrake" -> t = t.copy(harshBrake = r.nextInt())
                "harshCorner" -> t = t.copy(harshCorner = r.nextInt())
                "elevationGainM" -> t = t.copy(elevationGainM = r.nextDouble())
                "minAltM" -> t = t.copy(minAltM = r.optDouble())
                "maxAltM" -> t = t.copy(maxAltM = r.optDouble())
                "speedingMs" -> t = t.copy(speedingMs = r.nextLong())
                "score" -> t = t.copy(score = r.nextInt())
                "points" -> {
                    r.beginArray()
                    while (r.hasNext()) {
                        r.beginArray()
                        val time = r.nextLong()
                        val lat = r.nextDouble()
                        val lon = r.nextDouble()
                        val alt = r.optDouble()
                        val speed = r.nextDouble()
                        val bearing = r.optDouble()?.toFloat()
                        val acc = r.nextDouble().toFloat()
                        val gLong = r.nextDouble()
                        val gLat = r.nextDouble()
                        while (r.hasNext()) r.skipValue() // vorwärtskompatibel
                        r.endArray()
                        points += TrackPoint(
                            tripId = 0, time = time, lat = lat, lon = lon, alt = alt, speedMs = speed,
                            bearing = bearing, accuracy = acc, gLong = gLong, gLat = gLat,
                        )
                    }
                    r.endArray()
                }
                else -> r.skipValue()
            }
        }
        r.endObject()
        require(t.startTime > 0) { "trip without start time" }
        return t.copy(pointCount = points.size, finished = true) to points
    }
}
