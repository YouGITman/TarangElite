package com.tarang.elite.data.repo

import com.tarang.elite.data.db.AppDatabase
import com.tarang.elite.data.db.BadFoodEntity
import com.tarang.elite.data.db.BodyMetricEntity
import com.tarang.elite.data.db.CheckInEntity
import com.tarang.elite.data.db.DailyHealthEntity
import com.tarang.elite.data.db.ExerciseTickEntity
import com.tarang.elite.data.db.MeditationDayEntity
import com.tarang.elite.data.db.SyncedActivityEntity
import com.tarang.elite.data.db.WaterDayEntity
import com.tarang.elite.data.db.WorkoutLogEntity
import com.tarang.elite.data.health.HcStatus
import com.tarang.elite.data.health.HealthConnectManager
import androidx.room.withTransaction
import com.tarang.elite.data.content.ProgrammeSeed
import com.tarang.elite.data.db.ExerciseEntity
import com.tarang.elite.data.db.ScheduleDayEntity
import com.tarang.elite.data.db.WorkoutEntity
import com.tarang.elite.data.db.WorkoutWithExercises
import com.tarang.elite.data.db.orderedExercises
import com.tarang.elite.domain.ActivityDedupe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.time.format.DateTimeFormatter

class TrackingRepository(private val db: AppDatabase) {

    // ---- Check-ins ----
    fun checkIn(date: String): Flow<CheckInEntity?> = db.checkInDao().byDate(date)
    fun recentCheckIns(limit: Int = 30): Flow<List<CheckInEntity>> = db.checkInDao().recent(limit)
    fun checkInDates(): Flow<List<String>> = db.checkInDao().allDates()
    suspend fun saveCheckIn(date: String, mood: Int, energy: Int, stress: Int, note: String) {
        db.checkInDao().upsert(
            CheckInEntity(date, mood, energy, stress, note, System.currentTimeMillis())
        )
    }

    // ---- Water ----
    fun water(date: String): Flow<WaterDayEntity?> = db.waterDao().byDate(date)
    suspend fun waterSince(date: String): List<WaterDayEntity> = db.waterDao().since(date)
    suspend fun meditationSince(date: String): List<MeditationDayEntity> = db.meditationDao().since(date)
    suspend fun addWater(date: String, deltaMl: Int) {
        val current = db.waterDao().byDate(date).first()?.ml ?: 0
        val next = (current + deltaMl).coerceAtLeast(0)
        db.waterDao().upsert(WaterDayEntity(date, next))
    }

    // ---- Meditation ----
    fun meditation(date: String): Flow<MeditationDayEntity?> = db.meditationDao().byDate(date)
    suspend fun setMeditation(date: String, morning: Boolean? = null, evening: Boolean? = null) {
        val current = db.meditationDao().byDate(date).first()
            ?: MeditationDayEntity(date, morning = false, evening = false, breathCycles = 0)
        db.meditationDao().upsert(
            current.copy(
                morning = morning ?: current.morning,
                evening = evening ?: current.evening,
            )
        )
    }

    suspend fun addBreathCycles(date: String, cycles: Int) {
        val current = db.meditationDao().byDate(date).first()
            ?: MeditationDayEntity(date, morning = false, evening = false, breathCycles = 0)
        db.meditationDao().upsert(current.copy(breathCycles = current.breathCycles + cycles))
    }

    // ---- Exercise ticks ----
    fun ticks(date: String): Flow<List<ExerciseTickEntity>> = db.tickDao().forDate(date)
    suspend fun setTick(date: String, exerciseId: String, done: Boolean) {
        db.tickDao().upsert(ExerciseTickEntity(date, exerciseId, done))
    }

    // ---- Workout logs ----
    fun workoutLogs(): Flow<List<WorkoutLogEntity>> = db.workoutLogDao().all()
    fun workoutDates(): Flow<List<String>> = db.workoutLogDao().allDates()
    /** One log per workout per day — logging again replaces the earlier entry. */
    suspend fun logWorkout(date: String, dayLabel: String, name: String, completed: Int, total: Int) = db.withTransaction {
        db.workoutLogDao().deleteFor(date, name)
        db.workoutLogDao().insert(
            WorkoutLogEntity(
                date = date,
                dayLabel = dayLabel,
                workoutName = name,
                completed = completed,
                total = total,
                timestamp = System.currentTimeMillis(),
            )
        )
    }

    // ---- Bad food ----
    fun badFoods(): Flow<List<BadFoodEntity>> = db.badFoodDao().recent()
    suspend fun logBadFood(food: String) {
        val now = LocalDate.now().toString()
        val time = java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        db.badFoodDao().insert(
            BadFoodEntity(food = food, date = now, time = time, timestamp = System.currentTimeMillis())
        )
    }

