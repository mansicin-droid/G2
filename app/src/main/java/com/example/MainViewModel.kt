package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.HapticsHelper
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.audio.TutorialNarrator
import com.example.data.ExplorerCharacter
import com.example.data.GameModeId
import com.example.data.GameSettings
import com.example.data.IslandDecorType
import com.example.data.SettingsRepository
import com.example.face.OnDeviceFaceProcessor
import com.example.game3d.AdventureHudState
import com.example.game3d.AdventureWorldState
import com.example.modes.race.RaceHudState
import com.example.modes.race.RaceWorldState
import com.example.social.MatchRoom
import com.example.update.AppUpdateRepository
import com.example.update.UpdateCheckResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    MAIN_MENU,
    ADVENTURE_LEVEL_1,
    RACE,
    BOXING,
    SOCCER,
    PUZZLE,
    ISLAND_DECOR,
    ONLINE_HUB
}

data class CoopMatchSession(
    val room: MatchRoom,
    val partnerLabel: String
)

enum class ParentGateTarget {
    OPEN_ONLINE,
    OPEN_PARENTAL_DASHBOARD,
    EXTEND_PLAYTIME
}

class MainViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repo = SettingsRepository(application)
    private val updateRepo = AppUpdateRepository(application)
    val soundEngine = SoundEngine()
    private val haptics = HapticsHelper(application)
    private val narrator = TutorialNarrator(application)

    val settings: StateFlow<GameSettings> = repo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GameSettings()
    )

    private val _currentScreen = MutableStateFlow(AppScreen.MAIN_MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _coopSession = MutableStateFlow<CoopMatchSession?>(null)
    val coopSession: StateFlow<CoopMatchSession?> = _coopSession.asStateFlow()

    private val _showCharacterStudio = MutableStateFlow(false)
    val showCharacterStudio: StateFlow<Boolean> = _showCharacterStudio.asStateFlow()

    private val _showTutorial = MutableStateFlow(false)
    val showTutorial: StateFlow<Boolean> = _showTutorial.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showParentalDashboard = MutableStateFlow(false)
    val showParentalDashboard: StateFlow<Boolean> = _showParentalDashboard.asStateFlow()

    private val _pendingParentGateTarget = MutableStateFlow<ParentGateTarget?>(null)
    val pendingParentGateTarget: StateFlow<ParentGateTarget?> = _pendingParentGateTarget.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
    val updateState: StateFlow<UpdateCheckResult> = _updateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _pendingParentGateUrl = MutableStateFlow<String?>(null)
    val pendingParentGateUrl: StateFlow<String?> = _pendingParentGateUrl.asStateFlow()

    private val _menuBanner = MutableStateFlow<String?>(null)
    val menuBanner: StateFlow<String?> = _menuBanner.asStateFlow()

    private val _hudState = MutableStateFlow(AdventureHudState())
    val hudState: StateFlow<AdventureHudState> = _hudState.asStateFlow()

    private val _raceHudState = MutableStateFlow(RaceHudState())
    val raceHudState: StateFlow<RaceHudState> = _raceHudState.asStateFlow()

    private var adventureCompletionRecorded = false
    private var raceCompletionRecorded = false

    val worldState: AdventureWorldState = AdventureWorldState(
        onSound = { soundEngine.playSfx(it) },
        onHapticLight = { haptics.pulseLight() },
        onHapticBounce = { haptics.pulseBounce() },
        onHapticVictory = { haptics.pulseVictory() },
        onHudChanged = { hud ->
            _hudState.value = hud
            if (hud.isCompleted && !adventureCompletionRecorded) {
                adventureCompletionRecorded = true
                viewModelScope.launch {
                    repo.recordModeStars(GameModeId.ADVENTURE, hud.starsCollected)
                    repo.checkAndCompleteDailyQuest(GameModeId.ADVENTURE)
                }
            }
        }
    )

    val raceWorldState: RaceWorldState = RaceWorldState(
        onSound = { soundEngine.playSfx(it) },
        onHapticLight = { haptics.pulseLight() },
        onHapticBounce = { haptics.pulseBounce() },
        onHapticVictory = { haptics.pulseVictory() },
        onHudChanged = { hud ->
            _raceHudState.value = hud
            if (hud.finished && !raceCompletionRecorded) {
                raceCompletionRecorded = true
                viewModelScope.launch {
                    repo.recordModeStars(GameModeId.RACE, hud.starsEarned)
                    repo.checkAndCompleteDailyQuest(GameModeId.RACE)
                }
            }
        }
    )

    private var firstTutorialChecked = false
    private var appInForeground = true

    init {
        viewModelScope.launch {
            repo.settingsFlow.collect { s ->
                soundEngine.musicEnabled = s.musicEnabled
                soundEngine.sfxEnabled = s.sfxEnabled
                haptics.enabled = s.vibrationEnabled
                worldState.lowGraphics = s.lowGraphics
                raceWorldState.lowGraphics = s.lowGraphics

                val faceBmp = if (s.hasCustomFace) {
                    OnDeviceFaceProcessor.loadSavedFaceBitmap(getApplication())
                } else {
                    null
                }
                worldState.applyCustomization(s.character, s.outfit, s.hat, s.pet, faceBmp, s.customFaceVersion)
                raceWorldState.applyCustomization(s.character, s.outfit, s.hat, s.pet, faceBmp, s.customFaceVersion)

                if (!firstTutorialChecked) {
                    firstTutorialChecked = true
                    if (!s.tutorialSeen) {
                        _showTutorial.value = true
                    }
                    if (s.autoUpdateEnabled) {
                        checkForUpdates(userInitiated = false)
                    }
                }
            }
        }
        viewModelScope.launch {
            var unsavedSec = 0
            while (true) {
                delay(1000L)
                val scr = _currentScreen.value
                val activePlay = when (scr) {
                    AppScreen.ADVENTURE_LEVEL_1 -> !worldState.paused
                    AppScreen.RACE -> !raceWorldState.paused
                    AppScreen.BOXING, AppScreen.SOCCER, AppScreen.PUZZLE, AppScreen.ISLAND_DECOR -> true
                    AppScreen.MAIN_MENU, AppScreen.ONLINE_HUB -> false
                }
                val isPlaying = appInForeground && activePlay && !isDailyLimitReached(settings.value)
                if (isPlaying) {
                    unsavedSec++
                    if (unsavedSec >= 5) {
                        repo.addActivePlaySeconds(unsavedSec)
                        unsavedSec = 0
                    }
                } else if (unsavedSec > 0) {
                    repo.addActivePlaySeconds(unsavedSec)
                    unsavedSec = 0
                }
            }
        }
    }

    fun isDailyLimitReached(s: GameSettings): Boolean =
        s.dailyLimitMinutes > 0 && s.usedSecondsToday >= s.dailyLimitMinutes * 60

    fun checkForUpdates(userInitiated: Boolean) {
        viewModelScope.launch {
            if (!userInitiated && android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
                return@launch
            }
            if (userInitiated) {
                repo.setSkippedUpdateTag("")
            }
            _updateState.value = UpdateCheckResult.Checking
            val result = updateRepo.checkLatestRelease()
            _updateState.value = result
            if (result is UpdateCheckResult.UpdateAvailable) {
                val shouldAutoShow = !userInitiated &&
                    settings.value.shouldAutoPromptUpdate(result.versionTag) &&
                    !_showTutorial.value &&
                    !_showSettings.value &&
                    !_showCharacterStudio.value &&
                    !_showParentalDashboard.value &&
                    _currentScreen.value == AppScreen.MAIN_MENU
                if (userInitiated || shouldAutoShow) {
                    _showSettings.value = false
                    _showUpdateDialog.value = true
                }
            }
        }
    }

    fun openUpdateDialog() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        if (_updateState.value is UpdateCheckResult.UpdateAvailable) {
            _showSettings.value = false
            _showUpdateDialog.value = true
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun skipUpdateVersion(tag: String) {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _showUpdateDialog.value = false
        viewModelScope.launch {
            repo.setSkippedUpdateTag(tag)
        }
    }

    fun requestParentGateForUpdate(url: String) {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _showUpdateDialog.value = false
        _pendingParentGateUrl.value = url
    }

    fun dismissParentGate() {
        _pendingParentGateUrl.value = null
    }

    fun openMode(mode: GameModeId) {
        when (mode) {
            GameModeId.ADVENTURE -> startAdventureLevelOne()
            GameModeId.RACE -> {
                soundEngine.playSfx(SoundEffect.BUTTON)
                raceCompletionRecorded = false
                raceWorldState.resetRace()
                _currentScreen.value = AppScreen.RACE
            }
            GameModeId.BOXING -> {
                soundEngine.playSfx(SoundEffect.BUTTON)
                _currentScreen.value = AppScreen.BOXING
            }
            GameModeId.SOCCER -> {
                soundEngine.playSfx(SoundEffect.BUTTON)
                _currentScreen.value = AppScreen.SOCCER
            }
            GameModeId.PUZZLE -> {
                soundEngine.playSfx(SoundEffect.BUTTON)
                _currentScreen.value = AppScreen.PUZZLE
            }
            GameModeId.ISLAND -> {
                soundEngine.playSfx(SoundEffect.BUTTON)
                _currentScreen.value = AppScreen.ISLAND_DECOR
            }
        }
    }

    fun completeMode(mode: GameModeId, stars: Int) {
        viewModelScope.launch {
            repo.recordModeStars(mode, stars)
            repo.checkAndCompleteDailyQuest(mode)
        }
    }

    fun startAdventureLevelOne() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _coopSession.value = null
        adventureCompletionRecorded = false
        worldState.configureCoopPartner(active = false, isBot = false, name = "")
        worldState.resetLevel()
        _currentScreen.value = AppScreen.ADVENTURE_LEVEL_1
    }

    fun startCoopAdventure(room: MatchRoom, partnerLabel: String) {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _coopSession.value = CoopMatchSession(room, partnerLabel)
        adventureCompletionRecorded = false
        worldState.configureCoopPartner(active = true, isBot = room.botJoined, name = partnerLabel)
        worldState.resetLevel()
        _currentScreen.value = AppScreen.ADVENTURE_LEVEL_1
    }

    fun openCharacterStudio() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _showCharacterStudio.value = true
    }

    fun closeCharacterStudio() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _showCharacterStudio.value = false
    }

    fun updateCharacterAppearance(charId: String, outfitId: String, hatId: String, petId: String) {
        soundEngine.playSfx(SoundEffect.BUTTON)
        viewModelScope.launch {
            repo.setCharacterAppearance(charId, outfitId, hatId, petId)
        }
    }

    fun selectCharacter(ch: ExplorerCharacter) {
        val cur = settings.value
        updateCharacterAppearance(ch.id, cur.selectedOutfitId, cur.selectedHatId, cur.selectedPetId)
    }

    fun onCustomFaceUpdated(active: Boolean) {
        viewModelScope.launch {
            repo.setCustomFaceActive(active)
        }
    }

    fun saveIslandDecorSlots(slots: Map<Int, IslandDecorType>) {
        viewModelScope.launch {
            repo.setIslandDecorSlots(slots)
        }
    }

    fun onIslandDecorPlaced() {
        viewModelScope.launch {
            repo.checkAndCompleteDailyQuest(GameModeId.ISLAND)
        }
    }

    fun playSfx(effect: SoundEffect) {
        soundEngine.playSfx(effect)
    }

    fun pulseBounce() {
        haptics.pulseBounce()
    }

    fun onOnlineEntryClicked() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        if (settings.value.onlineEnabled) {
            _currentScreen.value = AppScreen.ONLINE_HUB
        } else {
            _pendingParentGateTarget.value = ParentGateTarget.OPEN_ONLINE
        }
    }

    fun onParentalDashboardClicked() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _pendingParentGateTarget.value = ParentGateTarget.OPEN_PARENTAL_DASHBOARD
    }

    fun requestExtendPlaytimeParentGate() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _pendingParentGateTarget.value = ParentGateTarget.EXTEND_PLAYTIME
    }

    fun onParentGateTargetApproved() {
        val target = _pendingParentGateTarget.value
        _pendingParentGateTarget.value = null
        when (target) {
            ParentGateTarget.OPEN_ONLINE -> {
                viewModelScope.launch {
                    repo.setOnlineEnabled(true)
                    _currentScreen.value = AppScreen.ONLINE_HUB
                }
            }
            ParentGateTarget.OPEN_PARENTAL_DASHBOARD -> {
                _showParentalDashboard.value = true
            }
            ParentGateTarget.EXTEND_PLAYTIME -> {
                viewModelScope.launch {
                    repo.grantExtraPlayMinutes(15)
                }
            }
            null -> Unit
        }
    }

    fun dismissParentGateTarget() {
        _pendingParentGateTarget.value = null
    }

    fun closeParentalDashboard() {
        _showParentalDashboard.value = false
    }

    fun exitToMainMenu(bannerMessage: String? = null) {
        soundEngine.playSfx(SoundEffect.BUTTON)
        worldState.paused = false
        raceWorldState.paused = false
        worldState.configureCoopPartner(active = false, isBot = false, name = "")
        _coopSession.value = null
        _menuBanner.value = bannerMessage
        _currentScreen.value = AppScreen.MAIN_MENU
    }

    fun clearMenuBanner() {
        _menuBanner.value = null
    }

    fun setPaused(paused: Boolean) {
        worldState.paused = paused
    }

    fun restartLevelOne() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        adventureCompletionRecorded = false
        worldState.resetLevel()
    }

    fun openTutorial() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _showTutorial.value = true
    }

    fun finishTutorial() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _showTutorial.value = false
        viewModelScope.launch {
            repo.setTutorialSeen(true)
        }
        val avail = _updateState.value as? UpdateCheckResult.UpdateAvailable
        if (avail != null &&
            settings.value.shouldAutoPromptUpdate(avail.versionTag) &&
            _currentScreen.value == AppScreen.MAIN_MENU
        ) {
            _showUpdateDialog.value = true
        }
    }

    fun speakTutorial(text: String) {
        narrator.speak(text, settings.value.sfxEnabled)
    }

    fun stopTutorialSpeech() {
        narrator.stop()
    }

    fun openSettings() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _showSettings.value = true
    }

    fun closeSettings() {
        soundEngine.playSfx(SoundEffect.BUTTON)
        _showSettings.value = false
    }

    fun toggleMusic(enabled: Boolean) {
        viewModelScope.launch { repo.setMusicEnabled(enabled) }
    }

    fun toggleSfx(enabled: Boolean) {
        viewModelScope.launch { repo.setSfxEnabled(enabled) }
    }

    fun toggleVibration(enabled: Boolean) {
        viewModelScope.launch { repo.setVibrationEnabled(enabled) }
    }

    fun toggleLowGraphics(enabled: Boolean) {
        viewModelScope.launch { repo.setLowGraphics(enabled) }
    }

    fun toggleAutoUpdate(enabled: Boolean) {
        viewModelScope.launch {
            repo.setAutoUpdateEnabled(enabled)
            if (enabled) {
                checkForUpdates(userInitiated = false)
            }
        }
    }

    fun toggleOnlineEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setOnlineEnabled(enabled) }
    }

    fun toggleFreeChatEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.setFreeChatEnabled(enabled) }
    }

    fun setDailyLimitMinutes(minutes: Int) {
        viewModelScope.launch { repo.setDailyLimitMinutes(minutes) }
    }

    fun clearAllLocalData() {
        OnDeviceFaceProcessor.deleteSavedFace(getApplication())
        viewModelScope.launch { repo.clearAllLocalData() }
    }

    fun onAppForegroundChanged(active: Boolean) {
        appInForeground = active
        soundEngine.setSceneActive(active)
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
        narrator.release()
    }
}
