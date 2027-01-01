package com.example.tvremote.data

import android.content.Context

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class SavedTv(val name: String, val host: String)

/** App preferences, plus the TVs this phone has paired with (saved TVs). */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("tvremote_settings", Context.MODE_PRIVATE)

    fun haptics(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)

    fun setHaptics(on: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, on).apply()
    }

    fun sounds(): Boolean = prefs.getBoolean(KEY_SOUNDS, false)

    fun setSounds(on: Boolean) {
        prefs.edit().putBoolean(KEY_SOUNDS, on).apply()
    }

    fun theme(): ThemeMode =
        runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)

    fun setTheme(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun savedTvs(): List<SavedTv> =
        (prefs.getStringSet(KEY_TVS, null) ?: emptySet())
            .map { entry ->
                val parts = entry.split('\n', limit = 2)
                SavedTv(name = parts.getOrElse(1) { parts[0] }, host = parts[0])
            }
            .sortedBy { it.name }

    fun saveTv(tv: SavedTv) {
        val updated = (prefs.getStringSet(KEY_TVS, null) ?: emptySet())
            .filterNot { it.startsWith("${tv.host}\n") }
            .toMutableSet()
        updated.add("${tv.host}\n${tv.name}")
        prefs.edit().putStringSet(KEY_TVS, updated).apply()
    }

    fun forgetTv(host: String) {
        val updated = (prefs.getStringSet(KEY_TVS, null) ?: emptySet())
            .filterNot { it.startsWith("$host\n") }
            .toSet()
        prefs.edit().putStringSet(KEY_TVS, updated).apply()
    }

    private companion object {
        const val KEY_HAPTICS = "haptics"
        const val KEY_SOUNDS = "sounds"
        const val KEY_THEME = "theme"
        const val KEY_TVS = "saved_tvs"
    }
}
