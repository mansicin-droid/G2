package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.gameDataStore by preferencesDataStore(name = "gokada_kasifleri_prefs")

data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val lowGraphics: Boolean = false,
    val tutorialSeen: Boolean = false,
    val bestLevel1Stars: Int = 0,
    val onlineEnabled: Boolean = false,
    val freeChatEnabled: Boolean = false,
    val dailyLimitMinutes: Int = 0,
    val usedSecondsToday: Int = 0,
    val usageDateIso: String = "",
    val presetNickname: String = "Cesur Kartal",
    val presetAvatarId: String = "avatar_kaan",
    val failedAnimalAttempts: Int = 0,
    val animalLockUntilMs: Long = 0L
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val LOW_GRAPHICS = booleanPreferencesKey("low_graphics")
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val BEST_LEVEL_1_STARS = intPreferencesKey("best_level_1_stars")
        val ONLINE_ENABLED = booleanPreferencesKey("online_enabled")
        val FREE_CHAT_ENABLED = booleanPreferencesKey("free_chat_enabled")
        val DAILY_LIMIT_MINUTES = intPreferencesKey("daily_limit_minutes")
        val USED_SECONDS_TODAY = intPreferencesKey("used_seconds_today")
        val USAGE_DATE_ISO = stringPreferencesKey("usage_date_iso")
        val PRESET_NICKNAME = stringPreferencesKey("preset_nickname")
        val PRESET_AVATAR_ID = stringPreferencesKey("preset_avatar_id")
        val FAILED_ANIMAL_ATTEMPTS = intPreferencesKey("failed_animal_attempts")
        val ANIMAL_LOCK_UNTIL_MS = longPreferencesKey("animal_lock_until_ms")
    }

    val settingsFlow: Flow<GameSettings> = context.gameDataStore.data.map { prefs ->
        val today = currentDayIso()
        val storedDay = prefs[Keys.USAGE_DATE_ISO] ?: ""
        val usedSeconds = if (storedDay == today) (prefs[Keys.USED_SECONDS_TODAY] ?: 0) else 0
        GameSettings(
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            lowGraphics = prefs[Keys.LOW_GRAPHICS] ?: false,
            tutorialSeen = prefs[Keys.TUTORIAL_SEEN] ?: false,
            bestLevel1Stars = prefs[Keys.BEST_LEVEL_1_STARS] ?: 0,
            onlineEnabled = prefs[Keys.ONLINE_ENABLED] ?: false,
            freeChatEnabled = prefs[Keys.FREE_CHAT_ENABLED] ?: false,
            dailyLimitMinutes = prefs[Keys.DAILY_LIMIT_MINUTES] ?: 0,
            usedSecondsToday = usedSeconds,
            usageDateIso = today,
            presetNickname = prefs[Keys.PRESET_NICKNAME] ?: "Cesur Kartal",
            presetAvatarId = prefs[Keys.PRESET_AVATAR_ID] ?: "avatar_kaan",
            failedAnimalAttempts = prefs[Keys.FAILED_ANIMAL_ATTEMPTS] ?: 0,
            animalLockUntilMs = prefs[Keys.ANIMAL_LOCK_UNTIL_MS] ?: 0L
        )
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setSfxEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setLowGraphics(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.LOW_GRAPHICS] = enabled }
    }

    suspend fun setTutorialSeen(seen: Boolean) {
        context.gameDataStore.edit { it[Keys.TUTORIAL_SEEN] = seen }
    }

    suspend fun recordLevel1Stars(stars: Int) {
        context.gameDataStore.edit { prefs ->
            val current = prefs[Keys.BEST_LEVEL_1_STARS] ?: 0
            if (stars > current) {
                prefs[Keys.BEST_LEVEL_1_STARS] = stars.coerceIn(0, 3)
            }
        }
    }

    suspend fun setOnlineEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.ONLINE_ENABLED] = enabled }
    }

    suspend fun setFreeChatEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.FREE_CHAT_ENABLED] = enabled }
    }

    suspend fun setDailyLimitMinutes(minutes: Int) {
        context.gameDataStore.edit { it[Keys.DAILY_LIMIT_MINUTES] = minutes.coerceIn(0, 240) }
    }

    suspend fun addActivePlaySeconds(seconds: Int) {
        val today = currentDayIso()
        context.gameDataStore.edit { prefs ->
            val prevDay = prefs[Keys.USAGE_DATE_ISO] ?: ""
            val currentUsed = if (prevDay == today) (prefs[Keys.USED_SECONDS_TODAY] ?: 0) else 0
            prefs[Keys.USAGE_DATE_ISO] = today
            prefs[Keys.USED_SECONDS_TODAY] = (currentUsed + seconds).coerceAtLeast(0)
        }
    }

    suspend fun grantExtraPlayMinutes(extraMinutes: Int) {
        val today = currentDayIso()
        context.gameDataStore.edit { prefs ->
            val limit = prefs[Keys.DAILY_LIMIT_MINUTES] ?: 0
            if (limit > 0) {
                prefs[Keys.USAGE_DATE_ISO] = today
                prefs[Keys.DAILY_LIMIT_MINUTES] = (limit + extraMinutes).coerceIn(0, 240)
            }
        }
    }

    suspend fun setProfilePreset(nickname: String, avatarId: String) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.PRESET_NICKNAME] = nickname
            prefs[Keys.PRESET_AVATAR_ID] = avatarId
        }
    }

    suspend fun recordAnimalAttemptFailure(maxAttempts: Int = 5, lockDurationMs: Long = 5 * 60_000L) {
        val now = System.currentTimeMillis()
        context.gameDataStore.edit { prefs ->
            val lockUntil = prefs[Keys.ANIMAL_LOCK_UNTIL_MS] ?: 0L
            val currentFailures = if (lockUntil in 1 until now) 0 else (prefs[Keys.FAILED_ANIMAL_ATTEMPTS] ?: 0)
            val nextFailures = currentFailures + 1
            if (nextFailures >= maxAttempts) {
                prefs[Keys.FAILED_ANIMAL_ATTEMPTS] = 0
                prefs[Keys.ANIMAL_LOCK_UNTIL_MS] = now + lockDurationMs
            } else {
                prefs[Keys.FAILED_ANIMAL_ATTEMPTS] = nextFailures
                prefs[Keys.ANIMAL_LOCK_UNTIL_MS] = 0L
            }
        }
    }

    suspend fun resetAnimalAttemptFailures() {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.FAILED_ANIMAL_ATTEMPTS] = 0
            prefs[Keys.ANIMAL_LOCK_UNTIL_MS] = 0L
        }
    }

    suspend fun clearAllLocalData() {
        context.gameDataStore.edit { it.clear() }
    }

    private fun currentDayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
