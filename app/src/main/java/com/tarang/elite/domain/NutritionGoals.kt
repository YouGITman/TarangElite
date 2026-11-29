package com.tarang.elite.domain

import com.tarang.elite.data.db.FoodEntryEntity
import com.tarang.elite.data.profile.Profile
import com.tarang.elite.data.profile.Sex
import kotlin.math.roundToInt

enum class GoalKind { TARGET, LIMIT }

/**
 * Nutrients the app tracks. Per-100 g values come from labels / Open Food Facts.
 * [micro] nutrients are often missing from labels, so they show coverage.
 */
enum class Nutrient(val label: String, val unit: String, val micro: Boolean = false) {
    KCAL("Calories", "kcal"),
    PROTEIN("Protein", "g"),
    CARBS("Carbs", "g"),
    FAT("Fat", "g"),
    SUGARS("Sugars (total)", "g"),
    SAT_FAT("Saturated fat", "g"),
    FIBRE("Fibre", "g"),
    SALT("Salt", "g"),
    POTASSIUM("Potassium", "mg", micro = true),
    CALCIUM("Calcium", "mg", micro = true),
    IRON("Iron", "mg", micro = true),
    MAGNESIUM("Magnesium", "mg", micro = true),
    VIT_C("Vitamin C", "mg", micro = true),
    VIT_D("Vitamin D", "µg", micro = true),
}

fun FoodEntryEntity.per100(): Map<Nutrient, Double> = buildMap {
    put(Nutrient.KCAL, kcal100)
    put(Nutrient.PROTEIN, protein100)
    put(Nutrient.CARBS, carbs100)
    put(Nutrient.FAT, fat100)
    sugars100?.let { put(Nutrient.SUGARS, it) }
    satFat100?.let { put(Nutrient.SAT_FAT, it) }
    fibre100?.let { put(Nutrient.FIBRE, it) }
    salt100?.let { put(Nutrient.SALT, it) }
    potassiumMg100?.let { put(Nutrient.POTASSIUM, it) }
    calciumMg100?.let { put(Nutrient.CALCIUM, it) }
    ironMg100?.let { put(Nutrient.IRON, it) }
    magnesiumMg100?.let { put(Nutrient.MAGNESIUM, it) }
    vitCMg100?.let { put(Nutrient.VIT_C, it) }
    vitDUg100?.let { put(Nutrient.VIT_D, it) }
}

/** Nutrients for the portion actually eaten. */
fun FoodEntryEntity.portion(): Map<Nutrient, Double> = per100().mapValues { it.value * grams / 100.0 }

data class Goal(val nutrient: Nutrient, val amount: Double, val kind: GoalKind, val note: String)

data class DayTotals(
    val totals: Map<Nutrient, Double>,
    /** How many of the day's foods had a value for each nutrient. */
    val known: Map<Nutrient, Int>,
    val foodCount: Int,
)

object NutritionGoals {

    /**
     * Daily goals calibrated to the profile:
     * - Calories: Mifflin-St Jeor BMR × activity, adjusted for the goal, ±150 kcal training/rest day.
     * - Protein: g per kg for the goal. Fat 25% of calories; carbs make up the rest.
     * - Salt capped at the NHS 6 g, with a note to aim under 5 g (WHO) for blood pressure.
     * - Micronutrients: UK reference nutrient intakes for the person's sex.
     * Falls back to the original meal-plan numbers until the profile is complete.
     */
    fun forDay(profile: Profile, trainingDay: Boolean): List<Goal> {
        val weight = profile.weightKg
        val age = profile.age()
        val height = profile.heightCm
        val male = profile.sex == Sex.MALE

        val kcal: Double
        val kcalNote: String
        if (weight != null && age != null && height != null) {
            val bmr = 10 * weight + 6.25 * height - 5 * age + if (male) 5 else -161
            val daily = bmr * profile.activity.factor + profile.goal.kcalDelta
            kcal = ((daily + if (trainingDay) 150 else -150) / 10).roundToInt() * 10.0
            kcalNote = "${profile.goal.label}, ${if (trainingDay) "training" else "rest"} day · age $age"
        } else {
            kcal = if (trainingDay) 2200.0 else 2000.0
            kcalNote = "Complete your profile to personalise"
        }
        val protein = weight?.let { (it * profile.goal.proteinPerKg).roundToInt().coerceIn(60, 220).toDouble() } ?: 140.0
        val proteinNote = if (weight != null) "${profile.goal.proteinPerKg} g per kg body weight" else "Add your weight to personalise"
        val fat = (kcal * 0.25 / 9).roundToInt().toDouble()
        val carbs = ((kcal - protein * 4 - fat * 9) / 4).roundToInt().coerceAtLeast(50).toDouble()

        return listOf(
            Goal(Nutrient.KCAL, kcal, GoalKind.TARGET, kcalNote),
            Goal(Nutrient.PROTEIN, protein, GoalKind.TARGET, proteinNote),
            Goal(Nutrient.CARBS, carbs, GoalKind.TARGET, "Remaining calories"),
            Goal(Nutrient.FAT, fat, GoalKind.TARGET, "25% of calories"),
            Goal(Nutrient.FIBRE, 30.0, GoalKind.TARGET, "UK recommendation"),
            Goal(Nutrient.SALT, 6.0, GoalKind.LIMIT, "NHS maximum. Aim under 5 g for blood pressure"),
            Goal(Nutrient.SAT_FAT, if (male) 30.0 else 20.0, GoalKind.LIMIT, "NHS maximum"),
            Goal(Nutrient.SUGARS, 90.0, GoalKind.LIMIT, "UK label reference intake (all sugars)"),
            Goal(Nutrient.POTASSIUM, 3500.0, GoalKind.TARGET, "UK reference; helps blood pressure"),
            Goal(Nutrient.CALCIUM, 700.0, GoalKind.TARGET, "UK reference"),
            Goal(Nutrient.IRON, if (male || (age ?: 0) >= 50) 8.7 else 14.8, GoalKind.TARGET, "UK reference"),
            Goal(Nutrient.MAGNESIUM, if (male) 300.0 else 270.0, GoalKind.TARGET, "UK reference"),
            Goal(Nutrient.VIT_C, 40.0, GoalKind.TARGET, "UK reference"),
            Goal(Nutrient.VIT_D, 10.0, GoalKind.TARGET, "Usually covered by a D3 supplement"),
        )
    }

    fun totals(entries: List<FoodEntryEntity>): DayTotals {
        val totals = mutableMapOf<Nutrient, Double>()
        val known = mutableMapOf<Nutrient, Int>()
        entries.forEach { e ->
            e.portion().forEach { (n, v) ->
                totals[n] = (totals[n] ?: 0.0) + v
                known[n] = (known[n] ?: 0) + 1
            }
        }
        return DayTotals(totals, known, entries.size)
    }
}
