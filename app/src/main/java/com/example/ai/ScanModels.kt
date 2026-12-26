package com.example.ai

import com.example.data.EntrySource
import com.example.data.ScanDocumentType
import com.example.data.VoidingEntry
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ScannedMeasurementRow(
    val rowId: String,
    val selected: Boolean = true,
    val dateText: String = "",
    val timeText: String = "",
    val fluidIntakeMl: Int? = null,
    val drinkType: String? = null,
    val voidedVolumeMl: Int? = null,
    val pvrMl: Int? = null,
    val catheterVolumeMl: Int? = null,
    val urgency: Boolean? = null,
    val leak: Boolean? = null,
    val painScore: Int? = null,
    val notes: String? = null,
    val uncertainFields: Set<String> = emptySet(),
    val measurementType: String = ""
) {
    fun hasAnyUncertainty(): Boolean = uncertainFields.isNotEmpty()

    fun toVoidingEntry(fallbackNowMillis: Long = System.currentTimeMillis()): VoidingEntry {
        val ts = parseDateTimeMillis(dateText, timeText, fallbackNowMillis)
        return VoidingEntry(
            timestampMillis = ts,
            fluidIntakeMl = fluidIntakeMl,
            drinkType = drinkType?.trim()?.takeIf { it.isNotEmpty() },
            voidedVolumeMl = voidedVolumeMl,
            pvrMl = pvrMl,
            catheterVolumeMl = catheterVolumeMl,
            urgency = urgency,
            leak = leak,
            painScore = painScore,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            source = EntrySource.AI_SCAN,
            hasUncertainty = hasAnyUncertainty()
        )
    }

    companion object {
        fun parseDateTimeMillis(dateStr: String, timeStr: String, fallbackMillis: Long): Long {
            val baseCal = Calendar.getInstance().apply { timeInMillis = fallbackMillis }
            val trimmedDate = dateStr.trim()
            val trimmedTime = timeStr.trim()

            val datePatterns = listOf("dd/MM/yyyy", "dd/MM/yy", "yyyy-MM-dd", "d/M/yyyy", "d/M/yy")
            var parsedDate: Calendar? = null
            for (pattern in datePatterns) {
                val parsed = runCatching {
                    val fmt = SimpleDateFormat(pattern, Locale.FRANCE).apply { isLenient = false }
                    fmt.parse(trimmedDate)
                }.getOrNull()
                if (parsed != null) {
                    parsedDate = Calendar.getInstance().apply { time = parsed }
                    break
                }
            }

            if (parsedDate != null) {
                baseCal.set(Calendar.YEAR, parsedDate.get(Calendar.YEAR))
                baseCal.set(Calendar.MONTH, parsedDate.get(Calendar.MONTH))
                baseCal.set(Calendar.DAY_OF_MONTH, parsedDate.get(Calendar.DAY_OF_MONTH))
            }

            val timeNormalized = trimmedTime.replace("h", ":").replace("H", ":")
            val parts = timeNormalized.split(":")
            if (parts.size >= 2) {
                val h = parts[0].trim().toIntOrNull()
                val m = parts[1].trim().take(2).toIntOrNull()
                if (h != null && h in 0..23 && m != null && m in 0..59) {
                    baseCal.set(Calendar.HOUR_OF_DAY, h)
                    baseCal.set(Calendar.MINUTE, m)
                }
            }
            baseCal.set(Calendar.SECOND, 0)
            baseCal.set(Calendar.MILLISECOND, 0)
            return baseCal.timeInMillis
        }
    }
}

data class ScanAnalysisResult(
    val detectedDocumentType: String,
    val isGraduatedContainer: Boolean,
    val readabilityStatus: String,
    val generalWarning: String?,
    val rows: List<ScannedMeasurementRow>
)

object ScanJsonParser {

    fun parse(jsonString: String, selectedType: ScanDocumentType, nowMillis: Long = System.currentTimeMillis()): ScanAnalysisResult {
        val obj = JSONObject(jsonString)
        val detectedType = obj.optString("detectedDocumentType", selectedType.labelFr)
        val isGraduated = obj.optBoolean(
            "isGraduatedContainer",
            selectedType == ScanDocumentType.GRADUATED_BAG || selectedType == ScanDocumentType.GRADUATED_CUP
        )
        val readability = obj.optString("readabilityStatus", "moyenne")
        val warning = obj.optString("generalWarning", "").takeIf { it.isNotBlank() && it != "null" }

        val todayFmt = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
        val timeFmt = SimpleDateFormat("HH:mm", Locale.FRANCE)
        val defaultDate = todayFmt.format(nowMillis)
        val defaultTime = timeFmt.format(nowMillis)

        val rowsArray = obj.optJSONArray("rows")
        val parsedRows = mutableListOf<ScannedMeasurementRow>()
        if (rowsArray != null) {
            for (i in 0 until rowsArray.length()) {
                val r = rowsArray.optJSONObject(i) ?: continue
                val uncertainSet = mutableSetOf<String>()
                val uncArr = r.optJSONArray("uncertainFields")
                if (uncArr != null) {
                    for (j in 0 until uncArr.length()) {
                        val field = uncArr.optString(j)
                        if (field.isNotBlank()) uncertainSet.add(field)
                    }
                }
                parsedRows += ScannedMeasurementRow(
                    rowId = "row_${i}_${nowMillis}",
                    selected = true,
                    dateText = r.optStringOrNull("date") ?: defaultDate,
                    timeText = r.optStringOrNull("time") ?: defaultTime,
                    fluidIntakeMl = r.optNullableInt("fluidIntakeMl"),
                    drinkType = r.optStringOrNull("drinkType"),
                    voidedVolumeMl = r.optNullableInt("voidedVolumeMl"),
                    pvrMl = r.optNullableInt("pvrMl"),
                    catheterVolumeMl = r.optNullableInt("catheterVolumeMl"),
                    urgency = r.optNullableBoolean("urgency"),
                    leak = r.optNullableBoolean("leak"),
                    painScore = r.optNullableInt("painScore"),
                    notes = r.optStringOrNull("notes"),
                    uncertainFields = uncertainSet,
                    measurementType = r.optStringOrNull("measurementType").orEmpty()
                )
            }
        }
        return ScanAnalysisResult(
            detectedDocumentType = detectedType,
            isGraduatedContainer = isGraduated,
            readabilityStatus = readability,
            generalWarning = warning,
            rows = parsedRows
        )
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val v = optString(key).trim()
        return if (v.isEmpty() || v.equals("null", ignoreCase = true)) null else v
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return optInt(key, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE && it >= 0 }
    }

    private fun JSONObject.optNullableBoolean(key: String): Boolean? {
        if (!has(key) || isNull(key)) return null
        return runCatching { getBoolean(key) }.getOrNull()
    }
}