    // ---- Body metrics ----
    fun bodyMetrics(): Flow<List<BodyMetricEntity>> = db.bodyMetricDao().all()
    suspend fun addBodyMetric(weightKg: Double, bodyFatPct: Double, muscleKg: Double) {
        db.bodyMetricDao().insert(
            BodyMetricEntity(
                weightKg = weightKg,
                bodyFatPct = bodyFatPct,
                muscleKg = muscleKg,
                timestamp = System.currentTimeMillis(),
            )
        )
    }
}

class HealthRepository(
    private val hc: HealthConnectManager,
    private val db: AppDatabase,
) {
    fun day(date: String): Flow<DailyHealthEntity?> = db.healthDao().byDate(date)
    fun lastDays(n: Int): Flow<List<DailyHealthEntity>> = db.healthDao().recent(n)

    /** Garmin sessions with cross-app duplicates removed. */
    fun recentActivities(): Flow<List<SyncedActivityEntity>> =
        db.healthDao().recentActivities().map { ActivityDedupe.dedupe(it) }

    fun activitiesOn(date: LocalDate): Flow<List<SyncedActivityEntity>> {
        val start = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return db.healthDao().activitiesSince(start)
            .map { list -> ActivityDedupe.dedupe(list.filter { it.startMillis < end }) }
    }

    fun activityDates(): Flow<List<String>> = db.healthDao().activityStarts().map { starts ->
        starts.map { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString() }.distinct()
    }

    fun status(): HcStatus = hc.status()
    suspend fun hasPermissions(): Boolean = hc.hasRequiredPermissions()
    fun permissionsToRequest(): Set<String> = hc.permissionsToRequest

    suspend fun syncNow(days: Int = 10) {
        if (hc.status() != HcStatus.AVAILABLE) return
        if (!hc.hasRequiredPermissions()) return
        val daily = hc.readDailySummaries(days)
        if (daily.isNotEmpty()) db.healthDao().upsertDays(daily)

        // Replace the whole window so stale and duplicate sessions don't linger.
        val since = LocalDate.now().minusDays(days.toLong()).atStartOfDay(ZoneId.systemDefault()).toInstant()
        val activities = hc.readActivities(since) ?: return
        db.withTransaction {
            db.healthDao().deleteActivitiesSince(since.toEpochMilli())
            db.healthDao().upsertActivities(ActivityDedupe.dedupe(activities))
        }
    }

    suspend fun safeSync() {
        try {
            syncNow()
        } catch (_: Exception) {
        }
    }
}

/** The editable weekly plan and workout library. */
class ProgrammeRepository(private val db: AppDatabase) {

    private val dao get() = db.programmeDao()

    fun schedule(): Flow<List<ScheduleDayEntity>> = dao.schedule()
    fun workouts(): Flow<List<WorkoutWithExercises>> = dao.workouts()
    fun workout(id: String): Flow<WorkoutWithExercises?> = dao.workout(id)
    suspend fun workoutOnce(id: String): WorkoutWithExercises? = dao.workoutOnce(id)

    /** Writes the starting programme the first time v4 runs (fresh install or upgrade). */
    suspend fun ensureSeeded() {
        if (dao.scheduleCount() > 0) return
        db.withTransaction {
            if (dao.scheduleCount() > 0) return@withTransaction
            dao.upsertWorkouts(ProgrammeSeed.workoutEntities(System.currentTimeMillis()))
            dao.upsertExercises(ProgrammeSeed.exerciseEntities())
            dao.upsertDays(ProgrammeSeed.schedule())
        }
    }

    suspend fun saveDay(day: ScheduleDayEntity) = dao.upsertDay(day)

    suspend fun nextSortOrder(): Int = dao.maxSortOrder() + 1

    /** Saves a workout and replaces its exercise list in one go. */
    suspend fun saveWorkout(workout: WorkoutEntity, exercises: List<ExerciseEntity>) = db.withTransaction {
        dao.upsertWorkout(workout.copy(updatedAt = System.currentTimeMillis()))
        dao.deleteExercisesFor(workout.id)
        dao.upsertExercises(exercises.mapIndexed { i, e -> e.copy(workoutId = workout.id, position = i) })
    }

    suspend fun deleteWorkout(id: String) = db.withTransaction {
        dao.clearHomeRefs(id)
        dao.clearGymRefs(id)
        dao.deleteExercisesFor(id)
        dao.deleteWorkout(id)
    }

    /** Copies a workout (e.g. to make a Home version of a Gym session). Returns the new id. */
    suspend fun duplicateWorkout(id: String): String? {
        val source = dao.workoutOnce(id) ?: return null
        val newId = newId()
        val copy = source.workout.copy(
            id = newId,
            name = "${source.workout.name} (copy)",
            sortOrder = nextSortOrder(),
        )
        saveWorkout(copy, source.orderedExercises().map { it.copy(id = newId()) })
        return newId
    }

    companion object {
        fun newId(): String = UUID.randomUUID().toString()
    }
}
