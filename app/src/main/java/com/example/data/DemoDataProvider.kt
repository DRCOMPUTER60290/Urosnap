package com.example.data

import java.util.Calendar

/**
 * Generates clearly-marked DEMO voiding entries (EntrySource.DEMO) so users can
 * immediately explore the dashboard, interactive charts, period comparisons, PDF
 * report, and Gemini Assistant upon first launch.
 */
object DemoDataProvider {

    fun generateDemoEntries(nowMillis: Long = System.currentTimeMillis()): List<VoidingEntry> {
        val entries = mutableListOf<VoidingEntry>()

        fun atDaysAgo(daysAgo: Int, hour: Int, minute: Int): Long {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        // Today's entries (filtered so none appear in the future relative to now)
        val todaySpecs = listOf(
            DemoSpec(0, 2, 15, null, null, 240, 55, null, false, false, 0, "Réveil nocturne"),
            DemoSpec(0, 7, 20, 300, "Eau", 310, 0, null, false, false, 0, "Exemple : résidu mesuré à 0 mL"),
            DemoSpec(0, 9, 45, 250, "Café", 195, null, null, true, false, 1, "Envie pressante après café"),
            DemoSpec(0, 12, 30, 350, "Eau", 260, 42, 40, false, false, 0, "Sondage de vérification"),
            DemoSpec(0, 15, 10, 200, "Tisane", 220, null, null, false, true, 0, "Légère fuite en toussant"),
            DemoSpec(0, 18, 5, 300, "Eau", 285, 35, null, false, false, 0, "Flux régulier"),
            DemoSpec(0, 20, 40, 150, "Eau", 210, 28, null, false, false, 0, "Avant la soirée")
        )

        for (spec in todaySpecs) {
            val ts = atDaysAgo(spec.daysAgo, spec.hour, spec.minute)
            val safeTs = if (ts > nowMillis) nowMillis - 10 * 60_000L else ts
            entries += spec.toEntry(safeTs)
        }

        // Past 32 days of realistic longitudinal tracking for 7d/14d/30d comparisons
        val patterns = listOf(
            Triple(1, 35, 310),
            Triple(2, 50, 270),
            Triple(3, 62, 250),
            Triple(4, 48, 280),
            Triple(5, 70, 230),
            Triple(6, 58, 265),
            Triple(7, 82, 215),
            Triple(8, 76, 240),
            Triple(9, 88, 225),
            Triple(10, 68, 255),
            Triple(12, 92, 210),
            Triple(14, 96, 195),
            Triple(16, 84, 220),
            Triple(19, 105, 205),
            Triple(22, 98, 215),
            Triple(25, 112, 190),
            Triple(28, 108, 185),
            Triple(31, 118, 180)
        )

        patterns.forEachIndexed { idx, (daysAgo, basePvr, baseVol) ->
            // Night void
            if (idx % 2 == 0) {
                entries += VoidingEntry(
                    timestampMillis = atDaysAgo(daysAgo, 3, 10 + (idx % 4) * 10),
                    voidedVolumeMl = baseVol - 25,
                    pvrMl = if (idx % 4 == 0) basePvr + 10 else null,
                    urgency = idx % 3 == 0,
                    leak = false,
                    painScore = 0,
                    notes = "Miction nocturne (exemple)",
                    source = EntrySource.DEMO
                )
            }
            // Morning
            entries += VoidingEntry(
                timestampMillis = atDaysAgo(daysAgo, 7, 30),
                fluidIntakeMl = 300,
                drinkType = "Eau",
                voidedVolumeMl = baseVol + 45,
                pvrMl = basePvr,
                catheterVolumeMl = if (idx % 3 == 0) (basePvr - 5).coerceAtLeast(0) else null,
                urgency = false,
                leak = idx % 5 == 0,
                painScore = if (idx % 6 == 0) 2 else 0,
                notes = "Mesure matinale (exemple)",
                source = EntrySource.DEMO
            )
            // Midday
            entries += VoidingEntry(
                timestampMillis = atDaysAgo(daysAgo, 12, 45),
                fluidIntakeMl = 400,
                drinkType = if (idx % 2 == 0) "Eau" else "Thé",
                voidedVolumeMl = baseVol,
                pvrMl = if (idx % 2 == 0) (basePvr - 12).coerceAtLeast(0) else null,
                urgency = idx % 4 == 1,
                leak = false,
                painScore = 0,
                source = EntrySource.DEMO
            )
            // Afternoon
            entries += VoidingEntry(
                timestampMillis = atDaysAgo(daysAgo, 16, 20),
                fluidIntakeMl = 250,
                drinkType = "Eau",
                voidedVolumeMl = baseVol - 15,
                pvrMl = null,
                urgency = false,
                leak = idx % 7 == 0,
                painScore = if (idx % 8 == 0) 1 else null,
                source = EntrySource.DEMO
            )
            // Evening
            entries += VoidingEntry(
                timestampMillis = atDaysAgo(daysAgo, 20, 50),
                fluidIntakeMl = 200,
                drinkType = "Tisane",
                voidedVolumeMl = baseVol + 10,
                pvrMl = if (idx % 3 == 1) (basePvr + 5) else null,
                catheterVolumeMl = if (idx % 4 == 0) basePvr else null,
                urgency = false,
                leak = false,
                painScore = 0,
                source = EntrySource.DEMO
            )
        }

        return entries.sortedByDescending { it.timestampMillis }
    }

    private data class DemoSpec(
        val daysAgo: Int,
        val hour: Int,
        val minute: Int,
        val intake: Int?,
        val drinkType: String?,
        val voided: Int?,
        val pvr: Int?,
        val catheter: Int?,
        val urgency: Boolean?,
        val leak: Boolean?,
        val pain: Int?,
        val note: String?
    ) {
        fun toEntry(ts: Long) = VoidingEntry(
            timestampMillis = ts,
            fluidIntakeMl = intake,
            drinkType = drinkType,
            voidedVolumeMl = voided,
            pvrMl = pvr,
            catheterVolumeMl = catheter,
            urgency = urgency,
            leak = leak,
            painScore = pain,
            notes = note,
            source = EntrySource.DEMO
        )
    }
}
