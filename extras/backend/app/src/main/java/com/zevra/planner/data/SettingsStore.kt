package com.zevra.planner.data

import android.content.Context
import androidx.core.content.edit
import com.zevra.planner.domain.Accent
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

    var lastUserId: String?
        get() = prefs.getString("user", null)
        set(value) = prefs.edit { if (value == null) remove("user").remove("name") else putString("user", value) }

    var name: String
        get() = prefs.getString("name", "").orEmpty()
        set(value) = prefs.edit { putString("name", value) }
}
