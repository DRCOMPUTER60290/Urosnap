package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.EntrySource
import com.example.data.VoidingEntry
import com.example.domain.DuplicateDetector
import com.example.domain.StatsCalculator
import com.example.ui.theme.UrosnapTheme
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun DemoBanner(
    onClearDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = UrosnapTheme.extended
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("demo_banner"),
        shape = MaterialTheme.shapes.medium,
        color = ext.warningContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = null,
                    tint = ext.warning,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.demo_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = ext.warning
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.demo_banner_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onClearDemo,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("clear_demo_button"),
                border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ext.warning)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.demo_banner_clear))
            }
        }
    }
}

@Composable
fun MedicalDisclaimerPill(
    modifier: Modifier = Modifier,
    text: String = stringResource(R.string.medical_disclaimer_short)
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, UrosnapTheme.extended.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, UrosnapTheme.extended.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoidingEntryCard(
    entry: VoidingEntry,
    isDuplicate: Boolean,
    isNight: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = UrosnapTheme.extended
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("entry_card_${entry.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isDuplicate || entry.hasUncertainty) 1.5.dp else 1.dp,
            color = when {
                isDuplicate -> ext.warning
                entry.hasUncertainty -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                else -> ext.cardBorder
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isNight) ext.nightContainer else MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isNight) Icons.Rounded.Bedtime else Icons.Rounded.WaterDrop,
                            contentDescription = if (isNight) "Nuit" else "Jour",
                            tint = if (isNight) ext.night else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "${StatsCalculator.formatDate(entry.timestampMillis)} · ${StatsCalculator.formatTime(entry.timestampMillis)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isNight) "Nuit" else "Jour",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNight) ext.night else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entry.source == EntrySource.DEMO) {
                                SmallTag(
                                    text = "Démo",
                                    color = ext.warning,
                                    bg = ext.warningContainer
                                )
                            } else if (entry.source == EntrySource.AI_SCAN) {
                                SmallTag(
                                    text = "Scan IA",
                                    color = MaterialTheme.colorScheme.secondary,
                                    bg = MaterialTheme.colorScheme.secondaryContainer
                                )
                            }
                        }
                    }
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_entry_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_entry_${entry.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (isDuplicate || entry.hasUncertainty) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isDuplicate) {
                        SmallTag(
                            text = stringResource(R.string.catalog_duplicate_warning),
                            color = ext.warning,
                            bg = ext.warningContainer
                        )
                    }
                    if (entry.hasUncertainty) {
                        SmallTag(
                            text = "Lecture à vérifier",
                            color = MaterialTheme.colorScheme.error,
                            bg = MaterialTheme.colorScheme.errorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStat("Uriné", StatsCalculator.formatMl(entry.voidedVolumeMl), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                MiniStat("RPM", StatsCalculator.formatMl(entry.pvrMl), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                MiniStat("Sondage", StatsCalculator.formatMl(entry.catheterVolumeMl), ext.night, Modifier.weight(1f))
                MiniStat("Boisson", StatsCalculator.formatMl(entry.fluidIntakeMl), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            }

            val tags = buildList {
                if (!entry.drinkType.isNullOrBlank()) add(entry.drinkType)
                if (entry.urgency == true) add("Envie urgente")
                if (entry.leak == true) add("Fuite urinaire")
                if ((entry.painScore ?: 0) > 0) add("Douleur ${entry.painScore}/10")
            }
            if (tags.isNotEmpty() || !entry.notes.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = ext.cardBorder)
                Spacer(modifier = Modifier.height(8.dp))
                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tags.forEach { t ->
                            val isLeak = t.contains("Fuite")
                            SmallTag(
                                text = t,
                                color = if (isLeak) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                bg = if (isLeak) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    }
                }
                if (!entry.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entry.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (value == "—") MaterialTheme.colorScheme.onSurfaceVariant else color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SmallTag(text: String, color: Color, bg: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryEditorDialog(
    initialEntry: VoidingEntry?,
    existingEntries: List<VoidingEntry>,
    onDismiss: () -> Unit,
    onSave: (VoidingEntry) -> Unit
) {
    val context = LocalContext.current
    val initialCal = remember(initialEntry) {
        Calendar.getInstance().apply {
            timeInMillis = initialEntry?.timestampMillis ?: System.currentTimeMillis()
        }
    }

    var timestampMillis by remember(initialEntry) {
        mutableStateOf(initialEntry?.timestampMillis ?: System.currentTimeMillis())
    }
    var voidedText by remember(initialEntry) { mutableStateOf(initialEntry?.voidedVolumeMl?.toString().orEmpty()) }
    var pvrText by remember(initialEntry) { mutableStateOf(initialEntry?.pvrMl?.toString().orEmpty()) }
    var catheterText by remember(initialEntry) { mutableStateOf(initialEntry?.catheterVolumeMl?.toString().orEmpty()) }
    var intakeText by remember(initialEntry) { mutableStateOf(initialEntry?.fluidIntakeMl?.toString().orEmpty()) }
    var drinkType by remember(initialEntry) { mutableStateOf(initialEntry?.drinkType.orEmpty()) }
    var urgency by remember(initialEntry) { mutableStateOf(initialEntry?.urgency) }
    var leak by remember(initialEntry) { mutableStateOf(initialEntry?.leak) }
    var painSpecified by remember(initialEntry) { mutableStateOf(initialEntry?.painScore != null) }
    var painScore by remember(initialEntry) { mutableStateOf(initialEntry?.painScore?.toFloat() ?: 0f) }
    var notes by remember(initialEntry) { mutableStateOf(initialEntry?.notes.orEmpty()) }
    var showDuplicateConfirm by remember { mutableStateOf(false) }

    val drinkOptions = listOf("Eau", "Café", "Thé", "Tisane", "Jus", "Autre")

    fun buildCandidate(): VoidingEntry = VoidingEntry(
        id = initialEntry?.id ?: 0L,
        timestampMillis = timestampMillis,
        fluidIntakeMl = intakeText.trim().toIntOrNull(),
        drinkType = drinkType.trim().takeIf { it.isNotEmpty() },
        voidedVolumeMl = voidedText.trim().toIntOrNull(),
        pvrMl = pvrText.trim().toIntOrNull(),
        catheterVolumeMl = catheterText.trim().toIntOrNull(),
        urgency = urgency,
        leak = leak,
        painScore = if (painSpecified) painScore.roundToInt() else null,
        notes = notes.trim().takeIf { it.isNotEmpty() },
        source = initialEntry?.source ?: EntrySource.MANUAL,
        hasUncertainty = false,
        createdAtMillis = initialEntry?.createdAtMillis ?: System.currentTimeMillis()
    )

    val canSave = listOf(voidedText, pvrText, catheterText, intakeText).any { it.isNotBlank() } ||
        urgency != null || leak != null || notes.isNotBlank()

    if (showDuplicateConfirm) {
        AlertDialog(
            onDismissRequest = { showDuplicateConfirm = false },
            icon = { Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = UrosnapTheme.extended.warning) },
            title = { Text("Doublon potentiel") },
            text = { Text("Une mesure très similaire existe déjà dans une fenêtre de 5 minutes. Souhaitez-vous quand même l’enregistrer ?") },
            confirmButton = {
                Button(onClick = {
                    showDuplicateConfirm = false
                    onSave(buildCandidate())
                }) { Text("Enregistrer quand même") }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateConfirm = false }) { Text("Vérifier") }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialEntry == null) "Nouvelle mesure" else "Modifier la mesure",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Tous les champs non indispensables sont facultatifs. Laissez vide si non mesuré (≠ 0).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        cal.set(y, m, d)
                                        timestampMillis = cal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(StatsCalculator.formatDate(timestampMillis))
                        }
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
                                TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        cal.set(Calendar.HOUR_OF_DAY, h)
                                        cal.set(Calendar.MINUTE, min)
                                        timestampMillis = cal.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(StatsCalculator.formatTime(timestampMillis))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumericField("Volume uriné (mL)", voidedText, { voidedText = it }, Modifier.weight(1f), "editor_voided_input")
                        NumericField("RPM (mL)", pvrText, { pvrText = it }, Modifier.weight(1f), "editor_pvr_input")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NumericField("Sondage (mL)", catheterText, { catheterText = it }, Modifier.weight(1f), "editor_catheter_input")
                        NumericField("Boissons (mL)", intakeText, { intakeText = it }, Modifier.weight(1f), "editor_intake_input")
                    }

                    Text("Type de boisson (optionnel)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        drinkOptions.forEach { option ->
                            FilterChip(
                                selected = drinkType == option,
                                onClick = { drinkType = if (drinkType == option) "" else option },
                                label = { Text(option) }
                            )
                        }
                    }

                    TriStateToggle("Envie urgente d’uriner", urgency) { urgency = it }
                    TriStateToggle("Fuite urinaire", leak) { leak = it }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Douleur ou gêne", style = MaterialTheme.typography.labelLarge)
                            TextButton(onClick = { painSpecified = !painSpecified }) {
                                Text(if (painSpecified) "${painScore.roundToInt()} / 10 · Effacer" else "Renseigner")
                            }
                        }
                        if (painSpecified) {
                            Slider(
                                value = painScore,
                                onValueChange = { painScore = it },
                                valueRange = 0f..10f,
                                steps = 9
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Observations personnelles (chiffrées localement)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_notes_input"),
                        minLines = 2,
                        maxLines = 4
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) { Text(stringResource(R.string.action_cancel)) }
                    Button(
                        onClick = {
                            val candidate = buildCandidate()
                            if (DuplicateDetector.hasPotentialDuplicate(candidate, existingEntries) != null) {
                                showDuplicateConfirm = true
                            } else {
                                onSave(candidate)
                            }
                        },
                        enabled = canSave,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("editor_save_button")
                    ) { Text(stringResource(R.string.action_save)) }
                }
            }
        }
    }
}

@Composable
private fun NumericField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onChange(raw.filter { it.isDigit() }.take(5)) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = { Text("—") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.testTag(tag)
    )
}

@Composable
private fun TriStateToggle(
    label: String,
    value: Boolean?,
    onSelect: (Boolean?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = value == null, onClick = { onSelect(null) }, label = { Text("Non renseigné") })
            FilterChip(selected = value == false, onClick = { onSelect(false) }, label = { Text("Non") })
            FilterChip(selected = value == true, onClick = { onSelect(true) }, label = { Text("Oui") })
        }
    }
}

@Composable
fun StatusEmptyCard(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, UrosnapTheme.extended.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun ErrorBanner(
    message: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.action_retry))
                }
            }
        }
    }
}
