package com.afrina.aimuse.data.repository

import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.data.database.AfrinaDao
import com.afrina.aimuse.data.database.CinematicScenarioEntity
import com.afrina.aimuse.data.database.LessonEntity
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.network.ExternalAutomationService
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.viewmodel.AppLanguage
import kotlinx.coroutines.flow.firstOrNull

enum class LanguageStudioMode(val titleFa: String, val subtitleFa: String) {
    VIDEO_PRODUCTION("محتوای ویدیویی زبان", "اسکریپت فیلم‌برداری، زیرنویس، کلمات روی تصویر و دکوپاژ"),
    NON_VIDEO_WRITTEN("محتوای غیر ویدیویی (جزوه و تست)", "درسنامه، گرامر، فلش‌کارت واژگان، مکالمه و تمرین با پاسخ")
}

enum class MasterLanguageTrack(val displayFa: String, val ttsCode: String) {
    ENGLISH("انگلیسی (English Master)", "EN"),
    PERSIAN("فارسی (ادبیات، نگارش و بلاغت)", "FA"),
    ARABIC("عربی (فصیح، محاوره و قواعد)", "AR")
}

enum class KonkoorSubject(val titleFa: String, val defaultTopicFa: String) {
    MATH("ریاضیات کنکور", "مشتق، کاربرد مشتق و هندسه تحلیلی"),
    PHYSICS("فیزیک کنکور", "دینامیک، نوسان و امواج الکترومغناطیس"),
    ENGLISH("زبان انگلیسی کنکور", "گرامر، کلوزتست (Cloze Test) و درک مطلب"),
    ARABIC("عربی کنکور", "ترجمه، تعریب، قواعد و تحلیل صرفی"),
    PERSIAN("ادبیات فارسی کنکور", "قرابت معنایی، آرایه‌های ادبی و دستور زبان"),
    CHEMISTRY_BIO("شیمی و زیست کنکور", "استوکیومتری، الکتروشیمی و ژنتیک")
}

enum class KonkoorGrade(val titleFa: String) {
    TENTH("پایه دهم"),
    ELEVENTH("پایه یازدهم"),
    TWELFTH("پایه دوازدهم"),
    FULL_REVIEW("جمع‌بندی جامع کنکور")
}

enum class StoryDirectorGenre(val titleFa: String) {
    CINEMATIC_SHORT("فیلم کوتاه سینمایی"),
    EMOTIONAL_DRAMA("داستان احساسی و درام"),
    LUXURY_AD_FILM("تیزر تبلیغاتی و برندینگ"),
    EDUCATIONAL_STORY("داستان آموزشی دوزبانه/سه‌زبانه"),
    REELS_MINI_SERIES("مینی‌سریال ریلز اینستاگرام")
}

