package com.tarang.elite.ui.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Shortcuts fired from the welcome screen (and anywhere else that wants a one-tap jump). */
enum class QuickAction { ADD_FOOD, SPEAK_MEAL, WATER, TRAIN, BREATHE, COACH, MOBILITY }

/**
 * One pending shortcut at a time. The root scaffold handles navigation; the destination
 * screen consumes the action once it has acted on it (e.g. Fuel opens the add-food sheet).
 */
object QuickActions {
    private val _pending = MutableStateFlow<QuickAction?>(null)
    val pending: StateFlow<QuickAction?> = _pending.asStateFlow()

    fun fire(action: QuickAction) { _pending.value = action }

    fun consume(action: QuickAction) {
        if (_pending.value == action) _pending.value = null
    }
}
