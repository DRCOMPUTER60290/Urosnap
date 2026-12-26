package com.example

import com.example.ai.ScanJsonParser
import com.example.data.EntrySource
import com.example.data.ScanDocumentType
import com.example.data.VoidingEntry
import com.example.domain.DuplicateDetector
import com.example.domain.ReportGenerator
import com.example.domain.StatsCalculator
import com.example.notifications.ReminderScheduler
import com.example.security.CryptoHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
class UrosnapUnitTests {

    private fun makeTime(dayOffset: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 10 + dayOffset, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun statsCalculator_distinguishesNullFromZero() {
        val t1 = makeTime(0, 8, 0)
        val t2 = makeTime(0, 12, 0)
        val entries = listOf(
            VoidingEntry(id = 1, timestampMillis = t1, voidedVolumeMl = 250, pvrMl = 0, source = EntrySource.MANUAL),
            VoidingEntry(id = 2, timestampMillis = t2, voidedVolumeMl = null, pvrMl = null, fluidIntakeMl = 300, source = EntrySource.MANUAL)
        )
        val stats = StatsCalculator.compute(
            entries,
            StatsCalculator.startOfDay(t1),
            StatsCalculator.endOfDay(t1)
        )
        assertEquals(250, stats.totalVoidedMl)
        assertEquals(1, stats.voidedMeasureCount)
        assertEquals(1, stats.missingVoidedCount)
        assertEquals(0.0, stats.avgPvrMl ?: -1.0, 0.001)
        assertEquals(0, stats.minPvrMl)
        assertEquals(0, stats.maxPvrMl)
        assertEquals(1, stats.pvrMeasureCount)
        assertEquals(1, stats.missingPvrCount)
        assertEquals("—", StatsCalculator.formatMl(null as Int?))
        assertEquals("0 mL", StatsCalculator.formatMl(0))
    }

    @Test
    fun statsCalculator_classifiesDayAndNightCorrectly() {
        val nightLate = makeTime(0, 23, 15)
        val nightEarly = makeTime(0, 3, 45)
        val dayMorning = makeTime(0, 7, 0)
        val dayAfternoon = makeTime(0, 15, 30)

        assertTrue(StatsCalculator.isNightTime(nightLate, 22, 7))
        assertTrue(StatsCalculator.isNightTime(nightEarly, 22, 7))
        assertFalse(StatsCalculator.isNightTime(dayMorning, 22, 7))
        assertFalse(StatsCalculator.isNightTime(dayAfternoon, 22, 7))
    }

    @Test
    fun duplicateDetector_flagsSimilarEntryWithinFiveMinutes() {
        val base = makeTime(0, 10, 0)
        val a = VoidingEntry(id = 1, timestampMillis = base, voidedVolumeMl = 220, pvrMl = 45)
        val b = VoidingEntry(id = 2, timestampMillis = base + 3 * 60_000L, voidedVolumeMl = 220)
        val c = VoidingEntry(id = 3, timestampMillis = base + 30 * 60_000L, voidedVolumeMl = 220)

        val dupIds = DuplicateDetector.findDuplicateIds(listOf(a, b, c))
        assertTrue(1L in dupIds)
        assertTrue(2L in dupIds)
        assertFalse(3L in dupIds)
        assertNotNull(DuplicateDetector.hasPotentialDuplicate(b.copy(id = 0), listOf(a)))
    }

    @Test
    fun reportGenerator_csvUsesBomSemicolonAndDistinguishesNullFromZero() {
        val t = makeTime(0, 9, 30)
        val entries = listOf(
            VoidingEntry(
                id = 1,
                timestampMillis = t,
                fluidIntakeMl = null,
                voidedVolumeMl = 200,
                pvrMl = 0,
                catheterVolumeMl = null,
                urgency = true,
                leak = false,
                notes = "Note; avec \"guillemets\"",
                source = EntrySource.MANUAL
            )
        )
        val csv = ReportGenerator.buildCsvContent(entries)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains(";200;0;;Oui;Non;"))
        assertTrue(csv.contains("\"Note; avec \"\"guillemets\"\"\""))
    }

