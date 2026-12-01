package de.fodrive.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.fodrive.app.data.Graph

@Composable
fun SettingsScreen() {
    val s by Graph.settings.flow.collectAsStateWithLifecycle()
    val repo = Graph.settings

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle("Einstellungen")

        SectionCard("Anzeige") {
            SwitchRow("Meilen / mph verwenden", "Statt km und km/h", s.useMph) { v -> repo.update { it.copy(useMph = v) } }
            SwitchRow("Bildschirm anlassen", "Während einer Aufzeichnung", s.keepScreenOn) { v -> repo.update { it.copy(keepScreenOn = v) } }
        }

        SectionCard("Tempo-Warnung") {
            NumberField("Geschwindigkeitslimit (km/h, 0 = aus)", s.speedLimitKmh.toString()) { txt ->
                txt.toIntOrNull()?.let { v -> repo.update { it.copy(speedLimitKmh = v.coerceIn(0, 400)) } }
            }
            SwitchRow("Warnton", "Piept, wenn das Limit überschritten wird", s.alertSound) { v -> repo.update { it.copy(alertSound = v) } }
            Text(
                "Änderungen gelten ab der nächsten Fahrt. Zeit über dem Limit fließt in die Fahrstil-Bewertung ein.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionCard("Fahrzeug & Kosten") {
            NumberField("Verbrauch (l/100 km)", s.consumptionL100.toString().replace('.', ',')) { txt ->
                txt.replace(',', '.').toDoubleOrNull()?.let { v -> repo.update { it.copy(consumptionL100 = v.coerceIn(0.0, 50.0)) } }
            }
            NumberField("Spritpreis (€/l)", s.fuelPrice.toString().replace('.', ',')) { txt ->
                txt.replace(',', '.').toDoubleOrNull()?.let { v -> repo.update { it.copy(fuelPrice = v.coerceIn(0.0, 10.0)) } }
            }
        }

        SectionCard("So funktioniert's") {
            Text(
                "• G-Kräfte: Das Handy erkennt seine Lage über die Schwerkraft. Die Fahrtrichtung wird in den ersten " +
                    "Beschleunigungs- und Bremsvorgängen automatisch gelernt – die Halterung ist also egal, sie sollte nur fest sein.\n" +
                    "• 0–50 / 0–100: Wird automatisch gemessen, wenn du aus dem Stand zügig beschleunigst.\n" +
                    "• Fahrstil: Startet bei 100 Punkten; starke Brems-, Beschleunigungs- und Kurvenmanöver sowie " +
                    "Zeit über dem Limit ziehen Punkte ab (relativ zur gefahrenen Strecke).\n" +
                    "• Die Aufzeichnung läuft auch bei ausgeschaltetem Bildschirm weiter. Bei aggressivem Energiesparmodus " +
                    "ggf. die Akku-Optimierung für FoDrive deaktivieren.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun NumberField(label: String, initial: String, onValid: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it; onValid(it) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}
