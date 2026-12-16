package com.example.social

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameSettings
import com.example.data.SettingsRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class SocialViewModel(
    private val repo: SocialRepository,
    private val settingsRepo: SettingsRepository,
    val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repo.observeMyProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Profil yüklenemedi")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val friendsState: StateFlow<UiState<List<FriendEntry>>> = repo.observeFriends(currentUserId)
        .map<List<FriendEntry>, UiState<List<FriendEntry>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Arkadaş listesi yüklenemedi")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val blockedState: StateFlow<UiState<List<BlockedEntry>>> = repo.observeBlocked(currentUserId)
        .map<List<BlockedEntry>, UiState<List<BlockedEntry>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Engelli listesi yüklenemedi")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val pairingsState: StateFlow<UiState<List<FriendPairing>>> = repo.observeMyCreatedPairings(currentUserId)
        .map<List<FriendPairing>, UiState<List<FriendPairing>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Eşleştirme kodları yüklenemedi")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chatsState: StateFlow<UiState<List<ChatThread>>> = repo.observeMyChats(currentUserId)
        .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Sohbetler yüklenemedi")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myRoomsState: StateFlow<UiState<List<MatchRoom>>> = repo.observeMyMatchRooms(currentUserId)
        .map<List<MatchRoom>, UiState<List<MatchRoom>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Oyun odaları yüklenemedi")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedChat = MutableStateFlow<ChatThread?>(null)
    val selectedChat: StateFlow<ChatThread?> = _selectedChat.asStateFlow()

    val selectedChatMessages: StateFlow<UiState<List<ChatMessage>>> = _selectedChat
        .flatMapLatest { thread ->
            if (thread == null) flowOf(UiState.Success(emptyList()))
            else repo.observeChatMessages(thread.id, currentUserId)
                .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("Mesajlar yüklenemedi")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    val activeRoomState: StateFlow<UiState<MatchRoom?>> = _activeRoomId
        .flatMapLatest { rid ->
            if (rid == null) flowOf(UiState.Success(null))
            else repo.observeRoom(rid, currentUserId)
                .map<MatchRoom?, UiState<MatchRoom?>> { UiState.Success(it) }
                .unwrapFirestoreErrors("Oda bağlantısı kesildi")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(null))

    val activeRoomPlayersState: StateFlow<UiState<List<MatchPlayerState>>> = _activeRoomId
        .flatMapLatest { rid ->
            if (rid == null) flowOf(UiState.Success(emptyList()))
            else repo.observeRoomPlayers(rid, currentUserId)
                .map<List<MatchPlayerState>, UiState<List<MatchPlayerState>>> { UiState.Success(it) }
                .unwrapFirestoreErrors("Oyuncu bilgisi alınamadı")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _matchCountdownSec = MutableStateFlow(10)
    val matchCountdownSec: StateFlow<Int> = _matchCountdownSec.asStateFlow()

    private val _actionStatus = MutableStateFlow<String?>(null)
    val actionStatus: StateFlow<String?> = _actionStatus.asStateFlow()

    private val _previewedPairing = MutableStateFlow<FriendPairing?>(null)
    val previewedPairing: StateFlow<FriendPairing?> = _previewedPairing.asStateFlow()

    private var botCountdownJob: Job? = null

    fun ensureProfileSynced(settings: GameSettings) {
        viewModelScope.launch {
            repo.ensureProfile(
                nickname = settings.presetNickname,
                avatarId = settings.presetAvatarId,
                onlineEnabled = settings.onlineEnabled,
                freeChatEnabled = settings.freeChatEnabled,
                dailyLimitMinutes = settings.dailyLimitMinutes
            )
        }
    }

    fun updatePresetProfile(nickname: String, avatarId: String) {
        viewModelScope.launch {
            settingsRepo.setProfilePreset(nickname, avatarId)
            val res = repo.updateProfilePreset(nickname, avatarId)
            if (res.isFailure) {
                _actionStatus.value = "Profil kaydedilemedi: ${res.exceptionOrNull()?.localizedMessage ?: ""}"
            } else {
                _actionStatus.value = "Kâşif profilin güncellendi!"
            }
        }
    }

    fun syncParentalFlags(onlineEnabled: Boolean, freeChatEnabled: Boolean, dailyLimitMinutes: Int) {
        viewModelScope.launch {
            repo.syncParentalFlags(onlineEnabled, freeChatEnabled, dailyLimitMinutes)
        }
    }

    fun createPairing(codeType: String, nickname: String, avatarId: String) {
        viewModelScope.launch {
            _actionStatus.value = "Kod hazırlanıyor..."
            val res = repo.createPairingCode(codeType, nickname, avatarId)
            _actionStatus.value = if (res.isSuccess) {
                "Tek kullanımlık 5 dakikalık kod hazır!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Kod oluşturulamadı."
            }
        }
    }

    fun lookupPairingCode(codeId: String, settings: GameSettings) {
        val now = System.currentTimeMillis()
        if (settings.animalLockUntilMs > now) {
            val secLeft = ((settings.animalLockUntilMs - now) / 1000L).coerceAtLeast(1L)
            _actionStatus.value = "Çok fazla yanlış deneme! $secLeft saniye bekle."
            return
        }
        viewModelScope.launch {
            _actionStatus.value = "Kod aranıyor..."
            val res = repo.lookupOpenPairing(codeId)
            if (res.isSuccess) {
                settingsRepo.resetAnimalAttemptFailures()
                _previewedPairing.value = res.getOrNull()
                _actionStatus.value = null
            } else {
                settingsRepo.recordAnimalAttemptFailure()
                val nextFail = settings.failedAnimalAttempts + 1
                _actionStatus.value = if (nextFail >= 5) {
                    "5 kez hatalı deneme yapıldı. Güvenlik için 5 dakika kilitlendi."
                } else {
                    "${res.exceptionOrNull()?.localizedMessage ?: "Kod bulunamadı."} (Kalan hak: ${5 - nextFail})"
                }
            }
        }
    }

    fun confirmSendJoinRequest(nickname: String, avatarId: String) {
        val pairing = _previewedPairing.value ?: return
        viewModelScope.launch {
            val res = repo.submitPairingJoinRequest(pairing.id, nickname, avatarId)
            _previewedPairing.value = null
            _actionStatus.value = if (res.isSuccess) {
                "İstek gönderildi! Karşı tarafın ebeveyn onayı bekleniyor."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "İstek gönderilemedi."
            }
        }
    }

    fun clearPreviewedPairing() {
        _previewedPairing.value = null
    }

    fun approveIncomingPairing(pairing: FriendPairing, myNickname: String, myAvatarId: String) {
        viewModelScope.launch {
            val res = repo.approvePairing(pairing, myNickname, myAvatarId)
            _actionStatus.value = if (res.isSuccess) {
                "${pairing.joinerNickname ?: "Kâşif"} ile artık arkadaşsınız!"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Onaylanamadı."
            }
        }
    }

    fun cancelPairing(codeId: String) {
        viewModelScope.launch {
            repo.deletePairing(codeId)
        }
    }

    fun removeFriend(friend: FriendEntry, block: Boolean) {
        viewModelScope.launch {
            if (_selectedChat.value?.memberUids?.contains(friend.friendUid) == true) {
                _selectedChat.value = null
            }
            val res = repo.removeOrBlockFriend(friend.friendUid, friend.nickname, block)
            _actionStatus.value = if (res.isSuccess) {
                if (block) "${friend.nickname} engellendi." else "${friend.nickname} listeden silindi."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "İşlem yapılamadı."
            }
        }
    }

    fun unblockUser(blocked: BlockedEntry) {
        viewModelScope.launch {
            repo.unblockUser(blocked.blockedUid)
            _actionStatus.value = "${blocked.nickname} engeli kaldırıldı."
        }
    }

    fun openChatWithFriend(friend: FriendEntry, myNickname: String) {
        viewModelScope.launch {
            val res = repo.ensureChatThreadForFriend(friend, myNickname)
            if (res.isSuccess) {
                _selectedChat.value = res.getOrNull()
            } else {
                _actionStatus.value = res.exceptionOrNull()?.localizedMessage ?: "Sohbet açılamadı."
            }
        }
    }

    fun selectChatThread(thread: ChatThread?) {
        _selectedChat.value = thread
    }

    fun sendPresetOrFreeChat(senderNickname: String, messageType: String, body: String, freeChatEnabled: Boolean) {
        val thread = _selectedChat.value ?: return
        if (messageType == "free_text" && !freeChatEnabled) {
            _actionStatus.value = "Serbest yazı Ebeveyn Kontrolü'nden kapalı."
            return
        }
        viewModelScope.launch {
            val res = repo.sendChatMessage(thread, senderNickname, messageType, body)
            if (res.isFailure) {
                _actionStatus.value = res.exceptionOrNull()?.localizedMessage ?: "Mesaj gönderilemedi."
            }
        }
    }

    fun startQuickMatch(nickname: String, avatarId: String, onMatchReady: (MatchRoom) -> Unit) {
        botCountdownJob?.cancel()
        viewModelScope.launch {
            _actionStatus.value = "Eşleşme aranıyor..."
            val res = repo.quickMatchOrCreateRoom(nickname, avatarId)
            val room = res.getOrNull()
            if (room == null) {
                _actionStatus.value = res.exceptionOrNull()?.localizedMessage ?: "Bağlantı kurulamadı."
                return@launch
            }
            _activeRoomId.value = room.id
            if (room.status == "playing") {
                _actionStatus.value = null
                onMatchReady(room)
            } else {
                startTenSecondBotTimer(room, onMatchReady)
            }
        }
    }

    fun inviteFriendToGame(nickname: String, avatarId: String, friendUid: String) {
        botCountdownJob?.cancel()
        viewModelScope.launch {
            val res = repo.inviteFriendToCoop(nickname, avatarId, friendUid)
            val room = res.getOrNull()
            if (room != null) {
                _activeRoomId.value = room.id
                _actionStatus.value = "Arkadaş daveti gönderildi! Yanıt bekleniyor..."
            } else {
                _actionStatus.value = res.exceptionOrNull()?.localizedMessage ?: "Davet gönderilemedi."
            }
        }
    }

    fun acceptFriendInvite(room: MatchRoom, nickname: String, avatarId: String, onMatchReady: (MatchRoom) -> Unit) {
        viewModelScope.launch {
            val res = repo.joinFriendInviteRoom(room, nickname, avatarId)
            val joined = res.getOrNull()
            if (joined != null) {
                _activeRoomId.value = joined.id
                _actionStatus.value = null
                onMatchReady(joined)
            } else {
                _actionStatus.value = res.exceptionOrNull()?.localizedMessage ?: "Odaya katılınamadı."
            }
        }
    }

    fun declineOrLeaveRoom(room: MatchRoom) {
        botCountdownJob?.cancel()
        if (_activeRoomId.value == room.id) {
            _activeRoomId.value = null
        }
        viewModelScope.launch {
            repo.leaveOrDeleteRoom(room)
        }
    }

    private fun startTenSecondBotTimer(room: MatchRoom, onMatchReady: (MatchRoom) -> Unit) {
        botCountdownJob?.cancel()
        botCountdownJob = viewModelScope.launch {
            for (sec in 10 downTo 1) {
                _matchCountdownSec.value = sec
                val latest = (activeRoomState.value as? UiState.Success)?.data
                if (latest != null && latest.id == room.id && latest.status == "playing") {
                    _actionStatus.value = null
                    onMatchReady(latest)
                    return@launch
                }
                delay(1000L)
            }
            _matchCountdownSec.value = 0
            val activate = repo.activateBotBackfill(room)
            if (activate.isSuccess) {
                val botRoom = room.copy(botJoined = true, status = "playing", playerCount = 2L)
                _actionStatus.value = "10 saniyede rakip bulunamadı. 🤖 Bot Robo-Kâşif takıma katıldı!"
                onMatchReady(botRoom)
            } else {
                _actionStatus.value = "Bot bağlantısı kurulamadı, menüye dönülüyor."
                repo.leaveOrDeleteRoom(room)
                _activeRoomId.value = null
            }
        }
    }

    fun publishLocalCoopTransform(
        room: MatchRoom,
        nickname: String,
        avatarId: String,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        starsCollected: Int,
        completed: Boolean
    ) {
        viewModelScope.launch {
            repo.publishPlayerState(
                roomId = room.id,
                memberUids = room.memberUids,
                nickname = nickname,
                avatarId = avatarId,
                x = x,
                y = y,
                z = z,
                yawDeg = yawDeg,
                starsCollected = starsCollected,
                completed = completed
            )
        }
    }

    fun leaveActiveRoom() {
        botCountdownJob?.cancel()
        val rid = _activeRoomId.value ?: return
        val room = (activeRoomState.value as? UiState.Success)?.data
        _activeRoomId.value = null
        viewModelScope.launch {
            if (room != null && room.id == rid) {
                repo.leaveOrDeleteRoom(room)
            }
        }
    }

    fun deleteAllData(onDone: () -> Unit) {
        botCountdownJob?.cancel()
        viewModelScope.launch {
            repo.deleteAllCloudData()
            settingsRepo.clearAllLocalData()
            onDone()
        }
    }

    fun clearStatusMessage() {
        _actionStatus.value = null
    }

    private fun <T> kotlinx.coroutines.flow.Flow<UiState<T>>.unwrapFirestoreErrors(
        fallbackMsg: String
    ): kotlinx.coroutines.flow.Flow<UiState<T>> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallbackMsg, rootError)
        emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
    }

    override fun onCleared() {
        super.onCleared()
        botCountdownJob?.cancel()
    }

    private companion object {
        const val TAG = "SocialVM"
    }
}