    @Test
    fun scanJsonParser_keepsVolumesSeparateAndFlagsUncertainty() {
        val raw = """
            {
              "detectedDocumentType": "Poche graduée",
              "isGraduatedContainer": true,
              "readabilityStatus": "moyenne",
              "generalWarning": "Reflets légers sur la graduation.",
              "rows": [
                {
                  "date": "10/05/2026",
                  "time": "14:20",
                  "voidedVolumeMl": null,
                  "pvrMl": 60,
                  "catheterVolumeMl": 350,
                  "fluidIntakeMl": null,
                  "urgency": false,
                  "leak": null,
                  "notes": "Poche partiellement visible",
                  "measurementType": "poche_graduee",
                  "uncertainFields": ["catheterVolumeMl"]
                }
              ]
            }
        """.trimIndent()

        val result = ScanJsonParser.parse(raw, ScanDocumentType.GRADUATED_BAG)
        assertTrue(result.isGraduatedContainer)
        assertEquals(1, result.rows.size)
        val row = result.rows.first()
        assertNull(row.voidedVolumeMl)
        assertEquals(60, row.pvrMl)
        assertEquals(350, row.catheterVolumeMl)
        assertNull(row.fluidIntakeMl)
        assertTrue(row.hasAnyUncertainty())
        assertTrue("catheterVolumeMl" in row.uncertainFields)
    }

    @Test
    fun cryptoHelper_saltedPinHashVerifiesCorrectly() {
        val salt = CryptoHelper.generateSaltBase64()
        val hash = CryptoHelper.hashPin("4829", salt)
        assertTrue(CryptoHelper.verifyPin("4829", salt, hash))
        assertFalse(CryptoHelper.verifyPin("0000", salt, hash))
    }

    @Test
    fun reminderScheduler_computesPositiveNextDelay() {
        val now = makeTime(0, 10, 0)
        val sameDayLater = ReminderScheduler.computeNextDelayMillis(11, 0, emptySet(), now)
        assertEquals(3_600_000L, sameDayLater)

        val nextDay = ReminderScheduler.computeNextDelayMillis(9, 0, emptySet(), now)
        assertEquals(23 * 3_600_000L, nextDay)
    }

    @Test
    fun reportGenerator_parseCsvRoundTripAndRejectsInvalidRows() {
        val t1 = makeTime(0, 8, 15)
        val t2 = makeTime(1, 23, 45)
        val original = listOf(
            VoidingEntry(
                id = 1,
                timestampMillis = t1,
                fluidIntakeMl = 250,
                drinkType = "Eau",
                voidedVolumeMl = 310,
                pvrMl = 0,
                catheterVolumeMl = null,
                urgency = true,
                leak = false,
                painScore = 2,
                notes = "Note; avec \"guillemets\"",
                source = EntrySource.AI_SCAN,
                hasUncertainty = true
            ),
            VoidingEntry(
                id = 2,
                timestampMillis = t2,
                fluidIntakeMl = null,
                drinkType = null,
                voidedVolumeMl = null,
                pvrMl = 85,
                catheterVolumeMl = 400,
                urgency = null,
                leak = true,
                painScore = null,
                notes = null,
                source = EntrySource.MANUAL,
                hasUncertainty = false
            )
        )
        val csv = ReportGenerator.buildCsvContent(original) + "\nLIGNE_INVALIDE;99:99;Jour;;;;;;\n"
        val result = ReportGenerator.parseCsvContent(csv)

        assertEquals(1, result.invalidRows)
        assertEquals(2, result.entries.size)

        val e1 = result.entries[0]
        assertEquals(250, e1.fluidIntakeMl)
        assertEquals("Eau", e1.drinkType)
        assertEquals(310, e1.voidedVolumeMl)
        assertEquals(0, e1.pvrMl)
        assertNull(e1.catheterVolumeMl)
        assertEquals(true, e1.urgency)
        assertEquals(false, e1.leak)
        assertEquals(2, e1.painScore)
        assertEquals("Note; avec \"guillemets\"", e1.notes)
        assertEquals(EntrySource.AI_SCAN, e1.source)
        assertTrue(e1.hasUncertainty)

        val e2 = result.entries[1]
        assertNull(e2.fluidIntakeMl)
        assertNull(e2.voidedVolumeMl)
        assertEquals(85, e2.pvrMl)
        assertEquals(400, e2.catheterVolumeMl)
        assertNull(e2.urgency)
        assertEquals(true, e2.leak)
        assertEquals(EntrySource.MANUAL, e2.source)
        assertFalse(e2.hasUncertainty)
    }

