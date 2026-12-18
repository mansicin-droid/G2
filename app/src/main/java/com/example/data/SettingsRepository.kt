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
    val bestLevel2Stars: Int = 0,
    val bestLevel3Stars: Int = 0,
    val bestRaceStars: Int = 0,
    val bestRace2Stars: Int = 0,
    val bestRace3Stars: Int = 0,
    val bestFlightStars: Int = 0,
    val bestFlight2Stars: Int = 0,
    val bestFlight3Stars: Int = 0,
    val bestMarbleStars: Int = 0,
    val bestMarble2Stars: Int = 0,
    val bestMarble3Stars: Int = 0,
    val bestBoxingStars: Int = 0,
    val bestSoccerStars: Int = 0,
    val bestPuzzleStars: Int = 0,
    val totalStars: Int = 0,
    val selectedCharacterId: String = ExplorerCharacter.KAAN.id,
    val selectedOutfitId: String = ExplorerOutfit.SKY_BLUE.id,
    val selectedHatId: String = ExplorerHat.EXPLORER_CAP.id,
    val selectedPetId: String = PetCompanion.ROBOT_CAT.id,
    val hasCustomFace: Boolean = false,
    val customFaceVersion: Long = 0L,
    val islandDecorEncoded: String = "0:tree_pine,3:flower_ring",
    val dailyQuestDoneDate: String = "",
    val onlineEnabled: Boolean = false,
    val freeChatEnabled: Boolean = false,
    val dailyLimitMinutes: Int = 0,
    val usedSecondsToday: Int = 0,
    val usageDateIso: String = "",
    val presetNickname: String = "Cesur Kartal",
    val presetAvatarId: String = "avatar_kaan",
    val failedAnimalAttempts: Int = 0,
    val animalLockUntilMs: Long = 0L,
    val autoUpdateEnabled: Boolean = true,
    val skippedUpdateTag: String = ""
) {
    val character: ExplorerCharacter get() = ExplorerCharacter.fromId(selectedCharacterId)
    val outfit: ExplorerOutfit get() = ExplorerOutfit.fromId(selectedOutfitId)
    val hat: ExplorerHat get() = ExplorerHat.fromId(selectedHatId)
    val pet: PetCompanion get() = PetCompanion.fromId(selectedPetId)

    fun levelStars(mode: GameModeId, levelIndex: Int): Int = when (mode) {
        GameModeId.ADVENTURE -> when (levelIndex) {
            1 -> bestLevel1Stars
            2 -> bestLevel2Stars
            3 -> bestLevel3Stars
            else -> 0
        }
        GameModeId.RACE -> when (levelIndex) {
            1 -> bestRaceStars
            2 -> bestRace2Stars
            3 -> bestRace3Stars
            else -> 0
        }
        GameModeId.FLIGHT -> when (levelIndex) {
            1 -> bestFlightStars
            2 -> bestFlight2Stars
            3 -> bestFlight3Stars
            else -> 0
        }
        GameModeId.MARBLE -> when (levelIndex) {
            1 -> bestMarbleStars
            2 -> bestMarble2Stars
            3 -> bestMarble3Stars
            else -> 0
        }
        GameModeId.BOXING -> bestBoxingStars
        GameModeId.SOCCER -> bestSoccerStars
        GameModeId.PUZZLE -> bestPuzzleStars
        GameModeId.ISLAND -> 0
    }

    fun totalModeStars(mode: GameModeId): Int = if (mode.is3d) {
        levelStars(mode, 1) + levelStars(mode, 2) + levelStars(mode, 3)
    } else {
        levelStars(mode, 1)
    }

    fun maxPossibleModeStars(mode: GameModeId): Int = if (mode.is3d) 9 else 3

    val islandDecorSlots: Map<Int, IslandDecorType>
        get() = islandDecorEncoded
            .split(",")
            .mapNotNull { entry ->
                val parts = entry.split(":")
                if (parts.size == 2) {
                    val slot = parts[0].toIntOrNull()
                    val decor = IslandDecorType.fromId(parts[1])
                    if (slot != null && decor != null) slot to decor else null
                } else null
            }
            .toMap()

    val isDailyQuestCompletedToday: Boolean
        get() = dailyQuestDoneDate == usageDateIso && usageDateIso.isNotBlank()

    fun shouldAutoPromptUpdate(versionTag: String): Boolean =
        autoUpdateEnabled && versionTag.isNotBlank() && versionTag != skippedUpdateTag
}

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val LOW_GRAPHICS = booleanPreferencesKey("low_graphics")
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val BEST_LEVEL_1_STARS = intPreferencesKey("best_level_1_stars")
        val BEST_LEVEL_2_STARS = intPreferencesKey("best_level_2_stars")
        val BEST_LEVEL_3_STARS = intPreferencesKey("best_level_3_stars")
        val BEST_RACE_STARS = intPreferencesKey("best_race_stars")
        val BEST_RACE_2_STARS = intPreferencesKey("best_race_2_stars")
        val BEST_RACE_3_STARS = intPreferencesKey("best_race_3_stars")
        val BEST_FLIGHT_1_STARS = intPreferencesKey("best_flight_1_stars")
        val BEST_FLIGHT_2_STARS = intPreferencesKey("best_flight_2_stars")
        val BEST_FLIGHT_3_STARS = intPreferencesKey("best_flight_3_stars")
        val BEST_MARBLE_1_STARS = intPreferencesKey("best_marble_1_stars")
        val BEST_MARBLE_2_STARS = intPreferencesKey("best_marble_2_stars")
        val BEST_MARBLE_3_STARS = intPreferencesKey("best_marble_3_stars")
        val BEST_BOXING_STARS = intPreferencesKey("best_boxing_stars")
        val BEST_SOCCER_STARS = intPreferencesKey("best_soccer_stars")
        val BEST_PUZZLE_STARS = intPreferencesKey("best_puzzle_stars")
        val BONUS_STARS = intPreferencesKey("bonus_stars")
        val CHAR_ID = stringPreferencesKey("char_id")
        val OUTFIT_ID = stringPreferencesKey("outfit_id")
        val HAT_ID = stringPreferencesKey("hat_id")
        val PET_ID = stringPreferencesKey("pet_id")
        val HAS_CUSTOM_FACE = booleanPreferencesKey("has_custom_face")
        val CUSTOM_FACE_VERSION = longPreferencesKey("custom_face_version")
        val ISLAND_DECOR = stringPreferencesKey("island_decor")
        val DAILY_QUEST_DONE_DATE = stringPreferencesKey("daily_quest_done_date")
        val ONLINE_ENABLED = booleanPreferencesKey("online_enabled")
        val FREE_CHAT_ENABLED = booleanPreferencesKey("free_chat_enabled")
        val DAILY_LIMIT_MINUTES = intPreferencesKey("daily_limit_minutes")
        val USED_SECONDS_TODAY = intPreferencesKey("used_seconds_today")
        val USAGE_DATE_ISO = stringPreferencesKey("usage_date_iso")
        val PRESET_NICKNAME = stringPreferencesKey("preset_nickname")
        val PRESET_AVATAR_ID = stringPreferencesKey("preset_avatar_id")
        val FAILED_ANIMAL_ATTEMPTS = intPreferencesKey("failed_animal_attempts")
        val ANIMAL_LOCK_UNTIL_MS = longPreferencesKey("animal_lock_until_ms")
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
        val SKIPPED_UPDATE_TAG = stringPreferencesKey("skipped_update_tag")
    }

    val settingsFlow: Flow<GameSettings> = context.gameDataStore.data.map { prefs ->
        val today = currentDayIso()
        val storedDay = prefs[Keys.USAGE_DATE_ISO] ?: ""
        val usedSeconds = if (storedDay == today) (prefs[Keys.USED_SECONDS_TODAY] ?: 0) else 0
        val adv1 = prefs[Keys.BEST_LEVEL_1_STARS] ?: 0
        val adv2 = prefs[Keys.BEST_LEVEL_2_STARS] ?: 0
        val adv3 = prefs[Keys.BEST_LEVEL_3_STARS] ?: 0
        val race1 = prefs[Keys.BEST_RACE_STARS] ?: 0
        val race2 = prefs[Keys.BEST_RACE_2_STARS] ?: 0
        val race3 = prefs[Keys.BEST_RACE_3_STARS] ?: 0
        val fl1 = prefs[Keys.BEST_FLIGHT_1_STARS] ?: 0
        val fl2 = prefs[Keys.BEST_FLIGHT_2_STARS] ?: 0
        val fl3 = prefs[Keys.BEST_FLIGHT_3_STARS] ?: 0
        val mb1 = prefs[Keys.BEST_MARBLE_1_STARS] ?: 0
        val mb2 = prefs[Keys.BEST_MARBLE_2_STARS] ?: 0
        val mb3 = prefs[Keys.BEST_MARBLE_3_STARS] ?: 0
        val boxStars = prefs[Keys.BEST_BOXING_STARS] ?: 0
        val socStars = prefs[Keys.BEST_SOCCER_STARS] ?: 0
        val puzStars = prefs[Keys.BEST_PUZZLE_STARS] ?: 0
        val bonusStars = prefs[Keys.BONUS_STARS] ?: 0
        GameSettings(
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            lowGraphics = prefs[Keys.LOW_GRAPHICS] ?: false,
            tutorialSeen = prefs[Keys.TUTORIAL_SEEN] ?: false,
            bestLevel1Stars = adv1,
            bestLevel2Stars = adv2,
            bestLevel3Stars = adv3,
            bestRaceStars = race1,
            bestRace2Stars = race2,
            bestRace3Stars = race3,
            bestFlightStars = fl1,
            bestFlight2Stars = fl2,
            bestFlight3Stars = fl3,
            bestMarbleStars = mb1,
            bestMarble2Stars = mb2,
            bestMarble3Stars = mb3,
            bestBoxingStars = boxStars,
            bestSoccerStars = socStars,
            bestPuzzleStars = puzStars,
            totalStars = adv1 + adv2 + adv3 + race1 + race2 + race3 + fl1 + fl2 + fl3 + mb1 + mb2 + mb3 + boxStars + socStars + puzStars + bonusStars,
            selectedCharacterId = prefs[Keys.CHAR_ID] ?: ExplorerCharacter.KAAN.id,
            selectedOutfitId = prefs[Keys.OUTFIT_ID] ?: ExplorerOutfit.SKY_BLUE.id,
            selectedHatId = prefs[Keys.HAT_ID] ?: ExplorerHat.EXPLORER_CAP.id,
            selectedPetId = prefs[Keys.PET_ID] ?: PetCompanion.ROBOT_CAT.id,
            hasCustomFace = prefs[Keys.HAS_CUSTOM_FACE] ?: false,
            customFaceVersion = prefs[Keys.CUSTOM_FACE_VERSION] ?: 0L,
            islandDecorEncoded = prefs[Keys.ISLAND_DECOR] ?: "0:tree_pine,3:flower_ring",
            dailyQuestDoneDate = prefs[Keys.DAILY_QUEST_DONE_DATE] ?: "",
            onlineEnabled = prefs[Keys.ONLINE_ENABLED] ?: false,
            freeChatEnabled = prefs[Keys.FREE_CHAT_ENABLED] ?: false,
            dailyLimitMinutes = prefs[Keys.DAILY_LIMIT_MINUTES] ?: 0,
            usedSecondsToday = usedSeconds,
            usageDateIso = today,
            presetNickname = prefs[Keys.PRESET_NICKNAME] ?: "Cesur Kartal",
            presetAvatarId = prefs[Keys.PRESET_AVATAR_ID] ?: "avatar_kaan",
            failedAnimalAttempts = prefs[Keys.FAILED_ANIMAL_ATTEMPTS] ?: 0,
            animalLockUntilMs = prefs[Keys.ANIMAL_LOCK_UNTIL_MS] ?: 0L,
            autoUpdateEnabled = prefs[Keys.AUTO_UPDATE_ENABLED] ?: true,
            skippedUpdateTag = prefs[Keys.SKIPPED_UPDATE_TAG] ?: ""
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
        recordModeLevelStars(GameModeId.ADVENTURE, 1, stars)
    }

    suspend fun recordModeStars(mode: GameModeId, stars: Int) {
        recordModeLevelStars(mode, 1, stars)
    }

    suspend fun recordModeLevelStars(mode: GameModeId, levelIndex: Int, stars: Int) {
        val clamped = stars.coerceIn(0, 3)
        context.gameDataStore.edit { prefs ->
            val key = when (mode) {
                GameModeId.ADVENTURE -> when (levelIndex) {
                    2 -> Keys.BEST_LEVEL_2_STARS
                    3 -> Keys.BEST_LEVEL_3_STARS
                    else -> Keys.BEST_LEVEL_1_STARS
                }
                GameModeId.RACE -> when (levelIndex) {
                    2 -> Keys.BEST_RACE_2_STARS
                    3 -> Keys.BEST_RACE_3_STARS
                    else -> Keys.BEST_RACE_STARS
                }
                GameModeId.FLIGHT -> when (levelIndex) {
                    2 -> Keys.BEST_FLIGHT_2_STARS
                    3 -> Keys.BEST_FLIGHT_3_STARS
                    else -> Keys.BEST_FLIGHT_1_STARS
                }
                GameModeId.MARBLE -> when (levelIndex) {
                    2 -> Keys.BEST_MARBLE_2_STARS
                    3 -> Keys.BEST_MARBLE_3_STARS
                    else -> Keys.BEST_MARBLE_1_STARS
                }
                GameModeId.BOXING -> Keys.BEST_BOXING_STARS
                GameModeId.SOCCER -> Keys.BEST_SOCCER_STARS
                GameModeId.PUZZLE -> Keys.BEST_PUZZLE_STARS
                GameModeId.ISLAND -> return@edit
            }
            val current = prefs[key] ?: 0
            if (clamped > current) {
                prefs[key] = clamped
            } else if (clamped > 0) {
                // Repeat plays still award 1 cheerful bonus star
                prefs[Keys.BONUS_STARS] = (prefs[Keys.BONUS_STARS] ?: 0) + 1
            }
        }
    }

    suspend fun checkAndCompleteDailyQuest(mode: GameModeId) {
        val today = currentDayIso()
        val quest = DailyQuestCatalog.questForDate(today)
        if (quest.targetMode != mode) return
        context.gameDataStore.edit { prefs ->
            val already = prefs[Keys.DAILY_QUEST_DONE_DATE] ?: ""
            if (already != today) {
                prefs[Keys.DAILY_QUEST_DONE_DATE] = today
                prefs[Keys.BONUS_STARS] = (prefs[Keys.BONUS_STARS] ?: 0) + quest.rewardStars
            }
        }
    }

    suspend fun setCharacterAppearance(
        characterId: String,
        outfitId: String,
        hatId: String,
        petId: String
    ) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.CHAR_ID] = characterId
            prefs[Keys.OUTFIT_ID] = outfitId
            prefs[Keys.HAT_ID] = hatId
            prefs[Keys.PET_ID] = petId
        }
    }

    suspend fun setCustomFaceActive(active: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[Keys.HAS_CUSTOM_FACE] = active
            prefs[Keys.CUSTOM_FACE_VERSION] = System.currentTimeMillis()
        }
    }

    suspend fun setIslandDecorSlots(slots: Map<Int, IslandDecorType>) {
        val encoded = slots.entries
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value.id}" }
        context.gameDataStore.edit { prefs ->
            prefs[Keys.ISLAND_DECOR] = encoded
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

    suspend fun setAutoUpdateEnabled(enabled: Boolean) {
        context.gameDataStore.edit { it[Keys.AUTO_UPDATE_ENABLED] = enabled }
    }

    suspend fun setSkippedUpdateTag(tag: String) {
        context.gameDataStore.edit { it[Keys.SKIPPED_UPDATE_TAG] = tag }
    }

    suspend fun clearAllLocalData() {
        context.gameDataStore.edit { it.clear() }
    }

    private fun currentDayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
