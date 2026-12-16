package com.example.social

import android.content.Context
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.util.Date

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Google ile oturum açılmadan çevrimiçi işlem yapılamaz.")
    }

    fun sortedChatId(uidA: String, uidB: String): String =
        if (uidA < uidB) "${uidA}__${uidB}" else "${uidB}__${uidA}"

    // --- REALTIME OBSERVATION STREAMS ---

    fun observeMyProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowStreamError(error, OperationType.GET, path, userId) }
        )
    }

    fun observeFriends(userId: String): Flow<List<FriendEntry>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/friends"
        emitAll(
            db.collection("users").document(userId).collection("friends")
                .snapshots()
                .map { snap -> snap.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeBlocked(userId: String): Flow<List<BlockedEntry>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/blocked"
        emitAll(
            db.collection("users").document(userId).collection("blocked")
                .snapshots()
                .map { snap -> snap.toObjects(BlockedEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeMyCreatedPairings(userId: String): Flow<List<FriendPairing>> = flow {
        require(userId.isNotBlank())
        val path = "friendPairings"
        emitAll(
            db.collection(path)
                .whereEqualTo("creatorUid", userId)
                .snapshots()
                .map { snap -> snap.toObjects(FriendPairing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeMyChats(userId: String): Flow<List<ChatThread>> = flow {
        require(userId.isNotBlank())
        val path = "chats"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeChatMessages(chatId: String, userId: String): Flow<List<ChatMessage>> = flow {
        require(chatId.isNotBlank() && userId.isNotBlank())
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeMyMatchRooms(userId: String): Flow<List<MatchRoom>> = flow {
        require(userId.isNotBlank())
        val path = "matchRooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    fun observeRoom(roomId: String, userId: String): Flow<MatchRoom?> = flow {
        require(roomId.isNotBlank() && userId.isNotBlank())
        val path = "matchRooms/$roomId"
        emitAll(
            db.collection("matchRooms").document(roomId)
                .snapshots()
                .map { snap -> snap.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowStreamError(error, OperationType.GET, path, userId) }
        )
    }

    fun observeRoomPlayers(roomId: String, userId: String): Flow<List<MatchPlayerState>> = flow {
        require(roomId.isNotBlank() && userId.isNotBlank())
        val path = "matchRooms/$roomId/players"
        emitAll(
            db.collection("matchRooms").document(roomId).collection("players")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(MatchPlayerState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> logAndRethrowStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    private fun logAndRethrowStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    // --- USER PROFILE & PARENTAL CONTROLS ---

    suspend fun ensureProfile(
        nickname: String,
        avatarId: String,
        onlineEnabled: Boolean,
        freeChatEnabled: Boolean,
        dailyLimitMinutes: Int
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeNick = nickname.trim().ifBlank { "Cesur Kartal" }.take(30)
            val safeAvatar = avatarId.ifBlank { "avatar_kaan" }
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "nickname" to safeNick,
                    "avatarId" to safeAvatar,
                    "online" to true,
                    "appVersion" to BuildConfig.VERSION_NAME,
                    "onlineEnabled" to onlineEnabled,
                    "freeChatEnabled" to freeChatEnabled,
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(0, 240),
                    "lastSeenAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "online" to true,
                        "appVersion" to BuildConfig.VERSION_NAME,
                        "onlineEnabled" to onlineEnabled,
                        "freeChatEnabled" to freeChatEnabled,
                        "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(0, 240),
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreset(nickname: String, avatarId: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            require(nickname.length in 3..30) { "Takma ad 3-30 karakter olmalı." }
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "nickname" to nickname,
                    "avatarId" to avatarId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncParentalFlags(
        onlineEnabled: Boolean,
        freeChatEnabled: Boolean,
        dailyLimitMinutes: Int
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "onlineEnabled" to onlineEnabled,
                    "freeChatEnabled" to freeChatEnabled,
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(0, 240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchFriendOnlineStatus(friendUid: String): Boolean {
        return try {
            val snap = db.collection("users").document(friendUid).get().await()
            val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            profile?.online == true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- FRIEND PAIRING (QR & 3-ANIMAL 5-MIN SINGLE-USE CODES) ---

    suspend fun createPairingCode(
        codeType: String,
        creatorNickname: String,
        creatorAvatarId: String
    ): Result<FriendPairing> {
        var path = "friendPairings"
        return try {
            val uid = requireUserId()
            require(codeType == "qr" || codeType == "animals")

            // Clean up any expired or old open codes owned by current user first
            val existingOpen = db.collection("friendPairings")
                .whereEqualTo("creatorUid", uid)
                .get()
                .await()
            for (doc in existingOpen.documents) {
                val p = doc.toObject(FriendPairing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val isExpired = p?.expiresAt?.toDate()?.before(Date()) ?: true
                if (p?.status == "open" || isExpired) {
                    runCatching { doc.reference.delete().await() }
                }
            }

            var chosenId = ""
            if (codeType == "qr") {
                chosenId = "QR_" + generateRandomAlphaNum(12)
            } else {
                repeat(10) {
                    val a1 = SafeCatalog.ANIMAL_CATALOG[random.nextInt(SafeCatalog.ANIMAL_CATALOG.size)].id
                    val a2 = SafeCatalog.ANIMAL_CATALOG[random.nextInt(SafeCatalog.ANIMAL_CATALOG.size)].id
                    val a3 = SafeCatalog.ANIMAL_CATALOG[random.nextInt(SafeCatalog.ANIMAL_CATALOG.size)].id
                    val candidate = "AN_${a1}_${a2}_${a3}"
                    val snap = db.collection("friendPairings").document(candidate).get().await()
                    if (!snap.exists()) {
                        chosenId = candidate
                        return@repeat
                    } else {
                        val existing = snap.toObject(FriendPairing::class.java)
                        val exp = existing?.expiresAt?.toDate()
                        if (exp != null && exp.before(Date())) {
                            runCatching { snap.reference.delete().await() }
                            chosenId = candidate
                            return@repeat
                        }
                    }
                }
                if (chosenId.isEmpty()) {
                    return Result.failure(IllegalStateException("Uygun hayvan kodu üretilemedi, tekrar deneyin."))
                }
            }

            val ref = db.collection("friendPairings").document(chosenId)
            path = ref.path
            val expiresAt = Timestamp(Date(System.currentTimeMillis() + 5 * 60_000L))
            val payload = mapOf(
                "codeType" to codeType,
                "creatorUid" to uid,
                "creatorNickname" to creatorNickname.take(30),
                "creatorAvatarId" to creatorAvatarId,
                "status" to "open",
                "expiresAt" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            val saved = ref.get().await().toObject(FriendPairing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FriendPairing(
                    id = chosenId,
                    codeType = codeType,
                    creatorUid = uid,
                    creatorNickname = creatorNickname,
                    creatorAvatarId = creatorAvatarId,
                    status = "open",
                    expiresAt = expiresAt
                )
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun lookupOpenPairing(codeId: String): Result<FriendPairing> {
        val path = "friendPairings/$codeId"
        return try {
            val uid = requireUserId()
            val snap = db.collection("friendPairings").document(codeId).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Kod bulunamadı."))
            }
            val pairing = snap.toObject(FriendPairing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Kod okunamadı."))
            if (pairing.creatorUid == uid) {
                return Result.failure(IllegalArgumentException("Kendi kodunuzu giremezsiniz."))
            }
            if (pairing.status != "open") {
                return Result.failure(IllegalStateException("Bu kod zaten kullanılmış."))
            }
            val exp = pairing.expiresAt?.toDate()
            if (exp == null || exp.before(Date())) {
                return Result.failure(IllegalStateException("Bu kodun 5 dakikalık süresi dolmuş."))
            }
            val blocked = db.collection("users").document(uid).collection("blocked").document(pairing.creatorUid).get().await()
            if (blocked.exists()) {
                return Result.failure(IllegalStateException("Bu kullanıcı engellenmiş."))
            }
            Result.success(pairing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun submitPairingJoinRequest(
        codeId: String,
        joinerNickname: String,
        joinerAvatarId: String
    ): Result<Unit> {
        val path = "friendPairings/$codeId"
        return try {
            val uid = requireUserId()
            db.collection("friendPairings").document(codeId).update(
                mapOf(
                    "joinerUid" to uid,
                    "joinerNickname" to joinerNickname.take(30),
                    "joinerAvatarId" to joinerAvatarId,
                    "status" to "awaiting_creator",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun approvePairing(
        pairing: FriendPairing,
        myNickname: String,
        myAvatarId: String
    ): Result<Unit> {
        val path = "friendPairings/${pairing.id}"
        return try {
            val uid = requireUserId()
            val joinerUid = pairing.joinerUid
                ?: return Result.failure(IllegalStateException("Onay bekleyen kullanıcı bulunamadı."))
            require(pairing.creatorUid == uid) { "Yalnızca kodu oluşturan ebeveyn onaylayabilir." }

            val batch = db.batch()
            val pairingRef = db.collection("friendPairings").document(pairing.id)
            val myFriendRef = db.collection("users").document(uid).collection("friends").document(joinerUid)
            val otherFriendRef = db.collection("users").document(joinerUid).collection("friends").document(uid)

            val chatId = sortedChatId(uid, joinerUid)
            val (u1, u2) = if (uid < joinerUid) uid to joinerUid else joinerUid to uid
            val (n1, n2) = if (uid < joinerUid) {
                myNickname to (pairing.joinerNickname ?: "Kâşif Dostu")
            } else {
                (pairing.joinerNickname ?: "Kâşif Dostu") to myNickname
            }
            val chatRef = db.collection("chats").document(chatId)

            batch.update(
                pairingRef,
                mapOf(
                    "status" to "completed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                myFriendRef,
                mapOf(
                    "friendUid" to joinerUid,
                    "nickname" to (pairing.joinerNickname ?: "Kâşif Dostu"),
                    "avatarId" to (pairing.joinerAvatarId ?: "avatar_kaan"),
                    "pairingId" to pairing.id,
                    "confirmed" to true,
                    "freeChatAllowed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                otherFriendRef,
                mapOf(
                    "friendUid" to uid,
                    "nickname" to myNickname,
                    "avatarId" to myAvatarId,
                    "pairingId" to pairing.id,
                    "confirmed" to true,
                    "freeChatAllowed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                chatRef,
                mapOf(
                    "memberUids" to listOf(u1, u2),
                    "uid1" to u1,
                    "uid2" to u2,
                    "uid1Name" to n1,
                    "uid2Name" to n2,
                    "lastMessagePreview" to "Arkadaş oldunuz! 👋",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePairing(codeId: String): Result<Unit> {
        val path = "friendPairings/$codeId"
        return try {
            requireUserId()
            db.collection("friendPairings").document(codeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun removeOrBlockFriend(
        friendUid: String,
        friendNickname: String,
        shouldBlock: Boolean
    ): Result<Unit> {
        val path = "users/friends/$friendUid"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            if (shouldBlock) {
                val blockRef = db.collection("users").document(uid).collection("blocked").document(friendUid)
                batch.set(
                    blockRef,
                    mapOf(
                        "blockedUid" to friendUid,
                        "nickname" to friendNickname.take(30),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.delete(db.collection("users").document(uid).collection("friends").document(friendUid))
            batch.delete(db.collection("users").document(friendUid).collection("friends").document(uid))
            val chatId = sortedChatId(uid, friendUid)
            batch.delete(db.collection("chats").document(chatId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        var path = "users/blocked/$blockedUid"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blocked").document(blockedUid)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SAFE CHAT ---

    suspend fun ensureChatThreadForFriend(
        friend: FriendEntry,
        myNickname: String
    ): Result<ChatThread> {
        var path = "chats"
        return try {
            val uid = requireUserId()
            val chatId = sortedChatId(uid, friend.friendUid)
            val ref = db.collection("chats").document(chatId)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val (u1, u2) = if (uid < friend.friendUid) uid to friend.friendUid else friend.friendUid to uid
                val (n1, n2) = if (uid < friend.friendUid) myNickname to friend.nickname else friend.nickname to myNickname
                val payload = mapOf(
                    "memberUids" to listOf(u1, u2),
                    "uid1" to u1,
                    "uid2" to u2,
                    "uid1Name" to n1,
                    "uid2Name" to n2,
                    "lastMessagePreview" to "Sohbet başladı! 👋",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            val saved = ref.get().await().toObject(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: ChatThread(id = chatId, memberUids = listOf(uid, friend.friendUid).sorted())
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendChatMessage(
        chat: ChatThread,
        senderNickname: String,
        messageType: String,
        body: String
    ): Result<Unit> {
        var path = "chats/${chat.id}/messages"
        return try {
            val uid = requireUserId()
            require(chat.memberUids.size == 2 && uid in chat.memberUids)
            val cleanBody = if (messageType == "free_text") {
                when (val filter = ChatSafetyFilter.evaluateFreeText(body)) {
                    is ChatFilterResult.Blocked -> return Result.failure(IllegalArgumentException(filter.reasonTurkish))
                    is ChatFilterResult.Allowed -> filter.cleanText
                }
            } else {
                body.trim().take(160)
            }
            val msgRef = db.collection("chats").document(chat.id).collection("messages").document()
            path = msgRef.path
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "chatId" to chat.id,
                    "senderUid" to uid,
                    "senderNickname" to senderNickname.take(30),
                    "memberUids" to chat.memberUids,
                    "messageType" to messageType,
                    "body" to cleanBody,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "lastMessagePreview" to cleanBody.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ONLINE MATCHMAKING & FRIEND CO-OP ---

    suspend fun quickMatchOrCreateRoom(
        nickname: String,
        avatarId: String
    ): Result<MatchRoom> {
        var path = "matchRooms"
        return try {
            val uid = requireUserId()
            val version = BuildConfig.VERSION_NAME
            val waitingSnap = db.collection("matchRooms")
                .whereEqualTo("visibility", "public")
                .whereEqualTo("status", "waiting")
                .whereEqualTo("appVersion", version)
                .get()
                .await()

            val cutoffMs = System.currentTimeMillis() - 10 * 60_000L
            for (doc in waitingSnap.documents) {
                val candidate = doc.toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: continue
                val updatedMs = candidate.updatedAt?.toDate()?.time ?: 0L
                // Clean up our own leftover stale waiting rooms
                if (candidate.hostUid == uid) {
                    runCatching { doc.reference.delete().await() }
                    continue
                }
                if (candidate.guestUid == null && !candidate.botJoined && updatedMs >= cutoffMs) {
                    path = doc.reference.path
                    val updatedMembers = listOf(candidate.hostUid, uid)
                    doc.reference.update(
                        mapOf(
                            "guestUid" to uid,
                            "guestNickname" to nickname.take(30),
                            "guestAvatarId" to avatarId,
                            "status" to "playing",
                            "playerCount" to 2L,
                            "memberUids" to updatedMembers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    val joined = doc.reference.get().await()
                        .toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: candidate.copy(
                            guestUid = uid,
                            guestNickname = nickname,
                            guestAvatarId = avatarId,
                            status = "playing",
                            playerCount = 2L,
                            memberUids = updatedMembers
                        )
                    return Result.success(joined)
                }
            }

            // Otherwise create a new public waiting room (10s timer runs for human or Bot!)
            val roomRef = db.collection("matchRooms").document()
            path = roomRef.path
            val payload = mapOf(
                "hostUid" to uid,
                "hostNickname" to nickname.take(30),
                "hostAvatarId" to avatarId,
                "visibility" to "public",
                "status" to "waiting",
                "appVersion" to version,
                "botJoined" to false,
                "playerCount" to 1L,
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(payload).await()
            val created = roomRef.get().await()
                .toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: MatchRoom(
                    id = roomRef.id,
                    hostUid = uid,
                    hostNickname = nickname,
                    hostAvatarId = avatarId,
                    visibility = "public",
                    status = "waiting",
                    appVersion = version,
                    botJoined = false,
                    playerCount = 1L,
                    memberUids = listOf(uid)
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun inviteFriendToCoop(
        nickname: String,
        avatarId: String,
        friendUid: String
    ): Result<MatchRoom> {
        var path = "matchRooms"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("matchRooms").document()
            path = roomRef.path
            val payload = mapOf(
                "hostUid" to uid,
                "hostNickname" to nickname.take(30),
                "hostAvatarId" to avatarId,
                "invitedUid" to friendUid,
                "visibility" to "friends",
                "status" to "waiting",
                "appVersion" to BuildConfig.VERSION_NAME,
                "botJoined" to false,
                "playerCount" to 1L,
                "memberUids" to listOf(uid, friendUid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            roomRef.set(payload).await()
            val created = roomRef.get().await()
                .toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: MatchRoom(
                    id = roomRef.id,
                    hostUid = uid,
                    hostNickname = nickname,
                    hostAvatarId = avatarId,
                    invitedUid = friendUid,
                    visibility = "friends",
                    status = "waiting",
                    appVersion = BuildConfig.VERSION_NAME,
                    memberUids = listOf(uid, friendUid)
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinFriendInviteRoom(
        room: MatchRoom,
        nickname: String,
        avatarId: String
    ): Result<MatchRoom> {
        val path = "matchRooms/${room.id}"
        return try {
            val uid = requireUserId()
            if (room.appVersion != BuildConfig.VERSION_NAME) {
                return Result.failure(IllegalStateException("Farklı sürümle (${room.appVersion}) eşleşme yapılamaz. Güncelleme gerekli."))
            }
            val ref = db.collection("matchRooms").document(room.id)
            ref.update(
                mapOf(
                    "guestUid" to uid,
                    "guestNickname" to nickname.take(30),
                    "guestAvatarId" to avatarId,
                    "status" to "playing",
                    "playerCount" to 2L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val updated = ref.get().await()
                .toObject(MatchRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: room.copy(guestUid = uid, guestNickname = nickname, guestAvatarId = avatarId, status = "playing", playerCount = 2L)
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun activateBotBackfill(room: MatchRoom): Result<Unit> {
        val path = "matchRooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.hostUid == uid)
            val batch = db.batch()
            val roomRef = db.collection("matchRooms").document(room.id)
            batch.update(
                roomRef,
                mapOf(
                    "botJoined" to true,
                    "status" to "playing",
                    "playerCount" to 2L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val botRef = roomRef.collection("players").document("bot_explorer")
            batch.set(
                botRef,
                mapOf(
                    "playerUid" to "bot_explorer",
                    "nickname" to "Bot Robo-Kâşif",
                    "avatarId" to "avatar_bot",
                    "botPlayer" to true,
                    "memberUids" to room.memberUids,
                    "x" to 1.2,
                    "y" to 0.2,
                    "z" to 2.2,
                    "yawDeg" to 180.0,
                    "starsCollected" to 0L,
                    "completed" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishPlayerState(
        roomId: String,
        memberUids: List<String>,
        nickname: String,
        avatarId: String,
        x: Float,
        y: Float,
        z: Float,
        yawDeg: Float,
        starsCollected: Int,
        completed: Boolean
    ): Result<Unit> {
        var path = "matchRooms/$roomId/players"
        return try {
            val uid = requireUserId()
            val ref = db.collection("matchRooms").document(roomId).collection("players").document(uid)
            path = ref.path
            ref.set(
                mapOf(
                    "playerUid" to uid,
                    "nickname" to nickname.take(30),
                    "avatarId" to avatarId,
                    "botPlayer" to false,
                    "memberUids" to memberUids,
                    "x" to x.toDouble(),
                    "y" to y.toDouble(),
                    "z" to z.toDouble(),
                    "yawDeg" to yawDeg.toDouble(),
                    "starsCollected" to starsCollected.coerceIn(0, 3).toLong(),
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveOrDeleteRoom(room: MatchRoom): Result<Unit> {
        val path = "matchRooms/${room.id}"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            val roomRef = db.collection("matchRooms").document(room.id)
            // Delete player docs visible to us, then delete empty/abandoned room cleanly
            val playersSnap = roomRef.collection("players")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            for (pDoc in playersSnap.documents) {
                runCatching { pDoc.reference.delete().await() }
            }
            if (room.hostUid == uid || room.playerCount <= 1L || room.botJoined) {
                roomRef.delete().await()
            } else {
                roomRef.update(
                    mapOf(
                        "status" to "finished",
                        "playerCount" to 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                roomRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- FULL DATA DELETION (PARENTAL CONTROL) ---

    suspend fun deleteAllCloudData(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path

            val friends = userRef.collection("friends").get().await()
            for (doc in friends.documents) {
                val fUid = doc.id
                runCatching { db.collection("users").document(fUid).collection("friends").document(uid).delete().await() }
                runCatching { doc.reference.delete().await() }
            }
            val blocked = userRef.collection("blocked").get().await()
            for (doc in blocked.documents) {
                runCatching { doc.reference.delete().await() }
            }
            val pairings = db.collection("friendPairings").whereEqualTo("creatorUid", uid).get().await()
            for (doc in pairings.documents) {
                runCatching { doc.reference.delete().await() }
            }
            val chats = db.collection("chats").whereArrayContains("memberUids", uid).get().await()
            for (chatDoc in chats.documents) {
                val msgs = chatDoc.reference.collection("messages")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                for (mDoc in msgs.documents) {
                    runCatching { mDoc.reference.delete().await() }
                }
                runCatching { chatDoc.reference.delete().await() }
            }
            val rooms = db.collection("matchRooms").whereArrayContains("memberUids", uid).get().await()
            for (roomDoc in rooms.documents) {
                val players = roomDoc.reference.collection("players")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                for (pDoc in players.documents) {
                    runCatching { pDoc.reference.delete().await() }
                }
                runCatching { roomDoc.reference.delete().await() }
            }
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun generateRandomAlphaNum(length: Int): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(length) {
            repeat(length) {
                append(chars[random.nextInt(chars.length)])
            }
        }
    }
}
