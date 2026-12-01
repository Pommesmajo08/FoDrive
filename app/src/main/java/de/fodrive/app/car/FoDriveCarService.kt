package de.fodrive.app.car

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

/** Einstiegspunkt für Android Auto */
class FoDriveCarService : CarAppService() {
    // Private App: alle Hosts (Android Auto, Desktop Head Unit) zulassen
    override fun createHostValidator(): HostValidator = HostValidator.ALLOW_ALL_HOSTS_VALIDATOR

    override fun onCreateSession(): Session = FoDriveSession()
}

class FoDriveSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen = DashboardScreen(carContext)
}
