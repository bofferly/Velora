package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.network.OperationType
import com.example.core.network.handleFirestoreError
import com.example.data.models.BlockedUser
import com.example.data.models.FriendRequest
import com.example.data.models.ModerationReport
import com.example.data.models.NotificationItem
import com.example.data.models.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import kotlin.math.abs

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")

    private fun deriveNumericId(uid: String): String {
        val hash = abs(uid.hashCode()).toLong()
        return (10000000L + (hash % 89999999L)).toString()
    }

    suspend fun ensureAccountInitialized(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        return try {
            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val privateMap = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: "").take(160),
                    "termsAccepted" to true,
                    "privacyAccepted" to true,
                    "ageVerified" to true,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                privateRef.set(privateMap).await()
            }

            val profileRef = db.collection("userProfiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val rawName = user.displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "Velora Guest"
                val safeDisplay = rawName.take(60)
                val safeHandle = rawName.lowercase()
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .trim('_')
                    .ifBlank { "velora" }
                    .take(28) + "_" + uid.take(4).lowercase()
                val profileMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("numericId", deriveNumericId(uid))
                    put("username", safeHandle)
                    put("displayName", safeDisplay)
                    user.photoUrl?.toString()?.take(500)?.let { put("avatarUrl", it) }
                    put("bio", "Hello, I'm new on Velora.")
                    put("country", "Global")
                    put("language", "English")
                    put("role", "USER")
                    put("level", 1L)
                    put("xp", 0L)
                    put("vipTier", "NONE")
                    put("followersCount", 0L)
                    put("followingCount", 0L)
                    put("giftsReceivedCount", 0L)
                    put("onlineStatus", "online")
                    put("profileVisible", true)
                    put("hostApproved", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                profileRef.set(profileMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "userProfiles/$uid")
            Result.failure(e)
        }
    }

    suspend fun completeProfileSetup(
        user: FirebaseUser,
        displayName: String,
        username: String,
        bio: String,
        country: String,
        language: String,
        dateOfBirth: String,
        termsAccepted: Boolean,
        ageVerified: Boolean
    ): Result<Unit> {
        val uid = user.uid
        return try {
            val cleanDisplay = displayName.trim()
            val cleanUsername = username.trim().lowercase()
            val cleanBio = bio.trim()
            val cleanDob = dateOfBirth.trim()
            require(cleanDisplay.length in 1..60) { "Display name must be 1-60 characters." }
            require(cleanUsername.matches(Regex("^[a-z0-9_]{2,40}$"))) {
                "Username must be 2-40 chars using lowercase letters, numbers, or underscores."
            }
            require(cleanBio.length <= 240) { "Bio must be 240 characters or fewer." }
            require(termsAccepted && ageVerified) {
                "Please confirm you are 18+ and accept the Terms & Privacy Policy."
            }
            require(cleanDob.length <= 20) { "Date of birth is invalid." }

            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val privateMap = buildMap<String, Any> {
                    put("userId", uid)
                    user.email?.take(160)?.takeIf { it.isNotBlank() }?.let { put("email", it) }
                    if (cleanDob.isNotBlank()) put("dateOfBirth", cleanDob)
                    put("termsAccepted", true)
                    put("privacyAccepted", true)
                    put("ageVerified", true)
                    put("notificationsEnabled", true)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                privateRef.set(privateMap).await()
            } else {
                val privateUpdate = buildMap<String, Any> {
                    if (cleanDob.isNotBlank()) put("dateOfBirth", cleanDob)
                    put("termsAccepted", true)
                    put("privacyAccepted", true)
                    put("ageVerified", true)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                privateRef.update(privateUpdate).await()
            }

            val profileRef = db.collection("userProfiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val profileMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("numericId", deriveNumericId(uid))
                    put("username", cleanUsername)
                    put("displayName", cleanDisplay)
                    user.photoUrl?.toString()?.take(500)?.let { put("avatarUrl", it) }
                    if (cleanBio.isNotBlank()) put("bio", cleanBio)
                    put("country", country.trim().ifBlank { "Global" }.take(60))
                    put("language", language.trim().ifBlank { "English" }.take(40))
                    put("role", "USER")
                    put("level", 1L)
                    put("xp", 0L)
                    put("vipTier", "NONE")
                    put("followersCount", 0L)
                    put("followingCount", 0L)
                    put("giftsReceivedCount", 0L)
                    put("onlineStatus", "online")
                    put("profileVisible", true)
                    put("hostApproved", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                profileRef.set(profileMap).await()
            } else {
                profileRef.update(
                    mapOf(
                        "displayName" to cleanDisplay,
                        "username" to cleanUsername,
                        "bio" to cleanBio,
                        "country" to country.trim().ifBlank { "Global" }.take(60),
                        "language" to language.trim().ifBlank { "English" }.take(40),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "userProfiles/$uid")
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("userProfiles").document(userId)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fe ?: error, OperationType.GET, "userProfiles/$userId")
                }
                throw error
            }

    fun observeVisibleProfiles(currentUserId: String): Flow<List<UserProfile>> =
        db.collection("userProfiles")
            .whereEqualTo("profileVisible", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == currentUserId) {
                    handleFirestoreError(fe ?: error, OperationType.LIST, "userProfiles")
                }
                throw error
            }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        country: String,
        language: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(displayName.trim().length in 1..60) { "Display name must be 1-60 characters." }
            require(username.trim().length in 2..40) { "Username must be 2-40 characters." }
            require(bio.trim().length <= 240) { "Bio must be under 240 characters." }
            val payload = mapOf(
                "displayName" to displayName.trim(),
                "username" to username.trim(),
                "bio" to bio.trim(),
                "country" to country.trim().take(60),
                "language" to language.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("userProfiles").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "userProfiles/$uid")
            Result.failure(e)
        }
    }

    fun observeFriendRequests(userId: String): Flow<List<FriendRequest>> =
        db.collection("friendRequests")
            .whereArrayContains("participantIds", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(FriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun sendFriendRequest(
        receiverId: String,
        senderName: String,
        senderAvatarUrl: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(receiverId.isNotBlank() && receiverId != uid) { "Invalid recipient." }
            val docId = "${uid}_$receiverId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            val payload = buildMap<String, Any> {
                put("senderId", uid)
                put("receiverId", receiverId)
                put("senderName", senderName.ifBlank { "Velora User" }.take(60))
                if (senderAvatarUrl.isNotBlank()) put("senderAvatarUrl", senderAvatarUrl.take(500))
                put("participantIds", listOf(uid, receiverId))
                put("status", "PENDING")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("friendRequests").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendRequests")
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
        return try {
            requireUserId()
            val status = if (accept) "ACCEPTED" else "REJECTED"
            db.collection("friendRequests").document(requestId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friendRequests/$requestId")
            Result.failure(e)
        }
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("readFlag" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }

    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> =
        db.collection("blockedUsers")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun blockUser(blockedUserId: String, blockedUserName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(blockedUserId.isNotBlank() && blockedUserId != uid) { "Cannot block yourself." }
            val docId = "${uid}_$blockedUserId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            db.collection("blockedUsers").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "blockedUserId" to blockedUserId,
                    "blockedUserName" to blockedUserName.ifBlank { "User" }.take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "blockedUsers")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockDocId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("blockedUsers").document(blockDocId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "blockedUsers/$blockDocId")
            Result.failure(e)
        }

    suspend fun submitReport(
        targetId: String,
        targetType: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val payload = buildMap<String, Any> {
                put("reporterId", uid)
                put("targetId", targetId.take(128))
                put("targetType", if (targetType in listOf("USER", "ROOM", "MESSAGE")) targetType else "USER")
                put("reason", reason.trim().take(80))
                if (details.isNotBlank()) put("details", details.trim().take(400))
                put("status", "OPEN")
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("reports").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    fun observeMyReports(userId: String): Flow<List<ModerationReport>> =
        db.collection("reports")
            .whereEqualTo("reporterId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
}
