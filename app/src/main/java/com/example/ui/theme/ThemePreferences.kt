package com.example.ui.theme

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.Calendar

enum class AppThemeMode(
    val label: String,
    val shortLabel: String
) {
    DEFAULT(label = "Default", shortLabel = "Auto"),
    NORMAL(label = "Normal", shortLabel = "Normal"),
    DARK(label = "Dark", shortLabel = "Dark");

    companion object {
        fun fromStored(raw: String?): AppThemeMode {
            return entries.firstOrNull { it.name == raw } ?: DEFAULT
        }
    }
}

object ThemeSchedule {
    const val DAY_START_HOUR = 6
    const val NIGHT_START_HOUR = 19

    fun currentHourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    fun isDarkForTime(hourOfDay: Int): Boolean {
        val normalized = ((hourOfDay % 24) + 24) % 24
        return normalized < DAY_START_HOUR || normalized >= NIGHT_START_HOUR
    }

    fun resolveDarkTheme(mode: AppThemeMode, hourOfDay: Int): Boolean {
        return when (mode) {
            AppThemeMode.DARK -> true
            AppThemeMode.NORMAL -> false
            AppThemeMode.DEFAULT -> isDarkForTime(hourOfDay)
        }
    }
}

private val Context.themePreferencesDataStore by preferencesDataStore(name = "pg_theme_preferences")

class ThemePreferencesRepository(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("app_theme_mode")

    val themeModeFlow: Flow<AppThemeMode> = context.themePreferencesDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppThemeMode.fromStored(prefs[themeModeKey])
        }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.themePreferencesDataStore.edit { prefs ->
            prefs[themeModeKey] = mode.name
        }
    }
}
