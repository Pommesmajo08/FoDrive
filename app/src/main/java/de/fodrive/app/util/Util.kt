package de.fodrive.app.util

import android.text.format.DateFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

const val G = 9.80665

object Geo {
    fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Differenz b - a in Grad, normalisiert auf -180..180 */
    fun angleDiff(a: Float, b: Float): Double {
        var d = (b - a).toDouble()
        while (d > 180) d -= 360
        while (d < -180) d += 360
        return d
    }

    /** Himmelsrichtung; [dirs] = 8 lokalisierte Kürzel ab Norden im Uhrzeigersinn (R.array.compass_dirs) */
    fun compass(bearing: Float?, dirs: Array<String>): String {
        if (bearing == null || dirs.size != 8) return "–"
        return dirs[(((bearing % 360) + 360 + 22.5f) / 45f).toInt() % 8]
    }
}

/** Formatierung passend zur gewählten App-Sprache ([Lang.locale]) */
object Fmt {
    val locale: Locale get() = Lang.locale

    fun speedValue(ms: Double, mph: Boolean) = if (mph) ms * 2.236936 else ms * 3.6
    fun speed(ms: Double, mph: Boolean) = String.format(locale, "%.0f", speedValue(ms, mph))
    fun speedWithUnit(ms: Double, mph: Boolean) = "${speed(ms, mph)} ${speedUnit(mph)}"
    fun speedUnit(mph: Boolean) = if (mph) "mph" else "km/h"

    fun distance(m: Double, mph: Boolean): String =
        if (mph) String.format(locale, "%.2f mi", m / 1609.344)
        else if (m < 1000) String.format(locale, "%.0f m", m)
        else if (m < 100_000) String.format(locale, "%.2f km", m / 1000)
        else String.format(locale, "%.0f km", m / 1000)

    fun duration(ms: Long): String {
        val s = ms / 1000
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format(locale, "%d:%02d:%02d", h, m, sec) else String.format(locale, "%d:%02d", m, sec)
    }

    fun durationLong(ms: Long): String {
        val totalMin = ms / 60_000
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h > 0) "$h h $m min" else "$m min"
    }

    fun seconds(ms: Long?) = ms?.let { String.format(locale, "%.1f s", it / 1000.0) } ?: "–"
    fun g(v: Double) = String.format(locale, "%.2f g", v)
    fun num(v: Double, decimals: Int = 1) = String.format(locale, "%.${decimals}f", v)
    fun meters(v: Double?) = v?.let { String.format(locale, "%.0f m", it) } ?: "–"
    fun liters(v: Double) = String.format(locale, "%.1f l", v)
    fun minutes(v: Float) = String.format(locale, "%.0f min", v)

    fun money(v: Double): String =
        NumberFormat.getCurrencyInstance(locale).apply { currency = Currency.getInstance("EUR") }.format(v)

    /** Dezimalzahl für Eingabefelder (Komma oder Punkt je nach Sprache) */
    fun decimalInput(v: Double): String {
        val sep = DecimalFormatSymbols.getInstance(locale).decimalSeparator
        return v.toString().replace('.', sep)
    }

    private fun pattern(skeleton: String) = DateFormat.getBestDateTimePattern(locale, skeleton)

    fun dateTime(ms: Long): String =
        SimpleDateFormat("${pattern("EEEddMMyyyy")} · ${pattern("jmm")}", locale).format(Date(ms))
    fun time(ms: Long): String = SimpleDateFormat(pattern("jmm"), locale).format(Date(ms))
    fun month(ms: Long): String = SimpleDateFormat(pattern("MMMMyyyy"), locale).format(Date(ms))
        .replaceFirstChar { it.titlecase(locale) }
    fun dayShort(ms: Long): String = SimpleDateFormat(pattern("ddMM"), locale).format(Date(ms))
}
