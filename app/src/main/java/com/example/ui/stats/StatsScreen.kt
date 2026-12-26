package com.example.ui.stats

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VoidingEntry
import com.example.domain.StatsCalculator
import com.example.domain.StatsPeriod
import com.example.ui.components.ChartPoint
import com.example.ui.components.DayNightDonutCard
import com.example.ui.components.DualChartPoint
import com.example.ui.components.InteractiveBarChartCard
import com.example.ui.components.InteractiveDualBarChartCard
import com.example.ui.components.InteractiveLineChartCard
import com.example.ui.components.MedicalDisclaimerPill
import com.example.ui.theme.UrosnapTheme
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    entries: List<VoidingEntry>,
    nightStartHour: Int,
    nightEndHour: Int,
    onOpenAssistant: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(StatsPeriod.DAYS_7) }
    var compareEnabled by remember { mutableStateOf(true) }
    var customStart by remember { mutableStateOf(System.currentTimeMillis() - 6 * 86_400_000L) }
    var customEnd by remember { mutableStateOf(System.currentTimeMillis()) }

    val (startMs, endMs) = remember(selectedPeriod, customStart, customEnd) {
        StatsCalculator.periodBounds(selectedPeriod, customStartMillis = customStart, customEndMillis = customEnd)
    }
    val stats = remember(entries, startMs, endMs, nightStartHour, nightEndHour) {
        StatsCalculator.compute(entries, startMs, endMs, nightStartHour, nightEndHour)
    }
    val prevStats = remember(entries, startMs, endMs, compareEnabled, nightStartHour, nightEndHour) {
        if (!compareEnabled) null else {
            val (ps, pe) = StatsCalculator.previousPeriodBounds(startMs, endMs)
            StatsCalculator.compute(entries, ps, pe, nightStartHour, nightEndHour)
        }
    }
    val dateRangeLabel = "${StatsCalculator.formatDate(startMs)} – ${StatsCalculator.formatDate(endMs)}"
    val ext = UrosnapTheme.extended

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp),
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
                        Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = "$dateRangeLabel · ${stats.totalEntries} entrée(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAssistant,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("stats_assistant_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Résumé IA")
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StatsPeriod.entries) { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.labelFr) },
                            modifier = Modifier.testTag("period_${period.name.lowercase()}")
                        )
                    }
                }
            }

            if (selectedPeriod == StatsPeriod.CUSTOM) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = customStart }
                                DatePickerDialog(context, { _, y, m, d ->
                                    cal.set(y, m, d)
                                    customStart = cal.timeInMillis
                                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Du ${StatsCalculator.formatDate(customStart)}")
                        }
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = customEnd }
                                DatePickerDialog(context, { _, y, m, d ->
                                    cal.set(y, m, d)
                                    customEnd = cal.timeInMillis
                                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Au ${StatsCalculator.formatDate(customEnd)}")
                        }
                    }
                }
            }

            // Comparison toggle card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                Icon(Icons.Rounded.CompareArrows, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(stringResource(R.string.stats_compare), style = MaterialTheme.typography.titleSmall)
                            }
                            Switch(checked = compareEnabled, onCheckedChange = { compareEnabled = it })
                        }
                        if (prevStats != null) {
                            Text(
                                text = "Période précédente : ${StatsCalculator.formatDate(prevStats.startMillis)} – ${StatsCalculator.formatDate(prevStats.endMillis)} (${prevStats.totalEntries} entrées)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                DeltaBox(
                                    label = "Mictions",
                                    current = "${stats.totalVoids}",
                                    delta = formatDelta(stats.totalVoids.toDouble(), prevStats.totalVoids.toDouble(), ""),
                                    modifier = Modifier.weight(1f)
                                )
                                DeltaBox(
                                    label = "Moy. uriné",
                                    current = StatsCalculator.formatMl(stats.avgVoidedMl),
                                    delta = formatDeltaNullable(stats.avgVoidedMl, prevStats.avgVoidedMl, "mL"),
                                    modifier = Modifier.weight(1f)
                                )
                                DeltaBox(
                                    label = "RPM moyen",
                                    current = StatsCalculator.formatMl(stats.avgPvrMl),
                                    delta = formatDeltaNullable(stats.avgPvrMl, prevStats.avgPvrMl, "mL"),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (stats.catheterMeasureCount > 0 || prevStats.catheterMeasureCount > 0) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DeltaBox(
                                        label = "Total sondé",
                                        current = StatsCalculator.formatMl(stats.totalCatheterMl),
                                        delta = formatDeltaNullable(stats.totalCatheterMl?.toDouble(), prevStats.totalCatheterMl?.toDouble(), "mL"),
                                        modifier = Modifier.weight(1f)
                                    )
                                    DeltaBox(
                                        label = "Moy. sondage",
                                        current = StatsCalculator.formatMl(stats.avgCatheterMl),
                                        delta = formatDeltaNullable(stats.avgCatheterMl, prevStats.avgCatheterMl, "mL"),
                                        modifier = Modifier.weight(1f)
                                    )
                                    DeltaBox(
                                        label = "Total évacué",
                                        current = StatsCalculator.formatMl(stats.totalEvacuatedMl),
                                        delta = formatDeltaNullable(stats.totalEvacuatedMl?.toDouble(), prevStats.totalEvacuatedMl?.toDouble(), "mL"),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Show catheter volume chart first when entries only contain sondages
            if (stats.catheterMeasureCount > 0 && stats.voidedMeasureCount == 0) {
                item {
                    InteractiveBarChartCard(
                        title = "Évolution des volumes par sondage",
                        unit = "mL",
                        dateRange = dateRangeLabel,
                        measureCount = stats.catheterMeasureCount,
                        points = stats.dailyBuckets.map {
                            ChartPoint(it.label, it.totalCatheterMl?.toFloat())
                        },
                        barColor = ext.night
                    )
                }
            }

            // 1. PVR Evolution
            item {
                val pvrEmptyMsg = if (stats.pvrMeasureCount == 0 && stats.catheterMeasureCount > 0) {
                    "Aucun RPM mesuré sur cette période (${stats.catheterMeasureCount} sondage(s) distinct(s) du RPM)."
                } else {
                    "Aucune mesure sur la période sélectionnée."
                }
                InteractiveLineChartCard(
                    title = "Évolution du résidu post-mictionnel (RPM)",
                    unit = "mL",
                    dateRange = dateRangeLabel,
                    measureCount = stats.pvrMeasureCount,
                    points = stats.dailyBuckets.map {
                        ChartPoint(it.label, it.avgPvrMl?.toFloat(), "n=${it.pvrCount}")
                    },
                    lineColor = MaterialTheme.colorScheme.secondary,
                    emptyMessage = pvrEmptyMsg
                )
            }

            // 2. Voided volumes
            item {
                val voidEmptyMsg = if (stats.voidedMeasureCount == 0 && stats.catheterMeasureCount > 0) {
                    "Aucun volume uriné spontané (${stats.catheterMeasureCount} sondage(s) visible(s) dans le graphique Sondages)."
                } else {
                    "Aucune valeur positive enregistrée sur cette période."
                }
                InteractiveBarChartCard(
                    title = "Évolution des volumes urinés",
                    unit = "mL",
                    dateRange = dateRangeLabel,
                    measureCount = stats.voidedMeasureCount,
                    points = stats.dailyBuckets.map {
                        ChartPoint(it.label, it.totalVoidedMl?.toFloat())
                    },
                    barColor = MaterialTheme.colorScheme.primary,
                    emptyMessage = voidEmptyMsg
                )
            }

            // 3. Void frequency
            item {
                InteractiveBarChartCard(
                    title = "Fréquence des mictions par jour",
                    unit = "mictions",
                    dateRange = dateRangeLabel,
                    measureCount = stats.totalVoids,
                    points = stats.dailyBuckets.map {
                        ChartPoint(it.label, it.voidCount.toFloat())
                    },
                    barColor = ext.night
                )
            }

            // 4. Fluid intake vs voided / evacuated volume
            item {
                val includeCatheterInBalance = stats.catheterMeasureCount > 0
                InteractiveDualBarChartCard(
                    title = if (includeCatheterInBalance) {
                        "Apports hydriques vs volume évacué"
                    } else {
                        "Apports hydriques vs volumes urinés"
                    },
                    unit = "mL",
                    dateRange = dateRangeLabel,
                    measureCount = stats.intakeMeasureCount + stats.evacuatedMeasureCount,
                    primaryLabel = "Boissons",
                    primaryColor = MaterialTheme.colorScheme.secondary,
                    secondaryLabel = if (includeCatheterInBalance) "Uriné + sond." else "Uriné",
                    secondaryColor = MaterialTheme.colorScheme.primary,
                    points = stats.dailyBuckets.map {
                        DualChartPoint(
                            label = it.label,
                            primary = it.totalIntakeMl?.toFloat(),
                            secondary = if (includeCatheterInBalance) it.totalEvacuatedMl?.toFloat() else it.totalVoidedMl?.toFloat()
                        )
                    }
                )
            }

            // 5. Day vs Night split
            item {
                DayNightDonutCard(
                    dayCount = stats.dayVoids,
                    nightCount = stats.nightVoids,
                    dateRange = dateRangeLabel
                )
            }

            // 6. Leaks evolution
            item {
                InteractiveBarChartCard(
                    title = "Évolution des fuites urinaires",
                    unit = "fuites",
                    dateRange = dateRangeLabel,
                    measureCount = stats.totalEntries,
                    points = stats.dailyBuckets.map {
                        ChartPoint(it.label, it.leakCount.toFloat())
                    },
                    barColor = MaterialTheme.colorScheme.error
                )
            }

            // 7. Catheter volumes (when not already promoted to top)
            if (!(stats.catheterMeasureCount > 0 && stats.voidedMeasureCount == 0)) {
                item {
                    InteractiveBarChartCard(
                        title = "Évolution des volumes par sondage",
                        unit = "mL",
                        dateRange = dateRangeLabel,
                        measureCount = stats.catheterMeasureCount,
                        points = stats.dailyBuckets.map {
                            ChartPoint(it.label, it.totalCatheterMl?.toFloat())
                        },
                        barColor = ext.night
                    )
                }
            }

            item { MedicalDisclaimerPill() }
        }
    }
}

@Composable
private fun DeltaBox(label: String, current: String, delta: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(current, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(delta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun formatDelta(curr: Double, prev: Double, unit: String): String {
    val diff = (curr - prev).roundToInt()
    val sign = if (diff > 0) "+" else ""
    val suffix = if (unit.isNotEmpty()) " $unit" else ""
    return "$sign$diff$suffix"
}

private fun formatDeltaNullable(curr: Double?, prev: Double?, unit: String): String {
    if (curr == null || prev == null) return "—"
    return formatDelta(curr, prev, unit)
}
