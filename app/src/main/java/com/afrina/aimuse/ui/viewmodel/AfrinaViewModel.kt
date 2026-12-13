package com.afrina.aimuse.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.afrina.aimuse.ai.ActivationType
import com.afrina.aimuse.ai.AffectiveNeuralEngine
import com.afrina.aimuse.ai.AffectivePrediction
import com.afrina.aimuse.ai.AffectiveTemperamentPreset
import com.afrina.aimuse.ai.AfrinaAiRepository
import com.afrina.aimuse.ai.AiConnectionStatus
import com.afrina.aimuse.ai.BeautyAndBridalAiEngine
import com.afrina.aimuse.ai.CodePatchProposal
import com.afrina.aimuse.ai.CodingAssistantMode
import com.afrina.aimuse.ai.NeuralNetworkEngine
import com.afrina.aimuse.ai.NeuralTrainingReport
import com.afrina.aimuse.ai.NeuralTrainingSample
import com.afrina.aimuse.ai.RuntimeErrorMonitor
import com.afrina.aimuse.ai.SkinBeautyDiagnosticReport
import com.afrina.aimuse.ai.TrainedNeuralModel
import com.afrina.aimuse.ai.WeddingScenePreset
import com.afrina.aimuse.data.database.AICharacterEntity
import com.afrina.aimuse.data.database.AfrinaAppDatabase
import com.afrina.aimuse.data.database.AvatarConfigEntity
import com.afrina.aimuse.data.database.BespokeCoutureDraftEntity
import com.afrina.aimuse.data.database.BridalPreviewEntity
import com.afrina.aimuse.data.database.CharacterMemoryEntity
import com.afrina.aimuse.data.database.CinematicScenarioEntity
import com.afrina.aimuse.data.database.ContentProjectEntity
import com.afrina.aimuse.data.database.LessonEntity
import com.afrina.aimuse.data.database.MarketplacePackageEntity
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.data.database.MessageEntity
import com.afrina.aimuse.data.database.SalonClientEntity
import com.afrina.aimuse.data.database.SalonDirectoryEntity
import com.afrina.aimuse.data.database.SalonFinancialLedgerEntity
import com.afrina.aimuse.data.database.TaskRecordEntity
import com.afrina.aimuse.data.repository.AvatarAndContentRepository
import com.afrina.aimuse.data.repository.ChatAndVoiceRepository
import com.afrina.aimuse.data.repository.KonkoorGrade
import com.afrina.aimuse.data.repository.KonkoorSubject
import com.afrina.aimuse.data.repository.LanguageStudioMode
import com.afrina.aimuse.data.repository.MasterLanguageTrack
import com.afrina.aimuse.data.repository.SalonBusinessRepository
import com.afrina.aimuse.data.repository.StoryAndAcademyRepository
import com.afrina.aimuse.data.repository.StoryDirectorGenre
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.network.ExternalAutomationService
import com.afrina.aimuse.network.GitHubFileContent
import com.afrina.aimuse.network.GitHubRepoSummary
import com.afrina.aimuse.network.GitHubWorkflowRunSummary
import com.afrina.aimuse.network.UserVoiceProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    FA("FA", "فارسی", true),
    EN("EN", "English", false),
    AR("AR", "العربية", true)
}

