package com.example.domain

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.EntrySource
import com.example.data.UserPreferences
import com.example.data.VoidingEntry
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Generates offline-ready medical reports in PDF (with embedded vector charts and
 * full voiding table) and Excel-compatible CSV (UTF-8 BOM + semicolon separator).
 */
object ReportGenerator {

    private const val PAGE_WIDTH = 595   // A4 points at 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    private fun reportsDir(context: Context): File =
        File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }

    /** Pure Kotlin CSV builder for unit testing and offline export. */
    fun buildCsvContent(
        entries: List<VoidingEntry>,
        nightStartHour: Int = 22,
        nightEndHour: Int = 7
    ): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel opens French accents automatically
        sb.append('\uFEFF')
        sb.appendLine(
            "Date;Heure;Periode;Liquide_mL;Type_boisson;Volume_urine_mL;RPM_mL;" +
                "Volume_sondage_mL;Urgence;Fuite;Douleur_0_10;Observations;Source;Incertain"
        )
        entries.sortedBy { it.timestampMillis }.forEach { e ->
            val date = StatsCalculator.formatDate(e.timestampMillis)
            val time = StatsCalculator.formatTime(e.timestampMillis)
            val period = if (StatsCalculator.isNightTime(e.timestampMillis, nightStartHour, nightEndHour)) "Nuit" else "Jour"
            // Empty string for null (not measured), "0" for measured zero!
            val row = listOf(
                date,
                time,
                period,
                e.fluidIntakeMl?.toString().orEmpty(),
                csvEscape(e.drinkType.orEmpty()),
                e.voidedVolumeMl?.toString().orEmpty(),
                e.pvrMl?.toString().orEmpty(),
                e.catheterVolumeMl?.toString().orEmpty(),
                when (e.urgency) { true -> "Oui"; false -> "Non"; null -> "" },
                when (e.leak) { true -> "Oui"; false -> "Non"; null -> "" },
                e.painScore?.toString().orEmpty(),
                csvEscape(e.notes.orEmpty()),
                e.source.labelFr,
                if (e.hasUncertainty) "Oui" else "Non"
            )
            sb.appendLine(row.joinToString(";"))
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\r\n", " ").replace("\n", " ").replace("\r", " ")
        return if (cleaned.contains(";") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }

    fun generateCsvFile(
        context: Context,
        entries: List<VoidingEntry>,
        nightStartHour: Int,
        nightEndHour: Int
    ): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
        val file = File(reportsDir(context), "Urosnap_catalogue_$stamp.csv")
        FileOutputStream(file).use { out ->
            out.write(buildCsvContent(entries, nightStartHour, nightEndHour).toByteArray(Charsets.UTF_8))
        }
        return file
    }

    fun generatePdfFile(
        context: Context,
        entries: List<VoidingEntry>,
        stats: PeriodStats,
        prefs: UserPreferences
    ): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.FRANCE).format(Date())
        val file = File(reportsDir(context), "Urosnap_rapport_$stamp.pdf")
        val doc = PdfDocument()

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 10f
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(37, 99, 235)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 7.8f
        }
        val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(37, 99, 235)
        }
        val tealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(13, 148, 136)
        }
        val lightBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val periodEntries = entries
            .filter { it.timestampMillis in stats.startMillis..stats.endMillis }
            .sortedBy { it.timestampMillis }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        // Header banner
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 10f, accentBarPaint)
        var y = 42f
        canvas.drawText("Urosnap — Rapport de suivi mictionnel", MARGIN, y, titlePaint)
        y += 16f
        canvas.drawText(
            "Période : ${StatsCalculator.formatDate(stats.startMillis)} au ${StatsCalculator.formatDate(stats.endMillis)}   •   Généré le ${StatsCalculator.formatDateTime(System.currentTimeMillis())}",
            MARGIN, y, subtitlePaint
        )
        y += 14f

        if (periodEntries.any { it.source == EntrySource.DEMO }) {
            val warnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(180, 83, 9)
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("⚠ Ce document inclut des données de démonstration signalées [DÉMO].", MARGIN, y, warnPaint)
            y += 14f
        }

        // Patient box (only if provided)
        val hasPatientInfo = prefs.patientName.isNotBlank() || prefs.patientBirthDate.isNotBlank() || prefs.doctorName.isNotBlank()
        if (hasPatientInfo) {
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f)
            canvas.drawRoundRect(rect, 6f, 6f, lightBgPaint)
            canvas.drawRoundRect(rect, 6f, 6f, borderPaint)
            val infoLine1 = buildString {
                if (prefs.patientName.isNotBlank()) append("Patient(e) : ${prefs.patientName}")
                if (prefs.patientBirthDate.isNotBlank()) {
                    if (isNotEmpty()) append("   •   ")
                    append("Né(e) le : ${prefs.patientBirthDate}")
                }
            }
            if (infoLine1.isNotBlank()) canvas.drawText(infoLine1, MARGIN + 10f, y + 19f, bodyPaint)
            if (prefs.doctorName.isNotBlank()) {
                canvas.drawText("Professionnel de santé : ${prefs.doctorName}", MARGIN + 10f, y + 36f, bodyPaint)
            }
            y += 60f
        } else {
            y += 6f
        }

        // KPI Summary Grid
        canvas.drawText("1. Statistiques clés de la période", MARGIN, y, headingPaint)
        y += 12f
        val kpis = listOf(
            "Mictions totales" to "${stats.totalVoids} (${stats.dayVoids} jour / ${stats.nightVoids} nuit)",
            "Volume uriné total" to "${StatsCalculator.formatMl(stats.totalVoidedMl)} (n=${stats.voidedMeasureCount})",
            "Moyenne / miction" to "${StatsCalculator.formatMl(stats.avgVoidedMl)} (min ${StatsCalculator.formatMl(stats.minVoidedMl)} / max ${StatsCalculator.formatMl(stats.maxVoidedMl)})",
            "Boissons consommées" to "${StatsCalculator.formatMl(stats.totalIntakeMl)} (n=${stats.intakeMeasureCount})",
            "Résidu post-mictionnel" to "Moy ${StatsCalculator.formatMl(stats.avgPvrMl)} · Min ${StatsCalculator.formatMl(stats.minPvrMl)} · Max ${StatsCalculator.formatMl(stats.maxPvrMl)} (n=${stats.pvrMeasureCount})",
            "Volume par sondage" to "Total ${StatsCalculator.formatMl(stats.totalCatheterMl)} · Moy ${StatsCalculator.formatMl(stats.avgCatheterMl)} (n=${stats.catheterMeasureCount})",
            "Fuites / urgences / douleurs" to "${stats.leakCount} fuites · ${stats.urgencyCount} urgences · ${stats.painReportedCount} douleurs",
            "Données manquantes" to "${stats.missingVoidedCount} sans vol. uriné · ${stats.missingPvrCount} sans RPM"
        )
        val colW = (PAGE_WIDTH - 2 * MARGIN - 12f) / 2f
        for (rowIdx in 0 until 4) {
            val left = kpis[rowIdx * 2]
            val right = kpis[rowIdx * 2 + 1]
            listOf(left to MARGIN, right to MARGIN + colW + 12f).forEach { (pair, x) ->
                val rect = RectF(x, y, x + colW, y + 34f)
                canvas.drawRoundRect(rect, 5f, 5f, lightBgPaint)
                canvas.drawRoundRect(rect, 5f, 5f, borderPaint)
                canvas.drawText(pair.first, x + 8f, y + 13f, subtitlePaint)
                canvas.drawText(pair.second, x + 8f, y + 27f, bodyPaint)
            }
            y += 40f
        }
        y += 8f

        // Embedded Vector Charts
        canvas.drawText("2. Évolution graphique", MARGIN, y, headingPaint)
        y += 10f
        val chartW = (PAGE_WIDTH - 2 * MARGIN - 16f) / 2f
        drawPdfBarChart(
            canvas,
            RectF(MARGIN, y, MARGIN + chartW, y + 120f),
            "Volumes urinés / jour (mL)",
            stats.dailyBuckets.takeLast(14).map { it.label to (it.totalVoidedMl?.toFloat() ?: 0f) },
            accentBarPaint,
            borderPaint,
            smallPaint
        )
        drawPdfBarChart(
            canvas,
            RectF(MARGIN + chartW + 16f, y, PAGE_WIDTH - MARGIN, y + 120f),
            "RPM moyen / jour (mL)",
            stats.dailyBuckets.takeLast(14).map { it.label to (it.avgPvrMl?.toFloat() ?: 0f) },
            tealPaint,
            borderPaint,
            smallPaint
        )
        y += 138f

        // Table Header + Rows across pages
        canvas.drawText("3. Catalogue mictionnel complet (${periodEntries.size} entrées)", MARGIN, y, headingPaint)
        y += 14f
        canvas.drawText("Légende : « — » = non mesuré · « 0 » = valeur mesurée à zéro", MARGIN, y, smallPaint)
        y += 10f

        val columns = listOf(
            "Date" to 52f,
            "Heure" to 32f,
            "Boisson" to 44f,
            "Uriné" to 40f,
            "RPM" to 38f,
            "Sond." to 38f,
            "Urg." to 26f,
            "Fuite" to 28f,
            "Doul." to 26f,
            "Observations" to 199f
        )

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            val h = 18f
            c.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + h, Paint().apply { color = Color.rgb(239, 246, 255) })
            var cx = MARGIN + 3f
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(30, 64, 175)
                textSize = 7.8f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            columns.forEach { (title, w) ->
                c.drawText(title, cx, topY + 12f, headerPaint)
                cx += w
            }
            return topY + h
        }

        fun drawFooter(c: Canvas, num: Int) {
            c.drawText(
                "Outil de suivi personnel — ne constitue pas un diagnostic médical.   •   Page $num",
                MARGIN,
                PAGE_HEIGHT - 18f,
                smallPaint
            )
        }

        y = drawTableHeader(canvas, y)
        periodEntries.forEachIndexed { index, e ->
            if (y > PAGE_HEIGHT - 48f) {
                drawFooter(canvas, pageNumber)
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, accentBarPaint)
                y = drawTableHeader(canvas, 32f)
            }
            if (index % 2 == 1) {
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 15f, lightBgPaint)
            }
            val noteRaw = buildString {
                if (e.source == EntrySource.DEMO) append("[DÉMO] ")
                if (e.hasUncertainty) append("[?] ")
                if (!e.drinkType.isNullOrBlank()) append("${e.drinkType} · ")
                if (!e.notes.isNullOrBlank()) append(e.notes)
            }.take(42)

            val vals = listOf(
                StatsCalculator.formatDate(e.timestampMillis),
                StatsCalculator.formatTime(e.timestampMillis),
                e.fluidIntakeMl?.toString() ?: "—",
                e.voidedVolumeMl?.toString() ?: "—",
                e.pvrMl?.toString() ?: "—",
                e.catheterVolumeMl?.toString() ?: "—",
                when (e.urgency) { true -> "Oui"; false -> "Non"; null -> "—" },
                when (e.leak) { true -> "Oui"; false -> "Non"; null -> "—" },
                e.painScore?.toString() ?: "—",
                noteRaw
            )
            var cx = MARGIN + 3f
            columns.forEachIndexed { colIdx, (_, w) ->
                canvas.drawText(vals[colIdx], cx, y + 10.5f, smallPaint)
                cx += w
            }
            y += 15f
        }

        drawFooter(canvas, pageNumber)
        doc.finishPage(page)

        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun drawPdfBarChart(
        canvas: Canvas,
        bounds: RectF,
        title: String,
        items: List<Pair<String, Float>>,
        barPaint: Paint,
        borderPaint: Paint,
        labelPaint: Paint
    ) {
        canvas.drawRoundRect(bounds, 6f, 6f, Paint().apply { color = Color.WHITE })
        canvas.drawRoundRect(bounds, 6f, 6f, borderPaint)
        val tPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(title, bounds.left + 8f, bounds.top + 14f, tPaint)

        if (items.isEmpty() || items.all { it.second <= 0f }) {
            canvas.drawText("Données insuffisantes", bounds.left + 12f, bounds.centerY(), labelPaint)
            return
        }

        val maxVal = max(items.maxOf { it.second }, 1f)
        val plotLeft = bounds.left + 10f
        val plotRight = bounds.right - 10f
        val plotTop = bounds.top + 26f
        val plotBottom = bounds.bottom - 18f
        val plotH = plotBottom - plotTop
        val slotW = (plotRight - plotLeft) / items.size.coerceAtLeast(1)
        val barW = (slotW * 0.62f).coerceIn(4f, 18f)

        items.forEachIndexed { idx, (label, value) ->
            val bh = (value / maxVal) * plotH
            val cx = plotLeft + slotW * idx + slotW / 2f
            if (value > 0f) {
                canvas.drawRoundRect(
                    RectF(cx - barW / 2f, plotBottom - bh, cx + barW / 2f, plotBottom),
                    2f, 2f, barPaint
                )
            }
            if (items.size <= 7 || idx % 2 == 0) {
                canvas.drawText(label, cx - 9f, bounds.bottom - 6f, labelPaint)
            }
        }
        canvas.drawText("max ${maxVal.roundToInt()}", bounds.right - 46f, bounds.top + 14f, labelPaint)
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
