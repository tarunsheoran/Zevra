package com.zevra.planner.data

import android.content.Context
import androidx.core.content.edit
import com.zevra.planner.model.Accent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

data class Appearance(val mode: ThemeMode, val accent: Accent)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _appearance = MutableStateFlow(
        Appearance(
            ThemeMode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: ThemeMode.SYSTEM,
            Accent.from(prefs.getString("accent", null).orEmpty()),
        ),
    )
    val appearance: StateFlow<Appearance> = _appearance

    fun setAppearance(value: Appearance) {
        prefs.edit { putString("mode", value.mode.name).putString("accent", value.accent.key) }
        _appearance.value = value
    }

    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false)
        set(value) = prefs.edit { putBoolean("onboarded", value) }

    private val _switches = MutableStateFlow(prefs.getStringSet("off", emptySet()).orEmpty().toSet())

    /** Names of the switches turned off. Everything starts on. */
    val switchedOff: StateFlow<Set<String>> = _switches

    fun setSwitch(name: String, on: Boolean) {
        val next = if (on) _switches.value - name else _switches.value + name
        prefs.edit { putStringSet("off", next) }
        _switches.value = next
    }
}
