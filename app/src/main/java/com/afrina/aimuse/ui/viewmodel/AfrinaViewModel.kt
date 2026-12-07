package com.afrina.aimuse.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.ai.BeautyAndBridalAiEngine
import com.afrina.aimuse.ai.SkinBeautyDiagnosticReport
import com.afrina.aimuse.ai.WeddingScenePreset
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.AfrinaAppDatabase
import com.afrina.aimuse.data.database.AvatarConfigEntity
import com.afrina.aimuse.data.database.BespokeCoutureDraftEntity
import com.afrina.aimuse.data.database.BridalPreviewEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.CinematicScenarioEntity
import com.afrina.aimuse.data.database.ContentProjectEntity
import com.afrina.aimuse.data.database.ConversationEntity
import com.afrina.aimuse.data.database.LessonEntity
import com.afrina.aimuse.data.database.MarketplacePackageEntity
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.data.database.MessageEntity
import com.afrina.aimuse.data.database.SalonClientEntity
import com.afrina.aimuse.data.database.SalonDirectoryEntity
import com.afrina.aimuse.data.database.SalonFinancialLedgerEntity
import com.afrina.aimuse.data.database.TaskRecordEntity
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.model.PersonalityCatalog
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.network.ExternalAutomationService
import com.afrina.aimuse.network.GitHubFileContent
import com.afrina.aimuse.network.GitHubRepoSummary
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.util.PhotoCaptureHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    FA("FA", "فارسی", true),
    EN("EN", "English", false),
    AR("AR", "العربية", true)
}

class AfrinaViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AfrinaAppDatabase.getDatabase(application).afrinaDao()
    private val aiRepo = AfrinaAiRepository()
    private val beautyBridalAi = BeautyAndBridalAiEngine()
    private val automationService = ExternalAutomationService(application)

    val connectorCredentials: Flow<ConnectorCredentials> = automationService.credentialsFlow
    val voiceProfile: Flow<UserVoiceProfile> = automationService.voiceProfileFlow
    val editionConfig: Flow<AppEditionConfig> = automationService.editionConfigFlow
    private val voiceReferenceFile = File(application.filesDir, "creator_voice_reference.m4a")
    val characters: Flow<List<AICharacterEntity>> = dao.getAllCharacters()
    val tasks: Flow<List<TaskRecordEntity>> = dao.getAllTasks()
    val contentProjects: Flow<List<ContentProjectEntity>> = dao.getAllContentProjects()
    val lessons: Flow<List<LessonEntity>> = dao.getAllLessons()
    val coutureDrafts: Flow<List<BespokeCoutureDraftEntity>> = dao.getAllCoutureDrafts()
    val cinematicScenarios: Flow<List<CinematicScenarioEntity>> = dao.getAllCinematicScenarios()
    val marketplacePackages: Flow<List<MarketplacePackageEntity>> = dao.getAllMarketplacePackages()
    val tehranSalons: Flow<List<SalonDirectoryEntity>> = dao.getAllSalons()
    val salonClients: Flow<List<SalonClientEntity>> = dao.getAllSalonClients()
    val bridalPreviews: Flow<List<BridalPreviewEntity>> = dao.getAllBridalPreviews()
    val salonFinancialLedger: Flow<List<SalonFinancialLedgerEntity>> = dao.getAllFinancialLedgerEntries()

    private val _selectedCharacterId = MutableStateFlow("eastern_muse")
    val selectedCharacterId: StateFlow<String> = _selectedCharacterId.asStateFlow()

    private val _currentConversationId = MutableStateFlow<Long?>(null)
    val currentConversationId: StateFlow<Long?> = _currentConversationId.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val chatMessages: StateFlow<List<MessageEntity>> = _chatMessages.asStateFlow()

    private val _avatarConfig = MutableStateFlow<AvatarConfigEntity?>(null)
    val avatarConfig: StateFlow<AvatarConfigEntity?> = _avatarConfig.asStateFlow()

    private val _characterMemories = MutableStateFlow<List<CharacterMemoryEntity>>(emptyList())
    val characterMemories: StateFlow<List<CharacterMemoryEntity>> = _characterMemories.asStateFlow()

    private val _connectionStatus = MutableStateFlow(AiConnectionStatus.ONLINE_GEMINI)
    val connectionStatus: StateFlow<AiConnectionStatus> = _connectionStatus.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    // Trilingual Language Engine
    private val _currentLanguage = MutableStateFlow(AppLanguage.FA)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    private val _isRtlEnabled = MutableStateFlow(true)
    val isRtlEnabled: StateFlow<Boolean> = _isRtlEnabled.asStateFlow()

    // Emotion and Audio State for Live Interaction
    private val _currentEmotion = MutableStateFlow("Inspired")
    val currentEmotion: StateFlow<String> = _currentEmotion.asStateFlow()

    private val _isAudioActive = MutableStateFlow(false)
    val isAudioActive: StateFlow<Boolean> = _isAudioActive.asStateFlow()

    // Autonomous Wardrobe Selection ("Auto-Dress") State
    private val _autoStyleEnabled = MutableStateFlow(true)
    val autoStyleEnabled: StateFlow<Boolean> = _autoStyleEnabled.asStateFlow()

    private val _autonomousStyleSummary = MutableStateFlow("")
    val autonomousStyleSummary: StateFlow<String> = _autonomousStyleSummary.asStateFlow()

    init {
        loadAvatarConfig("eastern_muse")
        loadMemories("eastern_muse")
        ensureDefaultConversations()
    }

    private fun ensureDefaultConversations() {
        viewModelScope.launch {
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

            _currentConversationId.value = easternConvId
            loadMessagesForConversation(easternConvId)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _currentLanguage.value = lang
        _isRtlEnabled.value = lang.isRtl
    }

    fun setRtlEnabled(enabled: Boolean) {
        _isRtlEnabled.value = enabled
    }

    fun selectCharacter(charId: String) {
        _selectedCharacterId.value = charId
        _currentEmotion.value = if (charId == "eastern_muse") "Inspired" else "Analytical"
        loadAvatarConfig(charId)
        loadMemories(charId)
        viewModelScope.launch {
            val convs = dao.getConversationsForCharacter(charId).firstOrNull()
            val convId = if (!convs.isNullOrEmpty()) {
                convs.first().id
            } else {
                dao.insertConversation(ConversationEntity(characterId = charId, title = "$charId Session"))
            }
            loadMessagesForConversation(convId)
        }
    }

    fun loadAvatarConfig(charId: String) {
        viewModelScope.launch {
            _avatarConfig.value = dao.getAvatarConfig(charId) ?: AvatarConfigEntity(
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
    }

    fun loadMemories(charId: String) {
        viewModelScope.launch {
            dao.getMemoriesForCharacter(charId).collect { mems ->
                _characterMemories.value = mems
            }
        }
    }

    fun addMemory(
        charId: String,
        key: String,
        value: String,
        category: String,
        tier: MemoryTier = MemoryTier.LONG_TERM,
        importance: Int = 3
    ) {
        viewModelScope.launch {
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = charId,
                    memoryKey = key,
                    memoryValue = value,
                    category = category,
                    memoryTier = tier.name,
                    importance = importance
                )
            )
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            dao.deleteMemory(id)
        }
    }

    fun updateAvatarConfig(newConfig: AvatarConfigEntity) {
        viewModelScope.launch {
            dao.insertAvatarConfig(newConfig)
            _avatarConfig.value = newConfig
        }
    }

    fun setAutoStyleEnabled(enabled: Boolean) {
        _autoStyleEnabled.value = enabled
        if (enabled) {
            letAvatarChooseStyle(_selectedCharacterId.value)
        }
    }

    // Darya & Sara autonomously choose their own outfit, accessories, hair, lenses, and setting from the curated wardrobe
    fun letAvatarChooseStyle(
        characterId: String = _selectedCharacterId.value,
        occasionHint: String = ""
    ) {
        viewModelScope.launch {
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
            val currentOutfit = _avatarConfig.value?.outfitName
            val chosen = if (occasionHint.isNotBlank()) {
                pool.firstOrNull { it.environment.contains(occasionHint, ignoreCase = true) || it.outfitName.contains(occasionHint, ignoreCase = true) }
                    ?: pool.random()
            } else {
                val alternatives = pool.filter { it.outfitName != currentOutfit }
                (alternatives.ifEmpty { pool }).random()
            }

            dao.insertAvatarConfig(chosen)
            _avatarConfig.value = chosen

            val summaryText = if (isDarya) {
                "دریا خودش انتخاب کرد: «${chosen.outfitName}» با رنگ ${chosen.outfitColor}، اکسسوری ${chosen.accessories} در لوکیشن ${chosen.environment}"
            } else {
                "سارا خودش انتخاب کرد: «${chosen.outfitName}» با رنگ ${chosen.outfitColor}، اکسسوری ${chosen.accessories} در لوکیشن ${chosen.environment}"
            }
            _autonomousStyleSummary.value = summaryText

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
        }
    }

    fun loadMessagesForConversation(convId: Long) {
        _currentConversationId.value = convId
        viewModelScope.launch {
            dao.getMessagesForConversation(convId).collect { msgs ->
                _chatMessages.value = msgs
            }
        }
    }

    fun savePreferredCallName(name: String) {
        viewModelScope.launch {
            automationService.savePreferredCallName(name)
        }
    }

    fun setCharacterPersonality(characterId: String, archetypeId: String) {
        viewModelScope.launch {
            automationService.saveCharacterPersonality(characterId, archetypeId)
        }
    }

    fun setObedientPartnerMode(enabled: Boolean) {
        viewModelScope.launch {
            automationService.saveObedientPartnerMode(enabled)
        }
    }

    fun setAutoBargeInEnabled(enabled: Boolean) {
        viewModelScope.launch {
            automationService.saveAutoBargeInEnabled(enabled)
        }
    }

    fun setTurnPatienceSeconds(seconds: Float) {
        viewModelScope.launch {
            automationService.saveTurnPatienceSeconds(seconds)
        }
    }

    fun enrollOwnerVoice(audioBytes: ByteArray) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                voiceReferenceFile.writeBytes(audioBytes)
            }
            automationService.saveVoiceEnrollment(audioBytes.size)
        }
    }

    private suspend fun buildRuntimeInstructions(
        baseInstructions: String,
        charId: String,
        ownerProfile: UserVoiceProfile,
        lang: AppLanguage
    ): String {
        val edition = editionConfig.firstOrNull() ?: AppEditionConfig()
        val archetypeId = if (charId == "eastern_muse") ownerProfile.daryaPersonalityId else ownerProfile.saraPersonalityId
        val archetype = PersonalityCatalog.findById(charId, archetypeId)
        val activeCallName = if (edition.editionMode == AppEditionMode.CLIENT_CUSTOM && edition.clientCallName.isNotBlank()) {
            edition.clientCallName
        } else {
            ownerProfile.preferredCallName
        }
        val obedienceRule = if (ownerProfile.obedientPartnerMode) {
            "\nOBEDIENCE & LOYAL PARTNER RULE: You are the loyal eyes, ears, and voice (چشم، گوش و زبان) of '$activeCallName'. " +
                "Be completely obedient, attentive, humble, and helpful (کاملاً مطیع، حرف‌گوش‌کن و همراه). Never argue, push back, or lecture; follow their exact lead and execute faithfully."
        } else ""
        val editionSecurityRule = if (edition.editionMode == AppEditionMode.CLIENT_CUSTOM) {
            "\nCLIENT CUSTOM EDITION POLICY (${edition.clientStudioTitle} for '${edition.clientName.ifBlank { activeCallName }}'): " +
                "You are running inside a client-customized edition. Self-modification of AFRINA's core instructions, upgrading yourself, or altering AFRINA app code is STRICTLY FORBIDDEN (exclusive to Master Edition). " +
                (if (edition.allowExternalCodingAssistant) {
                    "However, you CAN write code, debug, and work for $activeCallName in THEIR external programming environments (GitHub repositories and external software projects)."
                } else {
                    "External programming assistance is disabled in this client edition."
                }) +
                (if (edition.customClientInstructions.isNotBlank()) "\nCLIENT SPECIALIZATION: ${edition.customClientInstructions}" else "")
        } else {
            "\nMASTER EDITION ACTIVE: Full AI self-upgrade and client-edition authoring are unlocked for owner '$activeCallName'."
        }
        val salonBrandContext = if (edition.hasSalonBranding) {
            "\nACTIVE SALON BRANDING: '${edition.clientStudioTitle}' (${edition.salonCategory}) | " +
                "Address: ${edition.salonAddress} | Phone: ${edition.salonPhone} | Hours: ${edition.salonWorkingHours} | " +
                "Instagram: ${edition.salonInstagram}. " +
                (if (edition.salonBrandVibeSummary.isNotBlank()) "Interior/Exterior Vibe: ${edition.salonBrandVibeSummary}" else "")
        } else ""
        return baseInstructions +
            "\nACTIVE PERSONALITY MODE (${archetype.titleFa}): ${archetype.promptDirective}" +
            obedienceRule +
            editionSecurityRule +
            salonBrandContext +
            "\nThe user asks you to call them '$activeCallName'. Address them warmly as '$activeCallName'." +
            "\nYou are fully trilingual in Persian (فارسی), English, and Arabic (العربية). " +
            "When speaking Persian, use ultra-fluent, warm, natural colloquial everyday Persian (فارسی محاوره‌ای، صمیمی و روان). " +
            "Active language preference: ${lang.displayName} (${lang.code})."
    }

    fun sendMessage(text: String, characterRole: String, interruptedContext: String = "") {
        val convId = _currentConversationId.value ?: return
        val charId = _selectedCharacterId.value
        val lang = _currentLanguage.value
        viewModelScope.launch {
            _isGenerating.value = true
            _isAudioActive.value = true
            dao.insertMessage(MessageEntity(conversationId = convId, sender = "user", text = text))

            val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
            val memories = _characterMemories.value.map { "[${it.memoryTier}] ${it.memoryKey}: ${it.memoryValue}" }
            val charEntity = dao.getCharacterById(charId)
            val systemInstructions = buildRuntimeInstructions(charEntity?.systemInstructions ?: "", charId, ownerProfile, lang)
            val promptWithInterruption = if (interruptedContext.isNotBlank()) {
                "[INTERRUPTED SPEECH CONTEXT: While you were saying ($interruptedContext), ${ownerProfile.preferredCallName} spoke up. Answer/obey their interruption first, then continue your previous thought briefly if relevant.]\n\n$text"
            } else text

            val (reply, status) = aiRepo.generateResponse(
                prompt = promptWithInterruption,
                characterRole = characterRole,
                systemInstructions = systemInstructions,
                memories = memories,
                languageCode = lang.code
            )
            _connectionStatus.value = status
            _currentEmotion.value = if (charId == "eastern_muse") "Visionary" else "Decisive"
            dao.insertMessage(MessageEntity(conversationId = convId, sender = "character", text = reply))
            _isGenerating.value = false
            _isAudioActive.value = false
        }
    }

    fun sendAudioMessage(
        audioBytes: ByteArray,
        mimeType: String = "audio/wav",
        characterRole: String,
        interruptedContext: String = ""
    ) {
        val convId = _currentConversationId.value ?: return
        val charId = _selectedCharacterId.value
        val lang = _currentLanguage.value
        viewModelScope.launch {
            _isGenerating.value = true
            _isAudioActive.value = true
            dao.insertMessage(
                MessageEntity(conversationId = convId, sender = "user", text = "🎙️ پیام صوتی زنده (${audioBytes.size / 1024} KB)")
            )

            val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
            val refBytes = withContext(Dispatchers.IO) {
                if (voiceReferenceFile.exists() && voiceReferenceFile.length() in 512L..1_500_000L) {
                    voiceReferenceFile.readBytes()
                } else null
            }

            val memories = _characterMemories.value.map { "[${it.memoryTier}] ${it.memoryKey}: ${it.memoryValue}" }
            val charEntity = dao.getCharacterById(charId)
            val systemInstructions = buildRuntimeInstructions(charEntity?.systemInstructions ?: "", charId, ownerProfile, lang) +
                "\nYou are receiving a direct spoken voice recording on a live phone call from '${ownerProfile.preferredCallName}'."

            val (reply, status) = aiRepo.generateAudioResponse(
                audioBytes = audioBytes,
                mimeType = mimeType,
                characterRole = characterRole,
                systemInstructions = systemInstructions,
                memories = memories,
                languageCode = lang.code,
                referenceVoiceBytes = refBytes,
                ownerCallName = ownerProfile.preferredCallName,
                interruptedContext = interruptedContext
            )
            _connectionStatus.value = status
            _currentEmotion.value = if (charId == "eastern_muse") "Happy" else "Focused"
            dao.insertMessage(MessageEntity(conversationId = convId, sender = "character", text = reply))
            _isGenerating.value = false
            _isAudioActive.value = false
        }
    }

    // Live AI Self-Upgrade: STRICTLY exclusive to Master Edition; blocked in Client Custom Editions
    suspend fun upgradeCharacterBrain(characterId: String, upgradeRule: String): Boolean {
        if (upgradeRule.isBlank()) return false
        val edition = editionConfig.firstOrNull() ?: AppEditionConfig()
        if (!edition.effectiveCanSelfModify) {
            return false
        }
        val current = dao.getCharacterById(characterId)
        if (current != null) {
            val updated = current.copy(
                systemInstructions = "${current.systemInstructions}\n[UPGRADED CAPABILITY]: ${upgradeRule.trim()}"
            )
            dao.insertCharacter(updated)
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

    fun updateEditionConfig(config: AppEditionConfig) {
        viewModelScope.launch {
            automationService.saveEditionConfig(config)
        }
    }

    suspend fun generateClientEditionPackage(clientConfig: AppEditionConfig): Pair<String, AiConnectionStatus> {
        val currentEdition = editionConfig.firstOrNull() ?: AppEditionConfig()
        if (currentEdition.editionMode != AppEditionMode.MASTER || currentEdition.isPermanentClientLock) {
            return Pair("ساخت نسخه جدید فقط در نسخه مادر امکان‌پذیر است.", AiConnectionStatus.LOCAL_FALLBACK)
        }
        val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
        val lang = _currentLanguage.value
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
            systemInstructions = buildRuntimeInstructions(sara?.systemInstructions ?: "", "western_muse", ownerProfile, lang),
            languageCode = lang.code
        )
        return Pair(reply + "\n\n--- پیکربندی JSON نسخه مشتری ---\n" + lockedClientConfig.exportClientManifestJson(), status)
    }

    suspend fun analyzeCodeWithSara(taskDescription: String, sourceCodeOrLog: String): Pair<String, AiConnectionStatus> {
        val sara = dao.getCharacterById("western_muse")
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
            systemInstructions = sara?.systemInstructions ?: "",
            languageCode = _currentLanguage.value.code
        )
    }

    suspend fun generateSocialPost(platform: String, topic: String): Pair<String, AiConnectionStatus> {
        val charId = _selectedCharacterId.value
        val activeChar = dao.getCharacterById(charId)
        val role = if (charId == "eastern_muse") "Darya (دریا - Luxury Social Strategist)" else "Sara (سارا - Tech & AI Evangelist)"
        val prompt = "یک کپشن جذاب، صمیمی، حرفه‌ای و آماده انتشار برای $platform با موضوع زیر بنویس (همراه با هشتگ‌های مرتبط):\n$topic"
        return aiRepo.generateResponse(
            prompt = prompt,
            characterRole = role,
            systemInstructions = activeChar?.systemInstructions ?: "",
            languageCode = _currentLanguage.value.code
        )
    }

    fun saveConnectorCredentials(creds: ConnectorCredentials) {
        viewModelScope.launch {
            automationService.saveCredentials(creds)
        }
    }

    suspend fun fetchGitHubRepos(token: String): Result<List<GitHubRepoSummary>> =
        automationService.fetchRepositories(token)

    suspend fun fetchGitHubFile(token: String, repoFullName: String, filePath: String): Result<GitHubFileContent> =
        automationService.fetchRepoFile(token, repoFullName, filePath)

    suspend fun commitGitHubPatch(
        token: String,
        repoFullName: String,
        filePath: String,
        newContent: String,
        sha: String?,
        commitMessage: String,
        branch: String
    ): Result<String> = automationService.commitRepoFile(token, repoFullName, filePath, newContent, sha, commitMessage, branch)

    suspend fun sendTelegramPost(botToken: String, chatId: String, message: String): Result<String> =
        automationService.sendTelegramMessage(botToken, chatId, message)

    suspend fun publishInstagramPost(igUserId: String, accessToken: String, imageUrl: String, caption: String): Result<String> =
        automationService.publishInstagramGraphPost(igUserId, accessToken, imageUrl, caption)

    fun coordinateMultiAgentTask(title: String, assignedChoice: String, taskSummary: String) {
        viewModelScope.launch {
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
                    "$creativeReport\n\n" +
                    "$technicalReport\n" +
                    "----------------------------------------\n" +
                    "Status: Trilingual multi-agent coordination complete by Darya & Sara."

            val task = TaskRecordEntity(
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
            dao.insertTask(task)
        }
    }

    fun approveTask(taskId: Long) {
        viewModelScope.launch {
            dao.updateTaskApproval(taskId, "Completed", true)
        }
    }

    // Autonomous Sub-Agent Creation by Darya or Sara
    fun spawnAutonomousSpecialist(domain: String, specialty: String): String {
        val parent = if (_selectedCharacterId.value == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
        val newAgentName = when (domain) {
            "Arabic Copywriting" -> "Zahra (زهراء - Arabic Creative Scribe)"
            "Cinematography" -> "Kian (کیان - Fashion Cinema Director)"
            "Architecture" -> "Alex (معمار کدهای بهینه)"
            else -> "Specialist ($specialty)"
        }
        val newId = "specialist_" + System.currentTimeMillis()

        viewModelScope.launch {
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
        }
        return newAgentName
    }

    fun createNewCharacter(name: String, role: String, personality: String, style: String, voice: String, avatarType: String, instructions: String) {
        viewModelScope.launch {
            val newId = "agent_" + System.currentTimeMillis()
            dao.insertCharacter(
                AICharacterEntity(
                    id = newId,
                    name = name,
                    role = role,
                    personality = personality,
                    communicationStyle = style,
                    voiceConfig = voice,
                    avatarType = avatarType,
                    systemInstructions = instructions,
                    languages = "FA, EN, AR",
                    canSpawnSubAgents = true
                )
            )
        }
    }

    fun draftBespokeCouture(title: String, prompt: String, fabric: String, silhouette: String, palette: String, embroidery: String) {
        viewModelScope.launch {
            val description = "Bespoke Haute Couture concept curated by Darya (دریا): '$prompt'. Featuring $fabric in $silhouette lines, finished with $embroidery on $palette shades."
            dao.insertCoutureDraft(
                BespokeCoutureDraftEntity(
                    characterId = "eastern_muse",
                    title = title,
                    conceptPrompt = prompt,
                    fabricType = fabric,
                    silhouette = silhouette,
                    colorPalette = palette,
                    embroideryDetail = embroidery,
                    generatedDescription = description
                )
            )
        }
    }

    fun createCinematicScenario(title: String, genre: String, scriptFA: String, scriptEN: String, scriptAR: String, sceneDirections: String) {
        viewModelScope.launch {
            val director = if (_selectedCharacterId.value == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
            dao.insertCinematicScenario(
                CinematicScenarioEntity(
                    title = title,
                    directorCharacter = director,
                    genre = genre,
                    storyScriptFA = scriptFA,
                    storyScriptEN = scriptEN,
                    storyScriptAR = scriptAR,
                    sceneDirections = sceneDirections
                )
            )
        }
    }

    fun publishMarketplacePackage(title: String, type: String, payload: String, tags: String) {
        viewModelScope.launch {
            val author = if (_selectedCharacterId.value == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
            dao.insertMarketplacePackage(
                MarketplacePackageEntity(
                    title = title,
                    authorCharacter = author,
                    packageType = type,
                    jsonPayload = payload,
                    tags = tags
                )
            )
        }
    }

    fun createContentProject(title: String, type: String, text: String, preset: String, lang: String = "FA") {
        viewModelScope.launch {
            dao.insertContentProject(
                ContentProjectEntity(
                    title = title,
                    contentType = type,
                    contentText = text,
                    imagePreset = preset,
                    language = lang,
                    cameraAngle = "50mm Anamorphic Golden Hour",
                    cinematicDirectorNotes = "Directed by Darya & Sara: High-contrast elegance."
                )
            )
        }
    }

    fun saveLesson(
        title: String,
        category: String,
        description: String,
        content: String,
        language: String = "FA"
    ) {
        if (title.isBlank() || content.isBlank()) return
        viewModelScope.launch {
            dao.insertLesson(
                LessonEntity(
                    category = category,
                    title = title.trim(),
                    description = description.trim(),
                    content = content.trim(),
                    language = language,
                    isCompleted = false
                )
            )
        }
    }

    suspend fun teachBeautyMasterclass(
        makeupStyle: String,
        hairstyle: String,
        characterId: String = _selectedCharacterId.value
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
        val charEntity = dao.getCharacterById(characterId)
        val lang = _currentLanguage.value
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
            systemInstructions = buildRuntimeInstructions(charEntity?.systemInstructions ?: "", characterId, ownerProfile, lang),
            languageCode = lang.code
        )
        saveLesson(
            title = "آموزش آرایش و مو: $makeupStyle",
            category = "Makeup & Hairdressing",
            description = "تدریس زنده توسط ${if (characterId == "eastern_muse") "دریا" else "سارا"} • مدل مو: $hairstyle",
            content = reply,
            language = lang.code
        )
        return Pair(reply, status)
    }

    suspend fun teachLanguageLesson(
        targetLang: String,
        level: String,
        topic: String,
        characterId: String = _selectedCharacterId.value
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
        val charEntity = dao.getCharacterById(characterId)
        val lang = _currentLanguage.value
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
            systemInstructions = buildRuntimeInstructions(charEntity?.systemInstructions ?: "", characterId, ownerProfile, lang),
            languageCode = lang.code
        )
        val langCode = when {
            "عربی" in targetLang || "Arabic" in targetLang -> "AR"
            "انگلیسی" in targetLang || "English" in targetLang -> "EN"
            else -> "FA"
        }
        saveLesson(
            title = "آموزش $targetLang: $topic ($level)",
            category = "Language Teaching",
            description = "تدریس زبان توسط ${if (characterId == "eastern_muse") "دریا" else "سارا"}",
            content = reply,
            language = langCode
        )
        return Pair(reply, status)
    }

    suspend fun generateModelingCampaignAndStory(
        isStoryMode: Boolean,
        outfit: String,
        environment: String,
        topicNote: String,
        languageCode: String
    ): Pair<String, AiConnectionStatus> {
        val charId = _selectedCharacterId.value
        val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
        val charEntity = dao.getCharacterById(charId)
        val lang = AppLanguage.entries.firstOrNull { it.code == languageCode } ?: _currentLanguage.value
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
            systemInstructions = buildRuntimeInstructions(charEntity?.systemInstructions ?: "", charId, ownerProfile, lang),
            languageCode = lang.code
        )
        if (isStoryMode) {
            createCinematicScenario(
                title = topicNote.ifBlank { "داستان مد: $environment" },
                genre = "Luxury Model Story",
                scriptFA = reply,
                scriptEN = reply,
                scriptAR = reply,
                sceneDirections = "Outfit: $outfit | Location: $environment"
            )
        } else {
            createContentProject(
                title = topicNote.ifBlank { "کمپین مدلینگ: $outfit" },
                type = "Modeling Ad & Poster",
                text = reply,
                preset = environment,
                lang = lang.code
            )
        }
        return Pair(reply, status)
    }

    fun toggleLesson(id: Long, completed: Boolean) {
        viewModelScope.launch {
            dao.updateLessonStatus(id, completed)
        }
    }

    fun setEmotion(emotion: String) {
        _currentEmotion.value = emotion
    }

    // --- Hidden Tehran Salon Visitor Directory & Live On-Site Customization ---
    fun upsertSalon(salon: SalonDirectoryEntity) {
        viewModelScope.launch {
            dao.insertSalon(salon.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteSalon(salonId: Long) {
        viewModelScope.launch {
            dao.deleteSalon(salonId)
        }
    }

    fun upsertFinancialLedger(entry: SalonFinancialLedgerEntity) {
        viewModelScope.launch {
            dao.insertFinancialLedgerEntry(entry)
        }
    }

    fun deleteFinancialLedger(entryId: Long) {
        viewModelScope.launch {
            dao.deleteFinancialLedgerEntry(entryId)
        }
    }

    suspend fun customizeAppForSalonLive(
        salon: SalonDirectoryEntity,
        switchToClientEdition: Boolean,
        analyzeDecorPhotos: Boolean
    ): Result<String> {
        val context = getApplication<Application>()
        var vibeSummary = salon.brandVibeSummary

        if (analyzeDecorPhotos && (salon.exteriorPhotoUri.isNotBlank() || salon.interiorPhotoUri.isNotBlank())) {
            val extBitmap = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.decodeScaledBitmap(context, salon.exteriorPhotoUri, 896)
            }
            val intBitmap = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.decodeScaledBitmap(context, salon.interiorPhotoUri, 896)
            }
            val analysisResult = beautyBridalAi.analyzeSalonExteriorAndInterior(
                salonName = salon.name,
                category = salon.genderCategory,
                exteriorBitmap = extBitmap,
                interiorBitmap = intBitmap
            )
            extBitmap?.recycle()
            intBitmap?.recycle()
            analysisResult.onSuccess { summary ->
                vibeSummary = summary
                dao.insertSalon(salon.copy(brandVibeSummary = summary, updatedAt = System.currentTimeMillis()))
            }
        }

        val currentEdition = editionConfig.firstOrNull() ?: AppEditionConfig()
        val updatedConfig = currentEdition.copy(
            editionMode = if (switchToClientEdition) AppEditionMode.CLIENT_CUSTOM else AppEditionMode.MASTER,
            isPermanentClientLock = false,
            clientName = salon.name,
            clientStudioTitle = salon.name,
            clientCallName = "مدیریت محترم ${salon.name}",
            allowAiSelfModification = !switchToClientEdition,
            allowExternalCodingAssistant = true,
            enableBeautyAcademy = true,
            enableStoryAndModeling = true,
            enableLanguageTutor = true,
            customClientInstructions = "دستیار اختصاصی ${salon.name} (${salon.genderCategory}) در ${salon.district}. خدمات، مشاوره زیبایی، مشتری‌برگردان و پرو مجازی عروس با هویت برند این سالن هماهنگ باشد.",
            activeSalonId = salon.id,
            salonCategory = salon.genderCategory,
            salonAddress = salon.address,
            salonPhone = salon.phone,
            salonWorkingHours = salon.workingHours,
            salonEmail = salon.emailOrWebsite,
            salonInstagram = salon.instagramHandle,
            salonTelegram = salon.telegramHandle,
            salonExteriorPhotoUri = salon.exteriorPhotoUri,
            salonInteriorPhotoUri = salon.interiorPhotoUri,
            salonBrandVibeSummary = vibeSummary
        )
        automationService.saveEditionConfig(updatedConfig)
        return Result.success(
            vibeSummary.ifBlank {
                "برنامه درجا برای «${salon.name}» (${salon.district}) شخصی‌سازی و فعال شد!"
            }
        )
    }

    fun resetSalonBrandingToDefaultMaster() {
        viewModelScope.launch {
            automationService.saveEditionConfig(
                AppEditionConfig(
                    editionMode = AppEditionMode.MASTER,
                    isPermanentClientLock = false,
                    clientStudioTitle = "AFRINA AI MUSE",
                    allowAiSelfModification = true
                )
            )
        }
    }

    // --- Perfect Beauty Engine: AI Skin Diagnostics & Virtual Makeover ---
    suspend fun analyzeClientSkinAndBeauty(
        clientBitmap: Bitmap,
        genderFocus: String
    ): Result<SkinBeautyDiagnosticReport> =
        beautyBridalAi.analyzeClientSkinAndBeauty(clientBitmap, genderFocus)

    suspend fun applyVirtualSalonLook(
        clientBitmap: Bitmap,
        lookInstruction: String
    ): Result<Bitmap> =
        beautyBridalAi.applyVirtualSalonLook(clientBitmap, lookInstruction)

    // --- Virtual Bridal Gown Try-On & Wedding Hall Scene Composer ---
    suspend fun composeAndSaveBridalScene(
        primaryBitmap: Bitmap,
        optionalGroomBitmap: Bitmap?,
        gownStyle: String,
        suitStyle: String,
        scenePreset: WeddingScenePreset
    ): Result<Pair<Bitmap, String>> {
        val context = getApplication<Application>()
        val edition = editionConfig.firstOrNull() ?: AppEditionConfig()
        val result = beautyBridalAi.composeBridalWeddingScene(
            primaryCoupleOrBrideBitmap = primaryBitmap,
            optionalGroomBitmap = optionalGroomBitmap,
            gownStyle = gownStyle,
            suitStyle = suitStyle,
            scenePreset = scenePreset,
            salonBrandName = if (edition.hasSalonBranding) edition.clientStudioTitle else "Afrina Bridal Studio"
        )
        return result.mapCatching { renderedBitmap ->
            val savedUri = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.saveBitmapToInternalPng(
                    context = context,
                    bitmap = renderedBitmap,
                    folderName = "bridal_previews",
                    prefix = "bridal_${scenePreset.key}"
                )
            }.orEmpty()
            if (savedUri.isNotBlank()) {
                dao.insertBridalPreview(
                    BridalPreviewEntity(
                        brideGownStyle = gownStyle,
                        groomSuitStyle = suitStyle,
                        weddingSceneKey = scenePreset.key,
                        weddingSceneLabel = scenePreset.titleFa,
                        savedImagePath = savedUri
                    )
                )
            }
            Pair(renderedBitmap, savedUri)
        }
    }

    // --- Salon Client Retention & Win-Back ("مشتری‌برگردان و باشگاه مشتریان") ---
    fun upsertSalonClient(client: SalonClientEntity) {
        viewModelScope.launch {
            dao.insertSalonClient(client)
        }
    }

    fun deleteSalonClient(clientId: Long) {
        viewModelScope.launch {
            dao.deleteSalonClient(clientId)
        }
    }

    fun markClientVisitedToday(client: SalonClientEntity, newService: String = client.lastService) {
        viewModelScope.launch {
            dao.insertSalonClient(
                client.copy(
                    lastService = newService,
                    lastVisitMillis = System.currentTimeMillis(),
                    visitCount = client.visitCount + 1,
                    loyaltyPoints = client.loyaltyPoints + 100
                )
            )
        }
    }

    suspend fun generateWinBackOffer(
        client: SalonClientEntity,
        offerCampaign: String
    ): Pair<String, AiConnectionStatus> {
        val edition = editionConfig.firstOrNull() ?: AppEditionConfig()
        val salonTitle = if (edition.hasSalonBranding) edition.clientStudioTitle else "استودیو زیبایی آفرینا"
        val salonPhone = edition.salonPhone.ifBlank { "رزرو تلفنی سالن" }
        val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
        val charId = _selectedCharacterId.value
        val charEntity = dao.getCharacterById(charId)
        val lang = _currentLanguage.value
        val daysPassed = ((System.currentTimeMillis() - client.lastVisitMillis) / 86_400_000L).coerceAtLeast(0L)
        val prompt = """
            به عنوان مدیر ارتباط با مشتریان «$salonTitle» یک پیام دعوت بسیار محترمانه، گرم و ترغیب‌کننده برای بازگشت مشتری بنویس (حداکثر ۴ خط، آماده ارسال در پیامک/واتساپ):
            نام مشتری: ${client.fullName} (${client.gender})
            آخرین خدمت: ${client.lastService} ($daysPassed روز پیش)
            امتیاز وفاداری فعلی: ${client.loyaltyPoints}
            پیشنهاد مشتری‌برگردان: $offerCampaign
            شماره تماس رزرو: $salonPhone
            بدون کلیشه‌های ماشینی و با فارسی صمیمی و لوکس بنویس.
        """.trimIndent()
        val (reply, status) = aiRepo.generateResponse(
            prompt = prompt,
            characterRole = "Salon VIP Retention Concierge",
            systemInstructions = buildRuntimeInstructions(charEntity?.systemInstructions ?: "", charId, ownerProfile, lang),
            languageCode = lang.code
        )
        dao.insertSalonClient(client.copy(lastWinBackMessage = reply))
        return Pair(reply, status)
    }

    // --- Short Film Keyframe & Script Production ---
    suspend fun generateShortFilmKeyframe(sceneDescription: String): Result<Pair<Bitmap, String>> {
        val context = getApplication<Application>()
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
            val stream = java.io.ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, stream)
            stream.toByteArray()
        }
        return automationService.sendTelegramPhotoBytes(botToken, chatId, pngBytes, caption)
    }

    // --- Telegram Bot Builder & Live Auto-Reply Engine ---
    suspend fun verifyTelegramBot(botToken: String): Result<String> =
        automationService.verifyTelegramBot(botToken)

    suspend fun configureTelegramBotCommands(
        botToken: String,
        commands: List<Pair<String, String>>
    ): Result<String> = automationService.configureTelegramBotCommands(botToken, commands)

    suspend fun pollAndAutoReplyTelegramBot(
        botToken: String,
        offset: Long,
        botPurpose: String
    ): Result<Pair<Long, List<String>>> {
        val msgsResult = automationService.pollTelegramIncomingMessages(botToken, offset)
        return msgsResult.mapCatching { incomingList ->
            if (incomingList.isEmpty()) {
                return@mapCatching Pair(offset, emptyList())
            }
            val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
            val edition = editionConfig.firstOrNull() ?: AppEditionConfig()
            val charId = _selectedCharacterId.value
            val charEntity = dao.getCharacterById(charId)
            val lang = _currentLanguage.value
            val logs = mutableListOf<String>()
            var nextOffset = offset

            for (msg in incomingList) {
                nextOffset = maxOf(nextOffset, msg.updateId + 1L)
                val prompt = """
                    تو ربات تلگرام هوشمند «${edition.clientStudioTitle}» هستی ($botPurpose).
                    کاربر تلگرام «${msg.senderName}» این پیام را فرستاده:
                    «${msg.text}»
                    یک پاسخ کوتاه، محترمانه، دقیق و کاربردی به فارسی بنویس.
                """.trimIndent()
                val (reply, _) = aiRepo.generateResponse(
                    prompt = prompt,
                    characterRole = "Telegram AI Receptionist Bot",
                    systemInstructions = buildRuntimeInstructions(charEntity?.systemInstructions ?: "", charId, ownerProfile, lang),
                    languageCode = lang.code
                )
                val sendRes = automationService.sendTelegramMessage(botToken, msg.chatId, reply)
                logs.add("📩 ${msg.senderName}: ${msg.text}\n🤖 پاسخ ربات: $reply\n(${sendRes.getOrElse { it.message ?: "خطا" }})")
            }
            Pair(nextOffset, logs)
        }
    }

    // --- Executive Secretary: Call Answering, Negotiation, Email & SMS ---
    suspend fun generateExecutiveSecretaryAction(
        actionKind: String, // "ANSWER_CALL", "OUTBOUND_NEGOTIATION", "EMAIL", "SMS"
        counterpartyName: String,
        topicOrOffer: String
    ): Pair<String, AiConnectionStatus> {
        val ownerProfile = voiceProfile.firstOrNull() ?: UserVoiceProfile()
        val edition = editionConfig.firstOrNull() ?: AppEditionConfig()
        val charId = _selectedCharacterId.value
        val charEntity = dao.getCharacterById(charId)
        val lang = _currentLanguage.value
        val callName = edition.clientCallName.takeIf { edition.editionMode == AppEditionMode.CLIENT_CUSTOM && it.isNotBlank() }
            ?: ownerProfile.preferredCallName

        val prompt = when (actionKind) {
            "ANSWER_CALL" -> """
                تو منشی رسمی و هوشمند $callName در استودیو «${edition.clientStudioTitle}» هستی و الان به جای $callName تلفن را پاسخ می‌دهی.
                تماس‌گیرنده: ${counterpartyName.ifBlank { "مخاطب جدید" }}
                موضوع یا سوال تماس‌گیرنده: $topicOrOffer
                جملات مکالمه تلفنی واقعی را بنویس: با سلام و معرفی محترمانه خودت به عنوان منشی هوشمند $callName شروع کن، دقیق و حرفه‌ای پاسخ بده و در صورت نیاز قرار ملاقات یا یادداشت بگیر.
            """.trimIndent()
            "OUTBOUND_NEGOTIATION" -> """
                تو مذاکره‌گر ارشد و نماینده رسمی $callName هستی که به جای او تماس کاری گرفته‌ای و مذاکره می‌کنی.
                طرف مذاکره: ${counterpartyName.ifBlank { "مدیر مجموعه" }}
                هدف و پیشنهاد مذاکره: $topicOrOffer
                یک اسکریپت کامل تماس کاری و مذاکره بده شامل:
                ۱. جمله شروع قدرتمند و مودبانه روی خط تلفن
                ۲. استدلال ارزش پیشنهادی و قیمت/شرایط
                ۳. پاسخ به ۲ اعتراض احتمالی طرف مقابل (Objection Handling)
                ۴. جمله بستن قرارداد یا گرفتن قرار بعدی.
            """.trimIndent()
            "EMAIL" -> """
                به عنوان دستیار اجرایی $callName یک ایمیل کاملاً رسمی، حرفه‌ای و تاثیرگذار بنویس:
                گیرنده: ${counterpartyName.ifBlank { "همکار گرامی" }}
                موضوع: $topicOrOffer
                خط اول دقیقاً بنویس: Subject: [موضوع کوتاه و رسمی]
                سپس متن کامل ایمیل با امضای رسمی استودیو «${edition.clientStudioTitle}».
            """.trimIndent()
            else -> """
                به عنوان دستیار $callName یک پیامک (SMS) کوتاه، شیک و دقیق بنویس (حداکثر ۲۲۰ کاراکتر):
                گیرنده: ${counterpartyName.ifBlank { "مشتری/همکار گرامی" }}
                موضوع: $topicOrOffer
            """.trimIndent()
        }

        return aiRepo.generateResponse(
            prompt = prompt,
            characterRole = "Executive AI Secretary & Negotiator",
            systemInstructions = buildRuntimeInstructions(charEntity?.systemInstructions ?: "", charId, ownerProfile, lang),
            languageCode = lang.code
        )
    }

    // --- Master-Only: Live Self Face/Body/App Evolution & New Avatar Coding ---
    suspend fun evolveAvatarFaceBodyAndCode(
        characterId: String,
        visualAndBodyCommand: String,
        bodyScale: Float,
        generateNewAvatarImage: Boolean
    ): Result<Pair<String, String>> {
        val edition = editionConfig.firstOrNull() ?: AppEditionConfig()
        if (!edition.effectiveCanSelfModify) {
            return Result.failure(IllegalStateException("قفل نسخه مشتری فعال است: تغییر چهره، اندام و کدنویسی خودکار هوش مصنوعی فقط در نسخه مادر مجاز است."))
        }
        val context = getApplication<Application>()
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

        val updatedChar = currentChar.copy(
            systemInstructions = "${currentChar.systemInstructions}\n[EVOLVED VISUAL & CAPABILITY]: $visualAndBodyCommand",
            customAvatarPhotoUri = savedPortraitUri
        )
        dao.insertCharacter(updatedChar)
        val currentCfg = dao.getAvatarConfig(characterId)
        if (currentCfg != null) {
            dao.insertAvatarConfig(currentCfg.copy(presetName = "Evolved: ${visualAndBodyCommand.take(28)}"))
        }

        val (kotlinCodePatch, _) = analyzeCodeWithSara(
            taskDescription = "Generate clean Kotlin & Compose patch implementing face/body/capability evolution for ${currentChar.name}: $visualAndBodyCommand (proportionScale=${bodyScale}f)",
            sourceCodeOrLog = "Target: Character '$characterId', Visual Spec: '$visualAndBodyCommand', Body Scale: $bodyScale"
        )
        return Result.success(Pair(kotlinCodePatch, savedPortraitUri))
    }

    suspend fun codeAndSpawnLiveAvatar(
        avatarName: String,
        roleTitle: String,
        appearanceAndBodyPrompt: String,
        personalityNotes: String,
        generatePortraitImage: Boolean
    ): Result<Pair<AICharacterEntity, String>> {
        val edition = editionConfig.firstOrNull() ?: AppEditionConfig()
        if (!edition.effectiveCanSelfModify) {
            return Result.failure(IllegalStateException("ساخت و اجرای آواتار جدید با کدنویسی فقط در نسخه مادر امکان‌پذیر است."))
        }
        val context = getApplication<Application>()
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

        val (generatedCode, _) = analyzeCodeWithSara(
            taskDescription = "Write complete Kotlin Room Entity + Compose Card code for newly deployed AI Avatar '$avatarName'",
            sourceCodeOrLog = "AICharacterEntity(id=\"$newId\", name=\"$avatarName\", role=\"$roleTitle\", personality=\"$personalityNotes\")"
        )
        return Result.success(Pair(newEntity, generatedCode))
    }

    // --- Dress Darya / Sara in User-Uploaded Outfit Photo & Generate Promotional Ad Photo ---
    suspend fun dressModelInUserOutfitAndCreateAdPhoto(
        characterId: String,
        userOutfitPhotoBitmap: Bitmap,
        targetEnvironment: String,
        posterSlogan: String
    ): Result<Pair<Bitmap, String>> {
        val context = getApplication<Application>()
        val charEntity = dao.getCharacterById(characterId)
        val modelName = charEntity?.name ?: if (characterId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"

        val modelRefBitmap = withContext(Dispatchers.IO) {
            val customUri = charEntity?.customAvatarPhotoUri.orEmpty()
            val fromCustom = if (customUri.isNotBlank()) PhotoCaptureHelper.decodeScaledBitmap(context, customUri, 896) else null
            fromCustom ?: run {
                val resId = if (characterId == "eastern_muse") com.afrina.aimuse.R.drawable.img_darya_avatar else com.afrina.aimuse.R.drawable.img_sara_avatar
                android.graphics.BitmapFactory.decodeResource(context.resources, resId)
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
