package com.tarang.elite.data.health

import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class SleepStage(val label: String) { AWAKE("Awake"), LIGHT("Light"), DEEP("Deep"), REM("REM"), ASLEEP("Asleep") }

data class StageSpan(val stage: SleepStage, val start: Instant, val end: Instant) {
    val minutes: Long get() = Duration.between(start, end).toMinutes()
}

data class SleepDetail(
    val start: Instant,
    val end: Instant,
    val stages: List<StageSpan>,
    val source: String,
) {
    val totalMinutes: Long get() = Duration.between(start, end).toMinutes()
    fun minutesIn(stage: SleepStage): Long = stages.filter { it.stage == stage }.sumOf { it.minutes }
}

data class HrSample(val time: Instant, val bpm: Long)

data class WorkoutDetail(
    val title: String,
    val type: String,
    val start: Instant,
    val end: Instant,
    val source: String,
    val notes: String?,
    val avgHr: Long?,
    val maxHr: Long?,
    val minHr: Long?,
    val kcal: Double?,
    val steps: Long?,
    val distanceKm: Double?,
    val heartRate: List<HrSample>,
    val laps: Int,
    val hrPermission: Boolean,
)

/**
 * On-demand reads for the detail screens. Nothing here is stored: it is read live from
 * Health Connect so it always reflects what Garmin has written. Each read fails soft.
 */
class HealthDetails(private val hc: HealthConnectManager) {

    private val zone get() = ZoneId.systemDefault()
    private val client get() = hc.client

    private fun dayRange(date: LocalDate): Pair<Instant, Instant> {
        val start = date.atStartOfDay(zone).toInstant()
        val end = minOf(date.plusDays(1).atStartOfDay(zone).toInstant(), Instant.now())
        return start to end
    }

    /** Steps per hour (index 0–23) for [date], Garmin's figures (falls back to all sources). */
    suspend fun hourlySteps(date: LocalDate): List<Long> = withContext(Dispatchers.IO) {
        val (start, end) = dayRange(date)
        if (!end.isAfter(start)) return@withContext List(24) { 0L }
        fun request(origins: Set<androidx.health.connect.client.records.metadata.DataOrigin>) = AggregateGroupByDurationRequest(
            metrics = setOf(StepsRecord.COUNT_TOTAL),
            timeRangeFilter = TimeRangeFilter.between(start, end),
            timeRangeSlicer = Duration.ofHours(1),
            dataOriginFilter = origins,
        )
        suspend fun read(origins: Set<androidx.health.connect.client.records.metadata.DataOrigin>): LongArray {
            val hours = LongArray(24)
            try {
                client.aggregateGroupByDuration(request(origins)).forEach { bucket ->
                    hours[bucket.startTime.atZone(zone).hour] += bucket.result[StepsRecord.COUNT_TOTAL] ?: 0L
                }
            } catch (_: Exception) {
            }
            return hours
        }
        val garmin = read(GARMIN_ONLY)
        (if (garmin.sum() > 0) garmin else read(emptySet())).toList()
    }

