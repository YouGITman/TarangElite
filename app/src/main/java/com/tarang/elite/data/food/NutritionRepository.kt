package com.tarang.elite.data.food

import android.content.Context
import com.tarang.elite.data.db.AppDatabase
import com.tarang.elite.data.db.FoodEntryEntity
import com.tarang.elite.data.db.SupplementEntity
import com.tarang.elite.data.db.SupplementLogEntity
import com.tarang.elite.domain.Nutrient
import com.tarang.elite.domain.per100
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"), LUNCH("Lunch"), DINNER("Dinner"), SNACKS("Snacks");

    companion object {
        fun of(raw: String) = entries.firstOrNull { it.name == raw } ?: SNACKS

        /** Sensible default by time of day. */
        fun forHour(hour: Int) = when (hour) {
            in 4..10 -> BREAKFAST
            in 11..14 -> LUNCH
            in 17..21 -> DINNER
            else -> SNACKS
        }
    }
}

class NutritionRepository(private val context: Context, private val db: AppDatabase) {

    private val food get() = db.foodDao()
    private val supps get() = db.supplementDao()

    fun entries(date: String): Flow<List<FoodEntryEntity>> = food.forDate(date)

    /** Distinct recently logged foods (newest first) for one-tap re-adding. */
    fun recentFoods(limit: Int = 15): Flow<List<FoodProduct>> = food.recent().map { list ->
        list.distinctBy { it.barcode ?: (it.name.lowercase() + "|" + it.brand.lowercase()) }
            .take(limit)
            .map { it.toProduct() }
    }

    suspend fun add(product: FoodProduct, grams: Double, meal: MealSlot, date: String) {
        val p = product.per100
        food.insert(
            FoodEntryEntity(
                date = date,
                meal = meal.name,
                timestamp = System.currentTimeMillis(),
                name = product.name,
                brand = product.brand,
                barcode = product.barcode,
                source = product.source,
                grams = grams,
                kcal100 = p[Nutrient.KCAL] ?: 0.0,
                protein100 = p[Nutrient.PROTEIN] ?: 0.0,
                carbs100 = p[Nutrient.CARBS] ?: 0.0,
                fat100 = p[Nutrient.FAT] ?: 0.0,
                sugars100 = p[Nutrient.SUGARS],
                satFat100 = p[Nutrient.SAT_FAT],
                fibre100 = p[Nutrient.FIBRE],
                salt100 = p[Nutrient.SALT],
                potassiumMg100 = p[Nutrient.POTASSIUM],
                calciumMg100 = p[Nutrient.CALCIUM],
                ironMg100 = p[Nutrient.IRON],
                magnesiumMg100 = p[Nutrient.MAGNESIUM],
                vitCMg100 = p[Nutrient.VIT_C],
                vitDUg100 = p[Nutrient.VIT_D],
            ),
        )
    }

    suspend fun updatePortion(id: Long, grams: Double, meal: MealSlot) = food.updatePortion(id, grams, meal.name)
    suspend fun delete(id: Long) = food.delete(id)

    // ---- Supplements ----

    fun supplements(): Flow<List<SupplementEntity>> = supps.all()
    fun supplementLogs(date: String): Flow<List<SupplementLogEntity>> = supps.logsFor(date)
    fun supplementLogsSince(date: String): Flow<List<SupplementLogEntity>> = supps.logsSince(date)

    suspend fun setTaken(date: String, id: Long, taken: Boolean) {
        if (taken) supps.log(SupplementLogEntity(date, id, System.currentTimeMillis())) else supps.unlog(date, id)
    }

    suspend fun saveSupplement(s: SupplementEntity) = supps.upsert(s)

    suspend fun deleteSupplement(id: Long) {
        supps.deleteLogsFor(id)
        supps.delete(id)
    }

    /** Adds Tarang's current stack once; deleting them later won't bring them back. */
    suspend fun ensureSupplementsSeeded() {
        val prefs = context.getSharedPreferences("seed_flags", Context.MODE_PRIVATE)
        if (prefs.getBoolean("supplements_v1", false)) return
        if (supps.count() == 0) {
            supps.insertAll(
                listOf(
                    SupplementEntity(0, "Vegan omega-3", "1 capsule", "With a meal", "", true, 1),
                    SupplementEntity(0, "Iron", "1 tablet", "Morning", "Take with vitamin C, 2 h away from magnesium, tea and coffee. Retest bloods.", true, 2),
                    SupplementEntity(0, "Magnesium (3-in-1)", "1 dose", "Evening", "Keep 2 h apart from iron", true, 3),
                    SupplementEntity(0, "Vitamin D3 + K2", "1 dose", "With a meal", "", true, 4),
                    SupplementEntity(0, "Ultraman multivitamin", "1 tablet", "Occasionally", "Contains iron, D and K — check for doubling up", true, 5),
                ),
            )
        }
        prefs.edit().putBoolean("supplements_v1", true).apply()
    }
}

private fun FoodEntryEntity.toProduct() = FoodProduct(
    barcode = barcode,
    name = name,
    brand = brand,
    servingGrams = grams,
    servingLabel = null,
    per100 = per100(),
    source = source,
)
