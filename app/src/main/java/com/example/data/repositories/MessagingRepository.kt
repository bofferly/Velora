package com.example.data.repositories

import android.content.Context
import com.example.R
import com.example.core.network.OperationType
import com.example.core.network.handleFirestoreError
import com.example.data.models.Conversation
import com.example.data.models.DirectMessage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MessagingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun conversationIdFor(uidA: String, uidB: String): String =
        listOf(uidA, uidB).sorted().joinToString("_").replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

    fun observeConversations(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("participantIds", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }

    fun observeMessages(conversationId: String, userId: String): Flow<List<DirectMessage>> =
        db.collection("conversations").document(conversationId)
            .collection("messages")
            .whereArrayContains("participantIds", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
            }

    suspend fun getOrCreateConversation(
        otherUserId: String,
        myName: String,
        otherName: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            require(otherUserId.isNotBlank() && otherUserId != uid) { "Select another member to message." }
            val convoId = conversationIdFor(uid, otherUserId)
            val convoRef = db.collection("conversations").document(convoId)
            val snap = convoRef.get().await()
            if (!snap.exists()) {
                convoRef.set(
                    mapOf(
                        "participantIds" to listOf(uid, otherUserId).sorted(),
                        "participantNames" to mapOf(
                            uid to myName.ifBlank { "Me" }.take(60),
                            otherUserId to otherName.ifBlank { "Member" }.take(60)
                        ),
                        "lastMessage" to "",
                        "lastSenderId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessage(
        conversationId: String,
        participantIds: List<String>,
        text: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val clean = text.trim()
            require(clean.isNotEmpty() && clean.length <= 1000) { "Message must be 1-1000 characters." }
            require(participantIds.size == 2 && uid in participantIds) { "Invalid conversation participants." }

            val convoRef = db.collection("conversations").document(conversationId)
            val msgRef = convoRef.collection("messages").document()
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "conversationId" to conversationId,
                    "senderId" to uid,
                    "participantIds" to participantIds,
                    "text" to clean,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                convoRef,
                mapOf(
                    "lastMessage" to clean.take(300),
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "conversations/$conversationId/messages")
            Result.failure(e)
        }
    }
}
