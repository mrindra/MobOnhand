package com.onhandrecipes.mobile.data.repo

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    ;

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/**
 * Client-only theme preference persisted on-device in [SharedPreferences].
 * Supports Light, Dark, or following the Android system theme.
 */
class ThemeStore(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    private val _mode = MutableStateFlow(ThemeMode.fromKey(prefs.getString(KEY_MODE, null)))
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    fun setMode(mode: ThemeMode) {
        _mode.value = mode
        prefs.edit { putString(KEY_MODE, mode.key) }
    }

    fun toggleLightDark(currentlyDark: Boolean) {
        setMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    private companion object {
        const val PREFS_NAME = "onhand_theme"
        const val KEY_MODE = "theme_mode"
    }
}
