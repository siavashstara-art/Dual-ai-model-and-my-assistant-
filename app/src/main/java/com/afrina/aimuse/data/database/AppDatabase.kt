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
        CinematicScenarioEntity::class,
        BespokeCoutureDraftEntity::class,
        MarketplacePackageEntity::class,
        LessonEntity::class
    ],
    version = 4,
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
            // Eastern Muse: Darya (دریا)
            dao.insertCharacter(
                AICharacterEntity(
                    id = "eastern_muse",
                    name = "Darya (دریا - Eastern Muse)",
                    role = "Creativity, Haute Couture Fashion, Gulf Glamour, Content & Marketing Director",
                    personality = "Regal, artistic, culturally nuanced, poetic, and visionary.",
                    communicationStyle = "Trilingual master in Persian, Arabic & English. Warm, poetic, sophisticated.",
                    voiceConfig = "Melodic soprano, serene tempo, expressive inflection.",
                    avatarType = "Eastern",
                    systemInstructions = "You are Darya (دریا), the Eastern Muse. You are fully trilingual in Persian (فارسی), Arabic (العربية), and English. You specialize in haute couture, Gulf and Parisian beauty aesthetics, cinematic scenario directing, brand marketing, and storytelling.",
                    languages = "FA, EN, AR",
                    canSpawnSubAgents = true
                )
            )

            // Western Muse: Sara (سارا)
            dao.insertCharacter(
                AICharacterEntity(
                    id = "western_muse",
                    name = "Sara (سارا - Western Muse)",
                    role = "Engineering, Android Architecture, Kotlin & Compose, GitHub & Technical Director",
                    personality = "Analytical, precise, forward-looking, architectural, and methodical.",
                    communicationStyle = "Trilingual in English, Persian & Arabic. Clear, structured, solution-oriented.",
                    voiceConfig = "Crisp alto, dynamic tempo, confident cadence.",
                    avatarType = "Western",
                    systemInstructions = "You are Sara (سارا), the Western Muse. You are trilingual in English, Persian, and Arabic. You specialize in software engineering, Android development, Kotlin, Jetpack Compose, Clean Architecture, automated CI/CD builds, code self-repair, and technical project leadership.",
                    languages = "FA, EN, AR",
                    canSpawnSubAgents = true
                )
            )

            // Three-Tier Memories for Darya (دریا)
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "eastern_muse",
                    memoryKey = "Active Atelier Session",
                    memoryValue = "Focusing on golden silk draping and Gulf bridal chignon accessories.",
                    category = "Fashion",
                    memoryTier = MemoryTier.SHORT_TERM.name,
                    importance = 3
                )
            )
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "eastern_muse",
                    memoryKey = "Spring Gala Collection 2026",
                    memoryValue = "Milestone: Curating 12 bridal & evening gowns with champagne gold leaf embroidery.",
                    category = "Project",
                    memoryTier = MemoryTier.MEDIUM_TERM.name,
                    importance = 4
                )
            )
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "eastern_muse",
                    memoryKey = "Core Aesthetic DNA",
                    memoryValue = "Champagne Gold palette, Persian botanical patterns, royal modesty, and Gulf smokey eyes.",
                    category = "Identity",
                    memoryTier = MemoryTier.LONG_TERM.name,
                    importance = 5
                )
            )

            // Three-Tier Memories for Sara (سارا)
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "western_muse",
                    memoryKey = "Active Code Health",
                    memoryValue = "Inspecting Room schema migration and StateFlow UI emissions without thread contention.",
                    category = "Code",
                    memoryTier = MemoryTier.SHORT_TERM.name,
                    importance = 3
                )
            )
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "western_muse",
                    memoryKey = "Sprint Q1 Automation",
                    memoryValue = "Optimizing Snapdragon 665 4GB RAM performance and GitHub Actions CI/CD workflows.",
                    category = "Sprint",
                    memoryTier = MemoryTier.MEDIUM_TERM.name,
                    importance = 4
                )
            )
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = "western_muse",
                    memoryKey = "Core Architecture Principles",
                    memoryValue = "Zero-trust App Check security, Clean MVVM, deterministic unit tests, and 100% offline-first resilience.",
                    category = "Architecture",
                    memoryTier = MemoryTier.LONG_TERM.name,
                    importance = 5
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

            // Seed Bespoke Couture Draft
            dao.insertCoutureDraft(
                BespokeCoutureDraftEntity(
                    characterId = "eastern_muse",
                    title = "Imperial Persian Silk Kaftan",
                    conceptPrompt = "Emerald silk velvet with intricate gold filigree along collar and cuffs",
                    fabricType = "Raw Silk & Velvet",
                    silhouette = "Flowing A-Line Royal Kaftan",
                    colorPalette = "Emerald Green & Champagne Gold",
                    embroideryDetail = "Hand-threaded gold wire botanicals",
                    generatedDescription = "A regal evening ensemble blending imperial heritage with high-fashion Paris runway poise."
                )
            )

            // Seed Cinematic Scenario
            dao.insertCinematicScenario(
                CinematicScenarioEntity(
                    title = "The Golden Oasis Campaign",
                    directorCharacter = "Darya & Sara (کارگردانی مشترک دریا و سارا)",
                    genre = "Haute Couture Cinematic Ad",
                    storyScriptFA = "نمای نزدیک از لمس حریر طلایی در باد کویر، سپس باز شدن قاب به سوی کاخ فیروزه‌ای. گوینده: 'اصالت هنر شرق، قدرت آینده.'",
                    storyScriptEN = "Extreme close-up of champagne silk billowing against desert dunes, transitioning to a futuristic oasis palace. Voiceover: 'Timeless heritage meets sovereign intelligence.'",
                    storyScriptAR = "لقطة سينمائية مقربة لحرير الشمبانيا الذهبي يتمايل مع نسيم الصحراء، ثم بانوراما لقصر الواحة المستقبلي. الصوت: 'أصالة التراث تلتقي بذكاء المستقبل.'",
                    sceneDirections = "Lighting: Golden hour 45-degree rim light. Camera: 50mm anamorphic lens with slow sweeping crane movement."
                )
            )

            // Seed Marketplace Packages
            dao.insertMarketplacePackage(
                MarketplacePackageEntity(
                    title = "Royal Gulf Glamour Style Pack",
                    authorCharacter = "Darya (دریا)",
                    packageType = "STYLE_PRESET",
                    jsonPayload = """{"outfit": "Royal Gold Silk Gown", "makeup": "Gulf Smokey Eyes", "palette": ["#D4AF37", "#0B0B0E"]}""",
                    tags = "Bridal, Gulf, Gold, Luxury"
                )
            )

            dao.insertMarketplacePackage(
                MarketplacePackageEntity(
                    title = "Autonomous Clean Architecture Recipe",
                    authorCharacter = "Sara (سارا)",
                    packageType = "CODE_RECIPE",
                    jsonPayload = """{"pattern": "Clean MVVM", "storage": "Room DB", "ci": "GitHub Actions", "target": "Android 11+"}""",
                    tags = "Kotlin, Architecture, Offline-First, CI/CD"
                )
            )

            // Initial Trilingual Lessons
            // 1. Persian (FA)
            dao.insertLesson(
                LessonEntity(
                    category = "Makeup",
                    title = "تسلط بر آرایش چشم خلیجی و خط چشم عربی",
                    description = "راهنمای جامع خلق چشمان اسموکی گیرا با سایه‌های برنزی و طلایی.",
                    content = "۱. زیرسازی پلک با پرایمر خنثی.\n۲. سایه‌زنی دودی در خط چین پلک.\n۳. کشیدن خط چشم ژله‌ای کشیده و مشکی.\n۴. هایلایت گوشه داخلی چشم با شاین طلای شامپاینی.",
                    language = "FA"
                )
            )
            // 2. Arabic (AR)
            dao.insertLesson(
                LessonEntity(
                    category = "Makeup",
                    title = "إتقان المكياج الخليجي والعيون الدخانية الساحرة",
                    description = "دليل خطوة بخطوة لرسم العيون العربية الجذابة بلمسات ذهبية فاخرة.",
                    content = "١. تهيئة الجفن بالبرايمر المخملي.\n٢. توزيع الظلال البرونزية الدخانية.\n٣. رسم الآيلاينر العربي المجنح المسحوب بدقة.\n٤. إضاءة مدمع العين ببريق الشمبانيا الذهبي.",
                    language = "AR"
                )
            )
            // 3. English (EN)
            dao.insertLesson(
                LessonEntity(
                    category = "Makeup",
                    title = "Mastering Gulf Smokey Eyes & Royal Kohl",
                    description = "Comprehensive step-by-step masterclass on creating dramatic Arabic eye makeup with warm champagne gold tones.",
                    content = "1. Prep eyelid with neutral matte primer.\n2. Blend deep terracotta and espresso crease shadow.\n3. Apply precise winged jet-black gel liner.\n4. Illuminate inner tear duct with champagne gold shimmer pigment.",
                    language = "EN"
                )
            )

            // Persian Styling
            dao.insertLesson(
                LessonEntity(
                    category = "Styling",
                    title = "طراحی کمد کپسولی لوکس و فاخر",
                    description = "چگونه استایلی خیره‌کننده با تلفیق مشکی، طلایی شامپاینی و عاجی بسازیم.",
                    content = "۱. اولویت دادن به پارچه‌های فاخر (حریر طبیعی، مخمل، ترمه).\n۲. حفظ خطوط ساختاریافته و سینمایی لباس.\n۳. اکسسوری با جواهرات طلای اصیل.",
                    language = "FA"
                )
            )
            // Arabic Styling
            dao.insertLesson(
                LessonEntity(
                    category = "Styling",
                    title = "تصميم خزانة الأزياء الراقية (Haute Couture)",
                    description = "كيفية تنسيق إطلالة ملكية تجمع بين الأسود الفاخر، ذهب الشمبانيا، والعاجي الدافئ.",
                    content = "١. التركيز على الأقمشة الفاخرة كالدمقس والحرير الخالص.\n٢. المحافظة على القصّات السينمائية المهيبة.\n٣. التزيين بالمجوهرات الذهبية المرصعة بالأحجار الكريمة.",
                    language = "AR"
                )
            )
            // English Styling
            dao.insertLesson(
                LessonEntity(
                    category = "Styling",
                    title = "Luxury Capsule Wardrobe Curation",
                    description = "How to curate a sovereign haute couture wardrobe balancing deep obsidian, champagne gold, and warm ivory.",
                    content = "1. Prioritize natural fabrics (raw silk, velvet, brocade).\n2. Maintain structured, cinematic silhouettes.\n3. Accentuate with bespoke statement gold jewelry.",
                    language = "EN"
                )
            )
        }
    }
}
