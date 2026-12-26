package com.example.ui.catalog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EntrySource
import com.example.data.VoidingEntry
import com.example.domain.DuplicateDetector
import com.example.domain.StatsCalculator
import com.example.domain.StatsPeriod
import com.example.ui.components.StatusEmptyCard
import com.example.ui.components.VoidingEntryCard
import com.example.ui.theme.UrosnapTheme

@Composable
fun CatalogScreen(
    entries: List<VoidingEntry>,
    nightStartHour: Int,
    nightEndHour: Int,
    onAddManual: () -> Unit,
    onEditEntry: (VoidingEntry) -> Unit,
    onDeleteEntry: (VoidingEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedPeriod by remember { mutableStateOf<StatsPeriod?>(null) } // null = Tout l'historique
    var showTableMode by remember { mutableStateOf(false) }
    var onlyDuplicates by remember { mutableStateOf(false) }

    val duplicateIds = remember(entries) { DuplicateDetector.findDuplicateIds(entries) }

    val filtered = remember(entries, searchQuery, selectedPeriod, onlyDuplicates, duplicateIds) {
        val bounds = selectedPeriod?.let { StatsCalculator.periodBounds(it) }
        val q = searchQuery.trim().lowercase()
        entries.filter { e ->
            val inPeriod = bounds == null || e.timestampMillis in bounds.first..bounds.second
            val dupOk = !onlyDuplicates || e.id in duplicateIds
            val queryOk = q.isEmpty() ||
                StatsCalculator.formatDate(e.timestampMillis).contains(q) ||
                StatsCalculator.formatTime(e.timestampMillis).contains(q) ||
                (e.drinkType?.lowercase()?.contains(q) == true) ||
                (e.notes?.lowercase()?.contains(q) == true) ||
                e.source.labelFr.lowercase().contains(q)
            inPeriod && dupOk && queryOk
        }.sortedByDescending { it.timestampMillis }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.catalog_title),
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = "${filtered.size} mesure(s) · ${duplicateIds.size} doublon(s) probable(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = !showTableMode,
                            onClick = { showTableMode = false },
                            label = { Text(stringResource(R.string.catalog_view_cards)) },
                            leadingIcon = { Icon(Icons.Rounded.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("catalog_cards_chip")
                        )
                        FilterChip(
                            selected = showTableMode,
                            onClick = { showTableMode = true },
                            label = { Text(stringResource(R.string.catalog_view_table)) },
                            leadingIcon = { Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("catalog_table_chip")
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.catalog_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedPeriod == null,
                            onClick = { selectedPeriod = null },
                            label = { Text("Tout") }
                        )
                    }
                    items(listOf(StatsPeriod.TODAY, StatsPeriod.DAYS_3, StatsPeriod.DAYS_7, StatsPeriod.DAYS_30)) { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = if (selectedPeriod == period) null else period },
                            label = { Text(period.labelFr) }
                        )
                    }
                    if (duplicateIds.isNotEmpty()) {
                        item {
                            FilterChip(
                                selected = onlyDuplicates,
                                onClick = { onlyDuplicates = !onlyDuplicates },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = UrosnapTheme.extended.warning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text("Doublons (${duplicateIds.size})") }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    StatusEmptyCard(
                        icon = Icons.Rounded.WaterDrop,
                        title = "Aucun résultat",
                        body = stringResource(R.string.catalog_empty),
                        actionLabel = "Ajouter une mesure",
                        onAction = onAddManual
                    )
                }
            } else if (showTableMode) {
                InteractiveCatalogTable(
                    entries = filtered,
                    duplicateIds = duplicateIds,
                    onEditEntry = onEditEntry
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        VoidingEntryCard(
                            entry = entry,
                            isDuplicate = entry.id in duplicateIds,
                            isNight = StatsCalculator.isNightTime(entry.timestampMillis, nightStartHour, nightEndHour),
                            onEdit = { onEditEntry(entry) },
                            onDelete = { onDeleteEntry(entry) }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddManual,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Ajouter") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 92.dp)
                .testTag("catalog_add_fab")
        )
    }
}

@Composable
private fun InteractiveCatalogTable(
    entries: List<VoidingEntry>,
    duplicateIds: Set<Long>,
    onEditEntry: (VoidingEntry) -> Unit
) {
    val hScroll = rememberScrollState()
    val cols = listOf(
        stringResource(R.string.col_date) to 98.dp,
        stringResource(R.string.col_time) to 64.dp,
        stringResource(R.string.col_intake) to 96.dp,
        stringResource(R.string.col_drink_type) to 88.dp,
        stringResource(R.string.col_voided) to 92.dp,
        stringResource(R.string.col_pvr) to 82.dp,
        stringResource(R.string.col_catheter) to 102.dp,
        stringResource(R.string.col_urgency) to 78.dp,
        stringResource(R.string.col_leak) to 68.dp,
        stringResource(R.string.col_pain) to 72.dp,
        stringResource(R.string.col_notes) to 180.dp
    )

    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, UrosnapTheme.extended.cardBorder)
    ) {
        Column(modifier = Modifier.horizontalScroll(hScroll)) {
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                    .padding(vertical = 10.dp, horizontal = 8.dp)
            ) {
                cols.forEach { (label, w) ->
                    TableCell(label, w, bold = true)
                }
            }
            HorizontalDivider(color = UrosnapTheme.extended.cardBorder)

            LazyColumn {
                items(entries, key = { it.id }) { e ->
                    val isDup = e.id in duplicateIds
                    val bg = when {
                        isDup -> UrosnapTheme.extended.warningContainer.copy(alpha = 0.45f)
                        e.source == EntrySource.DEMO -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Row(
                        modifier = Modifier
                            .background(bg)
                            .clickable { onEditEntry(e) }
                            .heightIn(min = 48.dp)
                            .padding(vertical = 8.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableCell(StatsCalculator.formatDate(e.timestampMillis), cols[0].second)
                        TableCell(StatsCalculator.formatTime(e.timestampMillis), cols[1].second)
                        TableCell(e.fluidIntakeMl?.toString() ?: "—", cols[2].second)
                        TableCell(e.drinkType ?: "—", cols[3].second)
                        TableCell(e.voidedVolumeMl?.toString() ?: "—", cols[4].second, bold = e.voidedVolumeMl != null)
                        TableCell(e.pvrMl?.toString() ?: "—", cols[5].second, bold = e.pvrMl != null)
                        TableCell(e.catheterVolumeMl?.toString() ?: "—", cols[6].second)
                        TableCell(when (e.urgency) { true -> "Oui"; false -> "Non"; null -> "—" }, cols[7].second)
                        TableCell(when (e.leak) { true -> "Oui"; false -> "Non"; null -> "—" }, cols[8].second)
                        TableCell(e.painScore?.let { "$it/10" } ?: "—", cols[9].second)
                        TableCell(
                            buildString {
                                if (e.source == EntrySource.DEMO) append("[Démo] ")
                                if (isDup) append("[Doublon] ")
                                append(e.notes ?: "—")
                            },
                            cols[10].second
                        )
                    }
                    HorizontalDivider(color = UrosnapTheme.extended.cardBorder.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
private fun TableCell(text: String, width: Dp, bold: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 6.dp)
    )
}