class StoryAndAcademyRepository(
    private val dao: AfrinaDao,
    private val aiRepo: AfrinaAiRepository,
    private val automationService: ExternalAutomationService
) {

    suspend fun generateDirectedStoryAndScreenplay(
        title: String,
        genre: StoryDirectorGenre,
        targetFormat: String,
        premise: String,
        visualMood: String,
        languageCode: String,
        charId: String,
        fallbackLang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val charEntity = dao.getCharacterById(charId)
        val lang = AppLanguage.entries.firstOrNull { it.code == languageCode } ?: fallbackLang
        val directorRole = if (charId == "eastern_muse") {
            "Darya (دریا - Master Storyteller, Screenwriter & Cinema Director)"
        } else {
            "Sara (سارا - Lead Screenwriter, Narrative Architect & Production Director)"
        }

        val prompt = """
            به عنوان نویسنده، فیلم‌نامه‌نویس و کارگردان ارشد سینمایی برای ${ownerProfile.preferredCallName}:
            یک پروژه کامل داستان و کارگردانی در ژانر «${genre.titleFa}» و قالب «$targetFormat» بساز.
            عنوان پیشنهادی: ${title.ifBlank { "سایه‌های نور و حریر" }}
            خلاصه ایده / پیرنگ: ${premise.ifBlank { "دو شخصیت در مسیر خلق یک اثر جاودانه با چالشی غیرمنتظره روبه‌رو می‌شوند." }}
            فضای بصری و حال‌وهوا: ${visualMood.ifBlank { "سینمایی گرم، نور طلایی، لنز ۳۵ میلی‌متری" }}

            ساختار خروجی باید دقیق و کامل شامل موارد زیر باشد:
            ۱. خلاصه فیلم‌نامه (Logline & Synopsis)
            ۲. فیلم‌نامه کامل ۳ سکانسی با دیالوگ‌های طبیعی و احساسی شخصیت‌ها
            ۳. دفترچه کارگردانی و دکوپاژ (زاویه و حرکت دوربین، لنز، نورپردازی، طراحی صحنه و لباس، موسیقی و افکت صوتی هر سکانس)
            ۴. پرامپت بصری آماده برای ساخت تصویر/استوری‌بورد صحنه کلیدی فیلم
        """.trimIndent()

        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = directorRole,
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = charEntity?.systemInstructions ?: "",
                charId = charId,
                ownerProfile = ownerProfile,
                edition = edition,
                lang = lang
            ),
            languageCode = lang.code
        )

        dao.insertCinematicScenario(
            CinematicScenarioEntity(
                title = title.ifBlank { "${genre.titleFa} — ${premise.take(28)}" },
                directorCharacter = directorRole,
                genre = genre.titleFa,
                storyScriptFA = reply,
                storyScriptEN = reply,
                storyScriptAR = reply,
                sceneDirections = "Format: $targetFormat | Mood: $visualMood"
            )
        )
        return reply to status
    }

    suspend fun generateLanguageMasterPackage(
        track: MasterLanguageTrack,
        level: String,
        topic: String,
        studioMode: LanguageStudioMode,
        characterId: String,
        fallbackLang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val charEntity = dao.getCharacterById(characterId)
        val professorRole = if (characterId == "eastern_muse") {
            "Darya (دریا - Master Professor of English, Persian & Arabic Linguistics)"
        } else {
            "Sara (سارا - Senior Language Academy Professor & Media Producer)"
        }

        val cleanTopic = topic.ifBlank { "مکالمه حرفه‌ای، گرامر کاربردی و واژگان کلیدی" }
        val prompt = when (studioMode) {
            LanguageStudioMode.VIDEO_PRODUCTION -> """
                به عنوان استاد برجسته آموزش زبان (${track.displayFa}) و تولیدکننده محتوای ویدیویی آموزشی برای ${ownerProfile.preferredCallName}:
                یک پکیج کامل «تولید محتوای ویدیویی آموزش زبان» در سطح «$level» با موضوع «$cleanTopic» طراحی کن:
                ۱. هوک ۳ ثانیه اول (جمله جذاب ابتدای ویدیو برای جذب مخاطب)
                ۲. اسکریپت کامل ویدیو با زمان‌بندی (00:00 تا 02:30): دقیقاً استاد جلوی دوربین چه بگوید
                ۳. متن زیرنویس دوزبانه + کلمات کلیدی و فونت‌هایی که باید روی صفحه نمایش داده شود (On-screen Text)
                ۴. تلفظ دقیق واژگان اصلی (با رسم‌الخط فارسی و فونتیک) + اشتباه رایج زبان‌آموزان
                ۵. پلان تصویربرداری (کادر دوربین، نور، حرکت و تمرین پایان ویدیو برای کامنت‌ها)
            """.trimIndent()

            LanguageStudioMode.NON_VIDEO_WRITTEN -> """
                به عنوان استاد تخصصی آموزش زبان (${track.displayFa}) برای ${ownerProfile.preferredCallName}:
                یک «محتوای غیر ویدیویی کامل» (جزوه آموزشی، فلش‌کارت و آزمون) در سطح «$level» با موضوع «$cleanTopic» بنویس:
                ۱. درسنامه دقیق و روان قواعد / گرامر / آیین نگارش این مبحث با مثال‌های واضح
                ۲. ۸ عبارت و واژه طلایی (متن اصلی + معنی دقیق فارسی + تلفظ ساده‌شده + مثال کاربردی)
                ۳. یک مکالمه یا متن خواندنی واقعی (Reading & Dialogue) همراه با ترجمه روان فارسی
                ۴. ۴ تمرین و تست استاندارد با پاسخنامه تشریحی برای تثبیت یادگیری
            """.trimIndent()
        }

        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = professorRole,
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = charEntity?.systemInstructions ?: "",
                charId = characterId,
                ownerProfile = ownerProfile,
                edition = edition,
                lang = fallbackLang
            ),
            languageCode = fallbackLang.code
        )

        val categoryLabel = if (studioMode == LanguageStudioMode.VIDEO_PRODUCTION) {
            "Language Video Script"
        } else {
            "Language Non-Video Guide"
        }
        dao.insertLesson(
            LessonEntity(
                category = categoryLabel,
                title = "${track.displayFa} — $cleanTopic",
                description = "${studioMode.titleFa} • سطح: $level",
                content = reply,
                language = track.ttsCode,
                isCompleted = false
            )
        )
        return reply to status
    }

    suspend fun generateKonkoorStudyContent(
        subject: KonkoorSubject,
        grade: KonkoorGrade,
        topic: String,
        isVideoScript: Boolean,
        testCount: Int,
        characterId: String,
        fallbackLang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val charEntity = dao.getCharacterById(characterId)
        val konkoorProfessor = "Sara & Darya (استاد ارشد کنکور سراسری — ${subject.titleFa})"
        val resolvedTopic = topic.ifBlank { subject.defaultTopicFa }
        val boundedTests = testCount.coerceIn(2, 6)

        val prompt = buildString {
            appendLine("به عنوان استاد رتبه‌برتر و طراح سوال کنکور سراسری در درس «${subject.titleFa}» (${grade.titleFa}) برای ${ownerProfile.preferredCallName}:")
            appendLine("مبحث مورد نظر: $resolvedTopic")
            if (isVideoScript) {
                appendLine("قالب خروجی: «اسکریپت ویدیوی تدریس کنکوری» + نکات روی تخته/اسلاید + $boundedTests تست تالیفی کنکوری.")
                appendLine("شامل: ۱) قلاب شروع ویدیو و نقشه راه مبحث، ۲) سناریوی تدریس خط‌به‌خط با دستورات نوشتن روی تخته، ۳) تکنیک‌های تست‌زنی سریع زیر ۶۰ ثانیه، ۴) $boundedTests تست ۴ گزینه‌ای استاندارد کنکور با کلید و حل تشریحی گام‌به‌گام.")
            } else {
                appendLine("قالب خروجی: «جزوه مکتوب کنکوری، فرمول‌نامه و بانک تست تشریحی».")
                appendLine("شامل: ۱) خلاصه مفهومی و فرمول‌های طلایی کنکور، ۲) دام‌های تستی رایج طراحان کنکور، ۳) $boundedTests تست ۴ گزینه‌ای تالیفی هم‌تراز کنکور با گزینه‌های ۱ تا ۴ و پاسخنامه کاملاً تشریحی و نکات تستی.")
            }
        }

        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = konkoorProfessor,
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = charEntity?.systemInstructions ?: "",
                charId = characterId,
                ownerProfile = ownerProfile,
                edition = edition,
                lang = fallbackLang
            ),
            languageCode = AppLanguage.FA.code
        )

        val lessonLang = when (subject) {
            KonkoorSubject.ENGLISH -> "EN"
            KonkoorSubject.ARABIC -> "AR"
            else -> "FA"
        }
        dao.insertLesson(
            LessonEntity(
                category = if (isVideoScript) "Konkoor Video Lesson" else "Konkoor Exam Prep",
                title = "کنکور ${subject.titleFa}: $resolvedTopic",
                description = "${grade.titleFa} • ${if (isVideoScript) "اسکریپت ویدیویی" else "جزوه و $boundedTests تست"}",
                content = reply,
                language = lessonLang,
                isCompleted = false
            )
        )
        return reply to status
    }
}
