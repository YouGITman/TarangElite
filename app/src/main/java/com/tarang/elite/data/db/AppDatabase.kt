package com.tarang.elite.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CheckInEntity::class,
        WaterDayEntity::class,
        MeditationDayEntity::class,
        ExerciseTickEntity::class,
        WorkoutLogEntity::class,
        BadFoodEntity::class,
        BodyMetricEntity::class,
        DailyHealthEntity::class,
        SyncedActivityEntity::class,
        WorkoutEntity::class,
        ExerciseEntity::class,
        ScheduleDayEntity::class,
        ReminderEntity::class,
        FoodEntryEntity::class,
        SupplementEntity::class,
        SupplementLogEntity::class,
        CoachMessageEntity::class,
        NiggleEntity::class,
    ],
    version = 6,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun checkInDao(): CheckInDao
    abstract fun waterDao(): WaterDao
    abstract fun meditationDao(): MeditationDao
    abstract fun tickDao(): TickDao
    abstract fun workoutLogDao(): WorkoutLogDao
    abstract fun badFoodDao(): BadFoodDao
    abstract fun bodyMetricDao(): BodyMetricDao
    abstract fun healthDao(): HealthDao
    abstract fun programmeDao(): ProgrammeDao
    abstract fun reminderDao(): ReminderDao
    abstract fun foodDao(): FoodDao
    abstract fun supplementDao(): SupplementDao
    abstract fun coachDao(): CoachDao
    abstract fun niggleDao(): NiggleDao

    companion object {
        /**
         * v1 → v2: adds the editable programme tables, rebuilds the Garmin activity cache
         * (it is re-synced from Health Connect, and the rebuild clears stored duplicates),
         * and removes duplicate workout logs. Check-ins, body readings, water, meditation,
         * food logs and workout history are all kept.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `synced_activities`")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `synced_activities` (" +
                        "`uid` TEXT NOT NULL, `title` TEXT NOT NULL, `type` TEXT NOT NULL, " +
                        "`startMillis` INTEGER NOT NULL, `endMillis` INTEGER NOT NULL, " +
                        "`durationMinutes` INTEGER NOT NULL, `dataOrigin` TEXT NOT NULL, " +
                        "PRIMARY KEY(`uid`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `workouts` (" +
                        "`id` TEXT NOT NULL, `name` TEXT NOT NULL, `place` TEXT NOT NULL, " +
                        "`duration` TEXT NOT NULL, `intensity` TEXT NOT NULL, `goal` TEXT NOT NULL, " +
                        "`sortOrder` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `exercises` (" +
                        "`id` TEXT NOT NULL, `workoutId` TEXT NOT NULL, `position` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, `sets` INTEGER NOT NULL, `reps` TEXT NOT NULL, " +
                        "`equipment` TEXT NOT NULL, `notes` TEXT NOT NULL, `altName` TEXT NOT NULL, " +
                        "`altReps` TEXT NOT NULL, `altNotes` TEXT NOT NULL, `howTo` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `schedule_days` (" +
                        "`dayOfWeek` INTEGER NOT NULL, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                        "`duration` TEXT NOT NULL, `intensity` TEXT NOT NULL, " +
                        "`homeWorkoutId` TEXT, `gymWorkoutId` TEXT, " +
                        "`preferredPlace` TEXT NOT NULL, `priority` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`dayOfWeek`))"
                )
                db.execSQL(
                    "DELETE FROM `workout_logs` WHERE `id` NOT IN " +
                        "(SELECT MAX(`id`) FROM `workout_logs` GROUP BY `date`, `workoutName`)"
                )
            }
        }

        /** v2 → v3: adds in-app reminders. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminders` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, " +
                        "`hour` INTEGER NOT NULL, `minute` INTEGER NOT NULL, `daysMask` INTEGER NOT NULL, " +
                        "`enabled` INTEGER NOT NULL, `gentle` INTEGER NOT NULL, `endDate` TEXT)"
                )
            }
        }

        /** v3 → v4: food logging and supplements. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `food_entries` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `meal` TEXT NOT NULL, " +
                        "`timestamp` INTEGER NOT NULL, `name` TEXT NOT NULL, `brand` TEXT NOT NULL, `barcode` TEXT, " +
                        "`source` TEXT NOT NULL, `grams` REAL NOT NULL, `kcal100` REAL NOT NULL, `protein100` REAL NOT NULL, " +
                        "`carbs100` REAL NOT NULL, `fat100` REAL NOT NULL, `sugars100` REAL, `satFat100` REAL, " +
                        "`fibre100` REAL, `salt100` REAL, `potassiumMg100` REAL, `calciumMg100` REAL, `ironMg100` REAL, " +
                        "`magnesiumMg100` REAL, `vitCMg100` REAL, `vitDUg100` REAL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `supplements` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `dose` TEXT NOT NULL, " +
                        "`timing` TEXT NOT NULL, `notes` TEXT NOT NULL, `active` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `supplement_logs` (" +
                        "`date` TEXT NOT NULL, `supplementId` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`date`, `supplementId`))"
                )
            }
        }

        /** v4 → v5: saved coach conversations. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `coach_messages` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, " +
                        "`role` TEXT NOT NULL, `text` TEXT NOT NULL, `screen` TEXT NOT NULL)"
                )
            }
        }

        /** v5 → v6: mobility niggles & injuries the user manages. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `niggles` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `area` TEXT NOT NULL, " +
                        "`severity` INTEGER NOT NULL, `note` TEXT NOT NULL, `active` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)"
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "tarang_elite.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .fallbackToDestructiveMigrationOnDowngrade()
                .build()
    }
}
