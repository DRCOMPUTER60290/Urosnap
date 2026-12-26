package com.example.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EntrySource
import com.example.data.VoidingEntry
import com.example.domain.StatsCalculator
import com.example.domain.StatsPeriod
import com.example.ui.components.DemoBanner
import com.example.ui.components.MedicalDisclaimerPill
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusEmptyCard
import com.example.ui.components.VoidingEntryCard
import com.example.ui.theme.UrosnapTheme

@Composable
fun DashboardScreen(
    entries: List<VoidingEntry>,
    nightStartHour: Int,
    nightEndHour: Int,
    onOpenScanner: () -> Unit,
    onOpenManualEntry: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenCatalog: () -> Unit,
    onEditEntry: (VoidingEntry) -> Unit,
    onDeleteEntry: (VoidingEntry) -> Unit,
    onClearDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasDemo = remember(entries) { entries.any { it.source == EntrySource.DEMO } }
    val todayStats = remember(entries, nightStartHour, nightEndHour) {
        val (s, e) = StatsCalculator.periodBounds(StatsPeriod.TODAY)
        StatsCalculator.compute(entries, s, e, nightStartHour, nightEndHour)
    }
    val ext = UrosnapTheme.extended

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.urosnap_icon_mark),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Urosnap",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${stringResource(R.string.dashboard_greeting)} · ${StatsCalculator.formatShortDate(System.currentTimeMillis())}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = onOpenAssistant,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.testTag("dashboard_assistant_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = stringResource(R.string.dashboard_quick_assistant),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "IA",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (hasDemo) {
                item {
                    DemoBanner(onClearDemo = onClearDemo)
                }
            }

            // Hero Quick-Action Card (Primary Scan CTA + Manual + Assistant)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Suivi aujourd’hui",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${todayStats.totalVoids} miction${if (todayStats.totalVoids > 1) "s" else ""}",
                                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    val heroVolumeSummary = when {
                                        todayStats.voidedMeasureCount == 0 && todayStats.catheterMeasureCount > 0 ->
                                            "Total sondé : ${StatsCalculator.formatMl(todayStats.totalCatheterMl)}"
                                        todayStats.catheterMeasureCount > 0 ->
                                            "Total évacué : ${StatsCalculator.formatMl(todayStats.totalEvacuatedMl)}"
                                        else ->
                                            "Total uriné : ${StatsCalculator.formatMl(todayStats.totalVoidedMl)}"
                                    }
                                    Text(
                                        text = "${todayStats.nightVoids} nocturne${if (todayStats.nightVoids > 1) "s" else ""} · $heroVolumeSummary",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WaterDrop,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onOpenScanner,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("dashboard_scan_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.dashboard_quick_scan_short),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenManualEntry,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("dashboard_manual_button"),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.dashboard_quick_manual_short),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Missing vs zero explanation legend
            item {
                Text(
                    text = stringResource(R.string.dashboard_legend_missing),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // All requested daily KPIs
            item {
                SectionHeader(title = "Indicateurs du jour")
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = stringResource(R.string.dashboard_voids_today),
                        value = "${todayStats.totalVoids}",
                        subtitle = "${todayStats.dayVoids} jour",
                        icon = Icons.Rounded.WaterDrop,
                        tint = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.dashboard_night_voids),
                        value = "${todayStats.nightVoids}",
                        subtitle = "${nightStartHour}h–${nightEndHour}h",
                        icon = Icons.Rounded.Bedtime,
                        tint = ext.night,
                        containerColor = ext.nightContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (todayStats.catheterMeasureCount > 0 && todayStats.voidedMeasureCount == 0) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = stringResource(R.string.dashboard_total_catheter),
                            value = StatsCalculator.formatMl(todayStats.totalCatheterMl),
                            subtitle = "n = ${todayStats.catheterMeasureCount}",
                            icon = Icons.Rounded.Opacity,
                            tint = ext.night,
                            containerColor = ext.nightContainer,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = stringResource(R.string.dashboard_avg_catheter),
                            value = StatsCalculator.formatMl(todayStats.avgCatheterMl),
                            subtitle = "par sondage",
                            icon = Icons.Rounded.Speed,
                            tint = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                val voidSub = if (todayStats.voidedMeasureCount == 0 && todayStats.catheterMeasureCount > 0) {
                    "hors sondage"
                } else {
                    "n = ${todayStats.voidedMeasureCount}"
                }
                val avgVoidSub = if (todayStats.voidedMeasureCount == 0 && todayStats.catheterMeasureCount > 0) {
                    "hors sondage"
                } else {
                    "par miction"
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = stringResource(R.string.dashboard_total_volume),
                        value = StatsCalculator.formatMl(todayStats.totalVoidedMl),
                        subtitle = voidSub,
                        icon = Icons.Rounded.Opacity,
                        tint = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.dashboard_avg_volume),
                        value = StatsCalculator.formatMl(todayStats.avgVoidedMl),
                        subtitle = avgVoidSub,
                        icon = Icons.Rounded.Speed,
                        tint = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (todayStats.catheterMeasureCount > 0 && todayStats.voidedMeasureCount > 0) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = stringResource(R.string.dashboard_total_catheter),
                            value = StatsCalculator.formatMl(todayStats.totalCatheterMl),
                            subtitle = "n = ${todayStats.catheterMeasureCount}",
                            icon = Icons.Rounded.Opacity,
                            tint = ext.night,
                            containerColor = ext.nightContainer,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = stringResource(R.string.dashboard_avg_catheter),
                            value = StatsCalculator.formatMl(todayStats.avgCatheterMl),
                            subtitle = "évacué : ${StatsCalculator.formatMl(todayStats.totalEvacuatedMl)}",
                            icon = Icons.Rounded.Speed,
                            tint = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = stringResource(R.string.dashboard_intake_volume),
                        value = StatsCalculator.formatMl(todayStats.totalIntakeMl),
                        subtitle = "n = ${todayStats.intakeMeasureCount}",
                        icon = Icons.Rounded.LocalDrink,
                        tint = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.dashboard_avg_pvr),
                        value = StatsCalculator.formatMl(todayStats.avgPvrMl),
                        subtitle = "n = ${todayStats.pvrMeasureCount}",
                        icon = Icons.Rounded.Straighten,
                        tint = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                val pvrRangeValue = if (todayStats.pvrMeasureCount == 0) "—"
                else "${StatsCalculator.formatMl(todayStats.minPvrMl)} / ${StatsCalculator.formatMl(todayStats.maxPvrMl)}"
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricTile(
                        label = stringResource(R.string.dashboard_pvr_range),
                        value = pvrRangeValue,
                        subtitle = "min / max mesurés",
                        icon = Icons.Rounded.Straighten,
                        tint = ext.success,
                        containerColor = ext.successContainer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = stringResource(R.string.dashboard_last_void_time),
                        value = todayStats.lastVoidTimeMillis?.let { StatsCalculator.formatTime(it) } ?: "—",
                        subtitle = "aujourd’hui",
                        icon = Icons.Rounded.Schedule,
                        tint = ext.night,
                        containerColor = ext.nightContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                val leaksValue = if (todayStats.totalEntries == 0) "—" else "${todayStats.leakCount}"
                MetricTile(
                    label = stringResource(R.string.dashboard_leaks),
                    value = leaksValue,
                    subtitle = "${todayStats.urgencyCount} envie(s) urgente(s) déclarée(s)",
                    icon = Icons.Rounded.WarningAmber,
                    tint = if (todayStats.leakCount > 0) MaterialTheme.colorScheme.error else ext.success,
                    containerColor = if (todayStats.leakCount > 0) MaterialTheme.colorScheme.errorContainer else ext.successContainer,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Last recorded entry (global fallback if today empty)
            item {
                SectionHeader(
                    title = stringResource(R.string.dashboard_last_entry),
                    trailing = {
                        TextButton(onClick = onOpenCatalog) {
                            Text("Tout voir")
                        }
                    }
                )
            }

            item {
                val latest = entries.maxByOrNull { it.timestampMillis }
                if (latest == null) {
                    StatusEmptyCard(
                        icon = Icons.Rounded.WaterDrop,
                        title = stringResource(R.string.dashboard_empty_today),
                        body = stringResource(R.string.dashboard_empty_today_hint),
                        actionLabel = stringResource(R.string.dashboard_quick_manual),
                        onAction = onOpenManualEntry
                    )
                } else {
                    VoidingEntryCard(
                        entry = latest,
                        isDuplicate = false,
                        isNight = StatsCalculator.isNightTime(latest.timestampMillis, nightStartHour, nightEndHour),
                        onEdit = { onEditEntry(latest) },
                        onDelete = { onDeleteEntry(latest) }
                    )
                }
            }

            // Assistant Shortcut Card
            item {
                Card(
                    onClick = onOpenAssistant,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Assistant Gemini", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "« Quel est mon RPM moyen cette semaine ? » — Analyse basée uniquement sur vos mesures locales.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { MedicalDisclaimerPill() }
        }
    }
}
