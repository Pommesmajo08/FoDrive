package de.fodrive.app.ui

import de.fodrive.app.R

import android.annotation.SuppressLint
import android.graphics.Color as AColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.fodrive.app.data.TrackPoint
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import kotlin.math.max

fun speedColor(fraction: Float): Int {
    // langsam = gelb, schnell = knallrot
    val hue = 55f * (1f - fraction.coerceIn(0f, 1f))
    return AColor.HSVToColor(floatArrayOf(hue, 0.92f, 1f))
}

/** Karte in Graustufen invertieren und leicht rot tönen -> dunkler Racing-Look */
private fun darkMapFilter(): android.graphics.ColorMatrixColorFilter {
    val a = 0.8f
    val r = -0.30f * a; val g = -0.59f * a; val b = -0.11f * a
    return android.graphics.ColorMatrixColorFilter(
        floatArrayOf(
            r, g, b, 0f, 255f * a + 18f,
            r, g, b, 0f, 255f * a + 4f,
            r, g, b, 0f, 255f * a + 8f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
}

/** Dunkle osmdroid-Karte, an den Lifecycle gebunden */
@SuppressLint("ClickableViewAccessibility")
@Composable
private fun rememberDarkMapView(): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            isTilesScaledToDpi = true
            setBackgroundColor(AColor.BLACK)
            overlayManager.tilesOverlay.loadingBackgroundColor = AColor.rgb(12, 12, 16)
            overlayManager.tilesOverlay.loadingLineColor = AColor.rgb(30, 30, 38)
            overlayManager.tilesOverlay.setColorFilter(darkMapFilter())
            // Scrollen der umgebenden Seite beim Verschieben der Karte verhindern
            setOnTouchListener { v, _ ->
                v.parent?.requestDisallowInterceptTouchEvent(true)
                false
            }
        }
    }
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            mapView.onDetach()
        }
    }
    return mapView
}

@Composable
fun TripMap(points: List<TrackPoint>, modifier: Modifier = Modifier) {
    val mapView = rememberDarkMapView()
    AndroidView(factory = { mapView }, modifier = modifier, update = { mv ->
        if (mv.tag == points.size) return@AndroidView
        mv.tag = points.size
        drawRoute(mv, points)
    })
}

private fun drawRoute(mv: MapView, points: List<TrackPoint>) {
    mv.overlays.clear()
    if (points.size < 2) { mv.invalidate(); return }
    val maxSpeed = max(points.maxOf { it.speedMs }, 1.0)
    val buckets = 8
    fun bucket(p: TrackPoint) = ((p.speedMs / maxSpeed) * (buckets - 1)).toInt().coerceIn(0, buckets - 1)

    val geo = points.map { GeoPoint(it.lat, it.lon) }
    var seg = mutableListOf(geo[0])
    var cur = bucket(points[1])
    for (i in 1 until points.size) {
        seg.add(geo[i])
        val b = bucket(points[i])
        if (b != cur || i == points.lastIndex) {
            val line = Polyline(mv).apply {
                setPoints(seg)
                outlinePaint.color = speedColor(cur / (buckets - 1f))
                outlinePaint.strokeWidth = 11f
                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                infoWindow = null
            }
            mv.overlays.add(line)
            seg = mutableListOf(geo[i])
            cur = b
        }
    }
    mv.overlays.add(Marker(mv).apply {
        position = geo.first(); title = mv.context.getString(R.string.map_start); setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    })
    mv.overlays.add(Marker(mv).apply {
        position = geo.last(); title = mv.context.getString(R.string.map_finish); setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    })
    val box = BoundingBox.fromGeoPoints(geo).increaseByScale(1.25f)
    val zoom = { mv.zoomToBoundingBox(box, false, 40) }
    if (mv.width > 0 && mv.height > 0) mv.post { zoom() } else mv.addOnFirstLayoutListener { _, _, _, _, _ -> zoom() }
    mv.invalidate()
}

/** Mehrere Routen übereinander (Fahrtenvergleich); Farben als ARGB-Int */
@Composable
fun RoutesMap(routes: List<Pair<List<TrackPoint>, Int>>, modifier: Modifier = Modifier) {
    val mapView = rememberDarkMapView()
    val key = routes.joinToString { it.first.size.toString() }
    AndroidView(factory = { mapView }, modifier = modifier, update = { mv ->
        if (mv.tag == key) return@AndroidView
        mv.tag = key
        mv.overlays.clear()
        val all = ArrayList<GeoPoint>()
        // in umgekehrter Reihenfolge zeichnen, damit Route A oben liegt
        for ((points, color) in routes.reversed()) {
            if (points.size < 2) continue
            val geo = points.map { GeoPoint(it.lat, it.lon) }
            all += geo
            mv.overlays.add(Polyline(mv).apply {
                setPoints(geo)
                outlinePaint.color = (color and 0x00FFFFFF) or (0x40 shl 24)
                outlinePaint.strokeWidth = 24f
                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                infoWindow = null
            })
            mv.overlays.add(Polyline(mv).apply {
                setPoints(geo)
                outlinePaint.color = color
                outlinePaint.strokeWidth = 9f
                outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                infoWindow = null
            })
        }
        if (all.size >= 2) {
            val box = BoundingBox.fromGeoPoints(all).increaseByScale(1.25f)
            val zoom = { mv.zoomToBoundingBox(box, false, 40) }
            if (mv.width > 0 && mv.height > 0) mv.post { zoom() } else mv.addOnFirstLayoutListener { _, _, _, _, _ -> zoom() }
        }
        mv.invalidate()
    })
}
