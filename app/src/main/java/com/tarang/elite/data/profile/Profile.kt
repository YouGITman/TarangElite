package com.tarang.elite.data.profile

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.Period

enum class Sex(val label: String) { MALE("Male"), FEMALE("Female") }

enum class ActivityLevel(val label: String, val factor: Double, val detail: String) {
    LIGHT("Light", 1.375, "Desk-based, trains 1–3 days"),
    MODERATE("Moderate", 1.55, "Trains 3–5 days"),
    HIGH("High", 1.725, "Trains 6–7 days or physical job"),
}

enum class BodyGoal(val label: String, val kcalDelta: Int, val proteinPerKg: Double) {
    LOSE_FAT("Lose fat", -400, 2.0),
    RECOMP("Recomp", -150, 1.8),
    BUILD("Build muscle", 250, 1.6),
}

data class Profile(
    val name: String = "",
    val dateOfBirth: LocalDate? = null,
    val sex: Sex = Sex.MALE,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val weightUpdatedAt: Long = 0,
    val activity: ActivityLevel = ActivityLevel.MODERATE,
    val goal: BodyGoal = BodyGoal.RECOMP,
) {
    fun age(today: LocalDate = LocalDate.now()): Int? = dateOfBirth?.let { Period.between(it, today).years }
    val firstName: String get() = name.trim().substringBefore(' ')
    val isComplete: Boolean get() = dateOfBirth != null && heightCm != null && weightKg != null
}

/** Small, local-only profile store. Everything stays on the phone. */
class ProfileRepository(context: Context) {

    private val prefs = context.getSharedPreferences("profile", Context.MODE_PRIVATE)
    private val _profile = MutableStateFlow(read())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    fun save(p: Profile) {
        prefs.edit()
            .putString("name", p.name)
            .putString("dob", p.dateOfBirth?.toString())
            .putString("sex", p.sex.name)
            .putString("height", p.heightCm?.toString())
            .putString("weight", p.weightKg?.toString())
            .putLong("weightAt", p.weightUpdatedAt)
            .putString("activity", p.activity.name)
            .putString("goal", p.goal.name)
            .apply()
        _profile.value = p
    }

    private fun read(): Profile = Profile(
        name = prefs.getString("name", null) ?: "Tarang",
        dateOfBirth = prefs.getString("dob", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        sex = prefs.getString("sex", null)?.let { s -> Sex.entries.firstOrNull { it.name == s } } ?: Sex.MALE,
        heightCm = prefs.getString("height", null)?.toDoubleOrNull(),
        weightKg = prefs.getString("weight", null)?.toDoubleOrNull(),
        weightUpdatedAt = prefs.getLong("weightAt", 0),
        activity = prefs.getString("activity", null)?.let { s -> ActivityLevel.entries.firstOrNull { it.name == s } }
            ?: ActivityLevel.MODERATE,
        goal = prefs.getString("goal", null)?.let { s -> BodyGoal.entries.firstOrNull { it.name == s } } ?: BodyGoal.RECOMP,
    )
}
