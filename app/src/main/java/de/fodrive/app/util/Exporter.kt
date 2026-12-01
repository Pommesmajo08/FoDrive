package de.fodrive.app.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import de.fodrive.app.R
import de.fodrive.app.data.TrackPoint
import de.fodrive.app.data.Trip
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Exporter {
    enum class Format(val ext: String, val mime: String) {
        GPX("gpx", "application/gpx+xml"),
        CSV("csv", "text/csv"),
    }

    /** Schreibt die Datei (blockierend, auf IO-Thread aufrufen) */
    fun writeFile(context: Context, trip: Trip, points: List<TrackPoint>, format: Format): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(Date(trip.startTime))
        val file = File(dir, "fodrive_$stamp.${format.ext}")
        val name = trip.name ?: context.getString(R.string.trip_default_name, Fmt.dateTime(trip.startTime))
        file.writeText(if (format == Format.GPX) gpx(name, points) else csv(points))
        return file
    }

    fun share(context: Context, file: File, format: Format) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = format.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, context.getString(R.string.export_chooser)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun iso(ms: Long): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(ms))

    private fun gpx(name: String, points: List<TrackPoint>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<gpx version=\"1.1\" creator=\"FoDrive\" xmlns=\"http://www.topografix.com/GPX/1/1\">\n")
        append("  <trk>\n    <name>").append(escape(name)).append("</name>\n")
        append("    <trkseg>\n")
        for (p in points) {
            append("      <trkpt lat=\"").append(p.lat).append("\" lon=\"").append(p.lon).append("\">")
            p.alt?.let { append("<ele>").append(String.format(Locale.US, "%.1f", it)).append("</ele>") }
            append("<time>").append(iso(p.time)).append("</time>")
            append("<extensions><speed>").append(String.format(Locale.US, "%.2f", p.speedMs)).append("</speed></extensions>")
            append("</trkpt>\n")
        }
        append("    </trkseg>\n  </trk>\n</gpx>\n")
    }

    private fun csv(points: List<TrackPoint>): String = buildString {
        append("time_utc;lat;lon;alt_m;speed_kmh;bearing;accuracy_m;g_long;g_lat\n")
        for (p in points) {
            append(iso(p.time)).append(';')
            append(p.lat).append(';').append(p.lon).append(';')
            append(p.alt?.let { String.format(Locale.US, "%.1f", it) } ?: "").append(';')
            append(String.format(Locale.US, "%.1f", p.speedMs * 3.6)).append(';')
            append(p.bearing?.let { String.format(Locale.US, "%.0f", it) } ?: "").append(';')
            append(String.format(Locale.US, "%.1f", p.accuracy)).append(';')
            append(String.format(Locale.US, "%.3f", p.gLong)).append(';')
            append(String.format(Locale.US, "%.3f", p.gLat)).append('\n')
        }
    }

    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}
