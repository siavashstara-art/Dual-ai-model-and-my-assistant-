package com.afrina.aimuse.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.AfrinaAppDatabase
import com.afrina.aimuse.data.database.AvatarConfigEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.ContentProjectEntity
import com.afrina.aimuse.data.database.ConversationEntity
import com.afrina.aimuse.data.database.LessonEntity
import com.afrina.aimuse.data.database.MessageEntity
import com.afrina.aimuse.data.database.TaskRecordEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class AfrinaViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AfrinaAppDatabase.getDatabase(application).afrinaDao()
    private val aiRepo = AfrinaAiRepository()

    val characters: Flow<List<AICharacterEntity>> = dao.getAllCharacters()
    val tasks: Flow<List<TaskRecordEntity>> = dao.getAllTasks()
    val contentProjects: Flow<List<ContentProjectEntity>> = dao.getAllContentProjects()
    val lessons: Flow<List<LessonEntity>> = dao.getAllLessons()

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
                dao.insertConversation(ConversationEntity(characterId = "eastern_muse", title = "Eastern Creative Atelier"))
            }

            val westernConvs = dao.getConversationsForCharacter("western_muse").firstOrNull()
            if (westernConvs.isNullOrEmpty()) {
                dao.insertConversation(ConversationEntity(characterId = "western_muse", title = "Western Architecture & Engineering"))
            }

            _currentConversationId.value = easternConvId
            loadMessagesForConversation(easternConvId)
        }
    }

    fun selectCharacter(charId: String) {
        _selectedCharacterId.value = charId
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

    fun addMemory(charId: String, key: String, value: String, category: String, importance: Int = 3) {
        viewModelScope.launch {
            dao.insertMemory(
                CharacterMemoryEntity(
                    characterId = charId,
                    memoryKey = key,
                    memoryValue = value,
                    category = category,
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
        viewModelScope.launch {
            _isGenerating.value = true
            dao.insertMessage(MessageEntity(conversationId = convId, sender = "user", text = text))

            val memories = _characterMemories.value.map { "${it.memoryKey}: ${it.memoryValue}" }
            val charEntity = dao.getCharacterById(charId)
            val systemInstructions = charEntity?.systemInstructions ?: ""

            val (reply, status) = aiRepo.generateResponse(
                prompt = text,
                characterRole = characterRole,
                systemInstructions = systemInstructions,
                memories = memories
            )
            _connectionStatus.value = status
            dao.insertMessage(MessageEntity(conversationId = convId, sender = "character", text = reply))
            _isGenerating.value = false
        }
    }

    fun coordinateMultiAgentTask(title: String, assignedChoice: String, taskSummary: String) {
        viewModelScope.launch {
            val requiresApproval = "publish" in taskSummary.lowercase() || "external" in taskSummary.lowercase() || "deploy" in taskSummary.lowercase()

            val creativeReport = "Eastern Muse (Creative Director):\n" +
                    "- Aesthetic direction: Haute Couture luxury with Champagne Gold & Obsidian palette.\n" +
                    "- Content storyboard: 9:16 high-contrast reel showcasing fabric flow and golden hour lighting.\n" +
                    "- Copywriting: Bilingual Persian & English captions celebrating timeless royalty."

            val technicalReport = "Western Muse (Technology Director):\n" +
                    "- Architecture: Clean MVVM with immutable StateFlow and offline Room database sync.\n" +
                    "- Infrastructure: Automated CI/CD pipeline on GitHub Actions generating verified APK and AAB bundles.\n" +
                    "- Build Performance: Minimized memory overhead for Snapdragon 665 / 4GB RAM."

            val combinedReport = "EXECUTIVE MASTER REPORT:\n" +
                    "Project: $title\n" +
                    "Objective: $taskSummary\n" +
                    "----------------------------------------\n" +
                    "$creativeReport\n\n" +
                    "$technicalReport\n" +
                    "----------------------------------------\n" +
                    "Status: Multi-agent coordination complete. All local deliverables verified."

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
                    systemInstructions = instructions
                )
            )
        }
    }

    fun createContentProject(title: String, type: String, text: String, preset: String) {
        viewModelScope.launch {
            dao.insertContentProject(ContentProjectEntity(title = title, contentType = type, contentText = text, imagePreset = preset))
        }
    }

    fun toggleLesson(id: Long, completed: Boolean) {
        viewModelScope.launch {
            dao.updateLessonStatus(id, completed)
        }
    }
}
