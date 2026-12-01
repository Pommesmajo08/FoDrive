package de.fodrive.app.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/**
 * App-Sprache. Gewählt wird in den Einstellungen ("" = Systemsprache).
 * Activity und Service wrappen ihren Context in [wrap]; Android Auto nutzt [Res].
 */
object Lang {
    /** Sprachcode → Anzeigename (immer in der eigenen Sprache) */
    val options: List<Pair<String, String>> = listOf(
        "" to "",            // Systemsprache – Name kommt aus den Ressourcen
        "de" to "Deutsch",
        "en" to "English",
        "fr" to "Français",
        "es" to "Español",
        "it" to "Italiano",
    )

    private val supported = options.map { it.first }.filter { it.isNotEmpty() }.toSet()

    /** Aktuell gewählter Code ("" = System) – wird von SettingsRepo gesetzt */
    @Volatile
    var code: String = ""
        internal set

    /** Effektives Locale für Texte und Zahlenformate */
    val locale: Locale
        get() = localeFor(code)

    fun localeFor(code: String): Locale {
        if (code.isNotEmpty()) return Locale.forLanguageTag(code)
        val sys = Resources.getSystem().configuration.locales[0]
        // Nicht unterstützte Systemsprache → Englisch (entspricht den Default-Ressourcen)
        return if (sys.language in supported) sys else Locale.ENGLISH
    }

    /** Context mit der gewählten Sprache */
    fun wrap(base: Context, code: String = this.code): Context {
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(localeFor(code))
        return base.createConfigurationContext(cfg)
    }

    /** Lokalisierte Strings für Contexts, die man nicht selbst erzeugt (z. B. CarContext); passt sich Sprachwechseln an */
    class Res(private val base: Context) {
        private var ctx: Context? = null
        private var ctxCode: String? = null

        private fun ctx(): Context {
            val c = code
            if (c != ctxCode || ctx == null) {
                ctx = wrap(base, c)
                ctxCode = c
            }
            return ctx!!
        }

        fun str(id: Int): String = ctx().getString(id)
        fun str(id: Int, vararg args: Any): String = ctx().getString(id, *args)
    }
}
