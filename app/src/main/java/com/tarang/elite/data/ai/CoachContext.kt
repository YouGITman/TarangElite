package com.tarang.elite.data.ai

import com.tarang.elite.data.content.DayKind
import com.tarang.elite.data.content.dayKind
import com.tarang.elite.data.content.dayName
import com.tarang.elite.data.food.NutritionRepository
import com.tarang.elite.data.profile.ProfileRepository
import com.tarang.elite.data.repo.HealthRepository
import com.tarang.elite.data.repo.ProgrammeRepository
import com.tarang.elite.data.repo.TrackingRepository
import com.tarang.elite.domain.NutritionGoals
import com.tarang.elite.domain.Recovery
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Snapshot of the user's data for the coach's system prompt. Built fresh per conversation.
 * Only this summary is sent to the API — never raw databases.
 */
class CoachContext(
    private val profile: ProfileRepository,
    private val tracking: TrackingRepository,
    private val health: HealthRepository,
    private val programme: ProgrammeRepository,
    private val nutrition: NutritionRepository,
) {

    suspend fun build(screen: String): String {
        val today = LocalDate.now()
        val p = profile.profile.value
        val schedule = programme.schedule().first()
        val workouts = programme.workouts().first().associateBy { it.workout.id }
        val days = health.lastDays(14).first()
        val todayHealth = days.firstOrNull { it.date == today.toString() }
        val checkIn = tracking.checkIn(today.toString()).first()
        val recovery = Recovery.score(todayHealth, days, checkIn)
        val todayPlan = schedule.firstOrNull { it.dayOfWeek == today.dayOfWeek.value }
        val training = todayPlan?.dayKind != DayKind.REST
        val entries = nutrition.entries(today.toString()).first()
        val totals = NutritionGoals.totals(entries).totals
        val goals = NutritionGoals.forDay(p, training)
        val supps = nutrition.supplements().first().filter { it.active }
        val takenIds = nutrition.supplementLogs(today.toString()).first().map { it.supplementId }.toSet()
        val logs = tracking.workoutLogs().first().take(10)
        val activities = health.recentActivities().first().take(10)
        val weekAgo = today.minusDays(6).toString()
        val water = tracking.waterSince(weekAgo).associateBy { it.date }
        val meditation = tracking.meditationSince(weekAgo).associateBy { it.date }
        val checkIns = tracking.recentCheckIns(7).first()
        val bodies = tracking.bodyMetrics().first().takeLast(3)
        val slips = tracking.badFoods().first().filter { it.date >= weekAgo }

        fun n(v: Double?, unit: String = "") = v?.let { (if (it < 10) String.format(Locale.UK, "%.1f", it) else "${it.roundToInt()}") + unit } ?: "?"

        return buildString {
            appendLine("ABOUT THE USER")
            appendLine("- Name: ${p.firstName.ifBlank { "unknown" }}; age ${p.age() ?: "unknown"}; ${p.sex.label}; height ${n(p.heightCm, " cm")}; weight ${n(p.weightKg, " kg")}")
            appendLine("- Activity: ${p.activity.label}; goal: ${p.goal.label}")
            appendLine("- Lives in the UK. Eats a lot of homemade Gujarati/Indian food. May have slightly high blood pressure (being monitored) and has had low iron.")
            appendLine()
            appendLine("TODAY (${today}, ${dayName(today.dayOfWeek.value)}) — user is on the '$screen' screen")
            todayPlan?.let { d ->
                val linked = listOfNotNull(d.homeWorkoutId?.let { workouts[it]?.workout?.name?.let { n -> "home: $n" } }, d.gymWorkoutId?.let { workouts[it]?.workout?.name?.let { n -> "gym: $n" } })
                appendLine("- Plan: ${d.kind} '${d.title}' ${linked.joinToString(prefix = "(", postfix = ")").takeIf { linked.isNotEmpty() } ?: ""}")
            }
            appendLine("- Check-in: " + (checkIn?.let { "mood ${it.mood}/5, energy ${it.energy}/10, stress ${it.stress}/10" + (it.note.takeIf { s -> s.isNotBlank() }?.let { s -> ", note: \"$s\"" } ?: "") } ?: "not done"))
            appendLine("- Recovery score: " + (recovery?.let { r -> "${r.score} (${r.label}); " + r.components.joinToString { "${it.name} ${it.score}" } } ?: "locked until check-in"))
            appendLine("- Garmin today: steps ${todayHealth?.steps ?: "?"}, sleep ${todayHealth?.sleepMinutes?.let { "${it / 60}h${it % 60}m" } ?: "?"} (deep ${todayHealth?.deepMinutes ?: "?"}m, REM ${todayHealth?.remMinutes ?: "?"}m), resting HR ${todayHealth?.restingHr ?: "?"}, HRV ${n(todayHealth?.hrvMs, " ms")}")
            appendLine()
            appendLine("FOOD TODAY (${entries.size} items)")
            entries.forEach { e -> appendLine("- ${e.meal.lowercase()}: ${e.name} ${n(e.grams, " g")}") }
            appendLine("Totals vs goals: " + goals.joinToString("; ") { g -> "${g.nutrient.label} ${n(totals[g.nutrient] ?: 0.0)}/${n(g.amount)}${g.nutrient.unit}${if (g.kind.name == "LIMIT") " max" else ""}" })
            appendLine()
            appendLine("WATER (goal 3.0 L/day): today ${n((water[today.toString()]?.ml ?: 0) / 1000.0, " L")}; last 7 days: " +
                (0..6).map { today.minusDays(it.toLong()).toString() }.reversed().joinToString { d -> "${d.takeLast(5)} ${n((water[d]?.ml ?: 0) / 1000.0, "L")}" })
            appendLine("MEDITATION last 7 days (morning/evening, breathing cycles): " +
                (0..6).map { today.minusDays(it.toLong()).toString() }.reversed().joinToString { d ->
                    val m = meditation[d]
                    "${d.takeLast(5)} ${if (m?.morning == true) "AM" else "-"}/${if (m?.evening == true) "PM" else "-"}/${m?.breathCycles ?: 0}"
                })
            appendLine("CHECK-INS last 7 days (mood/5, energy/10, stress/10): " + checkIns.reversed().joinToString { "${it.date.takeLast(5)} ${it.mood}/${it.energy}/${it.stress}" })
            appendLine("BODY READINGS (latest last): " + bodies.joinToString { b ->
                "${Instant.ofEpochMilli(b.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()} ${n(b.weightKg, "kg")}, fat ${n(b.bodyFatPct, "%")}, muscle ${n(b.muscleKg, "kg")}"
            }.ifBlank { "none logged" })
            appendLine("HONESTY LOG (off-plan food, last 7 days): " + slips.joinToString { "${it.date.takeLast(5)} ${it.food}" }.ifBlank { "none" })
            appendLine("SUPPLEMENTS: " + supps.joinToString { "${it.name} (${it.dose}, ${it.timing})${if (it.id in takenIds) " ✓ taken today" else ""}" })
            appendLine()
            appendLine("LAST 14 DAYS (date: steps / sleep min / resting HR / HRV)")
            days.sortedBy { it.date }.forEach { d -> appendLine("- ${d.date}: ${d.steps ?: "?"} / ${d.sleepMinutes ?: "?"} / ${d.restingHr ?: "?"} / ${n(d.hrvMs)}") }
            appendLine()
            appendLine("WEEKLY PLAN: " + schedule.joinToString("; ") { "${dayName(it.dayOfWeek).take(3)} ${it.title}" })
            appendLine("RECENT LOGGED SESSIONS: " + logs.joinToString("; ") { "${it.date} ${it.workoutName} ${it.completed}/${it.total}" })
            appendLine("RECENT GARMIN SESSIONS: " + activities.joinToString("; ") {
                "${Instant.ofEpochMilli(it.startMillis).atZone(ZoneId.systemDefault()).toLocalDate()} ${it.title} ${it.durationMinutes} min"
            })
            appendLine("NOT AVAILABLE TO YOU: Garmin Body Battery, stress score and training load (Garmin doesn't share them); blood pressure readings (not logged in the app yet); reminders.")
            appendLine("HOME KIT: Centr resistance tube bands (5 levels), fabric loop bands, straight bar, door anchor, ankle straps; kettlebells 8/5/3 kg; 3-level step; 2 × 1.14 kg hand weights.")
        }
    }
}
