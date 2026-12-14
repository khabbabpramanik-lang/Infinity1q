package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val modelLabel: String = "",
    val lastPreview: String? = null,
    val mode: String = "ONLINE_GEMINI",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "USER",
    val content: String = "",
    val providerBadge: String = "",
    val offlineGenerated: Boolean = false,
    val citations: List<String>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val targetType: String = "ANDROID_COMPOSE",
    val prompt: String = "",
    val summary: String = "",
    val fileCount: Long = 0L,
    val offlineGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudCustomProvider(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "LLM",
    val baseUrl: String = "",
    val modelId: String = "",
    val protocol: String = "OPENAI_COMPATIBLE",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
