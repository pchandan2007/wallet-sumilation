package com.example.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

data class UserPrefsSnapshot(
    val lastUserId: Long? = null,
    val biometricEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val failedPinAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val completedLessonIds: Set<String> = emptySet(),
    val bestQuizScore: Int = 0,
    val hideBalance: Boolean = false
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "finpocket_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAST_USER_ID = longPreferencesKey("last_user_id")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FAILED_PIN_ATTEMPTS = intPreferencesKey("failed_pin_attempts")
        val LOCKOUT_UNTIL_MILLIS = longPreferencesKey("lockout_until_millis")
        val COMPLETED_LESSONS = stringSetPreferencesKey("completed_lessons")
        val BEST_QUIZ_SCORE = intPreferencesKey("best_quiz_score")
        val HIDE_BALANCE = booleanPreferencesKey("hide_balance")
    }

    val preferencesFlow: Flow<UserPrefsSnapshot> = context.dataStore.data.map { prefs ->
        val storedId = prefs[Keys.LAST_USER_ID]
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val theme = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        UserPrefsSnapshot(
            lastUserId = if (storedId != null && storedId > 0L) storedId else null,
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            themeMode = theme,
            failedPinAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0,
            lockoutUntilMillis = prefs[Keys.LOCKOUT_UNTIL_MILLIS] ?: 0L,
            completedLessonIds = prefs[Keys.COMPLETED_LESSONS] ?: emptySet(),
            bestQuizScore = prefs[Keys.BEST_QUIZ_SCORE] ?: 0,
            hideBalance = prefs[Keys.HIDE_BALANCE] ?: false
        )
    }

    suspend fun setLastUserId(userId: Long?) {
        context.dataStore.edit { prefs ->
            if (userId != null && userId > 0L) {
                prefs[Keys.LAST_USER_ID] = userId
            } else {
                prefs.remove(Keys.LAST_USER_ID)
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setHideBalance(hidden: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIDE_BALANCE] = hidden
        }
    }

    suspend fun recordFailedPinAttempt(maxAttempts: Int = 3, lockoutDurationMs: Long = 30_000L): Pair<Int, Long> {
        var newAttempts = 0
        var newLockoutUntil = 0L
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0) + 1
            if (current >= maxAttempts) {
                newAttempts = current
                newLockoutUntil = System.currentTimeMillis() + lockoutDurationMs
                prefs[Keys.FAILED_PIN_ATTEMPTS] = current
                prefs[Keys.LOCKOUT_UNTIL_MILLIS] = newLockoutUntil
            } else {
                newAttempts = current
                newLockoutUntil = prefs[Keys.LOCKOUT_UNTIL_MILLIS] ?: 0L
                prefs[Keys.FAILED_PIN_ATTEMPTS] = current
            }
        }
        return newAttempts to newLockoutUntil
    }

    suspend fun resetPinLockout() {
        context.dataStore.edit { prefs ->
            prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MILLIS] = 0L
        }
    }

    suspend fun toggleLessonCompleted(lessonId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_LESSONS] ?: emptySet()
            prefs[Keys.COMPLETED_LESSONS] = if (lessonId in current) {
                current - lessonId
            } else {
                current + lessonId
            }
        }
    }

    suspend fun updateBestQuizScore(score: Int) {
        context.dataStore.edit { prefs ->
            val existing = prefs[Keys.BEST_QUIZ_SCORE] ?: 0
            if (score > existing) {
                prefs[Keys.BEST_QUIZ_SCORE] = score
            }
        }
    }
}
