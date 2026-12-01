package com.tarang.elite.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarang.elite.data.content.DayKind
import com.tarang.elite.data.content.MindContent
import com.tarang.elite.data.content.dayKind
import com.tarang.elite.data.db.CheckInEntity
import com.tarang.elite.data.db.DailyHealthEntity
import com.tarang.elite.data.db.MeditationDayEntity
import com.tarang.elite.data.db.ScheduleDayEntity
import com.tarang.elite.data.db.SyncedActivityEntity
import com.tarang.elite.data.db.WorkoutWithExercises
import com.tarang.elite.data.health.HcStatus
import com.tarang.elite.data.profile.Profile
import com.tarang.elite.data.profile.ProfileRepository
import com.tarang.elite.data.repo.HealthRepository
import com.tarang.elite.data.repo.ProgrammeRepository
import com.tarang.elite.data.repo.TrackingRepository
import com.tarang.elite.domain.Recovery
import com.tarang.elite.domain.RecoveryResult
import com.tarang.elite.data.settings.AppSettings
import com.tarang.elite.data.settings.SettingsRepository
import com.tarang.elite.domain.Hydration
import com.tarang.elite.domain.StreakInfo
import com.tarang.elite.domain.WaterTarget
import com.tarang.elite.domain.Streaks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Today's planned day with its linked home and gym workouts resolved. */
data class TodaySession(
    val day: ScheduleDayEntity,
    val home: WorkoutWithExercises?,
    val gym: WorkoutWithExercises?,
)

data class TodayUiState(
    val loaded: Boolean = false,
    val date: LocalDate = LocalDate.now(),
    val session: TodaySession? = null,
    val checkIn: CheckInEntity? = null,
    val recovery: RecoveryResult? = null,
    val sleepDebtMin: Int? = null,
    val streak: StreakInfo = StreakInfo(0, activeToday = false, workoutDoneToday = false),
    val waterMl: Int = 0,
    val waterTarget: WaterTarget = WaterTarget(2250, trainingBoost = false, smart = true),
    val meditation: MeditationDayEntity? = null,
    val todayHealth: DailyHealthEntity? = null,
    val garminToday: List<SyncedActivityEntity> = emptyList(),
    val loggedToday: Set<String> = emptySet(),
    val fireMessage: String = "",
    val profile: Profile = Profile(),
)

data class HcUiState(
    val status: HcStatus = HcStatus.UNAVAILABLE,
    val hasPermissions: Boolean = false,
    val checked: Boolean = false,
    val syncing: Boolean = false,
)

class TodayViewModel(
    private val tracking: TrackingRepository,
    private val health: HealthRepository,
    programme: ProgrammeRepository,
    profileRepo: ProfileRepository,
    settingsRepo: SettingsRepository,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()
    private val todayIso: String get() = LocalDate.now().toString()

    private val _hcState = MutableStateFlow(HcUiState())
    val hcState: StateFlow<HcUiState> = _hcState.asStateFlow()

    private data class Personal(
        val checkIn: CheckInEntity?,
        val water: Int,
        val meditation: MeditationDayEntity?,
        val settings: AppSettings,
    )

    private val personal = combine(
        tracking.checkIn(today.toString()),
        tracking.water(today.toString()),
        tracking.meditation(today.toString()),
        settingsRepo.settings,
    ) { checkIn, water, meditation, settings -> Personal(checkIn, water?.ml ?: 0, meditation, settings) }

    private val healthData = combine(
        health.lastDays(31),
        health.activitiesOn(today),
    ) { days, activities -> days to activities }

    private val activeDates = combine(
        tracking.checkInDates(),
        tracking.workoutDates(),
        health.activityDates(),
    ) { c, w, a -> Triple(c, w, a) }

    private val plan = combine(programme.schedule(), programme.workouts(), profileRepo.profile) { s, w, p -> Triple(s, w, p) }

    val uiState: StateFlow<TodayUiState> = combine(
        personal,
        healthData,
        activeDates,
        plan,
        tracking.workoutLogs(),
    ) { (checkIn, waterMl, meditation, settings), (healthDays, activities), dates, (schedule, workouts, profile), logs ->
        val todayHealth = healthDays.firstOrNull { it.date == today.toString() }
        val day = schedule.firstOrNull { it.dayOfWeek == today.dayOfWeek.value }
        val session = day?.let { d ->
            TodaySession(
                day = d,
                home = workouts.firstOrNull { it.workout.id == d.homeWorkoutId },
                gym = workouts.firstOrNull { it.workout.id == d.gymWorkoutId },
            )
        }
        val age = profile.age()
        val loggedToday = logs.filter { it.date == today.toString() }.map { it.workoutName }.toSet()
        val trainedToday = activities.isNotEmpty() || loggedToday.isNotEmpty()
        val messages = (if (day?.dayKind == DayKind.REST) MindContent.trainerRest else MindContent.trainerWorkout)
            .mapNotNull { m -> if ("{age}" in m) age?.let { m.replace("{age}", it.toString()) } else m }

        TodayUiState(
            loaded = true,
            date = today,
            session = session,
            checkIn = checkIn,
            recovery = Recovery.score(todayHealth, healthDays, checkIn),
            sleepDebtMin = Recovery.sleepDebtMinutes(healthDays),
            streak = Streaks.compute(dates.first, dates.second, dates.third, today),
            waterMl = waterMl,
            waterTarget = Hydration.target(settings, profile.weightKg, trainedToday),
            meditation = meditation,
            todayHealth = todayHealth,
            garminToday = activities,
            loggedToday = loggedToday,
            fireMessage = messages.getOrNull(today.dayOfYear % messages.size.coerceAtLeast(1)).orEmpty(),
            profile = profile,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    init {
        refreshHcState()
    }

    fun permissionsToRequest(): Set<String> = health.permissionsToRequest()

    fun refreshHcState() {
        viewModelScope.launch {
            val status = health.status()
            val has = if (status == HcStatus.AVAILABLE) health.hasPermissions() else false
            _hcState.value = _hcState.value.copy(status = status, hasPermissions = has, checked = true)
        }
    }

    fun onHcPermissionResult() {
        viewModelScope.launch {
            refreshHcState()
            syncInternal()
        }
    }

    fun syncNow() {
        viewModelScope.launch { syncInternal() }
    }

    private suspend fun syncInternal() {
        _hcState.value = _hcState.value.copy(syncing = true)
        health.safeSync()
        _hcState.value = _hcState.value.copy(syncing = false)
    }

    fun saveCheckIn(mood: Int, energy: Int, stress: Int, note: String) {
        viewModelScope.launch { tracking.saveCheckIn(todayIso, mood, energy, stress, note) }
    }

    fun addWater(deltaMl: Int) {
        viewModelScope.launch { tracking.addWater(todayIso, deltaMl) }
    }

    fun toggleMorningMeditation(current: Boolean) {
        viewModelScope.launch { tracking.setMeditation(todayIso, morning = !current) }
    }

    fun toggleEveningMeditation(current: Boolean) {
        viewModelScope.launch { tracking.setMeditation(todayIso, evening = !current) }
    }

    /** Logs an instructor-led class as a completed session. */
    fun markClassAttended(day: ScheduleDayEntity) {
        viewModelScope.launch {
            tracking.logWorkout(
                date = todayIso,
                dayLabel = com.tarang.elite.data.content.dayName(day.dayOfWeek),
                name = day.title,
                completed = 1,
                total = 1,
            )
        }
    }
}
