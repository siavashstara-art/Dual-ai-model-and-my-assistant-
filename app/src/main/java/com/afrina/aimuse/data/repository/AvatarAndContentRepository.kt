package com.afrina.aimuse.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.afrina.aimuse.R
import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.ai.BeautyAndBridalAiEngine
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.AfrinaDao
import com.afrina.aimuse.data.database.AvatarConfigEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.CinematicScenarioEntity
import com.afrina.aimuse.data.database.ContentProjectEntity
import com.afrina.aimuse.data.database.ConversationEntity
import com.afrina.aimuse.data.database.LessonEntity
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.network.ExternalAutomationService
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.viewmodel.AppLanguage
import com.afrina.aimuse.util.PhotoCaptureHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class AvatarAndContentRepository(
    private val context: Context,
    private val dao: AfrinaDao,
    private val aiRepo: AfrinaAiRepository,
    private val beautyBridalAi: BeautyAndBridalAiEngine,
    private val automationService: ExternalAutomationService
) {
    suspend fun getOrDefaultAvatarConfig(charId: String): AvatarConfigEntity {
        return dao.getAvatarConfig(charId) ?: AvatarConfigEntity(
            characterId = charId,
            outfitCategory = if (charId == "eastern_muse") "Wedding Dresses" else "Formal Suits",
            outfitName = if (charId == "eastern_muse") "Royal Gold Silk Gown" else "Executive Velvet Blazer",
            outfitColor = "Champagne Gold",
            hairstyle = if (charId == "eastern_muse") "Bridal Updo" else "Sleek Bob",
            hairColor = "Raven Black",
            makeupStyle = if (charId == "eastern_muse") "Gulf Glamour" else "Minimalist",
            accessories = "Crown",
            jewelry = "Gold & Diamond",
            environment = "Fashion Showroom"
        )
    }

    suspend fun chooseAutonomousStyle(
        characterId: String,
        currentOutfit: String?,
        occasionHint: String
    ): Pair<AvatarConfigEntity, String> {
        val isDarya = characterId == "eastern_muse"
        val daryaLooks = listOf(
            AvatarConfigEntity(
                characterId = characterId,
                outfitCategory = "Evening & Bridal Couture",
                outfitName = "Royal Gold Silk Gown",
                outfitColor = "Champagne Gold",
                hairstyle = "Cascading Silk Waves (موج‌های بلند)",
                hairColor = "Raven Black",
                makeupStyle = "Gulf Glamorous Smokey",
                accessories = "Emerald Drops & Gold Silk Shawl",
                jewelry = "Diamond & Gold Diadem (تاج جواهر)",
                environment = "Grand Home Living Salon",
                presetName = "Darya Autonomous Choice"
            ),
            AvatarConfigEntity(
                characterId = characterId,
                outfitCategory = "Swimwear & Resort",
                outfitName = "Two-Piece Luxury Swimwear",
                outfitColor = "Emerald Green",
                hairstyle = "Voluminous Persian Curls (فرهای پرپشت فشن)",
                hairColor = "Raven Black",
                makeupStyle = "Sunset Bronze Glow",
                accessories = "Gold Anklet & Designer Sunhat",
                jewelry = "Pearl Resort Cuff",
                environment = "Poolside Lounge",
                presetName = "Darya Poolside Mood"
            ),
            AvatarConfigEntity(
                characterId = characterId,
                outfitCategory = "Sleepwear & Lounge",
                outfitName = "Silk Sleepwear & Lingerie",
                outfitColor = "Royal Crimson",
                hairstyle = "Auburn Sunset Waves (موج‌های بلوطی)",
                hairColor = "Dark Auburn",
                makeupStyle = "Minimalist Haute Nude",
                accessories = "Satin Silk Robe",
                jewelry = "Fine Gold Choker",
                environment = "Luxury Bedroom & Bed",
                presetName = "Darya Evening Relax"
            ),
            AvatarConfigEntity(
                characterId = characterId,
                outfitCategory = "Resort Beachwear",
                outfitName = "One-Piece Poolside Swimwear",
                outfitColor = "Warm Ivory",
                hairstyle = "Royal Diadem Chignon (شینیون تاجی)",
                hairColor = "Raven Black",
                makeupStyle = "Royal Arabic Kohl & Emerald",
                accessories = "Cat-Eye Sunglasses & Silk Sarong",
                jewelry = "Gold Seashell Earrings",
                environment = "Sunset Riviera Beach",
                presetName = "Darya Beach Riviera"
            )
        )
        val saraLooks = listOf(
            AvatarConfigEntity(
                characterId = characterId,
                outfitCategory = "Formal Executive Suits",
                outfitName = "Executive Velvet Blazer",
                outfitColor = "Obsidian Black",
                hairstyle = "Sleek Platinum Bob (باب لَخت پلاتینیومی)",
                hairColor = "Honey Blonde",
                makeupStyle = "Classic French Chic",
                accessories = "Smart Titanium Watch & Leather Clutch",
                jewelry = "White Gold Studs",
                environment = "Modern High-Tech Office",
                presetName = "Sara Executive Mood"
            ),
            AvatarConfigEntity(
                characterId = characterId,
                outfitCategory = "Casual & Home Lifestyle",
                outfitName = "Everyday Chic Casual",
                outfitColor = "Warm Ivory",
                hairstyle = "Sleek High Ponytail",
                hairColor = "Warm Blonde",
                makeupStyle = "Minimalist Haute Nude",
                accessories = "Silk Neck Scarf & Apron Trim",
                jewelry = "Minimal Gold Chain",
                environment = "Modern Designer Kitchen",
                presetName = "Sara Morning Coffee"
            ),
            AvatarConfigEntity(
                characterId = characterId,
                outfitCategory = "Fitness & Athleisure",
                outfitName = "Athletic Bodysuit",
                outfitColor = "Emerald Green",
                hairstyle = "Architectural Precision Bob",
                hairColor = "Platinum",
                makeupStyle = "Fresh Dewy Glow",
                accessories = "Fitness Smartwatch & Hair Clip",
                jewelry = "Diamond Studs",
                environment = "Poolside Lounge",
                presetName = "Sara Morning Fitness"
            )
        )

        val pool = if (isDarya) daryaLooks else saraLooks
        val chosen = if (occasionHint.isNotBlank()) {
            pool.firstOrNull {
                it.environment.contains(occasionHint, ignoreCase = true) ||
                    it.outfitName.contains(occasionHint, ignoreCase = true)
            } ?: pool.random()
        } else {
            val alternatives = pool.filter { it.outfitName != currentOutfit }
            (alternatives.ifEmpty { pool }).random()
        }

        dao.insertAvatarConfig(chosen)
        val summaryText = if (isDarya) {
            "دریا خودش انتخاب کرد: «${chosen.outfitName}» با رنگ ${chosen.outfitColor}، اکسسوری ${chosen.accessories} در لوکیشن ${chosen.environment}"
        } else {
            "سارا خودش انتخاب کرد: «${chosen.outfitName}» با رنگ ${chosen.outfitColor}، اکسسوری ${chosen.accessories} در لوکیشن ${chosen.environment}"
        }
        dao.insertMemory(
            CharacterMemoryEntity(
                characterId = characterId,
                memoryKey = "Autonomous Outfit",
                memoryValue = summaryText,
                category = "Wardrobe Auto-Pick",
                memoryTier = MemoryTier.SHORT_TERM.name,
                importance = 3
            )
        )
        return Pair(chosen, summaryText)
    }

    suspend fun generateSocialPost(platform: String, topic: String, charId: String, lang: AppLanguage): Pair<String, AiConnectionStatus> {
        val activeChar = dao.getCharacterById(charId)
        val role = if (charId == "eastern_muse") "Darya (دریا - Luxury Social Strategist)" else "Sara (سارا - Tech & AI Evangelist)"
        val prompt = "یک کپشن جذاب، صمیمی، حرفه‌ای و آماده انتشار برای $platform با موضوع زیر بنویس (همراه با هشتگ‌های مرتبط):\n$topic"
        return aiRepo.generateResponse(
            prompt = prompt,
            characterRole = role,
            systemInstructions = activeChar?.systemInstructions ?: "",
            languageCode = lang.code
        )
    }

    suspend fun teachBeautyMasterclass(
        makeupStyle: String,
        hairstyle: String,
        characterId: String,
        lang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val charEntity = dao.getCharacterById(characterId)
        val role = if (characterId == "eastern_muse") "Darya (دریا - Supermodel & Beauty Master)" else "Sara (سارا - Editorial Model & Grooming Coach)"
        val prompt = """
            به عنوان یک مدل حرفه‌ای و استاد آرایشگری برای ${ownerProfile.preferredCallName}:
            یک آموزش دقیق، کاربردی و گام‌به‌گام آرایشگری و میکاپ برای سبک «$makeupStyle» و مدل موی «$hairstyle» تدریس کن.
            شامل:
            ۱. زیرسازی و آماده‌سازی پوست و ابزارهای لازم
            ۲. تکنیک دقیق میکاپ چشم، کانتورینگ و رنگ رژ متناسب با مدلینگ
            ۳. مراحل گام‌به‌گام شینیون/آرایش موی «$hairstyle» و فیکس کردن نهایی
            ۴. یک ترفند حرفه‌ای مدل‌ها جلوی دوربین
            با فارسی محاوره‌ای، گرم و کاملاً حرفه‌ای بنویس.
        """.trimIndent()
        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = role,
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = charEntity?.systemInstructions ?: "",
                charId = characterId,
                ownerProfile = ownerProfile,
                edition = edition,
                lang = lang
            ),
            languageCode = lang.code
        )
        dao.insertLesson(
            LessonEntity(
                category = "Makeup & Hairdressing",
                title = "آموزش آرایش و مو: $makeupStyle",
                description = "تدریس زنده توسط ${if (characterId == "eastern_muse") "دریا" else "سارا"} • مدل مو: $hairstyle",
                content = reply,
                language = lang.code,
                isCompleted = false
            )
        )
        return Pair(reply, status)
    }

    suspend fun teachLanguageLesson(
        targetLang: String,
        level: String,
        topic: String,
        characterId: String,
        lang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val charEntity = dao.getCharacterById(characterId)
        val role = if (characterId == "eastern_muse") "Darya (دریا - Multilingual Tutor)" else "Sara (سارا - Language & Executive Coach)"
        val prompt = """
            به عنوان معلم زبان صمیمی و باحوصله برای ${ownerProfile.preferredCallName}:
            یک درس کاربردی زبان «$targetLang» در سطح «$level» با موضوع «$topic» آموزش بده.
            ساختار درس:
            ۱. ۵ جمله یا اصطلاح واقعی و پرکاربرد با معنی دقیق فارسی + تلفظ ساده‌شده با حروف فارسی
            ۲. یک مکالمه کوتاه دو نفره جذاب مرتبط با موضوع
            ۳. یک تمرین کوچک یا سوال تعاملی در انتها
            توضیحات را با فارسی روان و گرم بنویس تا یادگیری لذت‌بخش باشد.
        """.trimIndent()
        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = role,
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = charEntity?.systemInstructions ?: "",
                charId = characterId,
                ownerProfile = ownerProfile,
                edition = edition,
                lang = lang
            ),
            languageCode = lang.code
        )
        val lessonLangCode = when {
            "عربی" in targetLang || "Arabic" in targetLang -> "AR"
            "انگلیسی" in targetLang || "English" in targetLang -> "EN"
            else -> "FA"
        }
        dao.insertLesson(
            LessonEntity(
                category = "Language Teaching",
                title = "آموزش $targetLang: $topic ($level)",
                description = "تدریس زبان توسط ${if (characterId == "eastern_muse") "دریا" else "سارا"}",
                content = reply,
                language = lessonLangCode,
                isCompleted = false
            )
        )
        return Pair(reply, status)
    }

    suspend fun generateModelingCampaignAndStory(
        isStoryMode: Boolean,
        outfit: String,
        environment: String,
        topicNote: String,
        languageCode: String,
        charId: String,
        fallbackLang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val charEntity = dao.getCharacterById(charId)
        val lang = AppLanguage.entries.firstOrNull { it.code == languageCode } ?: fallbackLang
        val role = if (charId == "eastern_muse") "Darya (دریا - Fashion Model & Storyteller)" else "Sara (سارا - Modeling Art Director)"
        val prompt = if (isStoryMode) {
            """
            برای ${ownerProfile.preferredCallName} یک محتوای داستانی کامل و جذاب با حضور دو مدل (دریا و سارا) بساز:
            موضوع: ${topicNote.ifBlank { "نمایش مد و داستان کوتاه لوکس در $environment" }}
            استایل لباس: $outfit | لوکیشن: $environment
            شامل: تیتر داستانی، روایت صحنه به صحنه (۳ سکانس)، دیالوگ کوتاه دریا و سارا، و پیشنهاد نورپردازی و موسیقی.
            """.trimIndent()
        } else {
            """
            برای ${ownerProfile.preferredCallName} یک کمپین تبلیغات مدلینگ و متن پوستر حرفه‌ای طراحی کن:
            موضوع برند/محصول: ${topicNote.ifBlank { "تبلیغ کالکشن $outfit با مدلینگ دریا و سارا" }}
            لباس: $outfit | لوکیشن عکاسی: $environment
            خروجی شامل:
            - خط اول: یک شعار پوستر بسیار کوتاه و طلایی (حداکثر ۶ کلمه)
            - سپس: کپشن کامل اینستاگرام/تلگرام + پیشنهاد ژست مدلینگ و زاویه دوربین + ۵ هشتگ پربازده.
            """.trimIndent()
        }
        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = role,
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = charEntity?.systemInstructions ?: "",
                charId = charId,
                ownerProfile = ownerProfile,
                edition = edition,
                lang = lang
            ),
            languageCode = lang.code
        )
        if (isStoryMode) {
            dao.insertCinematicScenario(
                CinematicScenarioEntity(
                    title = topicNote.ifBlank { "داستان مد: $environment" },
                    directorCharacter = role,
                    genre = "Luxury Model Story",
                    storyScriptFA = reply,
                    storyScriptEN = reply,
                    storyScriptAR = reply,
                    sceneDirections = "Outfit: $outfit | Location: $environment"
                )
            )
        } else {
            dao.insertContentProject(
                ContentProjectEntity(
                    title = topicNote.ifBlank { "کمپین مدلینگ: $outfit" },
                    contentType = "Modeling Ad & Poster",
                    contentText = reply,
                    imagePreset = environment,
                    language = lang.code,
                    cameraAngle = "50mm Anamorphic Golden Hour",
                    cinematicDirectorNotes = "Directed by Darya & Sara: High-contrast elegance."
                )
            )
        }
        return Pair(reply, status)
    }

    suspend fun generateShortFilmKeyframe(sceneDescription: String): Result<Pair<Bitmap, String>> {
        return beautyBridalAi.generateShortFilmKeyframe(sceneDescription).mapCatching { bmp ->
            val saved = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.saveBitmapToInternalPng(context, bmp, "bridal_previews", "film_frame")
            }.orEmpty()
            Pair(bmp, saved)
        }
    }

    suspend fun publishStoryBitmapToTelegram(
        botToken: String,
        chatId: String,
        bitmap: Bitmap,
        caption: String
    ): Result<String> {
        val pngBytes = withContext(Dispatchers.IO) {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, stream)
            stream.toByteArray()
        }
        return automationService.sendTelegramPhotoBytes(botToken, chatId, pngBytes, caption)
    }

    suspend fun evolveAvatarFaceBodyAndCode(
        characterId: String,
        visualAndBodyCommand: String,
        bodyScale: Float,
        generateNewAvatarImage: Boolean,
        chatRepo: ChatAndVoiceRepository,
        lang: AppLanguage
    ): Result<Pair<String, String>> {
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        if (!edition.effectiveCanSelfModify) {
            return Result.failure(IllegalStateException("قفل نسخه مشتری فعال است: تغییر چهره، اندام و کدنویسی خودکار هوش مصنوعی فقط در نسخه مادر مجاز است."))
        }
        val currentChar = dao.getCharacterById(characterId)
            ?: return Result.failure(IllegalStateException("شخصیت مورد نظر پیدا نشد."))

        var savedPortraitUri = currentChar.customAvatarPhotoUri
        if (generateNewAvatarImage) {
            val bmpRes = beautyBridalAi.generateNewAvatarPortrait(
                "Character ${currentChar.name}, updated appearance & physique according to user command: $visualAndBodyCommand, posture scale ${(bodyScale * 100).toInt()}%"
            )
            bmpRes.onSuccess { bmp ->
                val uriStr = withContext(Dispatchers.IO) {
                    PhotoCaptureHelper.saveBitmapToInternalPng(context, bmp, "salon_photos", "avatar_${characterId}")
                }
                if (!uriStr.isNullOrBlank()) {
                    savedPortraitUri = uriStr
                }
            }.onFailure { err ->
                return Result.failure(err)
            }
        }

        dao.insertCharacter(
            currentChar.copy(
                systemInstructions = "${currentChar.systemInstructions}\n[EVOLVED VISUAL & CAPABILITY]: $visualAndBodyCommand",
                customAvatarPhotoUri = savedPortraitUri
            )
        )
        val currentCfg = dao.getAvatarConfig(characterId)
        if (currentCfg != null) {
            dao.insertAvatarConfig(currentCfg.copy(presetName = "Evolved: ${visualAndBodyCommand.take(28)}"))
        }

        val (kotlinCodePatch, _) = chatRepo.analyzeCodeWithSara(
            taskDescription = "Generate clean Kotlin & Compose patch implementing face/body/capability evolution for ${currentChar.name}: $visualAndBodyCommand (proportionScale=${bodyScale}f)",
            sourceCodeOrLog = "Target: Character '$characterId', Visual Spec: '$visualAndBodyCommand', Body Scale: $bodyScale",
            lang = lang
        )
        return Result.success(Pair(kotlinCodePatch, savedPortraitUri))
    }

    suspend fun codeAndSpawnLiveAvatar(
        avatarName: String,
        roleTitle: String,
        appearanceAndBodyPrompt: String,
        personalityNotes: String,
        generatePortraitImage: Boolean,
        chatRepo: ChatAndVoiceRepository,
        lang: AppLanguage
    ): Result<Pair<AICharacterEntity, String>> {
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        if (!edition.effectiveCanSelfModify) {
            return Result.failure(IllegalStateException("ساخت و اجرای آواتار جدید با کدنویسی فقط در نسخه مادر امکان‌پذیر است."))
        }
        var customUri = ""
        if (generatePortraitImage) {
            val bmpRes = beautyBridalAi.generateNewAvatarPortrait("$avatarName ($roleTitle): $appearanceAndBodyPrompt")
            bmpRes.onSuccess { bmp ->
                customUri = withContext(Dispatchers.IO) {
                    PhotoCaptureHelper.saveBitmapToInternalPng(context, bmp, "salon_photos", "spawned_avatar")
                }.orEmpty()
            }.onFailure { err ->
                return Result.failure(err)
            }
        }

        val newId = "coded_avatar_${System.currentTimeMillis()}"
        val newEntity = AICharacterEntity(
            id = newId,
            name = avatarName.trim(),
            role = roleTitle.trim(),
            personality = personalityNotes.ifBlank { "Custom coded luxury specialist" },
            communicationStyle = "Trilingual FA, AR, EN",
            voiceConfig = "Natural expressive voice",
            avatarType = "Eastern",
            systemInstructions = "You are $avatarName, a newly coded AI avatar in AFRINA AI MUSE. Role: $roleTitle. Appearance: $appearanceAndBodyPrompt. Personality: $personalityNotes",
            languages = "FA, EN, AR",
            canSpawnSubAgents = true,
            customAvatarPhotoUri = customUri
        )
        dao.insertCharacter(newEntity)
        dao.insertConversation(ConversationEntity(characterId = newId, title = "$avatarName Studio"))

        val (generatedCode, _) = chatRepo.analyzeCodeWithSara(
            taskDescription = "Write complete Kotlin Room Entity + Compose Card code for newly deployed AI Avatar '$avatarName'",
            sourceCodeOrLog = "AICharacterEntity(id=\"$newId\", name=\"$avatarName\", role=\"$roleTitle\", personality=\"$personalityNotes\")",
            lang = lang
        )
        return Result.success(Pair(newEntity, generatedCode))
    }

    suspend fun dressModelInUserOutfitAndCreateAdPhoto(
        characterId: String,
        userOutfitPhotoBitmap: Bitmap,
        targetEnvironment: String,
        posterSlogan: String
    ): Result<Pair<Bitmap, String>> {
        val charEntity = dao.getCharacterById(characterId)
        val modelName = charEntity?.name ?: if (characterId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"

        val modelRefBitmap = withContext(Dispatchers.IO) {
            val customUri = charEntity?.customAvatarPhotoUri.orEmpty()
            val fromCustom = if (customUri.isNotBlank()) PhotoCaptureHelper.decodeScaledBitmap(context, customUri, 896) else null
            fromCustom ?: run {
                val resId = if (characterId == "eastern_muse") R.drawable.img_darya_avatar else R.drawable.img_sara_avatar
                BitmapFactory.decodeResource(context.resources, resId)
            }
        } ?: return Result.failure(IllegalStateException("تصویر مرجع مدل پیدا نشد."))

        val res = beautyBridalAi.dressModelInUserOutfitAndCreateAdPhoto(
            modelReferenceBitmap = modelRefBitmap,
            userOutfitPhotoBitmap = userOutfitPhotoBitmap,
            modelName = modelName,
            targetEnvironment = targetEnvironment,
            posterSlogan = posterSlogan
        )
        return res.mapCatching { outBmp ->
            val savedUri = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.saveBitmapToInternalPng(context, outBmp, "bridal_previews", "model_ad_${characterId}")
            }.orEmpty()
            Pair(outBmp, savedUri)
        }
    }
}
