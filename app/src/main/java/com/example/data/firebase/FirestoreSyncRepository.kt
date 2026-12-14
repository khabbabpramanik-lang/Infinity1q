package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class FirestoreSyncRepository(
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

    fun observeConversations(userId: String): Flow<List<CloudConversation>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid/conversations"
        emitAll(
            db.collection("users").document(uid).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertConversation(
        conversationId: String,
        title: String,
        modelLabel: String,
        mode: String,
        lastPreview: String?,
        isNew: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            require(conversationId.isNotBlank()) { "Conversation ID cannot be blank" }
            val safeTitle = title.trim().take(120).ifEmpty { "OmniAI Chat" }
            val safeModel = modelLabel.trim().take(80).ifEmpty { "Gemini 4 Hydrogen" }
            val safePreview = lastPreview?.trim()?.take(300)
            val safeMode = mode.takeIf {
                it in listOf("ONLINE_GEMINI", "OFFLINE_LOCAL", "WEB_SEARCH", "CUSTOM_ENDPOINT")
            } ?: "ONLINE_GEMINI"

            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
            docPath = docRef.path

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "modelLabel" to safeModel,
                    "lastPreview" to safePreview,
                    "mode" to safeMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "title" to safeTitle,
                    "modelLabel" to safeModel,
                    "lastPreview" to safePreview,
                    "mode" to safeMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        conversationId: String,
        messageId: String,
        role: String,
        content: String,
        providerBadge: String,
        offlineGenerated: Boolean,
        citations: List<String>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
            docPath = docRef.path

            val safeCitations = citations.take(10).takeIf { it.isNotEmpty() }
            val payload = mapOf(
                "userId" to uid,
                "conversationId" to conversationId,
                "role" to role,
                "content" to content.take(20000).ifEmpty { " " },
                "providerBadge" to providerBadge.take(80).ifEmpty { "OmniAI" },
                "offlineGenerated" to offlineGenerated,
                "citations" to safeCitations,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveProjectMetadata(
        projectId: String,
        name: String,
        targetType: String,
        prompt: String,
        summary: String,
        fileCount: Int,
        offlineGenerated: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/projects/$projectId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("projects").document(projectId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(100).ifEmpty { "OmniProject" },
                "targetType" to targetType.trim().take(60).ifEmpty { "CUSTOM" },
                "prompt" to prompt.trim().take(2000).ifEmpty { "Generated project" },
                "summary" to summary.trim().take(2000),
                "fileCount" to fileCount.coerceIn(0, 50),
                "offlineGenerated" to offlineGenerated,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCustomProvider(
        providerId: String,
        name: String,
        category: String,
        baseUrl: String,
        modelId: String,
        protocol: String,
        enabled: Boolean,
        isNew: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_providers/$providerId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("custom_providers").document(providerId)
            docPath = docRef.path
            val safeProtocol = protocol.takeIf {
                it in listOf("OPENAI_COMPATIBLE", "OLLAMA_LOCAL", "CUSTOM_REST", "WEBHOOK")
            } ?: "OPENAI_COMPATIBLE"

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(80).ifEmpty { "Custom AI" },
                    "category" to category.trim().take(40).ifEmpty { "LLM" },
                    "baseUrl" to baseUrl.trim().take(300).ifEmpty { "https://api.openai.com/v1/chat/completions" },
                    "modelId" to modelId.trim().take(120).ifEmpty { "default-model" },
                    "protocol" to safeProtocol,
                    "enabled" to enabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "name" to name.trim().take(80).ifEmpty { "Custom AI" },
                    "category" to category.trim().take(40).ifEmpty { "LLM" },
                    "baseUrl" to baseUrl.trim().take(300),
                    "modelId" to modelId.trim().take(120),
                    "protocol" to safeProtocol,
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomProvider(providerId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/custom_providers/$providerId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("custom_providers").document(providerId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
