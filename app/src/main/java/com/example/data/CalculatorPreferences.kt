package com.example.data

import android.content.Context
import com.example.math.AngleMode
import com.example.ui.theme.ThemePreference
import org.json.JSONArray
import org.json.JSONObject

data class CalculationEntry(
    val id: Long,
    val expression: String,
    val resultRaw: String,
    val resultFormatted: String,
    val timestampMillis: Long
)

class CalculatorPreferences(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadHistory(): List<CalculationEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        CalculationEntry(
                            id = obj.getLong("id"),
                            expression = obj.getString("expression"),
                            resultRaw = obj.getString("resultRaw"),
                            resultFormatted = obj.getString("resultFormatted"),
                            timestampMillis = obj.getLong("timestampMillis")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveHistory(entries: List<CalculationEntry>) {
        val array = JSONArray()
        entries.take(MAX_HISTORY_ITEMS).forEach { entry ->
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("expression", entry.expression)
                put("resultRaw", entry.resultRaw)
                put("resultFormatted", entry.resultFormatted)
                put("timestampMillis", entry.timestampMillis)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    fun loadThemePreference(): ThemePreference {
        val saved = prefs.getString(KEY_THEME, ThemePreference.SYSTEM.name)
        return runCatching { ThemePreference.valueOf(saved ?: ThemePreference.SYSTEM.name) }
            .getOrDefault(ThemePreference.SYSTEM)
    }

    fun saveThemePreference(theme: ThemePreference) {
        prefs.edit().putString(KEY_THEME, theme.name).apply()
    }

    fun loadAngleMode(): AngleMode {
        val saved = prefs.getString(KEY_ANGLE_MODE, AngleMode.DEG.name)
        return runCatching { AngleMode.valueOf(saved ?: AngleMode.DEG.name) }
            .getOrDefault(AngleMode.DEG)
    }

    fun saveAngleMode(mode: AngleMode) {
        prefs.edit().putString(KEY_ANGLE_MODE, mode.name).apply()
    }

    fun loadHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)

    fun saveHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "calc_preferences"
        private const val KEY_HISTORY = "history_json"
        private const val KEY_THEME = "theme_preference"
        private const val KEY_ANGLE_MODE = "angle_mode"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val MAX_HISTORY_ITEMS = 60
    }
}