    @Test
    fun scannedRow_toVoidingEntry_triggersDuplicateDetection() {
        val existingTime = makeTime(0, 14, 20)
        val existing = listOf(
            VoidingEntry(id = 10, timestampMillis = existingTime, voidedVolumeMl = 240, pvrMl = 50)
        )
        val raw = """
            {
              "detectedDocumentType": "Journal",
              "isGraduatedContainer": false,
              "readabilityStatus": "bonne",
              "rows": [
                {
                  "date": "10/05/2026",
                  "time": "14:22",
                  "voidedVolumeMl": 240,
                  "pvrMl": 50
                }
              ]
            }
        """.trimIndent()
        val row = ScanJsonParser.parse(raw, ScanDocumentType.VOIDING_SHEET).rows.first()
        val candidate = row.toVoidingEntry()
        assertNotNull(DuplicateDetector.hasPotentialDuplicate(candidate, existing))
    }

    @Test
    fun reminderScheduler_respectsDaysOfWeekFilter() {
        val now = makeTime(0, 10, 0) // May 10, 2026 is a Sunday (Calendar.SUNDAY = 1)
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        assertEquals(Calendar.SUNDAY, cal.get(Calendar.DAY_OF_WEEK))

        // Only Tuesday (Calendar.TUESDAY = 3) at 09:00 -> 2 days later minus 1 hour = 47h
        val delayMs = ReminderScheduler.computeNextDelayMillis(
            hour = 9,
            minute = 0,
            daysOfWeek = setOf(Calendar.TUESDAY),
            nowMillis = now
        )
        assertEquals(47 * 3_600_000L, delayMs)
    }

    @Test
    fun statsCalculator_catheterOnlyEntriesTrackEvacuatedTotalsWithoutFakingVoided() {
        val t1 = makeTime(0, 15, 39)
        val t2 = makeTime(0, 15, 41)
        val entries = listOf(
            VoidingEntry(id = 1, timestampMillis = t1, catheterVolumeMl = 800, urgency = true, leak = true, source = EntrySource.AI_SCAN),
            VoidingEntry(id = 2, timestampMillis = t2, catheterVolumeMl = 650, urgency = true, leak = false, source = EntrySource.AI_SCAN)
        )
        val stats = StatsCalculator.compute(entries, StatsCalculator.startOfDay(t1), StatsCalculator.endOfDay(t1))

        assertEquals(2, stats.totalVoids)
        assertNull(stats.totalVoidedMl)
        assertNull(stats.avgVoidedMl)
        assertNull(stats.avgPvrMl)
        assertEquals(0, stats.voidedMeasureCount)
        assertEquals(0, stats.pvrMeasureCount)
        assertEquals(1450, stats.totalCatheterMl)
        assertEquals(725.0, stats.avgCatheterMl ?: -1.0, 0.001)
        assertEquals(650, stats.minCatheterMl)
        assertEquals(800, stats.maxCatheterMl)
        assertEquals(2, stats.catheterMeasureCount)
        assertEquals(1450, stats.totalEvacuatedMl)
        assertEquals(725.0, stats.avgEvacuatedMl ?: -1.0, 0.001)
        assertEquals(2, stats.evacuatedMeasureCount)
        assertEquals(1, stats.dailyBuckets.size)
        assertEquals(1450, stats.dailyBuckets.first().totalCatheterMl)
        assertEquals(1450, stats.dailyBuckets.first().totalEvacuatedMl)
    }
}
