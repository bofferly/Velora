package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.network.OperationType
import com.example.core.network.handleFirestoreError
import com.example.data.models.LiveRoom
import com.example.data.models.RoomBan
import com.example.data.models.RoomMessage
import com.example.data.models.RoomModerationAction
import com.example.data.models.RoomParticipant
import com.example.data.models.RoomSeat
import com.example.data.models.RoomSeatRequest
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.max

class LiveRoomRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private var lastMessageSentAtMs: Long = 0L

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(7) {
            append("VL")
            repeat(5) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun observeLiveRooms(currentUserId: String): Flow<List<LiveRoom>> =
        db.collection("liveRooms")
            .whereEqualTo("status", "LIVE")
            .snapshots()
            .map { snap ->
                snap.toObjects(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == currentUserId) {
                    handleFirestoreError(fe ?: error, OperationType.LIST, "liveRooms")
                }
                throw error
            }

    fun observeRoom(roomId: String): Flow<LiveRoom?> =
        db.collection("liveRooms").document(roomId)
            .snapshots()
            .map { it.toObject(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeParticipants(roomId: String): Flow<List<RoomParticipant>> =
        db.collection("liveRooms").document(roomId)
            .collection("participants")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.connected }
                    .sortedWith(compareBy<RoomParticipant> {
                        when (it.role) {
                            "HOST" -> 0
                            "MOD" -> 1
                            "SPEAKER" -> 2
                            else -> 3
                        }
                    }.thenBy { it.displayName.lowercase() })
            }

    fun observeSeats(roomId: String): Flow<List<RoomSeat>> =
        db.collection("liveRooms").document(roomId)
            .collection("seats")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomSeat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.seatIndex }
            }

    fun observeSeatRequests(roomId: String): Flow<List<RoomSeatRequest>> =
        db.collection("liveRooms").document(roomId)
            .collection("seatRequests")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomSeatRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == "PENDING" }
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }

    fun observeRoomMessages(roomId: String): Flow<List<RoomMessage>> =
        db.collection("liveRooms").document(roomId)
            .collection("messages")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }

    fun observeRoomBans(roomId: String): Flow<List<RoomBan>> =
        db.collection("liveRooms").document(roomId)
            .collection("bans")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomBan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeModerationActions(roomId: String): Flow<List<RoomModerationAction>> =
        db.collection("liveRooms").document(roomId)
            .collection("moderationActions")
            .whereEqualTo("roomId", roomId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RoomModerationAction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }

    suspend fun findRoomByCodeOrId(rawInput: String): Result<LiveRoom?> {
        val cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return Result.success(null)
        return try {
            val direct = db.collection("liveRooms").document(cleaned).get().await()
            if (direct.exists()) {
                return Result.success(direct.toObject(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
            }
            val codeSnap = db.collection("liveRooms")
                .whereEqualTo("status", "LIVE")
                .whereEqualTo("roomCode", cleaned.uppercase())
                .limit(1)
                .get()
                .await()
            val doc = codeSnap.documents.firstOrNull()
            Result.success(doc?.toObject(LiveRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun isUserBanned(roomId: String, userId: String): Boolean {
        return try {
            val doc = db.collection("liveRooms").document(roomId)
                .collection("bans").document(userId).get().await()
            doc.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun createRoom(
        title: String,
        description: String,
        announcement: String,
        category: String,
        coverKey: String,
        seatCount: Int,
        privateRoom: Boolean,
        roomPassword: String = "",
        language: String,
        country: String,
        hostName: String,
        hostAvatarUrl: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val validSeats = if (seatCount == 16) 16 else 8
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..80) { "Room title must be 2–80 characters." }
            val hasPassword = privateRoom && roomPassword.trim().isNotEmpty()
            if (hasPassword) {
                require(roomPassword.trim().length in 4..32) { "Room password must be 4–32 characters." }
            }

            val roomRef = db.collection("liveRooms").document()
            val roomId = roomRef.id
            val roomCode = generateRoomCode()
            val cleanHostName = hostName.ifBlank { "Host" }.take(60)
            val roomData = buildMap<String, Any> {
                put("roomCode", roomCode)
                put("hostId", uid)
                put("hostName", cleanHostName)
                if (hostAvatarUrl.isNotBlank()) put("hostAvatarUrl", hostAvatarUrl.take(500))
                put("title", cleanTitle)
                if (description.isNotBlank()) put("description", description.trim().take(300))
                if (announcement.isNotBlank()) put("announcement", announcement.trim().take(240))
                put("category", category.ifBlank { "Lounge" }.take(40))
                put("coverKey", coverKey.ifBlank { "lounge" }.take(40))
                put("privateRoom", privateRoom)
                put("passwordProtected", hasPassword)
                put("seatCount", validSeats.toLong())
                put("status", "LIVE")
                put("participantCount", 1L)
                put("language", language.ifBlank { "English" }.take(40))
                put("country", country.ifBlank { "Global" }.take(60))
                put("tags", listOf(category.lowercase().take(20), language.lowercase().take(20)))
                put("liveKitRoomName", "velora_$roomId")
                put("moderatorIds", emptyList<String>())
                put("lastHeartbeatAt", FieldValue.serverTimestamp())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            // Write room doc first so subcollection security rules can read liveRooms/{roomId}.hostId
            roomRef.set(roomData).await()

            val batch = db.batch()
            if (hasPassword) {
                val salt = generateSaltHex()
                val hash = sha256Hex("$salt:${roomPassword.trim()}")
                batch.set(
                    roomRef.collection("secrets").document("access"),
                    mapOf(
                        "passwordHash" to hash,
                        "salt" to salt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Host participant entry
            val hostParticipantPayload = buildMap<String, Any> {
                put("roomId", roomId)
                put("roomHostId", uid)
                put("userId", uid)
                put("displayName", cleanHostName)
                if (hostAvatarUrl.isNotBlank()) put("avatarUrl", hostAvatarUrl.take(500))
                put("role", "HOST")
                put("muted", false)
                put("connected", true)
                put("joinedAt", FieldValue.serverTimestamp())
                put("lastSeenAt", FieldValue.serverTimestamp())
            }
            batch.set(roomRef.collection("participants").document(uid), hostParticipantPayload)

            for (idx in 0 until validSeats) {
                val seatRef = roomRef.collection("seats").document(idx.toString())
                val isHostSeat = idx == 0
                val seatPayload = buildMap<String, Any> {
                    put("roomId", roomId)
                    put("roomHostId", uid)
                    put("seatIndex", idx.toLong())
                    put("occupied", isHostSeat)
                    put("locked", false)
                    if (isHostSeat) {
                        put("userId", uid)
                        put("username", cleanHostName)
                        if (hostAvatarUrl.isNotBlank()) put("avatarUrl", hostAvatarUrl.take(500))
                    }
                    put("muted", !isHostSeat)
                    put("speaking", false)
                    put("seatRole", if (isHostSeat) "HOST" else "EMPTY")
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(seatRef, seatPayload)
            }
            batch.commit().await()
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "liveRooms")
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        roomId: String,
        roomHostId: String,
        displayName: String,
        avatarUrl: String,
        isHost: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val roomRef = db.collection("liveRooms").document(roomId)
            val partRef = roomRef.collection("participants").document(uid)
            val cleanName = displayName.ifBlank { "Listener" }.take(60)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                if (!roomSnap.exists() || roomSnap.getString("status") != "LIVE") {
                    throw IllegalStateException("This room has ended.")
                }
                val existingPart = tx.get(partRef)
                val currentCount = roomSnap.getLong("participantCount") ?: 0L
                val wasConnected = existingPart.exists() && (existingPart.getBoolean("connected") == true)

                if (existingPart.exists()) {
                    tx.update(
                        partRef,
                        buildMap<String, Any> {
                            put("displayName", cleanName)
                            if (avatarUrl.isNotBlank()) put("avatarUrl", avatarUrl.take(500))
                            put("connected", true)
                            put("lastSeenAt", FieldValue.serverTimestamp())
                        }
                    )
                } else {
                    tx.set(
                        partRef,
                        buildMap<String, Any> {
                            put("roomId", roomId)
                            put("roomHostId", roomHostId)
                            put("userId", uid)
                            put("displayName", cleanName)
                            if (avatarUrl.isNotBlank()) put("avatarUrl", avatarUrl.take(500))
                            put("role", if (isHost) "HOST" else "LISTENER")
                            put("muted", !isHost)
                            put("connected", true)
                            put("joinedAt", FieldValue.serverTimestamp())
                            put("lastSeenAt", FieldValue.serverTimestamp())
                        }
                    )
                }
                if (!wasConnected) {
                    tx.update(
                        roomRef,
                        mapOf(
                            "participantCount" to (currentCount + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun heartbeatRoom(roomId: String, isStaff: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val roomRef = db.collection("liveRooms").document(roomId)
            roomRef.collection("participants").document(uid)
                .update("lastSeenAt", FieldValue.serverTimestamp())
                .await()
            if (isStaff) {
                roomRef.update(
                    mapOf(
                        "lastHeartbeatAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun leaveRoom(roomId: String, occupiedSeatIndex: Int?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val roomRef = db.collection("liveRooms").document(roomId)
            val partRef = roomRef.collection("participants").document(uid)
            db.runTransaction { tx ->
                val roomSnap = tx.get(roomRef)
                val partSnap = tx.get(partRef)
                val seatRef = if (occupiedSeatIndex != null && occupiedSeatIndex >= 0) {
                    roomRef.collection("seats").document(occupiedSeatIndex.toString())
                } else {
                    null
                }
                val seatSnap = seatRef?.let { tx.get(it) }

                val wasConnected = partSnap.exists() && (partSnap.getBoolean("connected") == true)
                if (partSnap.exists()) {
                    tx.delete(partRef)
                }
                if (roomSnap.exists() && roomSnap.getString("status") == "LIVE" && wasConnected) {
                    val count = roomSnap.getLong("participantCount") ?: 1L
                    tx.update(
                        roomRef,
                        mapOf(
                            "participantCount" to max(0L, count - 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (seatRef != null && seatSnap != null && seatSnap.exists() && seatSnap.getString("userId") == uid) {
                    tx.update(
                        seatRef,
                        mapOf(
                            "occupied" to false,
                            "userId" to "",
                            "username" to "",
                            "avatarUrl" to "",
                            "muted" to true,
                            "speaking" to false,
                            "seatRole" to "EMPTY",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    /**
     * Atomically claims an empty, unlocked microphone seat inside a Firestore transaction
     * to prevent race conditions when two users tap the same seat simultaneously.
     */
    suspend fun claimEmptySeat(
        roomId: String,
        seatIndex: Int,
        username: String,
        avatarUrl: String,
        targetRole: String = "SPEAKER"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val seatRef = db.collection("liveRooms").document(roomId)
                .collection("seats").document(seatIndex.toString())
            val safeRole = if (targetRole in listOf("HOST", "MOD", "SPEAKER")) targetRole else "SPEAKER"
            db.runTransaction { tx ->
                val seatSnap = tx.get(seatRef)
                if (!seatSnap.exists()) throw IllegalStateException("Seat does not exist.")
                if (seatSnap.getBoolean("locked") == true) throw IllegalStateException("This seat is locked by the host.")
                if (seatSnap.getBoolean("occupied") == true) throw IllegalStateException("Seat was just taken by another speaker.")
                tx.update(
                    seatRef,
                    buildMap<String, Any> {
                        put("occupied", true)
                        put("userId", uid)
                        put("username", username.ifBlank { "Speaker" }.take(60))
                        put("avatarUrl", avatarUrl.take(500))
                        put("muted", false)
                        put("speaking", false)
                        put("seatRole", safeRole)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "liveRooms/$roomId/seats/$seatIndex")
            Result.failure(e)
        }
    }

    suspend fun clearSeat(
        roomId: String,
        seatIndex: Int,
        actorName: String = "",
        targetUserId: String = "",
        targetUserName: String = "",
        isRemovalByStaff: Boolean = false
    ): Result<Unit> =
        try {
            requireUserId()
            val seatRef = db.collection("liveRooms").document(roomId)
                .collection("seats").document(seatIndex.toString())
            seatRef.update(
                mapOf(
                    "occupied" to false,
                    "userId" to "",
                    "username" to "",
                    "avatarUrl" to "",
                    "muted" to true,
                    "speaking" to false,
                    "seatRole" to "EMPTY",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (isRemovalByStaff) {
                logModerationAction(roomId, actorName, targetUserId, targetUserName, "REMOVE_SEAT", "Removed from seat #${seatIndex + 1}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "liveRooms/$roomId/seats/$seatIndex")
            Result.failure(e)
        }

    suspend fun toggleSeatLock(
        roomId: String,
        seatIndex: Int,
        locked: Boolean,
        actorName: String
    ): Result<Unit> =
        try {
            requireUserId()
            val seatRef = db.collection("liveRooms").document(roomId)
                .collection("seats").document(seatIndex.toString())
            seatRef.update(
                mapOf(
                    "locked" to locked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logModerationAction(
                roomId = roomId,
                actorName = actorName,
                targetUserId = "",
                targetUserName = "Seat #${seatIndex + 1}",
                actionType = if (locked) "LOCK_SEAT" else "UNLOCK_SEAT",
                reason = if (locked) "Locked seat" else "Unlocked seat"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "liveRooms/$roomId/seats/$seatIndex")
            Result.failure(e)
        }

    suspend fun toggleSeatMute(
        roomId: String,
        seatIndex: Int,
        muted: Boolean,
        actorName: String = "",
        targetUserId: String = "",
        targetUserName: String = "",
        byStaff: Boolean = false
    ): Result<Unit> =
        try {
            requireUserId()
            val seatRef = db.collection("liveRooms").document(roomId)
                .collection("seats").document(seatIndex.toString())
            seatRef.update(
                mapOf(
                    "muted" to muted,
                    "speaking" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (byStaff) {
                logModerationAction(
                    roomId = roomId,
                    actorName = actorName,
                    targetUserId = targetUserId,
                    targetUserName = targetUserName,
                    actionType = if (muted) "MUTE" else "UNMUTE",
                    reason = "Seat #${seatIndex + 1}"
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "liveRooms/$roomId/seats/$seatIndex")
            Result.failure(e)
        }

    suspend fun requestMicSeat(
        roomId: String,
        roomHostId: String,
        seatIndex: Int,
        requesterName: String,
        requesterAvatarUrl: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val reqRef = db.collection("liveRooms").document(roomId)
                .collection("seatRequests").document("${uid}_$seatIndex")
            val payload = buildMap<String, Any> {
                put("roomId", roomId)
                put("roomHostId", roomHostId)
                put("requesterId", uid)
                put("requesterName", requesterName.ifBlank { "Listener" }.take(60))
                if (requesterAvatarUrl.isNotBlank()) put("requesterAvatarUrl", requesterAvatarUrl.take(500))
                put("seatIndex", seatIndex.toLong())
                put("status", "PENDING")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            reqRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "liveRooms/$roomId/seatRequests")
            Result.failure(e)
        }
    }

    suspend fun cancelSeatRequest(roomId: String, requestId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("liveRooms").document(roomId)
                .collection("seatRequests").document(requestId)
                .update(
                    mapOf(
                        "status" to "CANCELLED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun resolveSeatRequest(
        roomId: String,
        request: RoomSeatRequest,
        approve: Boolean
    ): Result<Unit> =
        try {
            requireUserId()
            val roomRef = db.collection("liveRooms").document(roomId)
            val reqRef = roomRef.collection("seatRequests").document(request.id)
            val seatRef = roomRef.collection("seats").document(request.seatIndex.toString())
            db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                if (!reqSnap.exists() || reqSnap.getString("status") != "PENDING") {
                    throw IllegalStateException("Request is no longer pending.")
                }
                if (approve) {
                    val seatSnap = tx.get(seatRef)
                    if (!seatSnap.exists()) throw IllegalStateException("Seat not found.")
                    if (seatSnap.getBoolean("occupied") == true) {
                        throw IllegalStateException("Seat #${request.seatIndex + 1} is already occupied.")
                    }
                    tx.update(
                        seatRef,
                        buildMap<String, Any> {
                            put("occupied", true)
                            put("locked", false)
                            put("userId", request.requesterId)
                            put("username", request.requesterName.take(60))
                            put("avatarUrl", request.requesterAvatarUrl.take(500))
                            put("muted", false)
                            put("speaking", false)
                            put("seatRole", "SPEAKER")
                            put("updatedAt", FieldValue.serverTimestamp())
                        }
                    )
                }
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to if (approve) "APPROVED" else "REJECTED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "liveRooms/$roomId/seatRequests/${request.id}")
            Result.failure(e)
        }

    suspend fun assignModerator(
        roomId: String,
        targetUserId: String,
        targetUserName: String,
        assign: Boolean,
        actorName: String,
        currentSeatIndex: Int?
    ): Result<Unit> =
        try {
            requireUserId()
            val roomRef = db.collection("liveRooms").document(roomId)
            val updateVal = if (assign) FieldValue.arrayUnion(targetUserId) else FieldValue.arrayRemove(targetUserId)
            roomRef.update(
                mapOf(
                    "moderatorIds" to updateVal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (currentSeatIndex != null && currentSeatIndex >= 0) {
                roomRef.collection("seats").document(currentSeatIndex.toString()).update(
                    mapOf(
                        "seatRole" to if (assign) "MOD" else "SPEAKER",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logModerationAction(
                roomId = roomId,
                actorName = actorName,
                targetUserId = targetUserId,
                targetUserName = targetUserName,
                actionType = if (assign) "ASSIGN_MOD" else "REMOVE_MOD",
                reason = if (assign) "Promoted to room moderator" else "Removed moderator role"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun banUserFromRoom(
        roomId: String,
        roomHostId: String,
        targetUserId: String,
        targetUserName: String,
        reason: String,
        actorName: String,
        occupiedSeatIndex: Int?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val roomRef = db.collection("liveRooms").document(roomId)
            val batch = db.batch()
            batch.set(
                roomRef.collection("bans").document(targetUserId),
                mapOf(
                    "roomId" to roomId,
                    "roomHostId" to roomHostId,
                    "bannedUserId" to targetUserId,
                    "bannedUserName" to targetUserName.take(60),
                    "bannedById" to uid,
                    "reason" to reason.trim().take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(roomRef.collection("participants").document(targetUserId))
            if (occupiedSeatIndex != null && occupiedSeatIndex >= 0) {
                batch.update(
                    roomRef.collection("seats").document(occupiedSeatIndex.toString()),
                    mapOf(
                        "occupied" to false,
                        "userId" to "",
                        "username" to "",
                        "avatarUrl" to "",
                        "muted" to true,
                        "speaking" to false,
                        "seatRole" to "EMPTY",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            logModerationAction(roomId, actorName, targetUserId, targetUserName, "BAN", reason)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unbanUserFromRoom(
        roomId: String,
        targetUserId: String,
        targetUserName: String,
        actorName: String
    ): Result<Unit> =
        try {
            requireUserId()
            db.collection("liveRooms").document(roomId)
                .collection("bans").document(targetUserId)
                .delete()
                .await()
            logModerationAction(roomId, actorName, targetUserId, targetUserName, "UNBAN", "Ban lifted")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun sendRoomMessage(
        roomId: String,
        senderName: String,
        senderAvatarUrl: String,
        text: String,
        isSystem: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 300) { "Message must be 1–300 characters." }
            if (!isSystem) {
                val now = System.currentTimeMillis()
                if (now - lastMessageSentAtMs < 1200L) {
                    return Result.failure(IllegalStateException("Please wait a moment before sending another message."))
                }
                lastMessageSentAtMs = now
            }
            val payload = buildMap<String, Any> {
                put("roomId", roomId)
                put("senderId", uid)
                put("senderName", senderName.ifBlank { "Member" }.take(60))
                if (senderAvatarUrl.isNotBlank()) put("senderAvatarUrl", senderAvatarUrl.take(500))
                put("text", cleanText)
                put("messageType", if (isSystem) "SYSTEM" else "CHAT")
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("liveRooms").document(roomId).collection("messages").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "liveRooms/$roomId/messages")
            Result.failure(e)
        }
    }

    suspend fun updateAnnouncement(roomId: String, announcement: String, actorName: String = ""): Result<Unit> =
        try {
            requireUserId()
            val clean = announcement.trim().take(240)
            db.collection("liveRooms").document(roomId).update(
                mapOf(
                    "announcement" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (clean.isNotEmpty()) {
                sendRoomMessage(roomId, actorName.ifBlank { "Host" }, "", "📢 $clean", isSystem = true)
                logModerationAction(roomId, actorName, "", "", "ANNOUNCEMENT", clean)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "liveRooms/$roomId")
            Result.failure(e)
        }

    suspend fun closeRoom(roomId: String, actorName: String = ""): Result<Unit> =
        try {
            requireUserId()
            db.collection("liveRooms").document(roomId).update(
                mapOf(
                    "status" to "CLOSED",
                    "participantCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logModerationAction(roomId, actorName, "", "", "CLOSE_ROOM", "Host closed live room")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "liveRooms/$roomId")
            Result.failure(e)
        }

    private suspend fun logModerationAction(
        roomId: String,
        actorName: String,
        targetUserId: String,
        targetUserName: String,
        actionType: String,
        reason: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val payload = buildMap<String, Any> {
                put("roomId", roomId)
                put("actorId", uid)
                put("actorName", actorName.ifBlank { "Host" }.take(60))
                if (targetUserId.isNotBlank()) put("targetUserId", targetUserId.take(128))
                if (targetUserName.isNotBlank()) put("targetUserName", targetUserName.take(60))
                put("actionType", actionType)
                if (reason.isNotBlank()) put("reason", reason.take(240))
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("liveRooms").document(roomId)
                .collection("moderationActions").document().set(payload).await()
        } catch (_: Exception) {
        }
    }
}
