package de.fodrive.app.data

import android.content.Context
import de.fodrive.app.util.Lang
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val useMph: Boolean = false,
    /** 0 = aus */
    val speedLimitKmh: Int = 0,
    val alertSound: Boolean = true,
    val keepScreenOn: Boolean = true,
    val consumptionL100: Double = 7.0,
    val fuelPrice: Double = 1.75,
    /** "" = Systemsprache, sonst Sprachcode (de, en, fr, …) */
    val language: String = "",
    /** Nur Variante "full": Aufnahme automatisch starten, wenn FoDrive in Android Auto geöffnet wird */
    val autoStartCar: Boolean = false,
)

class SettingsRepo(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _flow = MutableStateFlow(load())
    val flow: StateFlow<AppSettings> = _flow.asStateFlow()
    val current: AppSettings get() = _flow.value

    private fun load() = AppSettings(
        useMph = prefs.getBoolean("useMph", false),
        speedLimitKmh = prefs.getInt("speedLimitKmh", 0),
        alertSound = prefs.getBoolean("alertSound", true),
        keepScreenOn = prefs.getBoolean("keepScreenOn", true),
        consumptionL100 = prefs.getString("consumption", null)?.toDoubleOrNull() ?: 7.0,
        fuelPrice = prefs.getString("fuelPrice", null)?.toDoubleOrNull() ?: 1.75,
        language = prefs.getString("language", null) ?: "",
        autoStartCar = prefs.getBoolean("autoStartCar", false),
    ).also { Lang.code = it.language }

    fun update(block: (AppSettings) -> AppSettings) {
        val s = block(current)
        prefs.edit()
            .putBoolean("useMph", s.useMph)
            .putInt("speedLimitKmh", s.speedLimitKmh)
            .putBoolean("alertSound", s.alertSound)
            .putBoolean("keepScreenOn", s.keepScreenOn)
            .putString("consumption", s.consumptionL100.toString())
            .putString("fuelPrice", s.fuelPrice.toString())
            .putString("language", s.language)
            .putBoolean("autoStartCar", s.autoStartCar)
            .apply()
        Lang.code = s.language
        _flow.value = s
    }
}

/** Einfacher Service-Locator */
object Graph {
    lateinit var db: AppDatabase
        private set
    lateinit var settings: SettingsRepo
        private set

    fun init(context: Context) {
        db = AppDatabase.create(context)
        settings = SettingsRepo(context)
    }
}
