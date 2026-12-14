package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class LocalConversationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val modelLabel: String,
    val mode: String,
    val lastPreview: String,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = LocalConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId")]
)
data class LocalChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val userId: String,
    val role: String,
    val content: String,
    val providerBadge: String,
    val offlineGenerated: Boolean,
    val citationsDelimited: String,
    val createdAtMillis: Long
)

@Entity(tableName = "generated_projects")
data class LocalProjectEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val targetType: String,
    val prompt: String,
    val summary: String,
    val offlineGenerated: Boolean,
    val createdAtMillis: Long
)

@Entity(
    tableName = "generated_project_files",
    foreignKeys = [
        ForeignKey(
            entity = LocalProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class LocalProjectFileEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val filePath: String,
    val language: String,
    val content: String
)

@Entity(tableName = "custom_providers")
data class LocalCustomProviderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val category: String,
    val baseUrl: String,
    val modelId: String,
    val protocol: String,
    val apiKeyLocalOnly: String,
    val enabled: Boolean,
    val updatedAtMillis: Long
)