@OptIn(ExperimentalCoroutinesApi::class)
class AfrinaViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AfrinaAppDatabase.getDatabase(application).afrinaDao()
    private val aiRepo = AfrinaAiRepository()
    private val beautyBridalAi = BeautyAndBridalAiEngine()
    private val automationService = ExternalAutomationService(application)
    private val voiceReferenceFile = File(application.filesDir, "creator_voice_reference.m4a")
    private val neuralModelsDir = File(application.filesDir, "neural_models")

    private val chatRepo = ChatAndVoiceRepository(
        dao = dao,
        aiRepo = aiRepo,
        automationService = automationService,
        voiceReferenceFile = voiceReferenceFile
    )
    private val salonRepo = SalonBusinessRepository(
        context = application,
        dao = dao,
        aiRepo = aiRepo,
        beautyBridalAi = beautyBridalAi,
        automationService = automationService
    )
    private val avatarContentRepo = AvatarAndContentRepository(
        context = application,
        dao = dao,
        aiRepo = aiRepo,
        beautyBridalAi = beautyBridalAi,
        automationService = automationService
    )
    private val storyAcademyRepo = StoryAndAcademyRepository(
        dao = dao,
        aiRepo = aiRepo,
        automationService = automationService
    )

    @Volatile
    private var dashboardGreetingPlayedThisSession = false

    fun consumeDashboardGreetingIfNeeded(): Boolean {
        if (dashboardGreetingPlayedThisSession) return false
        dashboardGreetingPlayedThisSession = true
        return true
    }

    val connectorCredentials: Flow<ConnectorCredentials> = automationService.credentialsFlow
    val voiceProfile: Flow<UserVoiceProfile> = automationService.voiceProfileFlow
    val editionConfig: Flow<AppEditionConfig> = automationService.editionConfigFlow
    val privacyConsentAccepted: Flow<Boolean> = automationService.privacyConsentFlow
    val defaultCodingRepo: Flow<Pair<String, String>> = automationService.defaultCodingRepoFlow

    private val _savedNeuralModels = MutableStateFlow<List<TrainedNeuralModel>>(emptyList())
    val savedNeuralModels: StateFlow<List<TrainedNeuralModel>> = _savedNeuralModels.asStateFlow()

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

    val chatMessages: StateFlow<List<MessageEntity>> = _currentConversationId
        .filterNotNull()
        .flatMapLatest { convId -> dao.getMessagesForConversation(convId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val characterMemories: StateFlow<List<CharacterMemoryEntity>> = _selectedCharacterId
        .flatMapLatest { charId -> dao.getMemoriesForCharacter(charId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _avatarConfig = MutableStateFlow<AvatarConfigEntity?>(null)
    val avatarConfig: StateFlow<AvatarConfigEntity?> = _avatarConfig.asStateFlow()

    private val _connectionStatus = MutableStateFlow(AiConnectionStatus.ONLINE_GEMINI)
    val connectionStatus: StateFlow<AiConnectionStatus> = _connectionStatus.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _currentLanguage = MutableStateFlow(AppLanguage.FA)
    val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    private val _isRtlEnabled = MutableStateFlow(true)
    val isRtlEnabled: StateFlow<Boolean> = _isRtlEnabled.asStateFlow()

    private val _currentEmotion = MutableStateFlow("Inspired")
    val currentEmotion: StateFlow<String> = _currentEmotion.asStateFlow()

    private val _isAudioActive = MutableStateFlow(false)
    val isAudioActive: StateFlow<Boolean> = _isAudioActive.asStateFlow()

    private val _autoStyleEnabled = MutableStateFlow(true)
    val autoStyleEnabled: StateFlow<Boolean> = _autoStyleEnabled.asStateFlow()

    private val _autonomousStyleSummary = MutableStateFlow("")
    val autonomousStyleSummary: StateFlow<String> = _autonomousStyleSummary.asStateFlow()

    init {
        loadAvatarConfig("eastern_muse")
        refreshSavedNeuralModels()
        viewModelScope.launch {
            automationService.migrateLegacyPlaintextTokensIfPresent()
            _currentConversationId.value = chatRepo.ensureDefaultConversations()
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _currentLanguage.value = lang
        _isRtlEnabled.value = lang.isRtl
    }

    fun setRtlEnabled(enabled: Boolean) {
        _isRtlEnabled.value = enabled
    }

    fun setPrivacyConsentAccepted(accepted: Boolean) {
        viewModelScope.launch {
            automationService.savePrivacyConsentAccepted(accepted)
        }
    }

    fun selectCharacter(charId: String) {
        _selectedCharacterId.value = charId
        _currentEmotion.value = if (charId == "eastern_muse") "Inspired" else "Analytical"
        loadAvatarConfig(charId)
        viewModelScope.launch {
            _currentConversationId.value = chatRepo.getOrCreateConversationId(charId)
        }
    }

    fun loadAvatarConfig(charId: String) {
        viewModelScope.launch {
            _avatarConfig.value = avatarContentRepo.getOrDefaultAvatarConfig(charId)
        }
    }

    fun loadMemories(charId: String) {
        _selectedCharacterId.value = charId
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
        viewModelScope.launch { dao.deleteMemory(id) }
    }

    fun updateAvatarConfig(newConfig: AvatarConfigEntity) {
        viewModelScope.launch {
            dao.insertAvatarConfig(newConfig)
            _avatarConfig.value = newConfig
        }
    }

    fun setAutoStyleEnabled(enabled: Boolean) {
        _autoStyleEnabled.value = enabled
        if (enabled) letAvatarChooseStyle(_selectedCharacterId.value)
    }

    fun letAvatarChooseStyle(
        characterId: String = _selectedCharacterId.value,
        occasionHint: String = ""
    ) {
        viewModelScope.launch {
            val (chosen, summary) = avatarContentRepo.chooseAutonomousStyle(
                characterId = characterId,
                currentOutfit = _avatarConfig.value?.outfitName,
                occasionHint = occasionHint
            )
            _avatarConfig.value = chosen
            _autonomousStyleSummary.value = summary
        }
    }

    fun loadMessagesForConversation(convId: Long) {
        _currentConversationId.value = convId
    }

    fun savePreferredCallName(name: String) {
        viewModelScope.launch { automationService.savePreferredCallName(name) }
    }

    fun setCharacterPersonality(characterId: String, archetypeId: String) {
        viewModelScope.launch { automationService.saveCharacterPersonality(characterId, archetypeId) }
    }

    fun setObedientPartnerMode(enabled: Boolean) {
        viewModelScope.launch { automationService.saveObedientPartnerMode(enabled) }
    }

    fun setAutoBargeInEnabled(enabled: Boolean) {
        viewModelScope.launch { automationService.saveAutoBargeInEnabled(enabled) }
    }

    fun setTurnPatienceSeconds(seconds: Float) {
        viewModelScope.launch { automationService.saveTurnPatienceSeconds(seconds) }
    }

    fun enrollOwnerVoice(audioBytes: ByteArray) {
        viewModelScope.launch { chatRepo.enrollOwnerVoice(audioBytes) }
    }

    fun sendMessage(text: String, characterRole: String, interruptedContext: String = "") {
        val convId = _currentConversationId.value ?: return
        val charId = _selectedCharacterId.value
        val lang = _currentLanguage.value
        val memoriesSnapshot = characterMemories.value
        viewModelScope.launch {
            _isGenerating.value = true
            _isAudioActive.value = true
            val (_, status) = chatRepo.sendTextMessage(
                convId = convId,
                charId = charId,
                text = text,
                characterRole = characterRole,
                allMemories = memoriesSnapshot,
                lang = lang,
                interruptedContext = interruptedContext
            )
            _connectionStatus.value = status
            _currentEmotion.value = if (charId == "eastern_muse") "Visionary" else "Decisive"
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
        val memoriesSnapshot = characterMemories.value
        viewModelScope.launch {
            _isGenerating.value = true
            _isAudioActive.value = true
            val (_, status) = chatRepo.sendAudioMessage(
                convId = convId,
                charId = charId,
                audioBytes = audioBytes,
                mimeType = mimeType,
                characterRole = characterRole,
                allMemories = memoriesSnapshot,
                lang = lang,
                interruptedContext = interruptedContext
            )
            _connectionStatus.value = status
            _currentEmotion.value = if (charId == "eastern_muse") "Happy" else "Focused"
            _isGenerating.value = false
            _isAudioActive.value = false
        }
    }

    suspend fun upgradeCharacterBrain(characterId: String, upgradeRule: String): Boolean =
        chatRepo.upgradeCharacterBrain(characterId, upgradeRule)

    fun updateEditionConfig(config: AppEditionConfig) {
        viewModelScope.launch { automationService.saveEditionConfig(config) }
    }

    suspend fun generateClientEditionPackage(clientConfig: AppEditionConfig): Pair<String, AiConnectionStatus> =
        chatRepo.generateClientEditionPackage(clientConfig, _currentLanguage.value)

    suspend fun analyzeCodeWithSara(taskDescription: String, sourceCodeOrLog: String): Pair<String, AiConnectionStatus> =
        chatRepo.analyzeCodeWithSara(taskDescription, sourceCodeOrLog, _currentLanguage.value)

    suspend fun analyzeAndProposeCodePatch(
        mode: CodingAssistantMode,
        targetFilePath: String,
        taskDescription: String,
        sourceCodeOrLog: String
    ): CodePatchProposal = chatRepo.analyzeAndProposeCodePatch(
        mode = mode,
        targetFilePath = targetFilePath,
        taskDescription = taskDescription,
        sourceCodeOrLog = sourceCodeOrLog,
        lang = _currentLanguage.value
    )

    suspend fun generateSocialPost(platform: String, topic: String): Pair<String, AiConnectionStatus> =
        avatarContentRepo.generateSocialPost(platform, topic, _selectedCharacterId.value, _currentLanguage.value)

    fun saveConnectorCredentials(creds: ConnectorCredentials) {
        viewModelScope.launch { automationService.saveCredentials(creds) }
    }

    fun saveDefaultCodingRepo(repoFullName: String, branch: String) {
        viewModelScope.launch { automationService.saveDefaultCodingRepo(repoFullName, branch) }
    }

    suspend fun fetchGitHubRepos(token: String): Result<List<GitHubRepoSummary>> =
        automationService.fetchRepositories(token)

    suspend fun fetchGitHubFile(token: String, repoFullName: String, filePath: String): Result<GitHubFileContent> =
        automationService.fetchRepoFile(token, repoFullName, filePath)

    suspend fun fetchGitHubRepoTree(token: String, repoFullName: String, branch: String): Result<List<String>> =
        automationService.fetchRepoTree(token, repoFullName, branch)

    suspend fun createGitHubBranch(
        token: String,
        repoFullName: String,
        baseBranch: String,
        newBranchName: String
    ): Result<String> = automationService.createBranch(token, repoFullName, baseBranch, newBranchName)

    suspend fun fetchGitHubWorkflowRuns(token: String, repoFullName: String): Result<List<GitHubWorkflowRunSummary>> =
        automationService.fetchWorkflowRuns(token, repoFullName)

    suspend fun commitGitHubPatch(
        token: String,
        repoFullName: String,
        filePath: String,
        newContent: String,
        sha: String?,
        commitMessage: String,
        branch: String
    ): Result<String> = automationService.commitRepoFile(token, repoFullName, filePath, newContent, sha, commitMessage, branch)

    suspend fun readRuntimeCrashLogs(): String = withContext(Dispatchers.IO) {
        RuntimeErrorMonitor.readRecentLogs(getApplication<Application>().filesDir)
    }

    fun clearRuntimeCrashLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            RuntimeErrorMonitor.clearLogs(getApplication<Application>().filesDir)
        }
    }

    fun refreshSavedNeuralModels() {
        viewModelScope.launch(Dispatchers.IO) {
            _savedNeuralModels.value = NeuralNetworkEngine.listSavedModels(neuralModelsDir)
        }
    }

    suspend fun buildAndTrainAffectiveNeuralNet(
        targetAiId: String,
        targetAiName: String,
        isInternalAfrinaTarget: Boolean,
        preset: AffectiveTemperamentPreset,
        hiddenNeurons: Int = 10,
        epochs: Int = 320,
        customSample: NeuralTrainingSample? = null
    ): Result<Pair<TrainedNeuralModel, NeuralTrainingReport>> = withContext(Dispatchers.IO) {
        val edition = automationService.editionConfigFlow.firstOrNull() ?: AppEditionConfig()
        if (isInternalAfrinaTarget && !edition.effectiveCanSelfModify) {
            return@withContext Result.failure(IllegalStateException("قفل نسخه مشتری فعال است: تغییر شبکه عاطفی خود آفرینا فقط در نسخه مادر مجاز است. برای هوش‌های مصنوعی دیگر، گزینه «هوش مصنوعی جدید/خارجی» را انتخاب کنید."))
        }
        val res = runCatching {
            AffectiveNeuralEngine.buildAndTrainForTarget(
                modelsDir = neuralModelsDir,
                targetAiId = targetAiId,
                targetAiName = targetAiName,
                preset = preset,
                hiddenNeurons = hiddenNeurons,
                epochs = epochs,
                customScenarioSample = customSample
            )
        }
        if (res.isSuccess) {
            _savedNeuralModels.value = NeuralNetworkEngine.listSavedModels(neuralModelsDir)
        }
        res
    }

    suspend fun evaluateAffectiveState(
        targetAiId: String,
        targetAiName: String,
        sampleInputText: String
    ): AffectivePrediction? = withContext(Dispatchers.IO) {
        AffectiveNeuralEngine.evaluateForCharacterOrDefault(
            modelsDir = neuralModelsDir,
            targetAiId = targetAiId,
            targetAiName = targetAiName,
            userText = sampleInputText
        )
    }

    suspend fun buildAndTrainCustomNeuralNet(
        modelId: String,
        modelName: String,
        targetRole: String,
        hiddenNeurons: Int,
        activation: ActivationType,
        epochs: Int = 300
    ): Result<Pair<TrainedNeuralModel, NeuralTrainingReport>> = withContext(Dispatchers.IO) {
        runCatching {
            val (inLabels, outAndSamples) = NeuralNetworkEngine.presetSalonChurnDataset()
            val (outLabels, samples) = outAndSamples
            val base = NeuralNetworkEngine.createModel(
                modelId = modelId,
                modelName = modelName,
                targetRole = targetRole,
                layerSizes = listOf(inLabels.size, hiddenNeurons.coerceIn(4, 24), outLabels.size),
                hiddenActivation = activation,
                outputActivation = ActivationType.SIGMOID,
                inputLabels = inLabels,
                outputLabels = outLabels
            )
            val (trained, report) = NeuralNetworkEngine.train(base, samples, epochs = epochs, learningRate = 0.09f)
            NeuralNetworkEngine.saveModelToFile(neuralModelsDir, trained)
            _savedNeuralModels.value = NeuralNetworkEngine.listSavedModels(neuralModelsDir)
            trained to report
        }
    }

    fun exportNeuralModelCode(model: TrainedNeuralModel, asPyTorch: Boolean, isAffective: Boolean): String {
        return when {
            asPyTorch -> NeuralNetworkEngine.exportPyTorchCode(model)
            isAffective -> AffectiveNeuralEngine.exportAffectiveNeuralKotlinForOtherAi(model, model.targetRole)
            else -> NeuralNetworkEngine.exportKotlinInferenceCode(model)
        }
    }

    suspend fun sendTelegramPost(botToken: String, chatId: String, message: String): Result<String> =
        automationService.sendTelegramMessage(botToken, chatId, message)

    suspend fun publishInstagramPost(igUserId: String, accessToken: String, imageUrl: String, caption: String): Result<String> =
        automationService.publishInstagramGraphPost(igUserId, accessToken, imageUrl, caption)

    fun coordinateMultiAgentTask(title: String, assignedChoice: String, taskSummary: String) {
        viewModelScope.launch { chatRepo.coordinateMultiAgentTask(title, assignedChoice, taskSummary) }
    }

    fun approveTask(taskId: Long) {
        viewModelScope.launch { dao.updateTaskApproval(taskId, "Completed", true) }
    }

    fun spawnAutonomousSpecialist(domain: String, specialty: String): String {
        val parentId = _selectedCharacterId.value
        val newAgentName = when (domain) {
            "Arabic Copywriting" -> "Zahra (زهراء - Arabic Creative Scribe)"
            "Cinematography" -> "Kian (کیان - Fashion Cinema Director)"
            "Architecture" -> "Alex (معمار کدهای بهینه)"
            else -> "Specialist ($specialty)"
        }
        viewModelScope.launch { chatRepo.spawnAutonomousSpecialist(parentId, domain, specialty) }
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

    fun saveLesson(title: String, category: String, description: String, content: String, language: String = "FA") {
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
    ): Pair<String, AiConnectionStatus> =
        avatarContentRepo.teachBeautyMasterclass(makeupStyle, hairstyle, characterId, _currentLanguage.value)

    suspend fun teachLanguageLesson(
        targetLang: String,
        level: String,
        topic: String,
        characterId: String = _selectedCharacterId.value
    ): Pair<String, AiConnectionStatus> =
        avatarContentRepo.teachLanguageLesson(targetLang, level, topic, characterId, _currentLanguage.value)

    suspend fun generateModelingCampaignAndStory(
        isStoryMode: Boolean,
        outfit: String,
        environment: String,
        topicNote: String,
        languageCode: String
    ): Pair<String, AiConnectionStatus> =
        avatarContentRepo.generateModelingCampaignAndStory(
            isStoryMode = isStoryMode,
            outfit = outfit,
            environment = environment,
            topicNote = topicNote,
            languageCode = languageCode,
            charId = _selectedCharacterId.value,
            fallbackLang = _currentLanguage.value
        )

    suspend fun generateDirectedStoryAndScreenplay(
        title: String,
        genre: StoryDirectorGenre,
        targetFormat: String,
        premise: String,
        visualMood: String,
        languageCode: String
    ): Pair<String, AiConnectionStatus> =
        storyAcademyRepo.generateDirectedStoryAndScreenplay(
            title = title,
            genre = genre,
            targetFormat = targetFormat,
            premise = premise,
            visualMood = visualMood,
            languageCode = languageCode,
            charId = _selectedCharacterId.value,
            fallbackLang = _currentLanguage.value
        )

    suspend fun generateLanguageMasterPackage(
        track: MasterLanguageTrack,
        level: String,
        topic: String,
        studioMode: LanguageStudioMode,
        characterId: String = _selectedCharacterId.value
    ): Pair<String, AiConnectionStatus> =
        storyAcademyRepo.generateLanguageMasterPackage(
            track = track,
            level = level,
            topic = topic,
            studioMode = studioMode,
            characterId = characterId,
            fallbackLang = _currentLanguage.value
        )

    suspend fun generateKonkoorStudyContent(
        subject: KonkoorSubject,
        grade: KonkoorGrade,
        topic: String,
        isVideoScript: Boolean,
        testCount: Int = 4,
        characterId: String = _selectedCharacterId.value
    ): Pair<String, AiConnectionStatus> =
        storyAcademyRepo.generateKonkoorStudyContent(
            subject = subject,
            grade = grade,
            topic = topic,
            isVideoScript = isVideoScript,
            testCount = testCount,
            characterId = characterId,
            fallbackLang = _currentLanguage.value
        )

    fun toggleLesson(id: Long, completed: Boolean) {
        viewModelScope.launch { dao.updateLessonStatus(id, completed) }
    }

    fun setEmotion(emotion: String) {
        _currentEmotion.value = emotion
    }

    fun upsertSalon(salon: SalonDirectoryEntity) {
        viewModelScope.launch { salonRepo.upsertSalon(salon) }
    }

    fun deleteSalon(salonId: Long) {
        viewModelScope.launch { salonRepo.deleteSalon(salonId) }
    }

    fun upsertFinancialLedger(entry: SalonFinancialLedgerEntity) {
        viewModelScope.launch { salonRepo.upsertFinancialLedger(entry) }
    }

    fun deleteFinancialLedger(entryId: Long) {
        viewModelScope.launch { salonRepo.deleteFinancialLedger(entryId) }
    }

    suspend fun customizeAppForSalonLive(
        salon: SalonDirectoryEntity,
        switchToClientEdition: Boolean,
        analyzeDecorPhotos: Boolean
    ): Result<String> = salonRepo.customizeAppForSalonLive(salon, switchToClientEdition, analyzeDecorPhotos)

    fun resetSalonBrandingToDefaultMaster() {
        viewModelScope.launch { salonRepo.resetSalonBrandingToDefaultMaster() }
    }

    suspend fun analyzeClientSkinAndBeauty(clientBitmap: Bitmap, genderFocus: String): Result<SkinBeautyDiagnosticReport> =
        salonRepo.analyzeClientSkinAndBeauty(clientBitmap, genderFocus)

    suspend fun applyVirtualSalonLook(clientBitmap: Bitmap, lookInstruction: String): Result<Bitmap> =
        salonRepo.applyVirtualSalonLook(clientBitmap, lookInstruction)

    suspend fun composeAndSaveBridalScene(
        primaryBitmap: Bitmap,
        optionalGroomBitmap: Bitmap?,
        gownStyle: String,
        suitStyle: String,
        scenePreset: WeddingScenePreset
    ): Result<Pair<Bitmap, String>> =
        salonRepo.composeAndSaveBridalScene(primaryBitmap, optionalGroomBitmap, gownStyle, suitStyle, scenePreset)

    fun upsertSalonClient(client: SalonClientEntity) {
        viewModelScope.launch { salonRepo.upsertSalonClient(client) }
    }

    fun deleteSalonClient(clientId: Long) {
        viewModelScope.launch { salonRepo.deleteSalonClient(clientId) }
    }

    fun markClientVisitedToday(client: SalonClientEntity, newService: String = client.lastService) {
        viewModelScope.launch { salonRepo.markClientVisitedToday(client, newService) }
    }

    suspend fun generateWinBackOffer(client: SalonClientEntity, offerCampaign: String): Pair<String, AiConnectionStatus> =
        salonRepo.generateWinBackOffer(client, offerCampaign, _selectedCharacterId.value, _currentLanguage.value)

    suspend fun generateShortFilmKeyframe(sceneDescription: String): Result<Pair<Bitmap, String>> =
        avatarContentRepo.generateShortFilmKeyframe(sceneDescription)

    suspend fun publishStoryBitmapToTelegram(botToken: String, chatId: String, bitmap: Bitmap, caption: String): Result<String> =
        avatarContentRepo.publishStoryBitmapToTelegram(botToken, chatId, bitmap, caption)

    suspend fun verifyTelegramBot(botToken: String): Result<String> =
        automationService.verifyTelegramBot(botToken)

    suspend fun configureTelegramBotCommands(botToken: String, commands: List<Pair<String, String>>): Result<String> =
        automationService.configureTelegramBotCommands(botToken, commands)

    suspend fun pollAndAutoReplyTelegramBot(botToken: String, offset: Long, botPurpose: String): Result<Pair<Long, List<String>>> =
        salonRepo.pollAndAutoReplyTelegramBot(botToken, offset, botPurpose, _selectedCharacterId.value, _currentLanguage.value)

    suspend fun generateExecutiveSecretaryAction(
        actionKind: String,
        counterpartyName: String,
        topicOrOffer: String
    ): Pair<String, AiConnectionStatus> =
        salonRepo.generateExecutiveSecretaryAction(actionKind, counterpartyName, topicOrOffer, _selectedCharacterId.value, _currentLanguage.value)

    suspend fun evolveAvatarFaceBodyAndCode(
        characterId: String,
        visualAndBodyCommand: String,
        bodyScale: Float,
        generateNewAvatarImage: Boolean
    ): Result<Pair<String, String>> =
        avatarContentRepo.evolveAvatarFaceBodyAndCode(characterId, visualAndBodyCommand, bodyScale, generateNewAvatarImage, chatRepo, _currentLanguage.value)

    suspend fun codeAndSpawnLiveAvatar(
        avatarName: String,
        roleTitle: String,
        appearanceAndBodyPrompt: String,
        personalityNotes: String,
        generatePortraitImage: Boolean
    ): Result<Pair<AICharacterEntity, String>> =
        avatarContentRepo.codeAndSpawnLiveAvatar(avatarName, roleTitle, appearanceAndBodyPrompt, personalityNotes, generatePortraitImage, chatRepo, _currentLanguage.value)

    suspend fun dressModelInUserOutfitAndCreateAdPhoto(
        characterId: String,
        userOutfitPhotoBitmap: Bitmap,
        targetEnvironment: String,
        posterSlogan: String
    ): Result<Pair<Bitmap, String>> =
        avatarContentRepo.dressModelInUserOutfitAndCreateAdPhoto(characterId, userOutfitPhotoBitmap, targetEnvironment, posterSlogan)
}
