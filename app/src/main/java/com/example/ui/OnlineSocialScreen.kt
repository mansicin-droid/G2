package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.BuildConfig
import com.example.R
import com.example.data.GameSettings
import com.example.data.SettingsRepository
import com.example.social.MatchRoom
import com.example.social.SocialRepository
import com.example.social.SocialViewModel
import com.example.social.UiState
import com.example.social.authStateFlow
import com.example.social.safeFirebaseAuth
import com.example.social.signOutGoogle
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralAction
import com.example.ui.theme.CosmicNavy
import com.example.ui.theme.EmeraldGrass
import com.example.ui.theme.SkyHorizon
import com.example.ui.theme.SkyLight
import com.example.ui.theme.SunnyGold
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf

@Composable
fun OnlineSocialRoute(
    settings: GameSettings,
    onToggleOnline: (Boolean) -> Unit,
    onToggleFreeChat: (Boolean) -> Unit,
    onSetDailyLimit: (Int) -> Unit,
    onStartCoopMatch: (MatchRoom, String) -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler {
        onExitToMenu()
    }

    val context = LocalContext.current
    val auth = remember(context) { safeFirebaseAuth(context) }
    val currentUser by remember(auth) {
        auth?.authStateFlow() ?: flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = auth?.currentUser)
    val user = currentUser

    if (user == null) {
        OnlineAuthGateScreen(
            onAuthSuccess = { /* AuthStateListener updates currentUser automatically */ },
            onExitToMenu = onExitToMenu
        )
    } else {
        key(user.uid) {
            OnlineAuthenticatedHub(
                currentUserId = user.uid,
                settings = settings,
                onToggleOnline = onToggleOnline,
                onToggleFreeChat = onToggleFreeChat,
                onSetDailyLimit = onSetDailyLimit,
                onStartCoopMatch = onStartCoopMatch,
                onExitToMenu = onExitToMenu
            )
        }
    }
}

