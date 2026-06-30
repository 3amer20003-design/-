package com.example.chat

import com.example.auth.FirebaseManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val receiverId: String = "",
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class UserProfile(
    val id: String = "",
    val phoneNumber: String = "",
    val name: String = "",
    val lastSeen: Long = System.currentTimeMillis()
)

class ChatRepository {
    private val firestore: FirebaseFirestore?
        get() = if (FirebaseManager.isAvailable()) FirebaseFirestore.getInstance() else null

    private val localUsers = mutableListOf<UserProfile>()
    private val localMessages = mutableListOf<ChatMessage>()

    suspend fun saveUser(userId: String, phoneNumber: String, name: String) {
        val userProfile = UserProfile(id = userId, phoneNumber = phoneNumber, name = name)
        firestore?.collection("users")?.document(userId)?.set(userProfile)?.await()
            ?: run { localUsers.add(userProfile) }
    }

    fun getAllUsers(currentUserId: String): Flow<List<UserProfile>> {
        val db = firestore
        if (db == null) {
            return flowOf(localUsers.filter { it.id != currentUserId })
        }

        return callbackFlow {
            val listener = db.collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val users = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(UserProfile::class.java)
                    }?.filter { it.id != currentUserId } ?: emptyList()
                    trySend(users)
                }
            awaitClose { listener.remove() }
        }
    }

    fun getMessages(currentUserId: String, otherUserId: String): Flow<List<ChatMessage>> {
        val db = firestore
        if (db == null) {
            return flowOf(
                localMessages.filter {
                    (it.senderId == currentUserId && it.receiverId == otherUserId) ||
                    (it.senderId == otherUserId && it.receiverId == currentUserId)
                }.sortedBy { it.timestamp }
            )
        }

        return callbackFlow {
            val listener = db.collection("messages")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val messages = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(ChatMessage::class.java)
                    }?.filter {
                        (it.senderId == currentUserId && it.receiverId == otherUserId) ||
                        (it.senderId == otherUserId && it.receiverId == currentUserId)
                    } ?: emptyList()
                    trySend(messages)
                }
            awaitClose { listener.remove() }
        }
    }

    suspend fun sendMessage(currentUserId: String, otherUserId: String, text: String) {
        val message = ChatMessage(
            id = UUID.randomUUID().toString(),
            senderId = currentUserId,
            receiverId = otherUserId,
            message = text,
            timestamp = System.currentTimeMillis()
        )
        firestore?.collection("messages")?.document(message.id)?.set(message)?.await()
            ?: run { localMessages.add(message) }
    }
}
