package com.afrina.aimuse.data.repository

import com.afrina.aimuse.ai.AffectiveNeuralEngine
import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.ai.CodePatchProposal
import com.afrina.aimuse.ai.CodeUpgradeArchitect
import com.afrina.aimuse.ai.CodingAssistantMode
import com.afrina.aimuse.ai.MemoryContextSelector
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.AfrinaDao
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.ConversationEntity
import com.afrina.aimuse.data.database.CoreCharacterSeeds
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.data.database.MessageEntity
import com.afrina.aimuse.data.database.TaskRecordEntity
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.network.ExternalAutomationService
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.viewmodel.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

class ChatAndVoiceRepository(
    private val dao: AfrinaDao,
    private val aiRepo: AfrinaAiRepository,
    private val automationService: ExternalAutomationService,
    private val voiceReferenceFile: File
) {
    private val seedMutex = Mutex()
    private val neuralModelsDir: File
        get() = File(voiceReferenceFile.parentFile ?: File("."), "neural_models")

    suspend fun ensureCoreCharactersSeeded() {
        seedMutex.withLock {
            if (dao.getCharacterById("eastern_muse") == null) {
                dao.insertCharacter(CoreCharacterSeeds.easternMuse())
            }
            if (dao.getCharacterById("western_muse") == null) {
                dao.insertCharacter(CoreCharacterSeeds.westernMuse())
            }
        }
    }

    suspend fun ensureDefaultConversations(): Long {
        ensureCoreCharactersSeeded()
        val easternConvs = dao.getConversationsForCharacter("eastern_muse").firstOrNull()
        val easternConvId = if (!easternConvs.isNullOrEmpty()) {
            easternConvs.first().id
        } else {
            dao.insertConversation(ConversationEntity(characterId = "eastern_muse", title = "Darya Creative Atelier (دریا)"))
        }

        val westernConvs = dao.getConversationsForCharacter("western_muse").firstOrNull()
        if (westernConvs.isNullOrEmpty()) {
            dao.insertConversation(ConversationEntity(characterId = "western_muse", title = "Sara Architecture & Code (سارا)"))
        }
        return easternConvId
    }

    suspend fun getOrCreateConversationId(charId: String): Long {
        val convs = dao.getConversationsForCharacter(charId).firstOrNull()
        return if (!convs.isNullOrEmpty()) {
            convs.first().id
        } else {
            dao.insertConversation(ConversationEntity(characterId = charId, title = "$charId Session"))
        }
    }

    suspend fun sendTextMessage(
        convId: Long,
        charId: String,
        text: String,
        characterRole: String,
        allMemories: List<CharacterMemoryEntity>,
        lang: AppLanguage,
        interruptedContext: String = ""
    ): Pair<String, AiConnectionStatus> {
        dao.insertMessage(MessageEntity(conversationId = convId, sender = "user", text = text))
        ensureCoreCharactersSeeded()

        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val charEntity = dao.getCharacterById(charId)
        val affectiveState = withContext(Dispatchers.IO) {
            AffectiveNeuralEngine.evaluateForCharacterOrDefault(
                modelsDir = neuralModelsDir,
                targetAiId = charId,
                targetAiName = charEntity?.name ?: characterRole,
                userText = text
            )
        }
        val systemInstructions = RuntimeInstructionBuilder.build(
            baseInstructions = charEntity?.systemInstructions ?: "",
            charId = charId,
            ownerProfile = ownerProfile,
            edition = edition,
            lang = lang,
            affectiveDirective = affectiveState?.runtimeDirective.orEmpty()
        )
        val selectedMemories = MemoryContextSelector.selectRelevantMemories(allMemories, text)
        val promptWithInterruption = if (interruptedContext.isNotBlank()) {
            "[INTERRUPTED SPEECH CONTEXT: While you were saying ($interruptedContext), ${ownerProfile.preferredCallName} spoke up. Answer/obey their interruption first, then continue your previous thought briefly if relevant.]\n\n$text"
        } else {
            text
        }

        val result = aiRepo.generateResponse(
            prompt = promptWithInterruption,
            characterRole = characterRole,
            systemInstructions = systemInstructions,
            memories = selectedMemories,
            languageCode = lang.code
        )
        dao.insertMessage(MessageEntity(conversationId = convId, sender = "character", text = result.first))
        return result
    }

    suspend fun sendAudioMessage(
        convId: Long,
        charId: String,
        audioBytes: ByteArray,
        mimeType: String,
        characterRole: String,
        allMemories: List<CharacterMemoryEntity>,
        lang: AppLanguage,
        interruptedContext: String = ""
    ): Pair<String, AiConnectionStatus> {
        dao.insertMessage(
            MessageEntity(conversationId = convId, sender = "user", text = "🎙️ پیام صوتی زنده (${audioBytes.size / 1024} KB)")
        )

        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val refBytes = withContext(Dispatchers.IO) {
            if (voiceReferenceFile.exists() && voiceReferenceFile.length() in 512L..1_500_000L) {
                voiceReferenceFile.readBytes()
            } else {
                null
            }
        }

        val selectedMemories = MemoryContextSelector.selectRelevantMemories(
            allMemories,
            query = "$characterRole ${ownerProfile.preferredCallName} voice call"
        )
        ensureCoreCharactersSeeded()
        val charEntity = dao.getCharacterById(charId)
        val affectiveState = withContext(Dispatchers.IO) {
            AffectiveNeuralEngine.evaluateForCharacterOrDefault(
                modelsDir = neuralModelsDir,
                targetAiId = charId,
                targetAiName = charEntity?.name ?: characterRole,
                userText = "$characterRole ${ownerProfile.preferredCallName} $interruptedContext"
            )
        }
        val systemInstructions = RuntimeInstructionBuilder.build(
            baseInstructions = charEntity?.systemInstructions ?: "",
            charId = charId,
            ownerProfile = ownerProfile,
            edition = edition,
            lang = lang,
            affectiveDirective = affectiveState?.runtimeDirective.orEmpty()
        ) + "\nYou are receiving a direct spoken voice recording on a live phone call from '${ownerProfile.preferredCallName}'."

        val result = aiRepo.generateAudioResponse(
            audioBytes = audioBytes,
            mimeType = mimeType,
            characterRole = characterRole,
            systemInstructions = systemInstructions,
            memories = selectedMemories,
            languageCode = lang.code,
            referenceVoiceBytes = refBytes,
            ownerCallName = ownerProfile.preferredCallName,
            interruptedContext = interruptedContext
        )
        dao.insertMessage(MessageEntity(conversationId = convId, sender = "character", text = result.first))
        return result
    }

    suspend fun enrollOwnerVoice(audioBytes: ByteArray) {
        withContext(Dispatchers.IO) {
            voiceReferenceFile.writeBytes(audioBytes)
        }
        automationService.saveVoiceEnrollment(audioBytes.size)
    }

    suspend fun upgradeCharacterBrain(characterId: String, upgradeRule: String): Boolean {
        if (upgradeRule.isBlank()) return false
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        if (!edition.effectiveCanSelfModify) return false

        val current = dao.getCharacterById(characterId)
        if (current != null) {
            dao.insertCharacter(
                current.copy(systemInstructions = "${current.systemInstructions}\n[UPGRADED CAPABILITY]: ${upgradeRule.trim()}")
            )
        }
        dao.insertMemory(
            CharacterMemoryEntity(
                characterId = characterId,
                memoryKey = "Self-Upgrade Rule",
                memoryValue = upgradeRule.trim(),
                category = "System Evolution",
                memoryTier = MemoryTier.LONG_TERM.name,
                importance = 5
            )
        )
        return true
    }

    suspend fun analyzeCodeWithSara(
        taskDescription: String,
        sourceCodeOrLog: String,
        lang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        ensureCoreCharactersSeeded()
        val sara = dao.getCharacterById("western_muse")
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        val prompt = buildString {
            appendLine("به عنوان مهندس ارشد نرم‌افزار سارا (Sara - Architecture & Self-Repair AI)، کد یا خطای زیر را بررسی کن:")
            appendLine("هدف کاربر: $taskDescription")
            appendLine()
            appendLine("--- کد / لاگ ---")
            appendLine(sourceCodeOrLog.take(6000))
            appendLine("----------------")
            appendLine("۱. توضیح بسیار مختصر به فارسی روان درباره ریشه خطا یا بهینه‌سازی.")
            appendLine("۲. اگر اصلاح کد خواسته شده، کد اصلاح‌شده و تمیز را بنویس.")
        }
        return aiRepo.generateResponse(
            prompt = prompt,
            characterRole = "Sara (سارا - Senior Android & Code Repair Architect)",
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = sara?.systemInstructions ?: "",
                charId = "western_muse",
                ownerProfile = ownerProfile,
                edition = edition,
                lang = lang
            ),
            languageCode = lang.code
        )
    }

    suspend fun analyzeAndProposeCodePatch(
        mode: CodingAssistantMode,
        targetFilePath: String,
        taskDescription: String,
        sourceCodeOrLog: String,
        lang: AppLanguage
    ): CodePatchProposal {
        ensureCoreCharactersSeeded()
        val sara = dao.getCharacterById("western_muse")
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()

        if (mode == CodingAssistantMode.SELF_UPGRADE_THIS_APP && !edition.effectiveCanSelfModify) {
            return CodePatchProposal(
                explanationFa = "قفل امنیتی نسخه مشتری فعال است: ارتقا یا تغییر سورس خود برنامه آفرینا فقط در نسخه مادر مجاز است. برای پروژه‌های دیگر از حالت «کدنویسی خارجی / AI Studio» استفاده کنید.",
                updatedCode = "",
                commitMessage = "",
                aiStudioCopyPrompt = "",
                rawReply = "",
                status = AiConnectionStatus.LOCAL_FALLBACK
            )
        }
        if (edition.editionMode == AppEditionMode.CLIENT_CUSTOM && !edition.allowExternalCodingAssistant) {
            return CodePatchProposal(
                explanationFa = "دستیار کدنویسی خارجی در این نسخه مشتری غیرفعال شده است.",
                updatedCode = "",
                commitMessage = "",
                aiStudioCopyPrompt = "",
                rawReply = "",
                status = AiConnectionStatus.LOCAL_FALLBACK
            )
        }

        val engineeringPrompt = buildString {
            appendLine("You are Sara (سارا), Senior Android/Kotlin/AI Architect & Google AI Studio + GitHub Coding Copilot.")
            appendLine("Active Coding Mode: ${mode.name} (${mode.titleFa})")
            if (targetFilePath.isNotBlank()) appendLine("Target File Path: $targetFilePath")
            appendLine("User Engineering Request: $taskDescription")
            appendLine()
            appendLine("--- INPUT SOURCE CODE / LOGS ---")
            appendLine(sourceCodeOrLog.take(7500))
            appendLine("--------------------------------")
            appendLine()
            appendLine("CRITICAL RESPONSE FORMAT (Return ALL 4 XML-style tags clearly so the app can auto-apply the fix & push to GitHub):")
            appendLine("<EXPLANATION>Concise Persian explanation of the root cause, bug fix, or neural/feature upgrade.</EXPLANATION>")
            appendLine("<UPDATED_CODE>Full clean, production-ready replacement source code (NO markdown backticks inside this tag; ready to compile or commit directly to GitHub).</UPDATED_CODE>")
            appendLine("<COMMIT_MESSAGE>Short imperative Git commit message in English.</COMMIT_MESSAGE>")
            appendLine("<AI_STUDIO_PROMPT>Clean instruction prompt + summary ready to paste directly into Google AI Studio if multi-file context is needed.</AI_STUDIO_PROMPT>")
        }

        val (rawReply, status) = aiRepo.generateResponse(
            prompt = engineeringPrompt,
            characterRole = "Sara (سارا - Self-Evolving Code, Neural & AI Studio Architect)",
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = sara?.systemInstructions ?: "",
                charId = "western_muse",
                ownerProfile = ownerProfile,
                edition = edition,
                lang = lang
            ),
            languageCode = lang.code
        )
        return CodeUpgradeArchitect.parseStructuredResponse(rawReply, status)
    }

    suspend fun generateClientEditionPackage(
        clientConfig: AppEditionConfig,
        lang: AppLanguage
    ): Pair<String, AiConnectionStatus> {
        val currentEdition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        if (currentEdition.editionMode != AppEditionMode.MASTER || currentEdition.isPermanentClientLock) {
            return Pair("ساخت نسخه جدید فقط در نسخه مادر امکان‌پذیر است.", AiConnectionStatus.LOCAL_FALLBACK)
        }
        val ownerProfile = automationService.voiceProfileFlow.firstOrNull() ?: UserVoiceProfile()
        val sara = dao.getCharacterById("western_muse")
        val lockedClientConfig = clientConfig.copy(
            editionMode = AppEditionMode.CLIENT_CUSTOM,
            allowAiSelfModification = false
        )
        val prompt = """
            به عنوان معمار ارشد سارا و طراح دریا در نسخه مادر AFRINA AI MUSE:
            برای سفارش‌دهنده «${lockedClientConfig.clientName.ifBlank { "مشتری ویژه" }}» یک طرح شخصی‌سازی‌شده نسخه مشتری بساز:
            نام استودیو مشتری: ${lockedClientConfig.clientStudioTitle}
            نام خطاب به مشتری: ${lockedClientConfig.clientCallName}
            کدنویسی در محیط‌های خارجی و گیت‌هاب مشتری: ${if (lockedClientConfig.allowExternalCodingAssistant) "فعال" else "غیرفعال"}
            آموزش آرایشگری: ${if (lockedClientConfig.enableBeautyAcademy) "فعال" else "غیرفعال"}
            مدلینگ و داستان‌سرایی: ${if (lockedClientConfig.enableStoryAndModeling) "فعال" else "غیرفعال"}
            آموزش زبان: ${if (lockedClientConfig.enableLanguageTutor) "فعال" else "غیرفعال"}
            توضیحات سفارش: ${lockedClientConfig.customClientInstructions}
            قانون امنیتی: قفل عدم خودتغییری هوش مصنوعی در نسخه مشتری کاملاً فعال است و فقط در نسخه مادر قابل تغییر است.
            خروجی کوتاه شامل: پیام خوش‌آمدگویی اختصاصی برای مشتری + خلاصه امکانات فعال + تاییدیه قفل نسخه مشتری بنویس.
        """.trimIndent()
        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = "Sara & Darya (Master Edition Customizer)",
            systemInstructions = RuntimeInstructionBuilder.build(
                baseInstructions = sara?.systemInstructions ?: "",
                charId = "western_muse",
                ownerProfile = ownerProfile,
                edition = currentEdition,
                lang = lang
            ),
            languageCode = lang.code
        )
        return Pair(reply + "\n\n--- پیکربندی JSON نسخه مشتری ---\n" + lockedClientConfig.exportClientManifestJson(), status)
    }

    suspend fun coordinateMultiAgentTask(title: String, assignedChoice: String, taskSummary: String) {
        val requiresApproval = "publish" in taskSummary.lowercase() || "external" in taskSummary.lowercase() || "deploy" in taskSummary.lowercase()
        val creativeReport = "Darya (دریا - Creative Director):\n" +
            "- Aesthetic direction: Haute Couture luxury with Champagne Gold & Obsidian palette.\n" +
            "- Trilingual Content: Synchronized Persian, English, and Arabic storytelling.\n" +
            "- Directing: 9:16 anamorphic ratio with 45-degree golden hour lighting."
        val technicalReport = "Sara (سارا - Technology Director):\n" +
            "- Architecture: Clean MVVM with immutable StateFlow and offline Room database sync.\n" +
            "- Trilingual Engine: Bidirectional RTL/LTR support for FA, AR, and EN.\n" +
            "- Self-Healing: Automated dependency resolution and zero-leak memory management."
        val combinedReport = "EXECUTIVE MASTER REPORT (تقرير الإدارة التنفيذية):\n" +
            "Project: $title\n" +
            "Objective: $taskSummary\n" +
            "----------------------------------------\n" +
            "$creativeReport\n\n$technicalReport\n" +
            "----------------------------------------\n" +
            "Status: Trilingual multi-agent coordination complete by Darya & Sara."

        dao.insertTask(
            TaskRecordEntity(
                title = title,
                assignedCharacter = assignedChoice,
                status = if (requiresApproval) "Awaiting Approval" else "Completed",
                summary = taskSummary,
                creativeReport = creativeReport,
                technicalReport = technicalReport,
                finalCombinedReport = combinedReport,
                requiresApproval = requiresApproval,
                isApproved = !requiresApproval
            )
        )
    }

    suspend fun spawnAutonomousSpecialist(
        parentCharId: String,
        domain: String,
        specialty: String
    ): String {
        val parent = if (parentCharId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
        val newAgentName = when (domain) {
            "Arabic Copywriting" -> "Zahra (زهراء - Arabic Creative Scribe)"
            "Cinematography" -> "Kian (کیان - Fashion Cinema Director)"
            "Architecture" -> "Alex (معمار کدهای بهینه)"
            else -> "Specialist ($specialty)"
        }
        val newId = "specialist_" + System.currentTimeMillis()
        dao.insertCharacter(
            AICharacterEntity(
                id = newId,
                name = "$newAgentName (Spawned by $parent)",
                role = "Autonomous Specialist in $specialty",
                personality = "Deeply focused, expert-level domain executor.",
                communicationStyle = "Trilingual FA / AR / EN",
                voiceConfig = "Dynamic High-Precision Voice",
                avatarType = if (domain.contains("Arabic") || domain.contains("Cinema")) "Eastern" else "Western",
                systemInstructions = "You are $newAgentName, autonomously created by $parent to execute $specialty with flawless trilingual capability.",
                languages = "FA, EN, AR",
                canSpawnSubAgents = false
            )
        )
        return newAgentName
    }
}
