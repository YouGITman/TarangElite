package com.tarang.elite.data.settings

/** Grouping for the "Your setup" screen. */
enum class ModuleGroup(val label: String) {
    MOVEMENT("Movement"),
    NOURISH("Nourishment"),
    MIND("Mind & coach"),
}

/**
 * Switch-on parts of the app. The user turns these on and off in "Your setup";
 * screens read the enabled set and adapt. Only modules that genuinely change the
 * app live here — no placeholder toggles.
 */
enum class Module(
    val key: String,
    val label: String,
    val blurb: String,
    val group: ModuleGroup,
    val defaultOn: Boolean,
) {
    MOBILITY("mobility", "Mobility & niggles", "Log niggles and injuries, follow mobility routines, and let your coach work around them.", ModuleGroup.MOVEMENT, true),
    VOICE_MEAL("voice_meal", "Speak a meal", "A voice tile on Today to log food by talking.", ModuleGroup.NOURISH, true),
    HYDRATION("hydration", "Hydration", "A quick water top-up tile on Today.", ModuleGroup.NOURISH, true),
    BREATHE("breathe", "Breathwork", "A three-minute breath tile on Today for a steadier reset.", ModuleGroup.MIND, true),
    COACH("coach", "Your coach", "A daily word from your companion on Today.", ModuleGroup.MIND, true);

    companion object {
        fun defaults(): Set<String> = entries.filter { it.defaultOn }.map { it.key }.toSet()
        fun byKey(key: String): Module? = entries.firstOrNull { it.key == key }
    }
}
