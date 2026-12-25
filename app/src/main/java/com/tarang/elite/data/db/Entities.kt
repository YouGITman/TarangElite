package com.tarang.elite.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation

/** Daily morning check-in: the mental-health pulse of the app. */
@Entity(tableName = "check_ins")
data class CheckInEntity(
    @PrimaryKey val date: String,      // ISO yyyy-MM-dd
    val mood: Int,                     // 1..5
    val energy: Int,                   // 1..10
    val stress: Int,                   // 1..10
    val note: String,
    val timestamp: Long,
)

@Entity(tableName = "water_days")
data class WaterDayEntity(
    @PrimaryKey val date: String,
    val ml: Int,
)

@Entity(tableName = "meditation_days")
data class MeditationDayEntity(
    @PrimaryKey val date: String,
    val morning: Boolean,
    val evening: Boolean,
    val breathCycles: Int,
)

@Entity(tableName = "exercise_ticks", primaryKeys = ["date", "exerciseId"])
data class ExerciseTickEntity(
    val date: String,
    val exerciseId: String,
    val done: Boolean,
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val dayLabel: String,
    val workoutName: String,
    val completed: Int,
    val total: Int,
    val timestamp: Long,
)

@Entity(tableName = "bad_foods")
data class BadFoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val food: String,
    val date: String,
    val time: String,
    val timestamp: Long,
)

@Entity(tableName = "body_metrics")
data class BodyMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weightKg: Double,
    val bodyFatPct: Double,
    val muscleKg: Double,
    val timestamp: Long,
)

/** One row per day of Garmin data pulled from Health Connect. */
@Entity(tableName = "daily_health")
data class DailyHealthEntity(
    @PrimaryKey val date: String,
    val steps: Long?,
    val activeKcal: Double?,
    val sleepMinutes: Int?,
    val deepMinutes: Int?,
    val remMinutes: Int?,
    val restingHr: Long?,
    val hrvMs: Double?,
    val syncedAt: Long,
)

/** Garmin workouts (exercise sessions) synced from Health Connect. */
@Entity(tableName = "synced_activities")
data class SyncedActivityEntity(
    @PrimaryKey val uid: String,
    val title: String,
    val type: String,
    val startMillis: Long,
    val endMillis: Long,
    val durationMinutes: Int,
    /** Package that wrote the record — lets us prefer Garmin's copy over duplicates. */
    val dataOrigin: String,
)

/* ---------------- Editable programme (v2) ---------------- */

/** A workout routine. [place] is "HOME" or "GYM". */
@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val place: String,
    val duration: String,
    val intensity: String,
    val goal: String,
    val sortOrder: Int,
    val updatedAt: Long,
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val workoutId: String,
    val position: Int,
    val name: String,
    val sets: Int,
    val reps: String,
    val equipment: String,
    val notes: String,
    val altName: String,
    val altReps: String,
    val altNotes: String,
    val howTo: String,
)

/**
 * One row per weekday (1 = Monday … 7 = Sunday).
 * [kind] is "WORKOUT", "CLASS" or "REST". A workout day can point at a home and/or gym routine.
 */
@Entity(tableName = "schedule_days")
data class ScheduleDayEntity(
    @PrimaryKey val dayOfWeek: Int,
    val kind: String,
    val title: String,
    val duration: String,
    val intensity: String,
    val homeWorkoutId: String?,
    val gymWorkoutId: String?,
    val preferredPlace: String,
    val priority: Boolean,
)

data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(parentColumn = "id", entityColumn = "workoutId")
    val exercises: List<ExerciseEntity>,
)

fun WorkoutWithExercises.orderedExercises(): List<ExerciseEntity> = exercises.sortedBy { it.position }

/**
 * A user-defined reminder. [daysMask] bit 0 = Monday … bit 6 = Sunday.
 * [gentle] reminders post silently; [endDate] (ISO) stops a reminder after that day.
 */
@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val hour: Int,
    val minute: Int,
    val daysMask: Int,
    val enabled: Boolean,
    val gentle: Boolean,
    val endDate: String?,
)

/**
 * One food logged on a day. Nutrients are stored per 100 g (as labels and Open Food Facts give
 * them) with the portion in [grams]; totals are worked out in code. Null = not known for this food.
 */
@Entity(tableName = "food_entries")
data class FoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val meal: String,
    val timestamp: Long,
    val name: String,
    val brand: String,
    val barcode: String?,
    val source: String,
    val grams: Double,
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double,
    val sugars100: Double?,
    val satFat100: Double?,
    val fibre100: Double?,
    val salt100: Double?,
    val potassiumMg100: Double?,
    val calciumMg100: Double?,
    val ironMg100: Double?,
    val magnesiumMg100: Double?,
    val vitCMg100: Double?,
    val vitDUg100: Double?,
)

@Entity(tableName = "supplements")
data class SupplementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dose: String,
    val timing: String,
    val notes: String,
    val active: Boolean,
    val sortOrder: Int,
)

/** A mobility niggle or injury the user is managing. severity: 1 niggle, 2 sore, 3 injury. */
@Entity(tableName = "niggles")
data class NiggleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val area: String,
    val severity: Int,
    val note: String = "",
    val active: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "supplement_logs", primaryKeys = ["date", "supplementId"])
data class SupplementLogEntity(
    val date: String,
    val supplementId: Long,
    val timestamp: Long,
)

/** Saved coach conversation, kept on the phone. */
@Entity(tableName = "coach_messages")
data class CoachMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val role: String,
    val text: String,
    val screen: String,
)
