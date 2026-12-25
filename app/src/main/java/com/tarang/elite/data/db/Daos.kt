package com.tarang.elite.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckInDao {
    @Upsert
    suspend fun upsert(entity: CheckInEntity)

    @Query("SELECT * FROM check_ins WHERE date = :date")
    fun byDate(date: String): Flow<CheckInEntity?>

    @Query("SELECT * FROM check_ins ORDER BY date DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<CheckInEntity>>

    @Query("SELECT date FROM check_ins")
    fun allDates(): Flow<List<String>>
}

@Dao
interface WaterDao {
    @Upsert
    suspend fun upsert(entity: WaterDayEntity)

    @Query("SELECT * FROM water_days WHERE date = :date")
    fun byDate(date: String): Flow<WaterDayEntity?>

    @Query("SELECT * FROM water_days WHERE date >= :since ORDER BY date")
    suspend fun since(since: String): List<WaterDayEntity>
}

@Dao
interface MeditationDao {
    @Upsert
    suspend fun upsert(entity: MeditationDayEntity)

    @Query("SELECT * FROM meditation_days WHERE date = :date")
    fun byDate(date: String): Flow<MeditationDayEntity?>

    @Query("SELECT * FROM meditation_days WHERE date >= :since ORDER BY date")
    suspend fun since(since: String): List<MeditationDayEntity>
}

@Dao
interface TickDao {
    @Upsert
    suspend fun upsert(entity: ExerciseTickEntity)

    @Query("SELECT * FROM exercise_ticks WHERE date = :date")
    fun forDate(date: String): Flow<List<ExerciseTickEntity>>
}

@Dao
interface WorkoutLogDao {
    @Insert
    suspend fun insert(entity: WorkoutLogEntity)

    @Query("SELECT * FROM workout_logs ORDER BY timestamp DESC")
    fun all(): Flow<List<WorkoutLogEntity>>

    @Query("SELECT date FROM workout_logs")
    fun allDates(): Flow<List<String>>

    @Query("DELETE FROM workout_logs WHERE date = :date AND workoutName = :name")
    suspend fun deleteFor(date: String, name: String)
}

@Dao
interface BadFoodDao {
    @Insert
    suspend fun insert(entity: BadFoodEntity)

    @Query("SELECT * FROM bad_foods ORDER BY timestamp DESC LIMIT 30")
    fun recent(): Flow<List<BadFoodEntity>>
}

@Dao
interface BodyMetricDao {
    @Insert
    suspend fun insert(entity: BodyMetricEntity)

    @Query("SELECT * FROM body_metrics ORDER BY timestamp ASC")
    fun all(): Flow<List<BodyMetricEntity>>
}

@Dao
interface HealthDao {
    @Upsert
    suspend fun upsertDays(entities: List<DailyHealthEntity>)

    @Upsert
    suspend fun upsertActivities(entities: List<SyncedActivityEntity>)

    @Query("SELECT * FROM daily_health WHERE date = :date")
    fun byDate(date: String): Flow<DailyHealthEntity?>

    @Query("SELECT * FROM daily_health ORDER BY date DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<DailyHealthEntity>>

    @Query("SELECT * FROM synced_activities ORDER BY startMillis DESC LIMIT 80")
    fun recentActivities(): Flow<List<SyncedActivityEntity>>

    @Query("SELECT * FROM synced_activities WHERE startMillis >= :since ORDER BY startMillis DESC")
    fun activitiesSince(since: Long): Flow<List<SyncedActivityEntity>>

    @Query("SELECT startMillis FROM synced_activities")
    fun activityStarts(): Flow<List<Long>>

    @Query("DELETE FROM synced_activities WHERE startMillis >= :since")
    suspend fun deleteActivitiesSince(since: Long)
}

@Dao
interface ProgrammeDao {
    @Transaction
    @Query("SELECT * FROM workouts ORDER BY sortOrder, name")
    fun workouts(): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id")
    fun workout(id: String): Flow<WorkoutWithExercises?>

    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun workoutOnce(id: String): WorkoutWithExercises?

    @Query("SELECT * FROM schedule_days ORDER BY dayOfWeek")
    fun schedule(): Flow<List<ScheduleDayEntity>>

    @Query("SELECT COUNT(*) FROM schedule_days")
    suspend fun scheduleCount(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM workouts")
    suspend fun maxSortOrder(): Int

    @Upsert
    suspend fun upsertDay(day: ScheduleDayEntity)

    @Upsert
    suspend fun upsertDays(days: List<ScheduleDayEntity>)

    @Upsert
    suspend fun upsertWorkout(workout: WorkoutEntity)

    @Upsert
    suspend fun upsertWorkouts(workouts: List<WorkoutEntity>)

    @Upsert
    suspend fun upsertExercises(exercises: List<ExerciseEntity>)

    @Query("DELETE FROM exercises WHERE workoutId = :workoutId")
    suspend fun deleteExercisesFor(workoutId: String)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkout(id: String)

    @Query("UPDATE schedule_days SET homeWorkoutId = NULL WHERE homeWorkoutId = :id")
    suspend fun clearHomeRefs(id: String)

    @Query("UPDATE schedule_days SET gymWorkoutId = NULL WHERE gymWorkoutId = :id")
    suspend fun clearGymRefs(id: String)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY hour, minute")
    fun all(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders")
    suspend fun allOnce(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun byId(id: Long): ReminderEntity?

    @Upsert
    suspend fun upsert(reminder: ReminderEntity): Long

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_entries WHERE date = :date ORDER BY timestamp")
    fun forDate(date: String): Flow<List<FoodEntryEntity>>

    /** Most recent foods first, for quick re-adding. */
    @Query("SELECT * FROM food_entries ORDER BY timestamp DESC LIMIT 200")
    fun recent(): Flow<List<FoodEntryEntity>>

    @Insert
    suspend fun insert(entry: FoodEntryEntity): Long

    @Query("UPDATE food_entries SET grams = :grams, meal = :meal WHERE id = :id")
    suspend fun updatePortion(id: Long, grams: Double, meal: String)

    @Query("DELETE FROM food_entries WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface SupplementDao {
    @Query("SELECT * FROM supplements ORDER BY active DESC, sortOrder, name")
    fun all(): Flow<List<SupplementEntity>>

    @Query("SELECT COUNT(*) FROM supplements")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(supplement: SupplementEntity): Long

    @Insert
    suspend fun insertAll(supplements: List<SupplementEntity>)

    @Query("DELETE FROM supplements WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM supplement_logs WHERE supplementId = :id")
    suspend fun deleteLogsFor(id: Long)

    @Query("SELECT * FROM supplement_logs WHERE date = :date")
    fun logsFor(date: String): Flow<List<SupplementLogEntity>>

    @Query("SELECT * FROM supplement_logs WHERE date >= :since")
    fun logsSince(since: String): Flow<List<SupplementLogEntity>>

    @Upsert
    suspend fun log(entry: SupplementLogEntity)

    @Query("DELETE FROM supplement_logs WHERE date = :date AND supplementId = :id")
    suspend fun unlog(date: String, id: Long)
}

@Dao
interface CoachDao {
    @Query("SELECT * FROM coach_messages WHERE timestamp >= :since ORDER BY timestamp")
    fun since(since: Long): Flow<List<CoachMessageEntity>>

    @Query("SELECT * FROM coach_messages WHERE timestamp >= :since ORDER BY timestamp")
    suspend fun sinceOnce(since: Long): List<CoachMessageEntity>

    @Insert
    suspend fun insert(message: CoachMessageEntity): Long

    @Query("DELETE FROM coach_messages")
    suspend fun clear()

    @Query("DELETE FROM coach_messages WHERE timestamp < :before")
    suspend fun deleteOlderThan(before: Long)
}

@Dao
interface NiggleDao {
    @Query("SELECT * FROM niggles ORDER BY active DESC, severity DESC, updatedAt DESC")
    fun all(): Flow<List<NiggleEntity>>

    @Query("SELECT * FROM niggles WHERE active = 1 ORDER BY severity DESC, updatedAt DESC")
    fun active(): Flow<List<NiggleEntity>>

    @Upsert
    suspend fun upsert(niggle: NiggleEntity): Long

    @Query("UPDATE niggles SET active = :active, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean, updatedAt: Long)

    @Query("DELETE FROM niggles WHERE id = :id")
    suspend fun delete(id: Long)
}
