package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameModeId
import com.example.modes.boxing.BoxingScreen
import com.example.modes.flight.FlightScreen
import com.example.modes.island.IslandDecoratorScreen
import com.example.modes.marble.MarbleScreen
import com.example.modes.puzzle.PuzzleHubScreen
import com.example.modes.race.RaceScreen
import com.example.modes.soccer.SoccerScreen
import com.example.social.ChatMessage
import com.example.social.ChatThread
import com.example.social.SocialRepository
import com.example.social.authStateFlow
import com.example.social.safeFirebaseAuth
import com.example.social.signOutGoogle
import com.example.ui.AdventureScreen
import com.example.ui.CharacterStudioDialog
import com.example.ui.DailyLimitOverlay
import com.example.ui.LevelSelectDialog
import com.example.ui.MainMenuScreen
import com.example.ui.OnlineSocialRoute
import com.example.ui.ParentGateDialog
import com.example.ui.ParentalDashboardDialog
import com.example.ui.SettingsDialog
import com.example.ui.TutorialOverlay
import com.example.ui.UpdateDialog
import com.example.ui.theme.GokadaKasifleriTheme
import com.example.update.UpdateCheckResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GokadaKasifleriTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
                val coopSession by viewModel.coopSession.collectAsStateWithLifecycle()
                val hud by viewModel.hudState.collectAsStateWithLifecycle()
                val raceHud by viewModel.raceHudState.collectAsStateWithLifecycle()
                val flightHud by viewModel.flightHudState.collectAsStateWithLifecycle()
                val marbleHud by viewModel.marbleHudState.collectAsStateWithLifecycle()
                val pendingLevelSelectMode by viewModel.pendingLevelSelectMode.collectAsStateWithLifecycle()
                val showCharacterStudio by viewModel.showCharacterStudio.collectAsStateWithLifecycle()
                val showTutorial by viewModel.showTutorial.collectAsStateWithLifecycle()
                val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
                val showParentalDashboard by viewModel.showParentalDashboard.collectAsStateWithLifecycle()
                val pendingParentGateTarget by viewModel.pendingParentGateTarget.collectAsStateWithLifecycle()
                val updateState by viewModel.updateState.collectAsStateWithLifecycle()
                val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
                val pendingParentGateUrl by viewModel.pendingParentGateUrl.collectAsStateWithLifecycle()
                val menuBanner by viewModel.menuBanner.collectAsStateWithLifecycle()

                val firebaseAuth = remember(context) { safeFirebaseAuth(context) }
                val authUser by remember(firebaseAuth) {
                    firebaseAuth?.authStateFlow() ?: flowOf(null)
                }.collectAsStateWithLifecycle(
                    initialValue = firebaseAuth?.currentUser
                )

                // Live Co-op transform sync & disconnect-to-menu monitor while in Online match
                val activeCoop = coopSession
                val signedUid = authUser?.uid
                if (screen == AppScreen.ADVENTURE_LEVEL_1 && activeCoop != null && signedUid != null) {
                    val repo = remember(signedUid) {
                        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                        SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
                    }
                    LaunchedEffect(activeCoop.room.id, signedUid) {
                        launch {
                            repo.observeRoom(activeCoop.room.id, signedUid)
                                .catch {
                                    viewModel.exitToMainMenu("Bağlantı kesildiği için ana menüye dönüldü.")
                                }
                                .collect { roomSnap ->
                                    if (roomSnap == null) {
                                        viewModel.exitToMainMenu("Oyun odası kapandığı için ana menüye dönüldü.")
                                    }
                                }
                        }
                        launch {
                            repo.observeRoomPlayers(activeCoop.room.id, signedUid)
                                .catch { }
                                .collect { players ->
                                    val other = players.firstOrNull {
                                        it.playerUid != signedUid && !it.botPlayer
                                    }
                                    if (other != null) {
                                        viewModel.worldState.updateRemotePartner(
                                            other.x.toFloat(),
                                            other.y.toFloat(),
                                            other.z.toFloat(),
                                            other.yawDeg.toFloat()
                                        )
                                    }
                                }
                        }
                        launch {
                            while (true) {
                                val w = viewModel.worldState
                                repo.publishPlayerState(
                                    roomId = activeCoop.room.id,
                                    memberUids = activeCoop.room.memberUids,
                                    nickname = settings.presetNickname,
                                    avatarId = settings.presetAvatarId,
                                    x = w.playerPos.x,
                                    y = w.playerPos.y,
                                    z = w.playerPos.z,
                                    yawDeg = w.playerYawDeg,
                                    starsCollected = hud.starsCollected,
                                    completed = hud.isCompleted
                                )
                                delay(250L)
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "ScreenTransition"
                    ) { activeScreen ->
                        when (activeScreen) {
                            AppScreen.MAIN_MENU -> {
                                MainMenuScreen(
                                    settings = settings,
                                    updateState = updateState,
                                    menuBanner = menuBanner,
                                    onSelectMode = viewModel::openMode,
                                    onOpenCharacterStudio = viewModel::openCharacterStudio,
                                    onOpenOnlineHub = viewModel::onOnlineEntryClicked,
                                    onOpenParentalControls = viewModel::onParentalDashboardClicked,
                                    onOpenTutorial = viewModel::openTutorial,
                                    onOpenSettings = viewModel::openSettings,
                                    onOpenUpdateDialog = viewModel::openUpdateDialog,
                                    onDismissBanner = viewModel::clearMenuBanner
                                )
                            }
                            AppScreen.ADVENTURE_LEVEL_1 -> {
                                AdventureScreen(
                                    world = viewModel.worldState,
                                    hud = hud,
                                    coopPartnerLabel = coopSession?.partnerLabel,
                                    coopIsBot = coopSession?.room?.botJoined == true,
                                    onPauseToggle = viewModel::setPaused,
                                    onOpenSettings = viewModel::openSettings,
                                    onSelectLevel = { levelIdx -> viewModel.start3dModeAtLevel(GameModeId.ADVENTURE, levelIdx) },
                                    onRestart = viewModel::restartLevelOne,
                                    onExitToMenu = {
                                        val roomToLeave = coopSession?.room
                                        if (roomToLeave != null && signedUid != null) {
                                            val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                                            val repo = SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
                                            scope.launch { repo.leaveOrDeleteRoom(roomToLeave) }
                                        }
                                        viewModel.exitToMainMenu()
                                    }
                                )
                            }
                            AppScreen.RACE -> {
                                RaceScreen(
                                    world = viewModel.raceWorldState,
                                    hud = raceHud,
                                    onSelectStage = { stageIdx -> viewModel.start3dModeAtLevel(GameModeId.RACE, stageIdx) },
                                    onExitToMenu = { viewModel.exitToMainMenu() }
                                )
                            }
                            AppScreen.FLIGHT -> {
                                FlightScreen(
                                    world = viewModel.flightWorldState,
                                    hud = flightHud,
                                    onSelectSector = { secIdx -> viewModel.start3dModeAtLevel(GameModeId.FLIGHT, secIdx) },
                                    onExitToMenu = { viewModel.exitToMainMenu() }
                                )
                            }
                            AppScreen.MARBLE -> {
                                MarbleScreen(
                                    world = viewModel.marbleWorldState,
                                    hud = marbleHud,
                                    onSelectCourse = { cIdx -> viewModel.start3dModeAtLevel(GameModeId.MARBLE, cIdx) },
                                    onExitToMenu = { viewModel.exitToMainMenu() }
                                )
                            }
                            AppScreen.BOXING -> {
                                BoxingScreen(
                                    settings = settings,
                                    onSelectCharacter = viewModel::selectCharacter,
                                    onPlaySound = viewModel::playSfx,
                                    onHapticBounce = viewModel::pulseBounce,
                                    onMatchCompleted = { stars -> viewModel.completeMode(GameModeId.BOXING, stars) },
                                    onExitToMenu = { viewModel.exitToMainMenu() }
                                )
                            }
                            AppScreen.SOCCER -> {
                                SoccerScreen(
                                    settings = settings,
                                    onPlaySound = viewModel::playSfx,
                                    onHapticBounce = viewModel::pulseBounce,
                                    onMatchCompleted = { stars -> viewModel.completeMode(GameModeId.SOCCER, stars) },
                                    onExitToMenu = { viewModel.exitToMainMenu() }
                                )
                            }
                            AppScreen.PUZZLE -> {
                                PuzzleHubScreen(
                                    settings = settings,
                                    onPlaySound = viewModel::playSfx,
                                    onCompleted = { stars -> viewModel.completeMode(GameModeId.PUZZLE, stars) },
                                    onExitToMenu = { viewModel.exitToMainMenu() }
                                )
                            }
                            AppScreen.ISLAND_DECOR -> {
                                IslandDecoratorScreen(
                                    settings = settings,
                                    onPlaySound = viewModel::playSfx,
                                    onSaveDecorSlots = viewModel::saveIslandDecorSlots,
                                    onDecorPlacedForQuest = viewModel::onIslandDecorPlaced,
                                    onExitToMenu = { viewModel.exitToMainMenu() }
                                )
                            }
                            AppScreen.ONLINE_HUB -> {
                                OnlineSocialRoute(
                                    settings = settings,
                                    onToggleOnline = viewModel::toggleOnlineEnabled,
                                    onToggleFreeChat = viewModel::toggleFreeChatEnabled,
                                    onSetDailyLimit = viewModel::setDailyLimitMinutes,
                                    onStartCoopMatch = { room, partnerLabel ->
                                        viewModel.startCoopAdventure(room, partnerLabel)
                                    },
                                    onExitToMenu = { viewModel.exitToMainMenu() }
                                )
                            }
                        }
                    }

                    val inPlayableMode = screen != AppScreen.MAIN_MENU && screen != AppScreen.ONLINE_HUB
                    if (inPlayableMode && viewModel.isDailyLimitReached(settings)) {
                        DailyLimitOverlay(
                            limitMinutes = settings.dailyLimitMinutes,
                            onRequestExtraTimeParentGate = viewModel::requestExtendPlaytimeParentGate,
                            onExitToMenu = { viewModel.exitToMainMenu() }
                        )
                    }

                    val levelMode = pendingLevelSelectMode
                    if (levelMode != null) {
                        LevelSelectDialog(
                            mode = levelMode,
                            settings = settings,
                            onSelectLevel = { levelIdx -> viewModel.start3dModeAtLevel(levelMode, levelIdx) },
                            onDismiss = viewModel::dismissLevelSelect
                        )
                    }

                    if (showCharacterStudio) {
                        CharacterStudioDialog(
                            settings = settings,
                            onUpdateAppearance = viewModel::updateCharacterAppearance,
                            onCustomFaceUpdated = viewModel::onCustomFaceUpdated,
                            onDismiss = viewModel::closeCharacterStudio
                        )
                    }

                    if (showTutorial) {
                        TutorialOverlay(
                            soundEnabled = settings.sfxEnabled,
                            onSpeak = viewModel::speakTutorial,
                            onStopSpeak = viewModel::stopTutorialSpeech,
                            onFinish = viewModel::finishTutorial
                        )
                    }

                    if (showSettings) {
                        SettingsDialog(
                            settings = settings,
                            updateState = updateState,
                            onToggleMusic = viewModel::toggleMusic,
                            onToggleSfx = viewModel::toggleSfx,
                            onToggleVibration = viewModel::toggleVibration,
                            onToggleLowGraphics = viewModel::toggleLowGraphics,
                            onToggleAutoUpdate = viewModel::toggleAutoUpdate,
                            onCheckUpdates = { viewModel.checkForUpdates(userInitiated = true) },
                            onOpenUpdateDialog = viewModel::openUpdateDialog,
                            onDismiss = viewModel::closeSettings
                        )
                    }

                    if (showParentalDashboard) {
                        val credentialManager = remember(context) { CredentialManager.create(context) }
                        var auditThreads by remember { mutableStateOf<List<ChatThread>>(emptyList()) }
                        var selectedAuditThread by remember { mutableStateOf<ChatThread?>(null) }
                        var selectedAuditMessages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }

                        if (signedUid != null) {
                            val repo = remember(signedUid) {
                                val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                                SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
                            }
                            LaunchedEffect(signedUid) {
                                repo.observeMyChats(signedUid).catch { }.collect { auditThreads = it }
                            }
                            LaunchedEffect(selectedAuditThread?.id, signedUid) {
                                val t = selectedAuditThread
                                if (t != null) {
                                    repo.observeChatMessages(t.id, signedUid).catch { }.collect { selectedAuditMessages = it }
                                } else {
                                    selectedAuditMessages = emptyList()
                                }
                            }
                        }

                        ParentalDashboardDialog(
                            settings = settings,
                            isSignedIn = signedUid != null,
                            chatThreads = auditThreads,
                            selectedAuditMessages = selectedAuditMessages,
                            selectedAuditThread = selectedAuditThread,
                            onSelectAuditThread = { selectedAuditThread = it },
                            onToggleOnline = { enabled ->
                                viewModel.toggleOnlineEnabled(enabled)
                                if (signedUid != null) {
                                    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                                    val repo = SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
                                    scope.launch {
                                        repo.syncParentalFlags(enabled, settings.freeChatEnabled, settings.dailyLimitMinutes)
                                    }
                                }
                            },
                            onToggleFreeChat = { enabled ->
                                viewModel.toggleFreeChatEnabled(enabled)
                                if (signedUid != null) {
                                    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                                    val repo = SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
                                    scope.launch {
                                        repo.syncParentalFlags(settings.onlineEnabled, enabled, settings.dailyLimitMinutes)
                                    }
                                }
                            },
                            onSetDailyLimit = { mins ->
                                viewModel.setDailyLimitMinutes(mins)
                                if (signedUid != null) {
                                    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                                    val repo = SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
                                    scope.launch {
                                        repo.syncParentalFlags(settings.onlineEnabled, settings.freeChatEnabled, mins)
                                    }
                                }
                            },
                            onDeleteAllData = {
                                scope.launch {
                                    if (signedUid != null) {
                                        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
                                        SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth).deleteAllCloudData()
                                        signOutGoogle(credentialManager, scope) {}
                                    }
                                    viewModel.clearAllLocalData()
                                    viewModel.closeParentalDashboard()
                                    viewModel.exitToMainMenu("Tüm yerel ve bulut verileri silindi.")
                                }
                            },
                            onSignOut = {
                                signOutGoogle(credentialManager, scope) {
                                    viewModel.closeParentalDashboard()
                                }
                            },
                            onDismiss = viewModel::closeParentalDashboard
                        )
                    }

                    val availableUpdate = updateState as? UpdateCheckResult.UpdateAvailable
                    if (showUpdateDialog && availableUpdate != null) {
                        UpdateDialog(
                            updateInfo = availableUpdate,
                            onApproveWithParentGate = {
                                viewModel.requestParentGateForUpdate(availableUpdate.targetUrl)
                            },
                            onSkipVersion = {
                                viewModel.skipUpdateVersion(availableUpdate.versionTag)
                            },
                            onDismiss = viewModel::dismissUpdateDialog
                        )
                    }

                    val gateTarget = pendingParentGateTarget
                    if (gateTarget != null) {
                        val purpose = when (gateTarget) {
                            ParentGateTarget.OPEN_ONLINE -> "Online oyun ve arkadaş özelliklerini açmak için ebeveyn onayı gerekiyor."
                            ParentGateTarget.OPEN_PARENTAL_DASHBOARD -> "Ebeveyn ve Güvenlik Kontrol Paneli'ni açmak için onaylayın."
                            ParentGateTarget.EXTEND_PLAYTIME -> "Günlük oyun süresini 15 dakika uzatmak için ebeveyn onayı gerekiyor."
                        }
                        ParentGateDialog(
                            purposeText = purpose,
                            onApproved = viewModel::onParentGateTargetApproved,
                            onDismiss = viewModel::dismissParentGateTarget
                        )
                    }

                    val targetUrl = pendingParentGateUrl
                    if (targetUrl != null) {
                        ParentGateDialog(
                            purposeText = "Yeni sürümü GitHub üzerinden açmak için ebeveyn onayı gerekiyor.",
                            onApproved = {
                                viewModel.dismissParentGate()
                                openExternalReleaseUrl(targetUrl)
                            },
                            onDismiss = viewModel::dismissParentGate
                        )
                    }
                }
            }
        }
    }

    private fun openExternalReleaseUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegroundChanged(true)
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppForegroundChanged(false)
    }
}
