package com.afrina.aimuse.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_characters")
data class AICharacterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: String,
    val personality: String,
    val communicationStyle: String,
    val voiceConfig: String,
    val avatarType: String, // "Eastern" or "Western"
    val systemInstructions: String = "",
    val languages: String = "FA, EN, AR",
    val canSpawnSubAgents: Boolean = true
)

enum class MemoryTier {
    SHORT_TERM,   // Session buffer, active conversational scratchpad
    MEDIUM_TERM,  // Active sprint, current project context, interim drafts
    LONG_TERM     // Core identity, permanent user preferences, foundational knowledge
}

@Entity(tableName = "character_memories")
data class CharacterMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: String,
    val memoryKey: String,
    val memoryValue: String,
    val category: String, // "Fashion", "Code", "Preference", "Context", "Sprint"
    val memoryTier: String = MemoryTier.LONG_TERM.name, // "SHORT_TERM", "MEDIUM_TERM", "LONG_TERM"
    val importance: Int = 3, // 1 to 5
    val isUserApproved: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val sender: String, // "user" or "character"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "avatar_configs")
data class AvatarConfigEntity(
    @PrimaryKey val characterId: String,
    val outfitCategory: String,
    val outfitName: String,
    val outfitColor: String,
    val hairstyle: String,
    val hairColor: String,
    val makeupStyle: String,
    val accessories: String,
    val jewelry: String,
    val environment: String,
    val presetName: String = "Default"
)

@Entity(tableName = "task_records")
data class TaskRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val assignedCharacter: String, // "Eastern Muse", "Western Muse", or "Both"
    val status: String, // "Pending", "In Progress", "Awaiting Approval", "Completed"
    val summary: String,
    val creativeReport: String = "",
    val technicalReport: String = "",
    val finalCombinedReport: String = "",
    val requiresApproval: Boolean = false,
    val isApproved: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "content_projects")
data class ContentProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val contentType: String, // "Poster", "Ad", "Story", "Reel", "Script"
    val contentText: String,
    val imagePreset: String,
    val language: String = "FA", // "FA", "EN", "AR"
    val cinematicDirectorNotes: String = "",
    val cameraAngle: String = "Close-up cinematic",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "cinematic_scenarios")
data class CinematicScenarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val directorCharacter: String, // "Darya (دریا)" or "Sara (سارا)"
    val genre: String, // "Haute Couture Ad", "Brand Story", "Tech Vision"
    val storyScriptFA: String,
    val storyScriptEN: String,
    val storyScriptAR: String,
    val sceneDirections: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "bespoke_couture_drafts")
data class BespokeCoutureDraftEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val characterId: String,
    val title: String,
    val conceptPrompt: String,
    val fabricType: String,
    val silhouette: String,
    val colorPalette: String,
    val embroideryDetail: String,
    val generatedDescription: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "marketplace_packages")
data class MarketplacePackageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val authorCharacter: String,
    val packageType: String, // "STYLE_PRESET" or "CODE_RECIPE"
    val jsonPayload: String,
    val tags: String,
    val downloadsCount: Int = 1,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "Makeup", "Hairdressing", "Styling", "Modeling"
    val title: String,
    val description: String,
    val content: String,
    val language: String = "FA", // "FA", "EN", "AR"
    val isCompleted: Boolean = false
)
