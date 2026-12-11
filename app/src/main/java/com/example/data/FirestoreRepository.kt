package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed; refusing cross-user write." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "مستخدم RAC AI")
                .take(80)
            val safeEmail = user.email?.takeIf { it.isNotBlank() }?.take(120)
            val safePhoto = user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(500)

            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "preferredTone" to "professional",
                    "preferredModel" to "gemini-4-hydrogen",
                    "totalMessages" to 0L,
                    "totalGenerations" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail != null) updatePayload["email"] = safeEmail
                if (safePhoto != null) updatePayload["photoUrl"] = safePhoto
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPreferences(
        userId: String,
        preferredTone: String,
        preferredModel: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(preferredTone in setOf("professional", "creative", "concise", "academic"))
            require(preferredModel in setOf("gemini-4-hydrogen", "gemini-3.5-flash-lite"))
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "preferredTone" to preferredTone,
                        "preferredModel" to preferredModel,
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

    suspend fun incrementUsageStats(
        userId: String,
        messagesDelta: Long = 0L,
        generationsDelta: Long = 0L
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (messagesDelta > 0L) {
                updates["totalMessages"] = FieldValue.increment(messagesDelta)
            }
            if (generationsDelta > 0L) {
                updates["totalGenerations"] = FieldValue.increment(generationsDelta)
            }
            if (updates.size > 1) {
                db.collection("users").document(uid).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSessions(userId: String): Flow<List<ChatSession>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId).collection("sessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createSession(
        userId: String,
        title: String,
        toolCategory: String = "chat",
        firstPreview: String = ""
    ): Result<String> {
        var path = "users/$userId/sessions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().ifEmpty { "محادثة جديدة" }.take(120)
            val safeCategory = if (toolCategory in setOf("chat", "writing", "coding", "translation", "pdf", "education", "media")) {
                toolCategory
            } else {
                "chat"
            }
            val safePreview = firstPreview.trim().take(250)
            val docRef = db.collection("users").document(uid).collection("sessions").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "toolCategory" to safeCategory,
                "lastMessagePreview" to safePreview,
                "messageCount" to 0L,
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinSession(userId: String, sessionId: String, pinned: Boolean): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(sessionId.isNotBlank())
            db.collection("users").document(uid).collection("sessions").document(sessionId)
                .update(
                    mapOf(
                        "pinned" to pinned,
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

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(sessionId.isNotBlank())
            val sessionRef = db.collection("users").document(uid).collection("sessions").document(sessionId)
            val msgs = sessionRef.collection("messages").get().await()
            for (msg in msgs.documents) {
                msg.reference.delete().await()
            }
            sessionRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessage>> = flow {
        require(userId.isNotBlank() && sessionId.isNotBlank()) { "userId and sessionId required" }
        val path = "users/$userId/sessions/$sessionId/messages"
        emitAll(
            db.collection("users").document(userId)
                .collection("sessions").document(sessionId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMessageAndUpdateSession(
        userId: String,
        sessionId: String,
        role: String,
        content: String,
        toolTag: String? = null,
        sessionTitleIfFirst: String? = null
    ): Result<Unit> {
        var path = "users/$userId/sessions/$sessionId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(sessionId.isNotBlank())
            val safeRole = if (role == "model") "model" else "user"
            val safeContent = content.trim().ifEmpty { "..." }.take(20000)
            val safeTag = toolTag?.trim()?.takeIf { it.isNotEmpty() }?.take(40)

            val sessionRef = db.collection("users").document(uid)
                .collection("sessions").document(sessionId)
            val msgRef = sessionRef.collection("messages").document()
            path = msgRef.path

            val msgPayload = mapOf(
                "userId" to uid,
                "sessionId" to sessionId,
                "role" to safeRole,
                "content" to safeContent,
                "toolTag" to safeTag,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            msgRef.set(msgPayload).await()

            val sessionUpdates = mutableMapOf<String, Any>(
                "lastMessagePreview" to safeContent.replace('\n', ' ').take(240),
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!sessionTitleIfFirst.isNullOrBlank()) {
                sessionUpdates["title"] = sessionTitleIfFirst.trim().take(120)
            }
            sessionRef.update(sessionUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCreations(userId: String): Flow<List<SavedCreation>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/creations"
        emitAll(
            db.collection("users").document(userId).collection("creations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedCreation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCreation(
        userId: String,
        creationType: String,
        title: String,
        prompt: String,
        resultSummary: String
    ): Result<String> {
        var path = "users/$userId/creations"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val allowedTypes = setOf("image", "video_storyboard", "quiz", "pdf_analysis", "translation", "writing", "code")
            val safeType = if (creationType in allowedTypes) creationType else "writing"
            val docRef = db.collection("users").document(uid).collection("creations").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "creationType" to safeType,
                "title" to title.trim().ifEmpty { "إبداع محفوظ" }.take(140),
                "prompt" to prompt.trim().ifEmpty { "طلب ذكاء اصطناعي" }.take(2000),
                "resultSummary" to resultSummary.trim().take(10000),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCreation(userId: String, creationId: String): Result<Unit> {
        val path = "users/$userId/creations/$creationId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(creationId.isNotBlank())
            db.collection("users").document(uid).collection("creations").document(creationId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
