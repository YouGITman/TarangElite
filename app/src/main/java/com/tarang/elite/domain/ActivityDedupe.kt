package com.tarang.elite.domain

import com.tarang.elite.data.db.SyncedActivityEntity
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Health Connect often holds the same session more than once — Garmin writes it, and
 * another app (Google Fit, Fitbit, Samsung Health, Strava…) writes its own copy.
 * Sessions that start within a few minutes of each other, or overlap for most of the
 * shorter one, are treated as one. Garmin's copy wins; otherwise the longer record.
 */
object ActivityDedupe {

    const val GARMIN_PACKAGE = "com.garmin.android.apps.connectmobile"
    private const val START_TOLERANCE_MS = 5 * 60_000L

    fun dedupe(items: List<SyncedActivityEntity>): List<SyncedActivityEntity> {
        val ranked = items.sortedWith(
            compareByDescending<SyncedActivityEntity> { it.dataOrigin == GARMIN_PACKAGE }
                .thenByDescending { it.durationMinutes }
                .thenBy { it.startMillis },
        )
        val kept = mutableListOf<SyncedActivityEntity>()
        for (candidate in ranked) {
            if (kept.none { sameSession(it, candidate) }) kept += candidate
        }
        return kept.sortedByDescending { it.startMillis }
    }

    fun sameSession(a: SyncedActivityEntity, b: SyncedActivityEntity): Boolean {
        if (abs(a.startMillis - b.startMillis) <= START_TOLERANCE_MS) return true
        val aEnd = endOf(a)
        val bEnd = endOf(b)
        val overlap = min(aEnd, bEnd) - max(a.startMillis, b.startMillis)
        if (overlap <= 0) return false
        val shorter = min(aEnd - a.startMillis, bEnd - b.startMillis).coerceAtLeast(60_000L)
        return overlap * 2 >= shorter
    }

    private fun endOf(a: SyncedActivityEntity): Long =
        max(a.endMillis, a.startMillis + a.durationMinutes * 60_000L)
}
