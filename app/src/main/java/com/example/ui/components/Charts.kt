package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.UrosnapTheme
import kotlin.math.max
import kotlin.math.roundToInt

data class ChartPoint(
    val label: String,
    val value: Float?, // null = missing measurement (distinct from 0f!)
    val detailText: String = ""
)

data class DualChartPoint(
    val label: String,
    val primary: Float?,
    val secondary: Float?
)

@Composable
fun ChartCardShell(
    title: String,
    unit: String,
    dateRange: String,
    measureCount: Int,
    modifier: Modifier = Modifier,
    legend: (@Composable () -> Unit)? = null,
    selectedTooltip: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, UrosnapTheme.extended.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$dateRange · Unité : $unit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "n = $measureCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (legend != null) {
                Spacer(modifier = Modifier.height(8.dp))
                legend()
            }

            if (!selectedTooltip.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = selectedTooltip,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun InteractiveLineChartCard(
    title: String,
    unit: String,
    dateRange: String,
    measureCount: Int,
    points: List<ChartPoint>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    emptyMessage: String = "Aucune mesure sur la période sélectionnée."
) {
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val gridColor = UrosnapTheme.extended.cardBorder
    val selected = selectedIdx?.let { points.getOrNull(it) }
    val tooltip = selected?.let {
        val v = it.value?.let { num -> "${num.roundToInt()} $unit" } ?: "Non mesuré"
        "${it.label} : $v${if (it.detailText.isNotBlank()) " · ${it.detailText}" else ""}"
    }

    ChartCardShell(
        title = title,
        unit = unit,
        dateRange = dateRange,
        measureCount = measureCount,
        selectedTooltip = tooltip,
        modifier = modifier
    ) {
        val validPoints = points.filter { it.value != null }
        if (validPoints.isEmpty()) {
            EmptyChartState(emptyMessage)
            return@ChartCardShell
        }
        val maxVal = max(validPoints.maxOf { it.value ?: 0f }, 10f) * 1.15f
        val maxLabel = maxVal.roundToInt().toString()
        val midLabel = (maxVal / 2f).roundToInt().toString()
        Column {
            if (points.size == 1 && validPoints.size == 1) {
                Text(
                    text = "${validPoints.first().value!!.roundToInt()} $unit (${validPoints.first().label})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = lineColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                )
            }
            Row(modifier = Modifier.fillMaxWidth().height(170.dp)) {
                YAxisLabels(maxLabel, midLabel, "0")
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isNotEmpty()) {
                                    val slot = size.width.toFloat() / points.size.coerceAtLeast(1)
                                    selectedIdx = (offset.x / slot).toInt().coerceIn(0, points.lastIndex)
                                }
                            }
                        }
                ) {
                    val padTop = 10.dp.toPx()
                    val padBottom = 14.dp.toPx()
                    val plotH = size.height - padTop - padBottom
                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                    for (i in 0..3) {
                        val y = padTop + (plotH / 3f) * i
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
                    }

                    val stepX = if (points.size <= 1) 0f else size.width / (points.size - 1).toFloat()
                    val path = Path()
                    var started = false

                    points.forEachIndexed { i, p ->
                        val v = p.value
                        if (v != null) {
                            val x = if (points.size <= 1) size.width / 2f else i * stepX
                            val y = padTop + plotH - (v / maxVal).coerceIn(0f, 1f) * plotH
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        } else {
                            // Gap on missing value rather than misleading zero
                            started = false
                        }
                    }

                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    points.forEachIndexed { i, p ->
                        val v = p.value ?: return@forEachIndexed
                        val x = if (points.size <= 1) size.width / 2f else i * stepX
                        val y = padTop + plotH - (v / maxVal).coerceIn(0f, 1f) * plotH
                        val isSel = i == selectedIdx
                        drawCircle(
                            color = if (isSel) lineColor else Color.White,
                            radius = if (isSel) 6.dp.toPx() else 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isSel) 6.dp.toPx() else 4.dp.toPx(),
                            center = Offset(x, y),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.width(38.dp))
                Box(modifier = Modifier.weight(1f)) {
                    XAxisLabels(points.map { it.label })
                }
            }
            Text(
                text = "Appuyez sur un point pour voir le détail · Les espaces signalent une valeur non mesurée.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InteractiveBarChartCard(
    title: String,
    unit: String,
    dateRange: String,
    measureCount: Int,
    points: List<ChartPoint>,
    barColor: Color,
    modifier: Modifier = Modifier,
    emptyMessage: String = "Aucune valeur positive enregistrée sur cette période."
) {
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val gridColor = UrosnapTheme.extended.cardBorder
    val selected = selectedIdx?.let { points.getOrNull(it) }
    val tooltip = selected?.let {
        val v = it.value?.let { num -> "${num.roundToInt()} $unit" } ?: "Non mesuré"
        "${it.label} : $v"
    }

    ChartCardShell(
        title = title,
        unit = unit,
        dateRange = dateRange,
        measureCount = measureCount,
        selectedTooltip = tooltip,
        modifier = modifier
    ) {
        val nonNull = points.mapNotNull { it.value }
        if (nonNull.isEmpty() || nonNull.all { it <= 0f }) {
            EmptyChartState(emptyMessage)
            return@ChartCardShell
        }
        val maxVal = max(nonNull.maxOrNull() ?: 1f, 1f) * 1.15f
        val maxLabel = maxVal.roundToInt().toString()
        val midLabel = (maxVal / 2f).roundToInt().toString()
        Column {
            if (points.size <= 7) {
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
                    Spacer(modifier = Modifier.width(38.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        points.forEach { p ->
                            Text(
                                text = p.value?.roundToInt()?.toString() ?: "—",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (p.value != null) barColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth().height(155.dp)) {
                YAxisLabels(maxLabel, midLabel, "0")
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isNotEmpty()) {
                                    val slot = size.width.toFloat() / points.size.coerceAtLeast(1)
                                    selectedIdx = (offset.x / slot).toInt().coerceIn(0, points.lastIndex)
                                }
                            }
                        }
                ) {
                    val padBottom = 6.dp.toPx()
                    val plotH = size.height - padBottom
                    for (i in 0..2) {
                        val y = (plotH / 2f) * i
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    val slotW = size.width / points.size.coerceAtLeast(1)
                    val maxBar = if (points.size == 1) 42.dp.toPx() else 28.dp.toPx()
                    val barW = (slotW * 0.56f).coerceIn(6.dp.toPx(), maxBar)

                    points.forEachIndexed { i, p ->
                        val v = p.value ?: return@forEachIndexed
                        val bh = (v / maxVal).coerceIn(0f, 1f) * plotH
                        val cx = slotW * i + slotW / 2f
                        val color = if (selectedIdx == null || selectedIdx == i) barColor else barColor.copy(alpha = 0.35f)
                        if (v > 0f) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(cx - barW / 2f, plotH - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                        } else {
                            // Draw small baseline tick for measured 0
                            drawLine(
                                color = barColor,
                                start = Offset(cx - barW / 2f, plotH - 1.dp.toPx()),
                                end = Offset(cx + barW / 2f, plotH - 1.dp.toPx()),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.width(38.dp))
                Box(modifier = Modifier.weight(1f)) {
                    XAxisLabels(points.map { it.label })
                }
            }
        }
    }
}

@Composable
fun InteractiveDualBarChartCard(
    title: String,
    unit: String,
    dateRange: String,
    measureCount: Int,
    primaryLabel: String,
    primaryColor: Color,
    secondaryLabel: String,
    secondaryColor: Color,
    points: List<DualChartPoint>,
    modifier: Modifier = Modifier,
    emptyMessage: String = "Aucune mesure sur la période sélectionnée."
) {
    var selectedIdx by remember(points) { mutableStateOf<Int?>(null) }
    val gridColor = UrosnapTheme.extended.cardBorder
    val selected = selectedIdx?.let { points.getOrNull(it) }
    val tooltip = selected?.let {
        val p = it.primary?.let { n -> "${n.roundToInt()} $unit" } ?: "—"
        val s = it.secondary?.let { n -> "${n.roundToInt()} $unit" } ?: "—"
        "${it.label} · $primaryLabel : $p | $secondaryLabel : $s"
    }

    ChartCardShell(
        title = title,
        unit = unit,
        dateRange = dateRange,
        measureCount = measureCount,
        selectedTooltip = tooltip,
        legend = {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(primaryColor, primaryLabel)
                LegendDot(secondaryColor, secondaryLabel)
            }
        },
        modifier = modifier
    ) {
        val allVals = points.flatMap { listOfNotNull(it.primary, it.secondary) }
        if (allVals.isEmpty() || allVals.all { it <= 0f }) {
            EmptyChartState(emptyMessage)
            return@ChartCardShell
        }
        val maxVal = max(allVals.maxOrNull() ?: 1f, 1f) * 1.15f
        val maxLabel = maxVal.roundToInt().toString()
        val midLabel = (maxVal / 2f).roundToInt().toString()
        Column {
            Row(modifier = Modifier.fillMaxWidth().height(165.dp)) {
                YAxisLabels(maxLabel, midLabel, "0")
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pointerInput(points) {
                            detectTapGestures { offset ->
                                if (points.isNotEmpty()) {
                                    val slot = size.width.toFloat() / points.size.coerceAtLeast(1)
                                    selectedIdx = (offset.x / slot).toInt().coerceIn(0, points.lastIndex)
                                }
                            }
                        }
                ) {
                    val plotH = size.height - 6.dp.toPx()
                    for (i in 0..2) {
                        val y = (plotH / 2f) * i
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }
                    val slotW = size.width / points.size.coerceAtLeast(1)
                    val maxBar = if (points.size == 1) 28.dp.toPx() else 16.dp.toPx()
                    val barW = (slotW * 0.28f).coerceIn(4.dp.toPx(), maxBar)
                    val gap = 3.dp.toPx()

                    points.forEachIndexed { i, p ->
                        val cx = slotW * i + slotW / 2f
                        val alpha = if (selectedIdx == null || selectedIdx == i) 1f else 0.3f
                        p.primary?.let { v ->
                            val bh = (v / maxVal).coerceIn(0f, 1f) * plotH
                            drawRoundRect(
                                color = primaryColor.copy(alpha = alpha),
                                topLeft = Offset(cx - barW - gap / 2f, plotH - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                        }
                        p.secondary?.let { v ->
                            val bh = (v / maxVal).coerceIn(0f, 1f) * plotH
                            drawRoundRect(
                                color = secondaryColor.copy(alpha = alpha),
                                topLeft = Offset(cx + gap / 2f, plotH - bh),
                                size = Size(barW, bh),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                            )
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.width(38.dp))
                Box(modifier = Modifier.weight(1f)) {
                    XAxisLabels(points.map { it.label })
                }
            }
        }
    }
}

@Composable
fun DayNightDonutCard(
    dayCount: Int,
    nightCount: Int,
    dateRange: String,
    modifier: Modifier = Modifier
) {
    val total = dayCount + nightCount
    val dayColor = MaterialTheme.colorScheme.primary
    val nightColor = UrosnapTheme.extended.night

    ChartCardShell(
        title = "Répartition mictions jour / nuit",
        unit = "mictions",
        dateRange = dateRange,
        measureCount = total,
        modifier = modifier
    ) {
        if (total == 0) {
            EmptyChartState()
            return@ChartCardShell
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(120.dp)) {
                    val stroke = 18.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val daySweep = (dayCount.toFloat() / total.toFloat()) * 360f
                    drawArc(
                        color = dayColor,
                        startAngle = -90f,
                        sweepAngle = daySweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    drawArc(
                        color = nightColor,
                        startAngle = -90f + daySweep,
                        sweepAngle = 360f - daySweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$total",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                val dayPct = (dayCount * 100f / total).roundToInt()
                val nightPct = 100 - dayPct
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    LegendDot(dayColor, "Diurnes")
                    Text("$dayCount ($dayPct %)", style = MaterialTheme.typography.titleSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    LegendDot(nightColor, "Nocturnes")
                    Text("$nightCount ($nightPct %)", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun YAxisLabels(maxLabel: String, midLabel: String, minLabel: String) {
    Column(
        modifier = Modifier
            .width(38.dp)
            .fillMaxHeight()
            .padding(end = 4.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.End
    ) {
        Text(text = maxLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(text = midLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(text = minLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun XAxisLabels(labels: List<String>) {
    if (labels.isEmpty()) return
    val shown = when {
        labels.size <= 5 -> labels
        else -> listOf(labels.first(), labels[labels.size / 2], labels.last())
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp),
        horizontalArrangement = if (shown.size == 1) Arrangement.Center else Arrangement.SpaceBetween
    ) {
        shown.forEach { l ->
            Text(
                text = l,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun EmptyChartState(message: String = "Aucune mesure sur la période sélectionnée.") {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
