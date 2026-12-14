package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface OmniDao {
    @Query("SELECT * FROM conversations WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeConversations(userId: String): Flow<List<LocalConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: LocalConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :conversationId AND userId = :userId")
    suspend fun deleteConversation(conversationId: String, userId: String)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId AND userId = :userId ORDER BY createdAtMillis ASC")
    fun observeMessages(conversationId: String, userId: String): Flow<List<LocalChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE userId = :userId AND content LIKE '%' || :query || '%' ORDER BY createdAtMillis DESC LIMIT 10")
    suspend fun searchOfflineMessages(userId: String, query: String): List<LocalChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: LocalChatMessageEntity)

    @Query("SELECT * FROM generated_projects WHERE userId = :userId ORDER BY createdAtMillis DESC")
    fun observeProjects(userId: String): Flow<List<LocalProjectEntity>>

    @Query("SELECT * FROM generated_project_files WHERE projectId = :projectId ORDER BY filePath ASC")
    fun observeProjectFiles(projectId: String): Flow<List<LocalProjectFileEntity>>

    @Query("SELECT * FROM generated_project_files WHERE projectId = :projectId ORDER BY filePath ASC")
    suspend fun getProjectFilesOnce(projectId: String): List<LocalProjectFileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: LocalProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjectFiles(files: List<LocalProjectFileEntity>)

    @Transaction
    suspend fun saveProjectWithFiles(project: LocalProjectEntity, files: List<LocalProjectFileEntity>) {
        upsertProject(project)
        insertProjectFiles(files)
    }

    @Query("DELETE FROM generated_projects WHERE id = :projectId AND userId = :userId")
    suspend fun deleteProject(projectId: String, userId: String)

    @Query("SELECT * FROM custom_providers WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeCustomProviders(userId: String): Flow<List<LocalCustomProviderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomProvider(provider: LocalCustomProviderEntity)

    @Query("DELETE FROM custom_providers WHERE id = :providerId AND userId = :userId")
    suspend fun deleteCustomProvider(providerId: String, userId: String)
}
