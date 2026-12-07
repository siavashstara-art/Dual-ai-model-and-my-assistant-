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

    // Three-Tier Memory Queries
    @Query("SELECT * FROM character_memories WHERE characterId = :characterId ORDER BY timestamp DESC")
    fun getMemoriesForCharacter(characterId: String): Flow<List<CharacterMemoryEntity>>

    @Query("SELECT * FROM character_memories WHERE characterId = :characterId AND memoryTier = :tier ORDER BY timestamp DESC")
    fun getMemoriesByTier(characterId: String, tier: String): Flow<List<CharacterMemoryEntity>>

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

    // Bespoke Couture Drafts
    @Query("SELECT * FROM bespoke_couture_drafts ORDER BY timestamp DESC")
    fun getAllCoutureDrafts(): Flow<List<BespokeCoutureDraftEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCoutureDraft(draft: BespokeCoutureDraftEntity): Long

    // Cinematic Scenarios & Directing
    @Query("SELECT * FROM cinematic_scenarios ORDER BY timestamp DESC")
    fun getAllCinematicScenarios(): Flow<List<CinematicScenarioEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCinematicScenario(scenario: CinematicScenarioEntity): Long

    // Marketplace Packages
    @Query("SELECT * FROM marketplace_packages ORDER BY timestamp DESC")
    fun getAllMarketplacePackages(): Flow<List<MarketplacePackageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMarketplacePackage(pkg: MarketplacePackageEntity): Long

    // Educational Lessons (Trilingual FA / EN / AR)
    @Query("SELECT * FROM lessons")
    fun getAllLessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE language = :lang")
    fun getLessonsByLanguage(lang: String): Flow<List<LessonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: LessonEntity)

    @Query("UPDATE lessons SET isCompleted = :completed WHERE id = :id")
    suspend fun updateLessonStatus(id: Long, completed: Boolean)

    // Tehran Salons Directory (Hidden Visitor Menu)
    @Query("SELECT * FROM tehran_salons ORDER BY isCustomAdded DESC, id ASC")
    fun getAllSalons(): Flow<List<SalonDirectoryEntity>>

    @Query("SELECT * FROM tehran_salons WHERE id = :id")
    suspend fun getSalonById(id: Long): SalonDirectoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalon(salon: SalonDirectoryEntity): Long

    @Query("DELETE FROM tehran_salons WHERE id = :id")
    suspend fun deleteSalon(id: Long)

    // Salon Client Retention & Loyalty ("مشتری‌برگردان")
    @Query("SELECT * FROM salon_clients ORDER BY lastVisitMillis ASC")
    fun getAllSalonClients(): Flow<List<SalonClientEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalonClient(client: SalonClientEntity): Long

    @Query("DELETE FROM salon_clients WHERE id = :id")
    suspend fun deleteSalonClient(id: Long)

    // Bridal Virtual Try-On Gallery
    @Query("SELECT * FROM bridal_previews ORDER BY createdAt DESC")
    fun getAllBridalPreviews(): Flow<List<BridalPreviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBridalPreview(preview: BridalPreviewEntity): Long

    // Salon Financial Ledger (Commission, Material, Debtor/Creditor)
    @Query("SELECT * FROM salon_financial_ledger ORDER BY createdAt DESC")
    fun getAllFinancialLedgerEntries(): Flow<List<SalonFinancialLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFinancialLedgerEntry(entry: SalonFinancialLedgerEntity): Long

    @Query("DELETE FROM salon_financial_ledger WHERE id = :id")
    suspend fun deleteFinancialLedgerEntry(id: Long)
}
