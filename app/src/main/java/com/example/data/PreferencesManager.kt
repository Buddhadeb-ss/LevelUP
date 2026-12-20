package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "baselayer_prefs")

@JsonClass(generateAdapter = true)
data class AppPreferences(
    val examPauseMode: Boolean = false,
    val accentPreset: String = "emerald",
    val defaultSnoozeMinutes: Int = 10,
    val gymStreakCount: Int = 5,
    val gymStreakFrozenValue: Int = 5,
    val lastRolloverDateIso: String = "",
    val hasSeeded: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val EXAM_PAUSE_MODE = booleanPreferencesKey("exam_pause_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val DEFAULT_SNOOZE = intPreferencesKey("default_snooze_minutes")
        val GYM_STREAK = intPreferencesKey("gym_streak_count")
        val GYM_STREAK_FROZEN = intPreferencesKey("gym_streak_frozen_value")
        val LAST_ROLLOVER_DATE = stringPreferencesKey("last_rollover_date_iso")
        val HAS_SEEDED = booleanPreferencesKey("has_seeded")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            examPauseMode = prefs[Keys.EXAM_PAUSE_MODE] ?: false,
            accentPreset = prefs[Keys.ACCENT_PRESET] ?: "emerald",
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE] ?: 10,
            gymStreakCount = prefs[Keys.GYM_STREAK] ?: 0,
            gymStreakFrozenValue = prefs[Keys.GYM_STREAK_FROZEN] ?: 0,
            lastRolloverDateIso = prefs[Keys.LAST_ROLLOVER_DATE] ?: "",
            hasSeeded = prefs[Keys.HAS_SEEDED] ?: false
        )
    }

    suspend fun getOnce(): AppPreferences = preferencesFlow.first()

    suspend fun setExamPauseMode(enabled: Boolean, currentStreak: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EXAM_PAUSE_MODE] = enabled
            if (enabled) {
                prefs[Keys.GYM_STREAK_FROZEN] = currentStreak
            } else {
                prefs[Keys.GYM_STREAK] = prefs[Keys.GYM_STREAK_FROZEN] ?: currentStreak
            }
        }
    }

    suspend fun setAccentPreset(key: String) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = key }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.DEFAULT_SNOOZE] = minutes }
    }

    suspend fun setGymStreakCount(count: Int) {
        context.dataStore.edit {
            it[Keys.GYM_STREAK] = count
            it[Keys.GYM_STREAK_FROZEN] = count
        }
    }

    suspend fun setLastRolloverDate(iso: String) {
        context.dataStore.edit { it[Keys.LAST_ROLLOVER_DATE] = iso }
    }

    suspend fun setHasSeeded(seeded: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEDED] = seeded }
    }

    suspend fun restoreAll(snapshot: AppPreferences) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EXAM_PAUSE_MODE] = snapshot.examPauseMode
            prefs[Keys.ACCENT_PRESET] = snapshot.accentPreset
            prefs[Keys.DEFAULT_SNOOZE] = snapshot.defaultSnoozeMinutes
            prefs[Keys.GYM_STREAK] = snapshot.gymStreakCount
            prefs[Keys.GYM_STREAK_FROZEN] = snapshot.gymStreakFrozenValue
            prefs[Keys.LAST_ROLLOVER_DATE] = snapshot.lastRolloverDateIso
            prefs[Keys.HAS_SEEDED] = true
        }
    }
}
