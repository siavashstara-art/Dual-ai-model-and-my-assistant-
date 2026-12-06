package com.afrina.aimuse.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AfrinaDao {
    @Query("SELECT * FROM ai_characters")
    fun getAllCharacters(): Flow<List<AICharacterEntity>>

    @Query("SELECT * FROM ai_characters WHERE id = :id")
    suspend fun getCharacterById(id: String): AICharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: AICharacterEntity)

    @Query("SELECT * FROM character_memories WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getMemoriesForCharacter(characterId: String): Flow<List<CharacterMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: CharacterMemoryEntity)

    @Query("DELETE FROM character_memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("SELECT * FROM conversations WHERE characterId = :characterId ORDER BY createdAt DESC")
    fun getConversationsForCharacter(characterId: String): Flow<List<ConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("SELECT * FROM avatar_configs WHERE characterId = :characterId")
    suspend fun getAvatarConfig(characterId: String): AvatarConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAvatarConfig(config: AvatarConfigEntity)

    @Query("SELECT * FROM task_records ORDER BY timestamp DESC")
    fun getAllTasks(): Flow<List<TaskRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskRecordEntity): Long

    @Query("UPDATE task_records SET status = :status, isApproved = :approved WHERE id = :id")
    suspend fun updateTaskApproval(id: Long, status: String, approved: Boolean)

    @Query("SELECT * FROM content_projects ORDER BY timestamp DESC")
    fun getAllContentProjects(): Flow<List<ContentProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContentProject(project: ContentProjectEntity)

    @Query("SELECT * FROM lessons")
    fun getAllLessons(): Flow<List<LessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: LessonEntity)

    @Query("UPDATE lessons SET isCompleted = :completed WHERE id = :id")
    suspend fun updateLessonStatus(id: Long, completed: Boolean)
}
