package com.tarang.elite.data.settings

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tracks which onboarding and release notes have been seen. Local only. */
class AppMeta(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("meta", Context.MODE_PRIVATE)

    val currentVersion: String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull() ?: "0"

    var introSeen: Boolean
        get() = prefs.getBoolean("introSeen", false)
        set(v) { prefs.edit().putBoolean("introSeen", v).apply() }

    var lastSeenVersion: String?
        get() = prefs.getString("lastSeenVersion", null)
        set(v) { prefs.edit().putString("lastSeenVersion", v).apply() }

    fun markCurrentSeen() { lastSeenVersion = currentVersion }

    companion object {
        /** True once the welcome overlay has gone, so follow-on screens don't stack on top of it. */
        private val _welcomeDone = MutableStateFlow(false)
        val welcomeDone: StateFlow<Boolean> = _welcomeDone.asStateFlow()
        fun setWelcomeDone() { _welcomeDone.value = true }
    }
}
