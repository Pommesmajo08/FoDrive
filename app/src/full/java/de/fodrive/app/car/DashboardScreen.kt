package de.fodrive.app.car

import android.Manifest
import android.content.pm.PackageManager
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import de.fodrive.app.R
import de.fodrive.app.data.Graph
import de.fodrive.app.util.Lang
import de.fodrive.app.tracking.LiveState
import de.fodrive.app.tracking.TrackingService
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Vollbild-Dashboard für Android Auto mit Start/Stopp-Schaltfläche */
class DashboardScreen(carContext: CarContext) : Screen(carContext), DefaultLifecycleObserver {

    private val res = Lang.Res(carContext)
    private val renderer = DashboardRenderer(carContext) { toggleRecording() }

    /** true, wenn diese Sitzung die Aufnahme per Auto-Start begonnen hat → beim Trennen wieder beenden */
    private var autoStarted = false

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(renderer)
        maybeAutoStart()
        // Schaltfläche aktualisieren, wenn die Aufnahme (auch vom Handy aus) startet/stoppt
        lifecycleScope.launch {
            LiveState.state.map { it.recording }.distinctUntilChanged().drop(1).collect { invalidate() }
        }
        lifecycleScope.launch {
            Graph.settings.flow.map { it.language }.distinctUntilChanged().drop(1).collect { invalidate() }
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        renderer.stop()
        // Android Auto wurde getrennt → automatisch gestartete Fahrt beenden
        if (autoStarted && LiveState.state.value.recording) TrackingService.stop(carContext)
    }

    private fun maybeAutoStart() {
        if (!Graph.settings.current.autoStartCar || LiveState.state.value.recording) return
        val granted = ContextCompat.checkSelfPermission(carContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return
        try {
            TrackingService.start(carContext)
            autoStarted = true
            toast(res.str(R.string.car_auto_started))
        } catch (e: Exception) {
            toast(res.str(R.string.car_start_failed))
        }
    }

    override fun onGetTemplate(): Template {
        val recording = LiveState.state.value.recording
        val toggle = Action.Builder()
            .setTitle(res.str(if (recording) R.string.car_stop else R.string.car_start))
            .setIcon(
                CarIcon.Builder(
                    IconCompat.createWithResource(carContext, if (recording) R.drawable.ic_car_stop else R.drawable.ic_car_play)
                ).build()
            )
            .setOnClickListener { toggleRecording() }
            .build()
        return NavigationTemplate.Builder()
            .setActionStrip(ActionStrip.Builder().addAction(toggle).build())
            .build()
    }

    private fun toggleRecording() {
        // Manuelle Bedienung hat Vorrang vor dem Auto-Stopp
        autoStarted = false
        if (LiveState.state.value.recording) {
            TrackingService.stop(carContext)
            return
        }
        val granted = ContextCompat.checkSelfPermission(carContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            startService()
            return
        }
        try {
            carContext.requestPermissions(
                listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            ) { grantedList, _ ->
                if (Manifest.permission.ACCESS_FINE_LOCATION in grantedList) startService()
                else toast(res.str(R.string.car_no_permission))
            }
        } catch (e: Exception) {
            toast(res.str(R.string.car_open_phone))
        }
    }

    private fun startService() {
        try {
            TrackingService.start(carContext)
        } catch (e: Exception) {
            toast(res.str(R.string.car_start_failed))
        }
    }

    private fun toast(text: String) = CarToast.makeText(carContext, text, CarToast.LENGTH_LONG).show()
}
