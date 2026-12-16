package com.example.social

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "Cesur Kartal",
    val avatarId: String = "avatar_kaan",
    val online: Boolean = false,
    val appVersion: String = "1.0.0",
    val onlineEnabled: Boolean = false,
    val freeChatEnabled: Boolean = false,
    val dailyLimitMinutes: Long = 0L,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val nickname: String = "Kâşif Dostu",
    val avatarId: String = "avatar_kaan",
    val pairingId: String = "",
    val confirmed: Boolean = true,
    val freeChatAllowed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedEntry(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val nickname: String = "Engellenen Kullanıcı",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendPairing(
    @DocumentId val id: String = "",
    val codeType: String = "animals",
    val creatorUid: String = "",
    val creatorNickname: String = "",
    val creatorAvatarId: String = "avatar_kaan",
    val joinerUid: String? = null,
    val joinerNickname: String? = null,
    val joinerAvatarId: String? = null,
    val status: String = "open",
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val uid1: String = "",
    val uid2: String = "",
    val uid1Name: String = "",
    val uid2Name: String = "",
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderUid: String = "",
    val senderNickname: String = "",
    val memberUids: List<String> = emptyList(),
    val messageType: String = "preset",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostNickname: String = "",
    val hostAvatarId: String = "avatar_kaan",
    val guestUid: String? = null,
    val guestNickname: String? = null,
    val guestAvatarId: String? = null,
    val invitedUid: String? = null,
    val visibility: String = "public",
    val status: String = "waiting",
    val appVersion: String = "1.0.0",
    val botJoined: Boolean = false,
    val playerCount: Long = 1L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchPlayerState(
    @DocumentId val id: String = "",
    val playerUid: String = "",
    val nickname: String = "",
    val avatarId: String = "avatar_kaan",
    val botPlayer: Boolean = false,
    val memberUids: List<String> = emptyList(),
    val x: Double = 0.0,
    val y: Double = 0.0,
    val z: Double = 0.0,
    val yawDeg: Double = 180.0,
    val starsCollected: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
