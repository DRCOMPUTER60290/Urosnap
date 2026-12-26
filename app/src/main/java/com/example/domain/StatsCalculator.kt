package com.example.domain

import com.example.data.VoidingEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class StatsPeriod(val labelFr: String, val days: Int?) {
    TODAY("Aujourd’hui", 1),
    DAYS_3("3 jours", 3),
    DAYS_7("7 jours", 7),
    DAYS_14("14 jours", 14),
    DAYS_30("30 jours", 30),
    DAYS_90("90 jours", 90),
    YEAR_1("1 an", 365),
    CUSTOM("Personnalisée", null)
}

data class DailyBucket(
    val dayStartMillis: Long,
    val label: String,
    val voidCount: Int,
    val dayVoidCount: Int,
    val nightVoidCount: Int,
    val totalVoidedMl: Int?,
    val totalIntakeMl: Int?,
    val avgPvrMl: Double?,
    val leakCount: Int,
    val totalCatheterMl: Int?,
    val pvrCount: Int,
    val voidedCount: Int,
    val intakeCount: Int,
    val catheterCount: Int,
    val totalEvacuatedMl: Int? = null,
    val avgCatheterMl: Double? = null,
    val evacuatedCount: Int = 0
)

data class PeriodStats(
    val startMillis: Long,
    val endMillis: Long,
    val totalEntries: Int,
    val totalVoids: Int,
    val dayVoids: Int,
    val nightVoids: Int,
    val totalVoidedMl: Int?,
    val avgVoidedMl: Double?,
    val minVoidedMl: Int?,
    val maxVoidedMl: Int?,
    val voidedMeasureCount: Int,
    val totalIntakeMl: Int?,
    val intakeMeasureCount: Int,
    val avgPvrMl: Double?,
    val minPvrMl: Int?,
    val maxPvrMl: Int?,
    val pvrMeasureCount: Int,
    val totalCatheterMl: Int?,
    val avgCatheterMl: Double?,
    val minCatheterMl: Int? = null,
    val maxCatheterMl: Int? = null,
    val catheterMeasureCount: Int,
    val totalEvacuatedMl: Int? = null,
    val avgEvacuatedMl: Double? = null,
    val evacuatedMeasureCount: Int = 0,
    val leakCount: Int,
    val urgencyCount: Int,
    val painReportedCount: Int,
    val missingVoidedCount: Int,
    val missingPvrCount: Int,
    val lastVoidTimeMillis: Long?,
    val lastEntry: VoidingEntry?,
    val dailyBuckets: List<DailyBucket>
)

object StatsCalculator {

    private val frLocale = Locale.FRANCE

    fun isNightTime(timestampMillis: Long, nightStartHour: Int = 22, nightEndHour: Int = 7): Boolean {
        val hour = Calendar.getInstance().apply { timeInMillis = timestampMillis }.get(Calendar.HOUR_OF_DAY)
        return if (nightStartHour > nightEndHour) {
            hour >= nightStartHour || hour < nightEndHour
        } else {
            hour in nightStartHour until nightEndHour
        }
    }

    fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun endOfDay(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis

    fun periodBounds(
        period: StatsPeriod,
        nowMillis: Long = System.currentTimeMillis(),
        customStartMillis: Long? = null,
        customEndMillis: Long? = null
    ): Pair<Long, Long> {
        if (period == StatsPeriod.CUSTOM && customStartMillis != null && customEndMillis != null) {
            val s = startOfDay(minOf(customStartMillis, customEndMillis))
            val e = endOfDay(maxOf(customStartMillis, customEndMillis))
            return s to e
        }
        val days = (period.days ?: 7).coerceAtLeast(1)
        val end = endOfDay(nowMillis)
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDay(nowMillis)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        return cal.timeInMillis to end
    }

    fun previousPeriodBounds(startMillis: Long, endMillis: Long): Pair<Long, Long> {
        val span = (endMillis - startMillis).coerceAtLeast(86_400_000L - 1L) + 1L
        val prevEnd = startMillis - 1L
        val prevStart = prevEnd - span + 1L
        return startOfDay(prevStart) to endOfDay(prevEnd)
    }

    fun compute(
        allEntries: List<VoidingEntry>,
        startMillis: Long,
        endMillis: Long,
        nightStartHour: Int = 22,
        nightEndHour: Int = 7
    ): PeriodStats {
        val filtered = allEntries
            .filter { it.timestampMillis in startMillis..endMillis }
            .sortedBy { it.timestampMillis }

        val voidEvents = filtered.filter { it.hasAnyVoidingEvent() }
        val nightVoids = voidEvents.count { isNightTime(it.timestampMillis, nightStartHour, nightEndHour) }
        val dayVoids = voidEvents.size - nightVoids

        val voidedValues = filtered.mapNotNull { it.voidedVolumeMl }
        val intakeValues = filtered.mapNotNull { it.fluidIntakeMl }
        val pvrValues = filtered.mapNotNull { it.pvrMl }
        val catheterValues = filtered.mapNotNull { it.catheterVolumeMl }
        val evacuatedValues = filtered.mapNotNull { entry ->
            if (entry.voidedVolumeMl == null && entry.catheterVolumeMl == null) null
            else (entry.voidedVolumeMl ?: 0) + (entry.catheterVolumeMl ?: 0)
        }

        val dayLabelFmt = SimpleDateFormat("dd/MM", frLocale)
        val bucketMap = linkedMapOf<Long, MutableList<VoidingEntry>>()
        for (entry in filtered) {
            val dayKey = startOfDay(entry.timestampMillis)
            bucketMap.getOrPut(dayKey) { mutableListOf() }.add(entry)
        }

        val dailyBuckets = bucketMap.entries.sortedBy { it.key }.map { (dayStart, items) ->
            val dayV = items.filter { it.hasAnyVoidingEvent() }
            val nCount = dayV.count { isNightTime(it.timestampMillis, nightStartHour, nightEndHour) }
            val vVals = items.mapNotNull { it.voidedVolumeMl }
            val iVals = items.mapNotNull { it.fluidIntakeMl }
            val pVals = items.mapNotNull { it.pvrMl }
            val cVals = items.mapNotNull { it.catheterVolumeMl }
            val eVals = items.mapNotNull { entry ->
                if (entry.voidedVolumeMl == null && entry.catheterVolumeMl == null) null
                else (entry.voidedVolumeMl ?: 0) + (entry.catheterVolumeMl ?: 0)
            }
            DailyBucket(
                dayStartMillis = dayStart,
                label = dayLabelFmt.format(Date(dayStart)),
                voidCount = dayV.size,
                dayVoidCount = dayV.size - nCount,
                nightVoidCount = nCount,
                totalVoidedMl = if (vVals.isEmpty()) null else vVals.sum(),
                totalIntakeMl = if (iVals.isEmpty()) null else iVals.sum(),
                avgPvrMl = if (pVals.isEmpty()) null else pVals.average(),
                leakCount = items.count { it.leak == true },
                totalCatheterMl = if (cVals.isEmpty()) null else cVals.sum(),
                pvrCount = pVals.size,
                voidedCount = vVals.size,
                intakeCount = iVals.size,
                catheterCount = cVals.size,
                totalEvacuatedMl = if (eVals.isEmpty()) null else eVals.sum(),
                avgCatheterMl = if (cVals.isEmpty()) null else cVals.average(),
                evacuatedCount = eVals.size
            )
        }

        val lastVoid = voidEvents.maxByOrNull { it.timestampMillis }
        val lastAny = filtered.maxByOrNull { it.timestampMillis }

        return PeriodStats(
            startMillis = startMillis,
            endMillis = endMillis,
            totalEntries = filtered.size,
            totalVoids = voidEvents.size,
            dayVoids = dayVoids,
            nightVoids = nightVoids,
            totalVoidedMl = if (voidedValues.isEmpty()) null else voidedValues.sum(),
            avgVoidedMl = if (voidedValues.isEmpty()) null else voidedValues.average(),
            minVoidedMl = voidedValues.minOrNull(),
            maxVoidedMl = voidedValues.maxOrNull(),
            voidedMeasureCount = voidedValues.size,
            totalIntakeMl = if (intakeValues.isEmpty()) null else intakeValues.sum(),
            intakeMeasureCount = intakeValues.size,
            avgPvrMl = if (pvrValues.isEmpty()) null else pvrValues.average(),
            minPvrMl = pvrValues.minOrNull(),
            maxPvrMl = pvrValues.maxOrNull(),
            pvrMeasureCount = pvrValues.size,
            totalCatheterMl = if (catheterValues.isEmpty()) null else catheterValues.sum(),
            avgCatheterMl = if (catheterValues.isEmpty()) null else catheterValues.average(),
            minCatheterMl = catheterValues.minOrNull(),
            maxCatheterMl = catheterValues.maxOrNull(),
            catheterMeasureCount = catheterValues.size,
            totalEvacuatedMl = if (evacuatedValues.isEmpty()) null else evacuatedValues.sum(),
            avgEvacuatedMl = if (evacuatedValues.isEmpty()) null else evacuatedValues.average(),
            evacuatedMeasureCount = evacuatedValues.size,
            leakCount = filtered.count { it.leak == true },
            urgencyCount = filtered.count { it.urgency == true },
            painReportedCount = filtered.count { (it.painScore ?: 0) > 0 },
            missingVoidedCount = filtered.count { it.voidedVolumeMl == null },
            missingPvrCount = filtered.count { it.pvrMl == null },
            lastVoidTimeMillis = lastVoid?.timestampMillis,
            lastEntry = lastAny,
            dailyBuckets = dailyBuckets
        )
    }

    fun formatMl(value: Int?): String = value?.let { "$it mL" } ?: "—"

    fun formatMl(value: Double?): String = value?.let { "${it.roundToInt()} mL" } ?: "—"

    fun formatDate(millis: Long): String = SimpleDateFormat("dd/MM/yyyy", frLocale).format(Date(millis))

    fun formatShortDate(millis: Long): String = SimpleDateFormat("d MMM", frLocale).format(Date(millis))

    fun formatTime(millis: Long): String = SimpleDateFormat("HH:mm", frLocale).format(Date(millis))

    fun formatDateTime(millis: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm", frLocale).format(Date(millis))

    /**
     * Builds an anonymized, strictly factual data context for Assistant Gemini.
     * Contains NO patient name, birth date, or doctor name.
     */
    fun buildAssistantContext(
        entries: List<VoidingEntry>,
        nightStartHour: Int = 22,
        nightEndHour: Int = 7,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val (todayStart, todayEnd) = periodBounds(StatsPeriod.TODAY, nowMillis)
        val (wStart, wEnd) = periodBounds(StatsPeriod.DAYS_7, nowMillis)
        val (mStart, mEnd) = periodBounds(StatsPeriod.DAYS_30, nowMillis)

        val today = compute(entries, todayStart, todayEnd, nightStartHour, nightEndHour)
        val week = compute(entries, wStart, wEnd, nightStartHour, nightEndHour)
        val month = compute(entries, mStart, mEnd, nightStartHour, nightEndHour)

        val busiestDay = month.dailyBuckets.maxByOrNull { it.voidCount }
        val lastNightStart = Calendar.getInstance().apply {
            timeInMillis = startOfDay(nowMillis)
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, nightStartHour)
        }.timeInMillis
        val lastNightEnd = Calendar.getInstance().apply {
            timeInMillis = startOfDay(nowMillis)
            set(Calendar.HOUR_OF_DAY, nightEndHour)
        }.timeInMillis
        val lastNightVoids = entries.count {
            it.timestampMillis in lastNightStart..lastNightEnd && it.hasAnyVoidingEvent()
        }

        val hasDemo = entries.any { it.source == com.example.data.EntrySource.DEMO }
        val sb = StringBuilder()
        sb.appendLine("=== DONNÉES LOCALES ANONYMISÉES (AUCUNE IDENTITÉ TRANSMISE) ===")
        sb.appendLine("Date du jour : ${formatDate(nowMillis)}")
        sb.appendLine("Plage nocturne configurée : ${nightStartHour}h–${nightEndHour}h")
        if (hasDemo) sb.appendLine("Note : Certaines entrées sont marquées [DÉMONSTRATION].")
        sb.appendLine("Nombre total d'enregistrements : ${entries.size}")
        sb.appendLine("Mictions la nuit dernière (${nightStartHour}h–${nightEndHour}h) : $lastNightVoids")
        sb.appendLine()
        appendSummary(sb, "AUJOURD'HUI", today)
        appendSummary(sb, "7 DERNIERS JOURS", week)
        appendSummary(sb, "30 DERNIERS JOURS", month)
        if (busiestDay != null) {
            sb.appendLine("Jour le plus actif sur 30j : ${formatDate(busiestDay.dayStartMillis)} (${busiestDay.voidCount} mictions)")
        }
        sb.appendLine("Détail journalier (30 derniers jours, max 30 lignes) :")
        month.dailyBuckets.takeLast(30).forEach { b ->
            sb.appendLine(
                "- ${b.label} : ${b.voidCount} mictions (${b.dayVoidCount} jour / ${b.nightVoidCount} nuit), " +
                    "total uriné=${formatMl(b.totalVoidedMl)}, boissons=${formatMl(b.totalIntakeMl)}, " +
                    "RPM moy=${formatMl(b.avgPvrMl)} (n=${b.pvrCount}), " +
                    "sondage=${formatMl(b.totalCatheterMl)}, fuites=${b.leakCount}"
            )
        }
        return sb.toString()
    }

    private fun appendSummary(sb: StringBuilder, label: String, s: PeriodStats) {
        sb.appendLine("--- $label (${formatDate(s.startMillis)} au ${formatDate(s.endMillis)}) ---")
        sb.appendLine("Entrées : ${s.totalEntries} | Mictions : ${s.totalVoids} (${s.dayVoids} jour, ${s.nightVoids} nuit)")
        sb.appendLine("Volume uriné : total=${formatMl(s.totalVoidedMl)}, moy=${formatMl(s.avgVoidedMl)}, min=${formatMl(s.minVoidedMl)}, max=${formatMl(s.maxVoidedMl)} (n=${s.voidedMeasureCount})")
        sb.appendLine("Boissons : total=${formatMl(s.totalIntakeMl)} (n=${s.intakeMeasureCount})")
        sb.appendLine("Résidu post-mictionnel (RPM) : moy=${formatMl(s.avgPvrMl)}, min=${formatMl(s.minPvrMl)}, max=${formatMl(s.maxPvrMl)} (n=${s.pvrMeasureCount})")
        sb.appendLine("Sondage : total=${formatMl(s.totalCatheterMl)}, moy=${formatMl(s.avgCatheterMl)}, min=${formatMl(s.minCatheterMl)}, max=${formatMl(s.maxCatheterMl)} (n=${s.catheterMeasureCount})")
        sb.appendLine("Total évacué (uriné + sondage) : total=${formatMl(s.totalEvacuatedMl)}, moy=${formatMl(s.avgEvacuatedMl)} (n=${s.evacuatedMeasureCount})")
        sb.appendLine("Fuites : ${s.leakCount} | Urgences : ${s.urgencyCount} | Douleurs signalées : ${s.painReportedCount}")
        sb.appendLine("Données manquantes : ${s.missingVoidedCount} sans volume uriné, ${s.missingPvrCount} sans RPM")
    }
}
