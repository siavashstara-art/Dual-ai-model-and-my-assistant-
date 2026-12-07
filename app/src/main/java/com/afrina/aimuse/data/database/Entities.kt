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
    val canSpawnSubAgents: Boolean = true,
    val customAvatarPhotoUri: String = ""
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

@Entity(tableName = "tehran_salons")
data class SalonDirectoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val genderCategory: String, // "Women" (زنانه), "Men" (مردانه), "VIP Bridal & Groom" (زنانه/مردانه VIP)
    val district: String, // الهیه، فرشته، زعفرانیه، سعادت‌آباد، جردن، شهرک غرب
    val address: String,
    val phone: String,
    val workingHours: String, // ایام و ساعات پذیرایی
    val emailOrWebsite: String,
    val instagramHandle: String,
    val telegramHandle: String = "",
    val exteriorPhotoUri: String = "",
    val interiorPhotoUri: String = "",
    val brandVibeSummary: String = "",
    val isCustomAdded: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "salon_clients")
data class SalonClientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phone: String,
    val gender: String, // "خانم" / "آقا"
    val preferredStylist: String,
    val lastService: String,
    val lastVisitMillis: Long,
    val returnCycleDays: Int = 30,
    val visitCount: Int = 1,
    val loyaltyPoints: Int = 100,
    val notes: String = "",
    val lastWinBackMessage: String = "",
    val referrerName: String = "", // نام معرف
    val satisfactionScore: Int = 5, // میزان رضایت مشتری (۱ تا ۵ ستاره)
    val customerFeedback: String = "", // پیشنهادات و انتقادات مشتری
    val returnProbabilityPercent: Int = 85 // درصد بازگشت مشتری پس از مراجعات بعدی
)

@Entity(tableName = "bridal_previews")
data class BridalPreviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val brideGownStyle: String,
    val groomSuitStyle: String,
    val weddingSceneKey: String,
    val weddingSceneLabel: String,
    val savedImagePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "salon_financial_ledger")
data class SalonFinancialLedgerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clientName: String,
    val serviceName: String,
    val stylistName: String,
    val clientSource: String, // "مشتری سالن" یا "مشتری شخصی آرایشگر"
    val totalRevenueToman: Long,
    val materialCostToman: Long,
    val stylistCommissionPercent: Int, // e.g. 50%
    val discountToman: Long = 0L,
    val bonusToman: Long = 0L,
    val paidToStylistToman: Long = 0L,
    val isDebtor: Boolean = false, // بدهکار / طلبکار
    val debtCreditAmountToman: Long = 0L,
    val notes: String = "",
    val referrerName: String = "", // نام معرف مشتری
    val satisfactionScore: Int = 5, // میزان رضایت مشتری (۱ تا ۵)
    val customerFeedback: String = "", // پیشنهادات و انتقادات مشتری
    val createdAt: Long = System.currentTimeMillis()
)
