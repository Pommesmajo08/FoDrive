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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.booleanResource
import de.fodrive.app.util.Backup
import kotlinx.coroutines.launch
import de.fodrive.app.R
import de.fodrive.app.data.Graph
import de.fodrive.app.ui.theme.RacingFont
import de.fodrive.app.ui.theme.Red
import de.fodrive.app.ui.theme.RedDeep
import de.fodrive.app.ui.theme.Surface2
import de.fodrive.app.util.Fmt
import de.fodrive.app.util.Lang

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
        ScreenTitle(stringResource(R.string.tab_settings))

        SectionCard(stringResource(R.string.settings_section_language)) {
            LanguagePicker(selected = s.language) { code -> repo.update { it.copy(language = code) } }
        }

        SectionCard(stringResource(R.string.settings_section_display)) {
            SwitchRow(stringResource(R.string.settings_mph), stringResource(R.string.settings_mph_sub), s.useMph) { v -> repo.update { it.copy(useMph = v) } }
            SwitchRow(stringResource(R.string.settings_screen_on), stringResource(R.string.settings_screen_on_sub), s.keepScreenOn) { v -> repo.update { it.copy(keepScreenOn = v) } }
        }

        SectionCard(stringResource(R.string.settings_section_speed)) {
            NumberField(stringResource(R.string.settings_speed_limit), s.speedLimitKmh.toString()) { txt ->
                txt.toIntOrNull()?.let { v -> repo.update { it.copy(speedLimitKmh = v.coerceIn(0, 400)) } }
            }
            SwitchRow(stringResource(R.string.settings_alert), stringResource(R.string.settings_alert_sub), s.alertSound) { v -> repo.update { it.copy(alertSound = v) } }
            Text(
                stringResource(R.string.settings_speed_note),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (booleanResource(R.bool.has_android_auto)) {
            SectionCard(stringResource(R.string.settings_section_car)) {
                SwitchRow(
                    stringResource(R.string.settings_auto_start), stringResource(R.string.settings_auto_start_sub), s.autoStartCar,
                ) { v -> repo.update { it.copy(autoStartCar = v) } }
            }
        }

        SectionCard(stringResource(R.string.settings_section_vehicle)) {
            NumberField(stringResource(R.string.settings_consumption), Fmt.decimalInput(s.consumptionL100)) { txt ->
                txt.replace(',', '.').toDoubleOrNull()?.let { v -> repo.update { it.copy(consumptionL100 = v.coerceIn(0.0, 50.0)) } }
            }
            NumberField(stringResource(R.string.settings_fuel_price), Fmt.decimalInput(s.fuelPrice)) { txt ->
                txt.replace(',', '.').toDoubleOrNull()?.let { v -> repo.update { it.copy(fuelPrice = v.coerceIn(0.0, 10.0)) } }
            }
        }

        BackupSection()

        SectionCard(stringResource(R.string.settings_section_howto)) {
            Text(
                stringResource(R.string.settings_howto),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Backup erstellen / wiederherstellen über den System-Dateiauswahldialog */
@Composable
private fun BackupSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    fun run(block: suspend () -> String) {
        busy = true
        status = ctx.getString(R.string.backup_working)
        scope.launch {
            status = try { block() } catch (e: Exception) { ctx.getString(R.string.backup_failed) }
            busy = false
        }
    }

    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) run { ctx.getString(R.string.backup_done, Backup.export(ctx, uri).trips) }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run {
            val r = Backup.import(ctx, uri)
            ctx.getString(R.string.restore_done, r.trips, r.skipped)
        }
    }

    SectionCard(stringResource(R.string.settings_section_backup)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionPill(stringResource(R.string.backup_create), Icons.Filled.Backup, filled = true, enabled = !busy, modifier = Modifier.weight(1f)) {
                createLauncher.launch(Backup.suggestedFileName())
            }
            ActionPill(stringResource(R.string.backup_restore), Icons.Filled.Restore, filled = false, enabled = !busy, modifier = Modifier.weight(1f)) {
                openLauncher.launch(arrayOf("*/*"))
            }
        }
        status?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = if (busy) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        }
        Text(
            stringResource(R.string.backup_note),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ActionPill(label: String, icon: ImageVector, filled: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .height(52.dp)
            .clip(shape)
            .background(
                if (filled) Brush.horizontalGradient(listOf(RedDeep, Red))
                else Brush.verticalGradient(listOf(Surface2, Color(0xFF131318)))
            )
            .border(1.dp, if (filled) Color.White.copy(alpha = 0.22f) else Red.copy(alpha = 0.45f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        FitText(label.uppercase(), maxSize = 13f, letterSpacingEm = 0.06f, color = Color.White.copy(alpha = if (enabled) 1f else 0.4f))
    }
}

/** Sprachauswahl als Pills im Racing-Stil (3 pro Zeile) */
@Composable
private fun LanguagePicker(selected: String, onSelect: (String) -> Unit) {
    val systemLabel = stringResource(R.string.language_system)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Lang.options.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (code, name) ->
                    LanguagePill(
                        label = if (code.isEmpty()) systemLabel else name,
                        selected = code == selected,
                        modifier = Modifier.weight(1f),
                    ) { if (code != selected) onSelect(code) }
                }
                repeat(3 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun LanguagePill(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .height(44.dp)
            .clip(shape)
            .background(
                if (selected) Brush.horizontalGradient(listOf(RedDeep, Red))
                else Brush.verticalGradient(listOf(Surface2, Color(0xFF131318)))
            )
            .border(1.dp, if (selected) Color.White.copy(alpha = 0.22f) else Red.copy(alpha = 0.25f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        FitText(
            label.uppercase(), maxSize = 13f, letterSpacingEm = 0.08f,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        )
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
