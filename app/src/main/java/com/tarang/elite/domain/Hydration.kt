package com.tarang.elite.domain

import com.tarang.elite.data.settings.AppSettings
import com.tarang.elite.data.settings.WaterMode
import kotlin.math.roundToInt

data class WaterTarget(val ml: Int, val trainingBoost: Boolean, val smart: Boolean)

object Hydration {

    private const val TRAINING_EXTRA_ML = 500

    /**
     * Smart target: ~33 ml per kg body weight for drinks (food covers the rest),
     * clamped to 2.0–2.5 L and rounded to 250 ml, plus 500 ml once a session is
     * logged or Garmin records one today.
     */
    fun target(settings: AppSettings, weightKg: Double?, trainedToday: Boolean): WaterTarget {
        if (settings.waterMode == WaterMode.FIXED) {
            return WaterTarget(settings.fixedWaterMl, trainingBoost = false, smart = false)
        }
        val base = weightKg
            ?.let { ((it * 33) / 250).roundToInt() * 250 }
            ?.coerceIn(2000, 2500)
            ?: 2250
        val ml = base + if (trainedToday) TRAINING_EXTRA_ML else 0
        return WaterTarget(ml, trainingBoost = trainedToday, smart = true)
    }
}
