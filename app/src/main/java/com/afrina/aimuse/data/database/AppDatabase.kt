package com.afrina.aimuse.data.database

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

internal object CoreCharacterSeeds {
    fun easternMuse(): AICharacterEntity = AICharacterEntity(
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

    fun westernMuse(): AICharacterEntity = AICharacterEntity(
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
}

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
        LessonEntity::class,
        SalonDirectoryEntity::class,
        SalonClientEntity::class,
        BridalPreviewEntity::class,
        SalonFinancialLedgerEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class AfrinaAppDatabase : RoomDatabase() {
    abstract fun afrinaDao(): AfrinaDao

    companion object {
        private const val TAG = "AfrinaAppDatabase"

        @Volatile
        private var INSTANCE: AfrinaAppDatabase? = null

        fun getDatabase(context: Context): AfrinaAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AfrinaAppDatabase::class.java,
                    "afrina_muse_database"
                )
                    .addMigrations(*AfrinaDatabaseMigrations.ALL_MIGRATIONS)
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
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        populateInitialData(database.afrinaDao())
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to populate initial database seed", e)
                    }
                }
            }
        }

        private suspend fun populateInitialData(dao: AfrinaDao) {
            // Eastern Muse: Darya (دریا)
            if (dao.getCharacterById("eastern_muse") == null) {
                dao.insertCharacter(CoreCharacterSeeds.easternMuse())
            }

            // Western Muse: Sara (سارا)
            if (dao.getCharacterById("western_muse") == null) {
                dao.insertCharacter(CoreCharacterSeeds.westernMuse())
            }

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

            // Seed Prominent Tehran Women's & Men's Salons Directory (Hidden Visitor Menu)
            val tehranSalons = listOf(
                SalonDirectoryEntity(
                    name = "سالن زیبایی شبنم نظیف (ویس)",
                    genderCategory = "زنانه / عروس VIP",
                    district = "سعادت‌آباد",
                    address = "تهران، سعادت‌آباد، سرو شرقی، روبه‌روی بانک ایران‌زمین",
                    phone = "۰۲۱-۲۲۳۶۵۰۱۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا پنج‌شنبه ۱۰ تا ۱۹ (جمعه‌ها با هماهنگی عروس)",
                    emailOrWebsite = "info@shabnamnazif.example.ir",
                    instagramHandle = "@shabnamnazif",
                    telegramHandle = "@shabnamnazif_vip"
                ),
                SalonDirectoryEntity(
                    name = "سالن زیبایی شبنم حضرتی",
                    genderCategory = "زنانه",
                    district = "الهیه / فرشته",
                    address = "تهران، الهیه، خیابان فرشته، نبش فیاضی، ساختمان حجت، طبقه ۱، واحد ۱",
                    phone = "۰۲۱-۲۲۶۵۴۸۲۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا پنج‌شنبه ۹:۳۰ تا ۱۹:۰۰",
                    emailOrWebsite = "studio@shabnamhazratii.example.ir",
                    instagramHandle = "@shabnamhazratii"
                ),
                SalonDirectoryEntity(
                    name = "سالن زیبایی چیترا (Chitra)",
                    genderCategory = "زنانه / عروس VIP",
                    district = "الهیه",
                    address = "تهران، الهیه، خیابان مریم غربی، پلاک ۳۱",
                    phone = "۰۲۱-۲۲۰۴۷۱۱۰ (قابل ویرایش در بازدید)",
                    workingHours = "همه‌روزه ۱۰:۰۰ تا ۱۹:۳۰",
                    emailOrWebsite = "booking@chitra-beauty.example.ir",
                    instagramHandle = "@chitra.beauty.salon"
                ),
                SalonDirectoryEntity(
                    name = "سالن زیبایی مونا یزدانی",
                    genderCategory = "زنانه",
                    district = "سعادت‌آباد",
                    address = "تهران، سعادت‌آباد، ضلع جنوب غربی چهارراه سرو، ساختمان ۴۲، طبقه اول",
                    phone = "۰۲۱-۲۲۰۸۹۳۴۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا پنج‌شنبه ۱۰:۰۰ تا ۲۰:۰۰",
                    emailOrWebsite = "contact@monayazdani.example.ir",
                    instagramHandle = "@monayazdani_beautycenter"
                ),
                SalonDirectoryEntity(
                    name = "سالن زیبایی مریم رئوف",
                    genderCategory = "زنانه / عروس VIP",
                    district = "زعفرانیه",
                    address = "تهران، زعفرانیه، خیابان «ب»، کوچه هشتم، پلاک ۳",
                    phone = "۰۲۱-۲۲۴۱۸۷۵۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا پنج‌شنبه ۱۰:۰۰ تا ۱۹:۰۰",
                    emailOrWebsite = "vip@maryamraoof.example.ir",
                    instagramHandle = "@maryamraoof_salon"
                ),
                SalonDirectoryEntity(
                    name = "سالن زیبایی مینا کریمی",
                    genderCategory = "زنانه",
                    district = "سعادت‌آباد",
                    address = "تهران، سعادت‌آباد، بین میدان کتاب و چهارراه سرو، پلاک ۸۰، طبقه ۵",
                    phone = "۰۲۱-۲۲۱۱۶۲۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا پنج‌شنبه ۱۰:۰۰ تا ۱۹:۳۰",
                    emailOrWebsite = "info@minakarimi.example.ir",
                    instagramHandle = "@minakarimi_beauty"
                ),
                SalonDirectoryEntity(
                    name = "سالن زیبایی چم (Cham)",
                    genderCategory = "زنانه",
                    district = "سعادت‌آباد",
                    address = "تهران، سعادت‌آباد، میدان فرهنگ، بلوار ۲۴ متری، نبش کوچه چهارم شرقی",
                    phone = "۰۲۱-۲۲۳۵۹۸۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "همه‌روزه به‌جز ایام خاص ۱۰:۰۰ تا ۱۹:۰۰",
                    emailOrWebsite = "hello@chambeauty.example.ir",
                    instagramHandle = "@chambeautysalon"
                ),
                SalonDirectoryEntity(
                    name = "سالن زیبایی سی‌ده و دورا",
                    genderCategory = "زنانه / عروس VIP",
                    district = "فرشته",
                    address = "تهران، خیابان فرشته، ساختمان مدرن الهیه، طبقه ۳ اداری",
                    phone = "۰۲۱-۲۲۰۲۳۵۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا پنج‌شنبه ۱۰:۰۰ تا ۱۹:۰۰",
                    emailOrWebsite = "atelier@devora-cide.example.ir",
                    instagramHandle = "@cide_beauty_salon"
                ),
                SalonDirectoryEntity(
                    name = "پیرایش و گریم داماد حمید بخشی (زعفرانیه)",
                    genderCategory = "مردانه VIP",
                    district = "زعفرانیه",
                    address = "تهران، زعفرانیه، محدوده میدان الف، پلاک ویژه پیرایش VIP",
                    phone = "۰۲۱-۲۲۴۲۳۱۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا جمعه ۱۱:۰۰ تا ۲۱:۳۰",
                    emailOrWebsite = "vip@hamidbakhshi.example.ir",
                    instagramHandle = "@hamidbakhshi"
                ),
                SalonDirectoryEntity(
                    name = "پیرایش مردانه حمید بخشی (سعادت‌آباد)",
                    genderCategory = "مردانه VIP",
                    district = "سعادت‌آباد",
                    address = "تهران، سعادت‌آباد، بلوار دریا، مجموعه تخصصی هیرکات و داماد",
                    phone = "۰۲۱-۸۸۶۹۲۴۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "همه‌روزه ۱۰:۳۰ تا ۲۲:۰۰",
                    emailOrWebsite = "booking@hamidbakhshi.example.ir",
                    instagramHandle = "@hamidbakhshi_barber"
                ),
                SalonDirectoryEntity(
                    name = "آرایشگاه مردانه شاهکار سعادت‌آباد",
                    genderCategory = "مردانه",
                    district = "سعادت‌آباد",
                    address = "تهران، سعادت‌آباد، علامه جنوبی، نبش خیابان اصلی",
                    phone = "۰۲۱-۸۸۵۶۴۷۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا جمعه ۱۰:۰۰ تا ۲۱:۰۰",
                    emailOrWebsite = "desk@shahkarbarber.example.ir",
                    instagramHandle = "@shahkar_barber"
                ),
                SalonDirectoryEntity(
                    name = "سالن تخصصی آقایان داتیس",
                    genderCategory = "مردانه",
                    district = "شهرک غرب / سعادت‌آباد",
                    address = "تهران، سعادت‌آباد، بلوار سرو غربی، بخش VIP داماد",
                    phone = "۰۲۱-۲۲۱۲۴۵۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا پنج‌شنبه ۱۰:۰۰ تا ۲۱:۳۰ | جمعه ۱۱ تا ۱۸",
                    emailOrWebsite = "info@datis-men.example.ir",
                    instagramHandle = "@datis_barbershop"
                ),
                SalonDirectoryEntity(
                    name = "جردن وی‌آی‌پی باربر (Jordan VIP)",
                    genderCategory = "مردانه VIP",
                    district = "جردن (نلسون ماندلا)",
                    address = "تهران، بلوار نلسون ماندلا (جردن)، کوچه گلشهر، برج اداری تجاری",
                    phone = "۰۲۱-۲۲۰۵۸۹۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا جمعه ۱۰:۳۰ تا ۲۲:۰۰",
                    emailOrWebsite = "concierge@jordanvip.example.ir",
                    instagramHandle = "@jordan_vip_barber"
                ),
                SalonDirectoryEntity(
                    name = "فرشته رویال گرومینگ (Fereshteh Grooming)",
                    genderCategory = "مردانه VIP",
                    district = "فرشته",
                    address = "تهران، خیابان فرشته، روبه‌روی سام سنتر، طبقه ۲",
                    phone = "۰۲۱-۲۲۶۱۷۳۰۰ (قابل ویرایش در بازدید)",
                    workingHours = "شنبه تا جمعه ۱۱:۰۰ تا ۲۱:۰۰",
                    emailOrWebsite = "men@fereshtehgrooming.example.ir",
                    instagramHandle = "@fereshteh_grooming"
                )
            )
            tehranSalons.forEach { dao.insertSalon(it) }

            // Seed Salon Client Retention ("مشتری‌برگردان") sample entries
            val dayMs = 86_400_000L
            val now = System.currentTimeMillis()
            dao.insertSalonClient(
                SalonClientEntity(
                    fullName = "مهسا کریمی (عروس VIP)",
                    phone = "09120001122",
                    gender = "خانم",
                    preferredStylist = "دریا — میکاپ و بالیاژ",
                    lastService = "بالیاژ کارامل و ریشه‌گیری + پروتئین‌تراپی",
                    lastVisitMillis = now - 42L * dayMs,
                    returnCycleDays = 30,
                    visitCount = 4,
                    loyaltyPoints = 480,
                    notes = "علاقه‌مند به رنگ گرم شامپاینی و میکاپ خلیجی",
                    referrerName = "سالن شبنم نظیف (معرف VIP)",
                    satisfactionScore = 5,
                    customerFeedback = "دقت فوق‌العاده در براشینگ و ماندگاری رنگ مو، پیشنهاد: خدمات پذیرایی در سالن",
                    returnProbabilityPercent = 92
                )
            )
            dao.insertSalonClient(
                SalonClientEntity(
                    fullName = "امیرحسین رضایی (پکیج داماد)",
                    phone = "09120003344",
                    gender = "آقا",
                    preferredStylist = "سارا — استایلینگ آقایان",
                    lastService = "فید کلاسیک + طراحی ریش + فیشیال پوست",
                    lastVisitMillis = now - 25L * dayMs,
                    returnCycleDays = 20,
                    visitCount = 6,
                    loyaltyPoints = 650,
                    notes = "مشتری وفادار ماهیانه فید و پاکسازی پوست",
                    referrerName = "حمید بخشی (پیرایش زعفرانیه)",
                    satisfactionScore = 5,
                    customerFeedback = "بسیار حرفه‌ای و آنتایم؛ بدون معطلی کار انجام شد",
                    returnProbabilityPercent = 96
                )
            )
            dao.insertSalonClient(
                SalonClientEntity(
                    fullName = "نگار احمدی",
                    phone = "09120005566",
                    gender = "خانم",
                    preferredStylist = "دریا — شینیون و عروس",
                    lastService = "کاشت مژه ابریشمی و طراحی ناخن",
                    lastVisitMillis = now - 12L * dayMs,
                    returnCycleDays = 21,
                    visitCount = 2,
                    loyaltyPoints = 220,
                    notes = "زمان ترمیم بعدی هفته آینده است",
                    referrerName = "مونا یزدانی",
                    satisfactionScore = 4,
                    customerFeedback = "کاشت مژه خیلی ظریف بود، مژه‌ها سبک بودند",
                    returnProbabilityPercent = 88
                )
            )

            // Seed Initial Financial Ledger Entry
            dao.insertFinancialLedgerEntry(
                SalonFinancialLedgerEntity(
                    clientName = "مهسا کریمی",
                    serviceName = "میکاپ VIP و شینیون عروس",
                    stylistName = "دریا",
                    clientSource = "مشتری سالن",
                    totalRevenueToman = 8500000L,
                    materialCostToman = 1200000L,
                    stylistCommissionPercent = 45,
                    discountToman = 500000L,
                    bonusToman = 300000L,
                    paidToStylistToman = 3500000L,
                    isDebtor = false,
                    debtCreditAmountToman = 0L,
                    notes = "تسویه نقدی و رضایت کامل عروس",
                    referrerName = "خانم رحیمی (آتلیه فرشته)",
                    satisfactionScore = 5,
                    customerFeedback = "فوق‌العاده عالی و ماندگار در طول جشن"
                )
            )
        }
    }
}
