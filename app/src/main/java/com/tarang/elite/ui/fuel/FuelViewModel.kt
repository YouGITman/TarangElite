package com.tarang.elite.ui.fuel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tarang.elite.data.content.DayKind
import com.tarang.elite.data.content.dayKind
import com.tarang.elite.data.db.BadFoodEntity
import com.tarang.elite.data.db.FoodEntryEntity
import com.tarang.elite.data.db.SupplementEntity
import com.tarang.elite.data.food.FoodProduct
import com.tarang.elite.data.food.LookupResult
import com.tarang.elite.data.food.MealSlot
import com.tarang.elite.data.food.NutritionRepository
import com.tarang.elite.data.food.OpenFoodFacts
import com.tarang.elite.data.profile.ProfileRepository
import com.tarang.elite.data.repo.ProgrammeRepository
import com.tarang.elite.data.repo.TrackingRepository
import com.tarang.elite.domain.DayTotals
import com.tarang.elite.domain.Goal
import com.tarang.elite.domain.NutritionGoals
import com.tarang.elite.domain.per100
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class SupplementRow(val supplement: SupplementEntity, val takenToday: Boolean, val takenLast7: Int)

data class FuelUiState(
    val date: LocalDate = LocalDate.now(),
    val trainingDay: Boolean = true,
    val entries: List<FoodEntryEntity> = emptyList(),
    val totals: DayTotals = DayTotals(emptyMap(), emptyMap(), 0),
    val goals: List<Goal> = emptyList(),
    val supplements: List<SupplementRow> = emptyList(),
    val profileComplete: Boolean = false,
)

/** What the add-food flow is showing. */
sealed interface AddFlow {
    data object Closed : AddFlow
    data class Searching(
        val query: String = "",
        val loading: Boolean = false,
        val results: List<FoodProduct> = emptyList(),
        val message: String? = null,
    ) : AddFlow
    data class LookingUp(val barcode: String) : AddFlow
    data class NotFound(val barcode: String) : AddFlow
    data class Error(val message: String) : AddFlow
    data class Portion(val product: FoodProduct, val editingId: Long? = null, val grams: Double? = null, val meal: MealSlot? = null) : AddFlow
    data class Manual(val barcode: String? = null) : AddFlow
}

@OptIn(ExperimentalCoroutinesApi::class)
class FuelViewModel(
    private val nutrition: NutritionRepository,
    programme: ProgrammeRepository,
    profileRepo: ProfileRepository,
    private val tracking: TrackingRepository,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())

    private val _addFlow = MutableStateFlow<AddFlow>(AddFlow.Closed)
    val addFlow: StateFlow<AddFlow> = _addFlow.asStateFlow()

    val recentFoods: StateFlow<List<FoodProduct>> = nutrition.recentFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val badFoods: StateFlow<List<BadFoodEntity>> = tracking.badFoods()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val supplementRows = selectedDate.flatMapLatest { date ->
        combine(
            nutrition.supplements(),
            nutrition.supplementLogs(date.toString()),
            nutrition.supplementLogsSince(date.minusDays(6).toString()),
        ) { supps, today, week ->
            val todayIds = today.map { it.supplementId }.toSet()
            supps.filter { it.active }.map { s ->
                SupplementRow(
                    supplement = s,
                    takenToday = s.id in todayIds,
                    takenLast7 = week.count { it.supplementId == s.id && it.date <= date.toString() },
                )
            }
        }
    }

    val uiState: StateFlow<FuelUiState> = selectedDate.flatMapLatest { date ->
        combine(
            nutrition.entries(date.toString()),
            programme.schedule(),
            profileRepo.profile,
            supplementRows,
        ) { entries, schedule, profile, supps ->
            val training = schedule.firstOrNull { it.dayOfWeek == date.dayOfWeek.value }?.dayKind != DayKind.REST
            FuelUiState(
                date = date,
                trainingDay = training,
                entries = entries,
                totals = NutritionGoals.totals(entries),
                goals = NutritionGoals.forDay(profile, training),
                supplements = supps,
                profileComplete = profile.isComplete,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FuelUiState())

    fun shiftDate(days: Long) {
        val next = selectedDate.value.plusDays(days)
        if (!next.isAfter(LocalDate.now())) selectedDate.value = next
    }

    // ---- Add-food flow ----

    fun openSearch() { _addFlow.value = AddFlow.Searching() }
    fun openManual(barcode: String? = null) { _addFlow.value = AddFlow.Manual(barcode) }
    fun close() { searchJob?.cancel(); _addFlow.value = AddFlow.Closed }
    fun showError(message: String) { _addFlow.value = AddFlow.Error(message) }
    fun choose(product: FoodProduct) { _addFlow.value = AddFlow.Portion(product) }

    fun editEntry(entry: FoodEntryEntity) {
        val product = FoodProduct(entry.barcode, entry.name, entry.brand, null, null, entry.per100(), entry.source)
        _addFlow.value = AddFlow.Portion(product, editingId = entry.id, grams = entry.grams, meal = MealSlot.of(entry.meal))
    }

    fun lookup(barcode: String) {
        _addFlow.value = AddFlow.LookingUp(barcode)
        viewModelScope.launch {
            _addFlow.value = when (val r = OpenFoodFacts.lookup(barcode)) {
                is LookupResult.Found -> AddFlow.Portion(r.product)
                LookupResult.NotFound -> AddFlow.NotFound(barcode)
                is LookupResult.Failed -> AddFlow.Error(r.message)
            }
        }
    }

    private var searchJob: Job? = null

    fun search(query: String) {
        if (query.isBlank()) return
        // Typed barcode (the digits under the bars) goes straight to a lookup.
        val digits = query.filter { !it.isWhitespace() }
        if (digits.length in 8..14 && digits.all { it.isDigit() }) {
            lookup(digits)
            return
        }
        searchJob?.cancel()
        _addFlow.value = AddFlow.Searching(query = query, loading = true)
        searchJob = viewModelScope.launch {
            var error: String? = null
            val results = OpenFoodFacts.search(query) { error = it }
            _addFlow.value = AddFlow.Searching(
                query = query,
                results = results,
                message = error ?: if (results.isEmpty()) "Nothing found. Try fewer words, or add it manually." else null,
            )
        }
    }

    fun savePortion(flow: AddFlow.Portion, grams: Double, meal: MealSlot) {
        viewModelScope.launch {
            if (flow.editingId != null) {
                nutrition.updatePortion(flow.editingId, grams, meal)
            } else {
                nutrition.add(flow.product, grams, meal, selectedDate.value.toString())
            }
            _addFlow.value = AddFlow.Closed
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { nutrition.delete(id) }
    }

    // ---- Supplements & honesty log ----

    fun setTaken(id: Long, taken: Boolean) {
        viewModelScope.launch { nutrition.setTaken(selectedDate.value.toString(), id, taken) }
    }

    fun saveSupplement(s: SupplementEntity) {
        viewModelScope.launch { nutrition.saveSupplement(s) }
    }

    fun deleteSupplement(id: Long) {
        viewModelScope.launch { nutrition.deleteSupplement(id) }
    }

    val allSupplements: StateFlow<List<SupplementEntity>> = nutrition.supplements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun logBadFood(food: String) {
        if (food.isBlank()) return
        viewModelScope.launch { tracking.logBadFood(food.trim()) }
    }
}
