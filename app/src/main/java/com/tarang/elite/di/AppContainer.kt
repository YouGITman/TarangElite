package com.tarang.elite.di

import android.content.Context
import com.tarang.elite.data.ai.AiFoodEstimator
import com.tarang.elite.data.ai.ClaudeClient
import com.tarang.elite.data.ai.CoachContext
import com.tarang.elite.data.ai.CoachMemory
import com.tarang.elite.data.ai.KeyVault
import com.tarang.elite.data.db.AppDatabase
import com.tarang.elite.data.health.HealthConnectManager
import com.tarang.elite.data.health.HealthDetails
import com.tarang.elite.data.food.NutritionRepository
import com.tarang.elite.data.profile.ProfileRepository
import com.tarang.elite.data.reminders.ReminderScheduler
import com.tarang.elite.data.settings.SettingsRepository
import com.tarang.elite.data.repo.HealthRepository
import com.tarang.elite.data.repo.ProgrammeRepository
import com.tarang.elite.data.repo.TrackingRepository
import com.tarang.elite.data.cloud.CloudBackup
import com.tarang.elite.data.cloud.CloudSession

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.build(context)
    val healthConnect: HealthConnectManager = HealthConnectManager(context)
    val healthDetails: HealthDetails = HealthDetails(healthConnect)
    val tracking: TrackingRepository = TrackingRepository(database)
    val niggles: com.tarang.elite.data.mobility.NiggleRepository =
        com.tarang.elite.data.mobility.NiggleRepository(database)
    val healthRepo: HealthRepository = HealthRepository(healthConnect, database)
    val programme: ProgrammeRepository = ProgrammeRepository(database)
    val profile: ProfileRepository = ProfileRepository(context.applicationContext)
    val settings: SettingsRepository = SettingsRepository(context.applicationContext)
    val nutrition: NutritionRepository = NutritionRepository(context.applicationContext, database)
    val keyVault: KeyVault = KeyVault(context.applicationContext)
    val claude: ClaudeClient = ClaudeClient(keyVault)
    val foodEstimator: AiFoodEstimator = AiFoodEstimator(claude)
    val coachContext: CoachContext by lazy { CoachContext(profile, tracking, healthRepo, programme, nutrition) }
    val coachMemory: CoachMemory = CoachMemory(context.applicationContext, database, claude)
    val reminders: ReminderScheduler = ReminderScheduler(context.applicationContext, database)
    val cloudSession: CloudSession = CloudSession(context.applicationContext)
    val cloudBackup: CloudBackup = CloudBackup(context.applicationContext, database, cloudSession)
}
