package com.example.ui.profile

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.EntrySource
import com.example.data.ReminderRule
import com.example.data.ReminderType
import com.example.data.UserPreferences
import com.example.data.VoidingEntry
import com.example.domain.ReportGenerator
import com.example.domain.StatsCalculator
import com.example.domain.StatsPeriod
import com.example.ui.theme.TextScaleOption
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.UrosnapTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    prefs: UserPreferences,
    entries: List<VoidingEntry>,
    reminders: List<ReminderRule>,
    onSavePatient: (name: String, dob: String, doctor: String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onSetNightHours: (Int, Int) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetAiConsent: (Boolean) -> Unit,
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onSetAutoLockDelay: (Int) -> Unit,
    onSetHideInRecents: (Boolean) -> Unit,
    onAddReminder: (ReminderRule) -> Unit,
    onUpdateReminder: (ReminderRule) -> Unit,
    onToggleReminder: (ReminderRule, Boolean) -> Unit,
    onDeleteReminder: (ReminderRule) -> Unit,
    onImportEntries: (entries: List<VoidingEntry>, invalidRows: Int) -> Unit,
    onClearDemo: () -> Unit,
    onWipeAllData: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ext = UrosnapTheme.extended

    var patientName by remember(prefs.patientName) { mutableStateOf(prefs.patientName) }
    var patientDob by remember(prefs.patientBirthDate) { mutableStateOf(prefs.patientBirthDate) }
    var doctorName by remember(prefs.doctorName) { mutableStateOf(prefs.doctorName) }
    var reportPeriod by remember { mutableStateOf(StatsPeriod.DAYS_30) }
    var isExporting by remember { mutableStateOf(false) }

    var showPinDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderRule?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showWipeConfirm by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            editingReminder = null
            showReminderDialog = true
        } else {
            onNotify("Autorisez les notifications dans les réglages pour recevoir vos rappels.")
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isExporting = true
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    }.orEmpty()
                    ReportGenerator.parseCsvContent(raw)
                }
                if (result.entries.isEmpty() && result.invalidRows == 0) {
                    onNotify("Le fichier CSV sélectionné est vide.")
                } else {
                    onImportEntries(result.entries, result.invalidRows)
                }
            } catch (ex: Exception) {
                onNotify("Erreur import CSV : ${ex.localizedMessage}")
            } finally {
                isExporting = false
            }
        }
    }

    val hasDemo = remember(entries) { entries.any { it.source == EntrySource.DEMO } }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(stringResource(R.string.profile_title), style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "100 % local · Chiffrement matériel Android Keystore · Conforme RGPD",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 1. Medical Reports (PDF & CSV offline)
            item {
                ProfileSectionCard(Icons.Rounded.PictureAsPdf, stringResource(R.string.profile_reports_section)) {
                    Text(
                        "Sélectionnez la période incluse dans le rapport PDF destiné à votre urologue :",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(StatsPeriod.TODAY, StatsPeriod.DAYS_3, StatsPeriod.DAYS_7, StatsPeriod.DAYS_14, StatsPeriod.DAYS_30, StatsPeriod.DAYS_90, StatsPeriod.YEAR_1).forEach { p ->
                            FilterChip(
                                selected = reportPeriod == p,
                                onClick = { reportPeriod = p },
                                label = { Text(p.labelFr) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (isExporting) return@Button
                                isExporting = true
                                scope.launch {
                                    try {
                                        val (s, e) = StatsCalculator.periodBounds(reportPeriod)
                                        val stats = StatsCalculator.compute(entries, s, e, prefs.nightStartHour, prefs.nightEndHour)
                                        val file = withContext(Dispatchers.IO) {
                                            ReportGenerator.generatePdfFile(context, entries, stats, prefs)
                                        }
                                        ReportGenerator.shareFile(context, file, "application/pdf", "Partager le rapport PDF Urosnap")
                                    } catch (ex: Exception) {
                                        onNotify("Erreur export PDF : ${ex.localizedMessage}")
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            enabled = !isExporting,
                            modifier = Modifier
                                .weight(1.2f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_export_pdf_button")
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rapport PDF", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                if (isExporting) return@OutlinedButton
                                isExporting = true
                                scope.launch {
                                    try {
                                        val file = withContext(Dispatchers.IO) {
                                            ReportGenerator.generateCsvFile(context, entries, prefs.nightStartHour, prefs.nightEndHour)
                                        }
                                        ReportGenerator.shareFile(context, file, "text/csv", "Exporter le catalogue CSV (Excel)")
                                    } catch (ex: Exception) {
                                        onNotify("Erreur export CSV : ${ex.localizedMessage}")
                                    } finally {
                                        isExporting = false
                                    }
                                }
                            },
                            enabled = !isExporting,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_export_csv_button")
                        ) {
                            Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export CSV", maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (isExporting) return@OutlinedButton
                            csvImportLauncher.launch(
                                arrayOf(
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "application/csv",
                                    "text/plain"
                                )
                            )
                        },
                        enabled = !isExporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_import_csv_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importer un CSV (sauvegarde locale)", maxLines = 1)
                    }
                    Text(
                        "Fonctionne hors connexion. Le CSV utilise UTF-8 BOM et « ; » pour Excel. Les doublons probables sont ignorés à l’import.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 2. Patient Identity (encrypted locally)
            item {
                ProfileSectionCard(Icons.Rounded.Person, stringResource(R.string.profile_patient_section)) {
                    OutlinedTextField(
                        value = patientName,
                        onValueChange = { patientName = it },
                        label = { Text("Nom et prénom") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = patientDob,
                        onValueChange = { patientDob = it },
                        label = { Text("Date de naissance (JJ/MM/AAAA)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = doctorName,
                        onValueChange = { doctorName = it },
                        label = { Text("Urologue / professionnel de santé") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSavePatient(patientName, patientDob, doctorName)
                            onNotify("Identité enregistrée et chiffrée localement.")
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("Enregistrer (chiffré sur l’appareil)")
                    }
                }
            }

            // 3. Reminders (WorkManager, user-controlled)
            item {
                ProfileSectionCard(Icons.Rounded.Notifications, stringResource(R.string.profile_reminders_section)) {
                    Text(
                        "Aucun protocole médical n’est imposé automatiquement. Vous créez, modifiez ou désactivez librement vos rappels.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    reminders.forEach { rule ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingReminder = rule
                                    showReminderDialog = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rule.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        String.format(Locale.FRANCE, "%02d:%02d · %s", rule.hour, rule.minute, rule.type.labelFr),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        formatDaysOfWeek(rule.daysOfWeek),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingReminder = rule
                                        showReminderDialog = true
                                    },
                                    modifier = Modifier.testTag("reminder_edit_${rule.id}")
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Modifier le rappel", tint = MaterialTheme.colorScheme.primary)
                                }
                                Switch(
                                    checked = rule.enabled,
                                    onCheckedChange = { onToggleReminder(rule, it) }
                                )
                                IconButton(onClick = { onDeleteReminder(rule) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Supprimer le rappel", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                editingReminder = null
                                showReminderDialog = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_add_reminder_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ajouter un rappel")
                    }
                }
            }

            // 4. Appearance & Accessibility
            item {
                ProfileSectionCard(Icons.Rounded.Palette, stringResource(R.string.profile_appearance_section)) {
                    Text("Thème d’affichage", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = prefs.themeMode == ThemeMode.SYSTEM, onClick = { onSetThemeMode(ThemeMode.SYSTEM) }, label = { Text("Système") })
                        FilterChip(selected = prefs.themeMode == ThemeMode.LIGHT, onClick = { onSetThemeMode(ThemeMode.LIGHT) }, label = { Text("Clair") })
                        FilterChip(selected = prefs.themeMode == ThemeMode.DARK, onClick = { onSetThemeMode(ThemeMode.DARK) }, label = { Text("Sombre") })
                    }
                    HorizontalDivider(color = ext.cardBorder)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Taille du texte (accessibilité seniors)", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = prefs.textScale < 1.08f, onClick = { onSetTextScale(TextScaleOption.NORMAL.multiplier) }, label = { Text("Normale") })
                        FilterChip(selected = prefs.textScale in 1.08f..1.22f, onClick = { onSetTextScale(TextScaleOption.LARGE.multiplier) }, label = { Text("Grande") })
                        FilterChip(selected = prefs.textScale > 1.22f, onClick = { onSetTextScale(TextScaleOption.EXTRA_LARGE.multiplier) }, label = { Text("Très grande") })
                    }
                    HorizontalDivider(color = ext.cardBorder)
                    Text("Plage horaire nocturne : ${prefs.nightStartHour}h – ${prefs.nightEndHour}h", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = prefs.nightStartHour == 22 && prefs.nightEndHour == 7, onClick = { onSetNightHours(22, 7) }, label = { Text("22h–7h") })
                        FilterChip(selected = prefs.nightStartHour == 23 && prefs.nightEndHour == 7, onClick = { onSetNightHours(23, 7) }, label = { Text("23h–7h") })
                        FilterChip(selected = prefs.nightStartHour == 21 && prefs.nightEndHour == 6, onClick = { onSetNightHours(21, 6) }, label = { Text("21h–6h") })
                    }
                    HorizontalDivider(color = ext.cardBorder)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Langue / Language", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.appLanguage == "fr",
                            onClick = { onSetLanguage("fr") },
                            label = { Text("Français") },
                            modifier = Modifier.testTag("profile_lang_fr")
                        )
                        FilterChip(
                            selected = prefs.appLanguage == "en",
                            onClick = { onSetLanguage("en") },
                            label = { Text("English") },
                            modifier = Modifier.testTag("profile_lang_en")
                        )
                    }
                }
            }

            // 5. Privacy & Security (RGPD)
            item {
                ProfileSectionCard(Icons.Rounded.PrivacyTip, stringResource(R.string.profile_security_section)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(stringResource(R.string.profile_pin_lock), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (prefs.pinLockEnabled) "Actif (code PIN + empreinte si disponible)" else "Désactivé",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = prefs.pinLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) showPinDialog = true else onDisablePin()
                            }
                        )
                    }

                    if (prefs.pinLockEnabled) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Text("Verrouillage auto en arrière-plan", style = MaterialTheme.typography.labelLarge)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(0 to "Immédiat", 60 to "1 min", 300 to "5 min").forEach { (seconds, label) ->
                                    FilterChip(
                                        selected = prefs.autoLockDelaySeconds == seconds,
                                        onClick = { onSetAutoLockDelay(seconds) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("profile_autolock_$seconds")
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Masquer dans les apps récentes", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Floute l’aperçu et bloque les captures d’écran (FLAG_SECURE)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = prefs.hideInRecents,
                                onCheckedChange = onSetHideInRecents,
                                modifier = Modifier.testTag("profile_hide_recents_switch")
                            )
                        }
                    }

                    HorizontalDivider(color = ext.cardBorder)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text(stringResource(R.string.profile_ai_consent), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Photos supprimées après chaque analyse",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(checked = prefs.aiConsentGranted, onCheckedChange = onSetAiConsent)
                    }

                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.profile_privacy_policy))
                    }

                    if (hasDemo) {
                        OutlinedButton(
                            onClick = {
                                onClearDemo()
                                onNotify("Données de démonstration supprimées.")
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Science, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Effacer les données de démonstration", color = ext.warning)
                        }
                    }

                    Button(
                        onClick = { showWipeConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("profile_wipe_all_button")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.profile_delete_all))
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        SetupPinDialog(
            onDismiss = { showPinDialog = false },
            onSave = { pin ->
                onSetPin(pin)
                showPinDialog = false
                onNotify("Verrouillage par code PIN activé.")
            }
        )
    }

    if (showReminderDialog) {
        ReminderDialog(
            initialRule = editingReminder,
            onDismiss = {
                showReminderDialog = false
                editingReminder = null
            },
            onSave = { rule ->
                if (editingReminder == null) {
                    onAddReminder(rule)
                    onNotify("Rappel programmé.")
                } else {
                    onUpdateReminder(rule)
                    onNotify("Rappel mis à jour.")
                }
                showReminderDialog = false
                editingReminder = null
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            icon = { Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Politique de confidentialité (RGPD)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Stockage 100 % local : vos mesures mictionnelles, observations et identité patient sont stockées uniquement sur votre appareil, sans compte cloud ni sauvegarde automatique.", style = MaterialTheme.typography.bodySmall)
                    Text("• Chiffrement : les observations personnelles et l’identité patient sont chiffrées en AES-256-GCM via Android Keystore.", style = MaterialTheme.typography.bodySmall)
                    Text("• IA & consentement : aucune photo n’est transmise à Google Gemini sans votre autorisation explicite. Les métadonnées EXIF (GPS, appareil) sont supprimées avant envoi, et la photo temporaire est effacée immédiatement après analyse.", style = MaterialTheme.typography.bodySmall)
                    Text("• Aucune publicité : vos données de santé ne sont jamais transmises à des régies publicitaires ni revendues.", style = MaterialTheme.typography.bodySmall)
                    Text("• Vos droits : vous pouvez exporter (PDF/CSV), révoquer le consentement IA ou supprimer intégralement vos données à tout moment.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) { Text("Compris") }
            }
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Tout supprimer définitivement ?") },
            text = { Text("Toutes vos mesures, rappels, préférences et votre identité locale seront effacés immédiatement. Cette action est irréversible.") },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeConfirm = false
                        onWipeAllData()
                        onNotify("Toutes les données personnelles ont été supprimées.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Supprimer tout") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}

@Composable
private fun ProfileSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, UrosnapTheme.extended.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            content()
        }
    }
}

@Composable
private fun SetupPinDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    val valid = pin1.length == 4 && pin1 == pin2

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Définir un code PIN à 4 chiffres") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { pin1 = it.filter(Char::isDigit).take(4) },
                    label = { Text("Nouveau code PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { pin2 = it.filter(Char::isDigit).take(4) },
                    label = { Text("Confirmer le code PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                if (pin2.length == 4 && pin1 != pin2) {
                    Text("Les deux codes ne correspondent pas.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(pin1) }, enabled = valid) { Text("Activer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

private val WEEK_DAYS_ORDERED = listOf(
    Calendar.MONDAY to "Lun",
    Calendar.TUESDAY to "Mar",
    Calendar.WEDNESDAY to "Mer",
    Calendar.THURSDAY to "Jeu",
    Calendar.FRIDAY to "Ven",
    Calendar.SATURDAY to "Sam",
    Calendar.SUNDAY to "Dim"
)

private fun formatDaysOfWeek(days: Set<Int>): String {
    if (days.isEmpty() || days.size >= 7) return "Tous les jours"
    return WEEK_DAYS_ORDERED
        .filter { (calDay, _) -> calDay in days }
        .joinToString(", ") { (_, label) -> label }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderDialog(
    initialRule: ReminderRule?,
    onDismiss: () -> Unit,
    onSave: (ReminderRule) -> Unit
) {
    val context = LocalContext.current
    var type by remember(initialRule) { mutableStateOf(initialRule?.type ?: ReminderType.VOIDING) }
    var label by remember(initialRule) { mutableStateOf(initialRule?.label ?: type.labelFr) }
    var message by remember(initialRule) { mutableStateOf(initialRule?.message ?: type.defaultMessage) }
    var hour by remember(initialRule) { mutableStateOf(initialRule?.hour ?: 9) }
    var minute by remember(initialRule) { mutableStateOf(initialRule?.minute ?: 0) }
    var selectedDays by remember(initialRule) { mutableStateOf(initialRule?.daysOfWeek ?: emptySet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialRule == null) "Nouveau rappel" else "Modifier le rappel") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ReminderType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                type = t
                                if (initialRule == null) {
                                    label = t.labelFr
                                    message = t.defaultMessage
                                }
                            },
                            label = { Text(t.labelFr, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Titre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                hour = h
                                minute = m
                            },
                            hour,
                            minute,
                            true
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(String.format(Locale.FRANCE, "Heure choisie : %02d:%02d", hour, minute))
                }
                Text(
                    "Jours actifs : ${formatDaysOfWeek(selectedDays)}",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WEEK_DAYS_ORDERED.forEach { (calDay, shortLabel) ->
                        val isSelected = calDay in selectedDays
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedDays = if (isSelected) selectedDays - calDay else selectedDays + calDay
                            },
                            label = { Text(shortLabel, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("reminder_day_$calDay")
                        )
                    }
                }
                if (selectedDays.isNotEmpty()) {
                    TextButton(onClick = { selectedDays = emptySet() }) {
                        Text("Répéter tous les jours")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalizedDays = if (selectedDays.size >= 7) emptySet() else selectedDays
                    onSave(
                        (initialRule ?: ReminderRule(type = type, label = type.labelFr, message = type.defaultMessage, hour = hour, minute = minute))
                            .copy(
                                type = type,
                                label = label.trim().ifEmpty { type.labelFr },
                                message = message.trim().ifEmpty { type.defaultMessage },
                                hour = hour,
                                minute = minute,
                                daysOfWeek = normalizedDays,
                                enabled = initialRule?.enabled ?: true
                            )
                    )
                },
                modifier = Modifier.testTag("reminder_save_button")
            ) { Text(if (initialRule == null) "Créer" else "Enregistrer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
