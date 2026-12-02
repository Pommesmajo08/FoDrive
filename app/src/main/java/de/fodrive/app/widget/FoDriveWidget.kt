package de.fodrive.app.widget

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import de.fodrive.app.MainActivity
import de.fodrive.app.R
import de.fodrive.app.data.Graph
import de.fodrive.app.tracking.LiveState
import de.fodrive.app.tracking.TrackingService
import de.fodrive.app.util.Fmt
import de.fodrive.app.util.Lang
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Home-Screen-Widget: im Leerlauf letzte Fahrt, während der Aufnahme Live-Tempo, Distanz und Zeit.
 * Der runde Button startet/stoppt die Aufnahme direkt (ohne die App zu öffnen).
 * Aktualisiert wird aus [de.fodrive.app.FoDriveApp] bei Zustandswechseln und alle paar Sekunden während einer Fahrt.
 */
class FoDriveWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                push(context, manager, ids)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private const val RED = 0xFFFF1E2D.toInt()
        private const val EMBER = 0xFFFF6A3D.toInt()
        private const val TEXT_LO = 0xFF8E8E9A.toInt()

        /** Alle FoDrive-Widgets neu zeichnen (aus beliebigem Thread aufrufbar) */
        fun requestUpdate(context: Context) {
            val app = context.applicationContext
            scope.launch {
                runCatching {
                    val manager = AppWidgetManager.getInstance(app)
                    val ids = manager.getAppWidgetIds(ComponentName(app, FoDriveWidget::class.java))
                    if (ids.isNotEmpty()) push(app, manager, ids)
                }
            }
        }

        private suspend fun push(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val views = build(context)
            manager.updateAppWidget(ids, views)
        }

        private suspend fun build(context: Context): RemoteViews {
            val ctx = Lang.wrap(context)
            val live = LiveState.state.value
            val mph = Graph.settings.current.useMph
            val v = RemoteViews(context.packageName, R.layout.widget_fodrive)

            val brand = SpannableStringBuilder("FO").apply {
                val start = length
                append("DRIVE")
                setSpan(ForegroundColorSpan(RED), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            v.setTextViewText(R.id.w_brand, brand)

            if (live.recording) {
                v.setTextViewText(R.id.w_status, "● REC  ${Fmt.duration(live.elapsedMs)}")
                v.setTextColor(R.id.w_status, RED)
                v.setTextViewText(R.id.w_value, Fmt.speed(live.speedMs, mph))
                v.setTextColor(R.id.w_value, if (live.speeding) RED else 0xFFF4F4F7.toInt())
                v.setTextViewText(R.id.w_unit, Fmt.speedUnit(mph).uppercase())
                v.setTextViewText(
                    R.id.w_line,
                    "${Fmt.distance(live.distanceM, mph)} · ${ctx.getString(R.string.label_avg)} ${Fmt.speedWithUnit(live.avgSpeedMs, mph)}",
                )
                v.setInt(R.id.w_button, "setBackgroundResource", R.drawable.widget_btn_stop)
                v.setImageViewResource(R.id.w_icon, R.drawable.ic_widget_stop)
                v.setTextViewText(R.id.w_button_label, ctx.getString(R.string.car_stop).uppercase())
                v.setOnClickPendingIntent(R.id.w_button, serviceIntent(context, TrackingService.ACTION_STOP))
            } else {
                val last = Graph.db.tripDao().lastTrip()
                v.setTextViewText(R.id.w_status, "STANDBY")
                v.setTextColor(R.id.w_status, TEXT_LO)
                v.setTextColor(R.id.w_value, 0xFFF4F4F7.toInt())
                if (last != null) {
                    // „Letzte Fahrt“ oben rechts (statt STANDBY) – dort ist genug Platz
                    v.setTextViewText(R.id.w_status, ctx.getString(R.string.widget_last_trip).uppercase())
                    v.setTextViewText(R.id.w_value, Fmt.distance(last.distanceM, mph))
                    v.setTextViewText(R.id.w_unit, "")
                    // Wichtigstes zuerst: Score (farbig), dann kurzes Datum – wird bei Platzmangel hinten gekürzt
                    val line = SpannableStringBuilder().apply {
                        append(last.score.toString())
                        setSpan(ForegroundColorSpan(EMBER), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        append(" ${ctx.getString(R.string.label_score)} · ${Fmt.dayShort(last.startTime)} ${Fmt.time(last.startTime)}")
                    }
                    v.setTextViewText(R.id.w_line, line)
                } else {
                    v.setTextViewText(R.id.w_value, "READY")
                    v.setTextViewText(R.id.w_unit, "")
                    v.setTextViewText(R.id.w_line, ctx.getString(R.string.widget_no_trips))
                }
                v.setInt(R.id.w_button, "setBackgroundResource", R.drawable.widget_btn_start)
                v.setImageViewResource(R.id.w_icon, R.drawable.ic_widget_play)
                v.setTextViewText(R.id.w_button_label, "START")
                // Ohne Standortberechtigung erst die App öffnen (dort wird die Berechtigung angefragt)
                val canStart = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
                v.setOnClickPendingIntent(
                    R.id.w_button,
                    if (canStart) serviceIntent(context, TrackingService.ACTION_START) else openApp(context),
                )
            }
            v.setOnClickPendingIntent(R.id.w_root, openApp(context))
            return v
        }

        private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context, 10,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private fun serviceIntent(context: Context, action: String): PendingIntent {
            val intent = Intent(context, TrackingService::class.java).setAction(action)
            return if (action == TrackingService.ACTION_START) {
                PendingIntent.getForegroundService(context, 11, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            } else {
                PendingIntent.getService(context, 12, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
        }
    }
}