    /** The main sleep that ended on the morning of [date] (18:00 the night before → 14:00). */
    suspend fun sleep(date: LocalDate): SleepDetail? = withContext(Dispatchers.IO) {
        try {
            val from = date.minusDays(1).atTime(LocalTime.of(18, 0)).atZone(zone).toInstant()
            val to = date.atTime(LocalTime.of(14, 0)).atZone(zone).toInstant()
            val main = client.readRecords(
                ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(from, to)),
            ).records.maxByOrNull { Duration.between(it.startTime, it.endTime) } ?: return@withContext null
            SleepDetail(
                start = main.startTime,
                end = main.endTime,
                stages = main.stages.mapNotNull { s ->
                    val stage = when (s.stage) {
                        SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStage.DEEP
                        SleepSessionRecord.STAGE_TYPE_REM -> SleepStage.REM
                        SleepSessionRecord.STAGE_TYPE_LIGHT -> SleepStage.LIGHT
                        SleepSessionRecord.STAGE_TYPE_AWAKE,
                        SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED,
                        SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> SleepStage.AWAKE
                        SleepSessionRecord.STAGE_TYPE_SLEEPING -> SleepStage.ASLEEP
                        else -> null
                    }
                    stage?.let { StageSpan(it, s.startTime, s.endTime) }
                }.sortedBy { it.start },
                source = main.metadata.dataOrigin.packageName,
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun heartRate(start: Instant, end: Instant): List<HrSample> = withContext(Dispatchers.IO) {
        try {
            client.readRecords(
                ReadRecordsRequest(HeartRateRecord::class, TimeRangeFilter.between(start, end), pageSize = 5000),
            ).records.flatMap { r -> r.samples.map { HrSample(it.time, it.beatsPerMinute) } }
                .sortedBy { it.time }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun heartRateForDay(date: LocalDate): List<HrSample> {
        val (start, end) = dayRange(date)
        return if (end.isAfter(start)) heartRate(start, end) else emptyList()
    }

    /** Overnight HRV readings (RMSSD, ms) for [date]'s sleep window. */
    suspend fun hrvNight(date: LocalDate): List<Pair<Instant, Double>> = withContext(Dispatchers.IO) {
        try {
            val from = date.minusDays(1).atTime(LocalTime.of(18, 0)).atZone(zone).toInstant()
            val to = date.atTime(LocalTime.of(14, 0)).atZone(zone).toInstant()
            client.readRecords(
                ReadRecordsRequest(HeartRateVariabilityRmssdRecord::class, TimeRangeFilter.between(from, to)),
            ).records.map { it.time to it.heartRateVariabilityMillis }.sortedBy { it.first }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun workout(uid: String): WorkoutDetail? = withContext(Dispatchers.IO) {
        val record = try {
            client.readRecord(ExerciseSessionRecord::class, uid).record
        } catch (_: Exception) {
            return@withContext null
        }
        val range = TimeRangeFilter.between(record.startTime, record.endTime)
        // Prefer the workout's own source (usually Garmin) so phone-counted steps don't creep in.
        val origin = setOf(record.metadata.dataOrigin)
        suspend fun <T : Any> agg(metric: androidx.health.connect.client.aggregate.AggregateMetric<T>): T? = try {
            client.aggregate(AggregateRequest(setOf(metric), range, origin))[metric]
                ?: client.aggregate(AggregateRequest(setOf(metric), range))[metric]
        } catch (_: Exception) {
            null
        }
        val hrAllowed = hc.hasDetailPermissions()
        WorkoutDetail(
            title = record.title?.takeIf { it.isNotBlank() } ?: "Workout",
            type = record.exerciseType.toString(),
            start = record.startTime,
            end = record.endTime,
            source = record.metadata.dataOrigin.packageName,
            notes = record.notes?.takeIf { it.isNotBlank() },
            avgHr = agg(HeartRateRecord.BPM_AVG),
            maxHr = agg(HeartRateRecord.BPM_MAX),
            minHr = agg(HeartRateRecord.BPM_MIN),
            kcal = agg(TotalCaloriesBurnedRecord.ENERGY_TOTAL)?.inKilocalories,
            steps = agg(StepsRecord.COUNT_TOTAL),
            distanceKm = agg(DistanceRecord.DISTANCE_TOTAL)?.inKilometers?.takeIf { it > 0.01 },
            heartRate = heartRate(record.startTime, record.endTime),
            laps = record.laps.size,
            hrPermission = hrAllowed,
        )
    }
}

fun sourceName(pkg: String): String = when (pkg) {
    "com.garmin.android.apps.connectmobile" -> "Garmin Connect"
    "com.google.android.apps.fitness" -> "Google Fit"
    "com.google.android.apps.healthdata" -> "Health Connect"
    "com.fitbit.FitbitMobile" -> "Fitbit"
    "com.sec.android.app.shealth" -> "Samsung Health"
    "com.strava" -> "Strava"
    else -> pkg
}