@Composable
private fun OnlineAuthenticatedHub(
    currentUserId: String,
    settings: GameSettings,
    onToggleOnline: (Boolean) -> Unit,
    onToggleFreeChat: (Boolean) -> Unit,
    onSetDailyLimit: (Int) -> Unit,
    onStartCoopMatch: (MatchRoom, String) -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val socialRepo = remember(currentUserId, context) {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth)
    }

    val socialVm: SocialViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                SocialViewModel(
                    repo = SocialRepository(FirebaseFirestore.getInstance(dbId), Firebase.auth),
                    settingsRepo = SettingsRepository(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    LaunchedEffect(currentUserId) {
        socialVm.ensureProfileSynced(settings)
    }

    val friendsState by socialVm.friendsState.collectAsStateWithLifecycle()
    val blockedState by socialVm.blockedState.collectAsStateWithLifecycle()
    val pairingsState by socialVm.pairingsState.collectAsStateWithLifecycle()
    val chatsState by socialVm.chatsState.collectAsStateWithLifecycle()
    val chatMessagesState by socialVm.selectedChatMessages.collectAsStateWithLifecycle()
    val selectedChat by socialVm.selectedChat.collectAsStateWithLifecycle()
    val myRoomsState by socialVm.myRoomsState.collectAsStateWithLifecycle()
    val activeRoomState by socialVm.activeRoomState.collectAsStateWithLifecycle()
    val countdownSec by socialVm.matchCountdownSec.collectAsStateWithLifecycle()
    val actionStatus by socialVm.actionStatus.collectAsStateWithLifecycle()
    val previewedPairing by socialVm.previewedPairing.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var parentGatePurpose by remember { mutableStateOf<String?>(null) }
    var parentGateAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showParentalDashboard by remember { mutableStateOf(false) }

    fun requireParentGate(purpose: String, action: () -> Unit) {
        parentGatePurpose = purpose
        parentGateAction = action
    }

    // Watch active room for friend/guest join
    val activeRoom = (activeRoomState as? UiState.Success)?.data
    LaunchedEffect(activeRoom?.status, activeRoom?.botJoined) {
        if (activeRoom != null && activeRoom.status == "playing") {
            val partnerLabel = when {
                activeRoom.botJoined -> "Bot Robo-Kâşif"
                activeRoom.hostUid == currentUserId -> activeRoom.guestNickname ?: "Takım Arkadaşın"
                else -> activeRoom.hostNickname
            }
            onStartCoopMatch(activeRoom, partnerLabel)
        }
    }

    val friends = (friendsState as? UiState.Success)?.data.orEmpty()
    val blocked = (blockedState as? UiState.Success)?.data.orEmpty()
    val pairings = (pairingsState as? UiState.Success)?.data.orEmpty()
    val chats = (chatsState as? UiState.Success)?.data.orEmpty()
    val messages = (chatMessagesState as? UiState.Success)?.data.orEmpty()
    val myRooms = (myRoomsState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFFBCE3FF), SkyLight, Color(0xFFE5F9EC)))
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = RoundedCornerShape(16.dp), color = CosmicNavy) {
                        IconButton(
                            onClick = {
                                socialVm.leaveActiveRoom()
                                onExitToMenu()
                            },
                            modifier = Modifier.testTag("online_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Ana Menü", tint = Color.White)
                        }
                    }
                    Column {
                        Text("Kâşif Merkezi", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy)
                        Text(
                            text = "Sürüm ${BuildConfig.VERSION_NAME} • Güvenli Alan",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        requireParentGate("Ebeveyn Kontrol Paneli'ni açmak için onaylayın.") {
                            showParentalDashboard = true
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("online_parent_button")
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = SkyHorizon)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ebeveyn")
                }
            }

            // Status / Error toast banner
            if (actionStatus != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CosmicNavy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = actionStatus.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { socialVm.clearStatusMessage() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = Color.White)
                        }
                    }
                }
            }

            // 3 Primary Tabs
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Online Oyna") },
                        icon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                        modifier = Modifier.testTag("tab_online_play")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Arkadaşlar (${friends.size})") },
                        icon = { Icon(Icons.Rounded.Group, contentDescription = null) },
                        modifier = Modifier.testTag("tab_friends")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Sohbet") },
                        icon = { Icon(Icons.Rounded.Forum, contentDescription = null) },
                        modifier = Modifier.testTag("tab_chat")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PresetProfileCard(
                    currentNickname = settings.presetNickname,
                    currentAvatarId = settings.presetAvatarId,
                    onSelectPreset = { nick, avId ->
                        socialVm.updatePresetProfile(nick, avId)
                    }
                )
                when (selectedTab) {
                    0 -> OnlinePlayTab(
                        currentUserId = currentUserId,
                        settings = settings,
                        activeRoom = activeRoom,
                        myRooms = myRooms,
                        countdownSec = countdownSec,
                        onStartQuickMatch = {
                            socialVm.startQuickMatch(settings.presetNickname, settings.presetAvatarId) { room ->
                                val partnerLabel = when {
                                    room.botJoined -> "Bot Robo-Kâşif"
                                    room.hostUid == currentUserId -> room.guestNickname ?: "Takım Arkadaşın"
                                    else -> room.hostNickname
                                }
                                onStartCoopMatch(room, partnerLabel)
                            }
                        },
                        onAcceptInvite = { room ->
                            socialVm.acceptFriendInvite(room, settings.presetNickname, settings.presetAvatarId) { joined ->
                                onStartCoopMatch(joined, joined.hostNickname)
                            }
                        },
                        onDeclineOrCancelRoom = { room ->
                            socialVm.declineOrLeaveRoom(room)
                        },
                        onGoToFriendsTab = { selectedTab = 1 }
                    )
                    1 -> FriendsTabContent(
                        settings = settings,
                        friends = friends,
                        blockedUsers = blocked,
                        pairings = pairings,
                        previewedPairing = previewedPairing,
                        onCreateQrCode = {
                            socialVm.createPairing("qr", settings.presetNickname, settings.presetAvatarId)
                        },
                        onCreateAnimalCode = {
                            socialVm.createPairing("animals", settings.presetNickname, settings.presetAvatarId)
                        },
                        onLookupAnimalCode = { codeId ->
                            socialVm.lookupPairingCode(codeId, settings)
                        },
                        onQrCodeScanned = { codeId ->
                            socialVm.lookupPairingCode(codeId, settings)
                        },
                        onConfirmJoinRequest = {
                            socialVm.confirmSendJoinRequest(settings.presetNickname, settings.presetAvatarId)
                        },
                        onDismissPreviewedPairing = { socialVm.clearPreviewedPairing() },
                        onApprovePairing = { pairing ->
                            socialVm.approveIncomingPairing(pairing, settings.presetNickname, settings.presetAvatarId)
                        },
                        onCancelPairing = { codeId -> socialVm.cancelPairing(codeId) },
                        onInviteFriend = { friend ->
                            socialVm.inviteFriendToGame(settings.presetNickname, settings.presetAvatarId, friend.friendUid)
                            selectedTab = 0
                        },
                        onOpenChat = { friend ->
                            socialVm.openChatWithFriend(friend, settings.presetNickname)
                            selectedTab = 2
                        },
                        onDeleteOrBlockFriend = { friend, shouldBlock ->
                            socialVm.removeFriend(friend, shouldBlock)
                        },
                        onUnblockUser = { b -> socialVm.unblockUser(b) },
                        onCheckOnlineStatus = { uid -> socialRepo.fetchFriendOnlineStatus(uid) },
                        onRequireParentGate = ::requireParentGate
                    )
                    2 -> SafeChatTabContent(
                        currentUserId = currentUserId,
                        freeChatEnabled = settings.freeChatEnabled,
                        friends = friends,
                        chatThreads = chats,
                        selectedChat = selectedChat,
                        messages = messages,
                        onSelectFriendForChat = { friend ->
                            socialVm.openChatWithFriend(friend, settings.presetNickname)
                        },
                        onSelectChatThread = { thread ->
                            socialVm.selectChatThread(thread)
                        },
                        onSendMessage = { type, body ->
                            socialVm.sendPresetOrFreeChat(settings.presetNickname, type, body, settings.freeChatEnabled)
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showParentalDashboard) {
        ParentalDashboardDialog(
            settings = settings,
            isSignedIn = true,
            chatThreads = chats,
            selectedAuditMessages = messages,
            selectedAuditThread = selectedChat,
            onSelectAuditThread = { socialVm.selectChatThread(it) },
            onToggleOnline = { enabled ->
                onToggleOnline(enabled)
                socialVm.syncParentalFlags(enabled, settings.freeChatEnabled, settings.dailyLimitMinutes)
                if (!enabled) {
                    showParentalDashboard = false
                    onExitToMenu()
                }
            },
            onToggleFreeChat = { enabled ->
                onToggleFreeChat(enabled)
                socialVm.syncParentalFlags(settings.onlineEnabled, enabled, settings.dailyLimitMinutes)
            },
            onSetDailyLimit = { mins ->
                onSetDailyLimit(mins)
                socialVm.syncParentalFlags(settings.onlineEnabled, settings.freeChatEnabled, mins)
            },
            onDeleteAllData = {
                socialVm.deleteAllData {
                    signOutGoogle(credentialManager, scope) {
                        showParentalDashboard = false
                        onExitToMenu()
                    }
                }
            },
            onSignOut = {
                socialVm.leaveActiveRoom()
                signOutGoogle(credentialManager, scope) {
                    showParentalDashboard = false
                    onExitToMenu()
                }
            },
            onDismiss = { showParentalDashboard = false }
        )
    }

    val gatePurpose = parentGatePurpose
    val gateAction = parentGateAction
    if (gatePurpose != null && gateAction != null) {
        ParentGateDialog(
            purposeText = gatePurpose,
            onApproved = {
                parentGatePurpose = null
                parentGateAction = null
                gateAction()
            },
            onDismiss = {
                parentGatePurpose = null
                parentGateAction = null
            }
        )
    }
}

@Composable
private fun OnlinePlayTab(
    currentUserId: String,
    settings: GameSettings,
    activeRoom: MatchRoom?,
    myRooms: List<MatchRoom>,
    countdownSec: Int,
    onStartQuickMatch: () -> Unit,
    onAcceptInvite: (MatchRoom) -> Unit,
    onDeclineOrCancelRoom: (MatchRoom) -> Unit,
    onGoToFriendsTab: () -> Unit
) {
    val incomingInvites = myRooms.filter {
        it.status == "waiting" && it.visibility == "friends" && it.invitedUid == currentUserId
    }

    if (activeRoom != null && activeRoom.status == "waiting") {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SunnyGold.copy(alpha = 0.18f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = CosmicNavy)
                Text(
                    text = if (activeRoom.visibility == "public") {
                        "Takım Arkadaşı Aranıyor... ($countdownSec sn)"
                    } else {
                        "Arkadaşının daveti kabul etmesi bekleniyor..."
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = CosmicNavy
                )
                Text(
                    text = if (activeRoom.visibility == "public") {
                        "10 saniye içinde aynı sürümde oyuncu bulunamazsa 🤖 Bot Robo-Kâşif takıma katılacak."
                    } else {
                        "Sürüm kilidi: ${activeRoom.appVersion}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CosmicNavy
                )
                OutlinedButton(
                    onClick = { onDeclineOrCancelRoom(activeRoom) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cancel_waiting_room_button")
                ) {
                    Text("Eşleşmeyi İptal Et")
                }
            }
        }
    }

    // Quick Match card
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = EmeraldGrass, modifier = Modifier.size(32.dp))
                Column {
                    Text("Hızlı Eşleş • Zümrüt Çayır", style = MaterialTheme.typography.headlineMedium, color = CosmicNavy)
                    Text(
                        text = "Takım arkadaşınla veya 10 sn içinde Bot Robo-Kâşif ile yıldızları topla!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onStartQuickMatch,
                enabled = activeRoom == null && settings.onlineEnabled,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("quick_match_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hızlı Eşleş Başlat", style = MaterialTheme.typography.titleLarge)
            }
            OutlinedButton(
                onClick = onGoToFriendsTab,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Icon(Icons.Rounded.Group, contentDescription = null, tint = BerryPurple)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Arkadaşla Takım Oyunu İçin Arkadaş Seç")
            }
        }
    }

    // Incoming Friend Invites
    if (incomingInvites.isNotEmpty()) {
        Text("Gelen Arkadaş Davetleri", style = MaterialTheme.typography.titleLarge, color = CosmicNavy)
        incomingInvites.forEach { invite ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${invite.hostNickname} seni davet etti!", style = MaterialTheme.typography.titleMedium, color = CosmicNavy)
                        Text("Takım Oyunu • Sürüm ${invite.appVersion}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onDeclineOrCancelRoom(invite) },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Reddet", color = CoralAction)
                        }
                        Button(
                            onClick = { onAcceptInvite(invite) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldGrass),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Katıl")
                        }
                    }
                }
            }
        }
    }
}
