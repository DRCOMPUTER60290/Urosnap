package com.example.domain

import com.example.data.VoidingEntry
import kotlin.math.abs

/**
 * Identifies probable duplicate voiding entries (within a configurable time window
 * with matching key measurements).
 */
object DuplicateDetector {

    private const val DEFAULT_WINDOW_MS = 5 * 60_000L

    fun findDuplicateIds(
        entries: List<VoidingEntry>,
        windowMillis: Long = DEFAULT_WINDOW_MS
    ): Set<Long> {
        val duplicates = mutableSetOf<Long>()
        val sorted = entries.sortedBy { it.timestampMillis }
        for (i in sorted.indices) {
            val a = sorted[i]
            for (j in i + 1 until sorted.size) {
                val b = sorted[j]
                if (b.timestampMillis - a.timestampMillis > windowMillis) break
                if (looksLikeDuplicate(a, b)) {
                    duplicates += a.id
                    duplicates += b.id
                }
            }
        }
        return duplicates
    }

    fun hasPotentialDuplicate(
        candidate: VoidingEntry,
        existing: List<VoidingEntry>,
        windowMillis: Long = DEFAULT_WINDOW_MS
    ): VoidingEntry? = existing.firstOrNull { other ->
        other.id != candidate.id &&
            abs(other.timestampMillis - candidate.timestampMillis) <= windowMillis &&
            looksLikeDuplicate(candidate, other)
    }

    private fun looksLikeDuplicate(a: VoidingEntry, b: VoidingEntry): Boolean {
        val sameVoided = a.voidedVolumeMl != null && a.voidedVolumeMl == b.voidedVolumeMl
        val samePvr = a.pvrMl != null && a.pvrMl == b.pvrMl
        val sameCatheter = a.catheterVolumeMl != null && a.catheterVolumeMl == b.catheterVolumeMl
        val sameIntake = a.fluidIntakeMl != null && a.fluidIntakeMl == b.fluidIntakeMl
        return sameVoided || samePvr || sameCatheter || (sameIntake && a.voidedVolumeMl == null && b.voidedVolumeMl == null)
    }
}
