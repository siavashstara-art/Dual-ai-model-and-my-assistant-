package com.afrina.aimuse.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.AfrinaAppDatabase
import com.afrina.aimuse.data.database.AvatarConfigEntity
import com.afrina.aimuse.data.database.BespokeCoutureDraftEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.CinematicScenarioEntity
import com.afrina.aimuse.data.database.ContentProjectEntity
import com.afrina.aimuse.data.database.ConversationEntity
import com.afrina.aimuse.data.database.LessonEntity
import com.afrina.aimuse.data.database.MarketplacePackageEntity
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.data.database.MessageEntity
import com.afrina.aimuse.data.database.TaskRecordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    FA("FA", "فارسی", true),
    EN("EN", "English", false),
    AR("AR", "العربية", true)
}

class AfrinaViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AfrinaAppDatabase.getDatabase(application).afrinaDao()
    private val aiRepo = AfrinaAiRepository()

    val characters: Flow<List<AICharacterEntity>> = dao.getAllCharacters()
    val tasks: Flow<List<TaskRecordEntity>> = dao.getAllTasks()
    val contentProjects: Flow<List<ContentProjectEntity>> = dao.getAllContentProjects()
    val lessons: Flow<List<LessonEntity>> = dao.getAllLessons()
    val coutureDrafts: Flow<List<BespokeCoutureDraftEntity>> = dao.getAllCoutureDrafts()
    val cinematicScenarios: Flow<List<CinematicScenarioEntity>> = dao.getAllCinematicScenarios()
    val marketplacePackages: Flow<List<MarketplacePackageEntity>> = dao.getAllMarketplacePackages()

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

    fun loadMessagesForConversation(convId: Long) {
        _currentConversationId.value = convId
        viewModelScope.launch {
            dao.getMessagesForConversation(convId).collect { msgs ->
                _chatMessages.value = msgs
            }
        }
    }

    fun sendMessage(text: String, characterRole: String) {
        val convId = _currentConversationId.value ?: return
        val charId = _selectedCharacterId.value
        val lang = _currentLanguage.value
        viewModelScope.launch {
            _isGenerating.value = true
            _isAudioActive.value = true
            dao.insertMessage(MessageEntity(conversationId = convId, sender = "user", text = text))

            val memories = _characterMemories.value.map { "[${it.memoryTier}] ${it.memoryKey}: ${it.memoryValue}" }
            val charEntity = dao.getCharacterById(charId)
            val systemInstructions = (charEntity?.systemInstructions ?: "") +
                    "\nYou are fully trilingual in Persian (فارسی), English, and Arabic (العربية). " +
                    "When speaking Persian, use ultra-fluent, warm, natural colloquial everyday Persian (فارسی محاوره‌ای، صمیمی و روان). " +
                    "Active language preference: ${lang.displayName} (${lang.code})."

            val (reply, status) = aiRepo.generateResponse(
                prompt = text,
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

    fun toggleLesson(id: Long, completed: Boolean) {
        viewModelScope.launch {
            dao.updateLessonStatus(id, completed)
        }
    }

    fun setEmotion(emotion: String) {
        _currentEmotion.value = emotion
    }
}
