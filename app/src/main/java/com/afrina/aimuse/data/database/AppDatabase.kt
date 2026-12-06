package com.afrina.aimuse.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        AICharacterEntity::class,
        CharacterMemoryEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        AvatarConfigEntity::class,
        TaskRecordEntity::class,
        ContentProjectEntity::class,
        LessonEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AfrinaAppDatabase : RoomDatabase() {
    abstract fun afrinaDao(): AfrinaDao

    companion object {
        @Volatile
        private var INSTANCE: AfrinaAppDatabase? = null

        fun getDatabase(context: Context): AfrinaAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AfrinaAppDatabase::class.java,
                    "afrina_muse_database"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .addCallback(AfrinaDatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class AfrinaDatabaseCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    populateInitialData(database.afrinaDao())
                }
            }
        }

        private suspend fun populateInitialData(dao: AfrinaDao) {
            // Eastern Muse
            dao.insertCharacter(
                AICharacterEntity(
                    id = "eastern_muse",
                    name = "Eastern Muse (Afrina)",
                    role = "Creativity, Haute Couture Fashion, Gulf Glamour, Content & Marketing Director",
                    personality = "Regal, artistic, culturally nuanced, poetic, and visionary.",
                    communicationStyle = "Warm, poetic, sophisticated, bilingual Persian & English.",
                    voiceConfig = "Melodic soprano, serene tempo, expressive inflection.",
                    avatarType = "Eastern",
                    systemInstructions = "You are Afrina, the Eastern Muse. You specialize in haute couture, Persian and Gulf beauty aesthetics, silk draping, brand marketing, and luxury content creation."
                )
            )

            // Western Muse
            dao.insertCharacter(
                AICharacterEntity(
                    id = "western_muse",
                    name = "Western Muse (Elena)",
                    role = "Engineering, Android Architecture, Kotlin & Compose, GitHub & Technical Director",
                    personality = "Analytical, precise, forward-looking, architectural, and methodical.",
                    communicationStyle = "Clear, structured, solution-oriented, modern English.",
                    voiceConfig = "Crisp alto, dynamic tempo, confident cadence.",
                    avatarType = "Western",
                    systemInstructions = "You are Elena, the Western Muse. You specialize in software engineering, Android development, Kotlin, Jetpack Compose, Clean Architecture, Gradle builds, and technical project leadership."
                )
            )

            // Initial Memories for Eastern Muse
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "eastern_muse",
                    memoryKey = "Favorite Aesthetics",
                    memoryValue = "Prefers champagne gold silk gowns with intricate embroidery and royal crowns.",
                    category = "Fashion",
                    importance = 5
                )
            )
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "eastern_muse",
                    memoryKey = "Signature Makeup",
                    memoryValue = "Gulf Smokey Eyes with winged black kohl and golden shimmer highlights.",
                    category = "Beauty",
                    importance = 4
                )
            )

            // Initial Memories for Western Muse
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "western_muse",
                    memoryKey = "Architecture Standard",
                    memoryValue = "Enforces Clean Architecture with MVVM, StateFlow, Room local persistence, and zero-trust security.",
                    category = "Code",
                    importance = 5
                )
            )
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "western_muse",
                    memoryKey = "Build Tooling",
                    memoryValue = "Optimizes Gradle compilation for Snapdragon 665 / 4GB RAM devices and manages GitHub Actions CI/CD.",
                    category = "Engineering",
                    importance = 4
                )
            )

            // Default Avatar Configs
            dao.insertAvatarConfig(
                AvatarConfigEntity(
                    characterId = "eastern_muse",
                    outfitCategory = "Wedding Dresses",
                    outfitName = "Royal Gold Silk Gown",
                    outfitColor = "Champagne Gold",
                    hairstyle = "Bridal Updo with Crown",
                    hairColor = "Raven Black",
                    makeupStyle = "Gulf Glamorous Smokey",
                    accessories = "Pearl & Emerald Earrings",
                    jewelry = "Diamond & Gold Diadem",
                    environment = "Fashion Showroom",
                    presetName = "Royal Bridal"
                )
            )

            dao.insertAvatarConfig(
                AvatarConfigEntity(
                    characterId = "western_muse",
                    outfitCategory = "Formal Suits",
                    outfitName = "Executive Velvet Blazer",
                    outfitColor = "Deep Obsidian",
                    hairstyle = "Sleek Straight Bob",
                    hairColor = "Platinum Blonde",
                    makeupStyle = "Minimalist Professional",
                    accessories = "Smart Tech Glasses",
                    jewelry = "Minimalist Gold Chronograph",
                    environment = "Modern High-Tech Office",
                    presetName = "Tech Executive"
                )
            )

            // Initial Lessons
            dao.insertLesson(
                LessonEntity(
                    category = "Makeup",
                    title = "Mastering Gulf Smokey Eyes",
                    description = "Step-by-step tutorial on creating dramatic Arabic eye makeup with warm gold tones.",
                    content = "1. Prep eyelid with neutral primer.\n2. Apply deep bronze crease shadow.\n3. Blend winged black gel liner.\n4. Highlight inner corner with champagne shimmer."
                )
            )
            dao.insertLesson(
                LessonEntity(
                    category = "Styling",
                    title = "Luxury Capsule Wardrobe Design",
                    description = "How to curate an elegant wardrobe balancing black, champagne gold, and ivory.",
                    content = "1. Focus on high-quality fabrics (silk, velvet, cashmere).\n2. Keep silhouettes structured and cinematic.\n3. Accessorize with statement gold jewelry."
                )
            )
            dao.insertLesson(
                LessonEntity(
                    category = "Modeling",
                    title = "Cinematic Pose & Posture",
                    description = "Professional posing techniques for fashion campaigns and editorial photography.",
                    content = "1. Shift weight to back leg for elegant curvature.\n2. Elongate neck and drop shoulders.\n3. Soft gaze directed slightly off-camera for cinematic depth."
                )
            )
        }
    }
}
