package com.afrina.aimuse.network

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private val Context.connectorDataStore: DataStore<Preferences> by preferencesDataStore(name = "afrina_connectors")

data class UserVoiceProfile(
    val preferredCallName: String = "سیاوش جان",
    val isVoiceEnrolled: Boolean = false,
    val referenceSampleBytes: Int = 0,
    val enrolledAtMillis: Long = 0L,
    val daryaPersonalityId: String = "darya_royal_warm",
    val saraPersonalityId: String = "sara_loyal_engineer",
    val obedientPartnerMode: Boolean = true,
    val autoBargeInEnabled: Boolean = true,
    val turnPatienceSeconds: Float = 2.6f
)

data class ConnectorCredentials(
    val githubToken: String = "",
    val telegramBotToken: String = "",
    val telegramChatId: String = "",
    val instagramUserId: String = "",
    val instagramAccessToken: String = ""
)

data class GitHubRepoSummary(
    val fullName: String,
    val defaultBranch: String,
    val language: String,
    val description: String,
    val htmlUrl: String
)

data class GitHubFileContent(
    val path: String,
    val sha: String,
    val decodedText: String
)

data class GitHubWorkflowRunSummary(
    val id: Long,
    val name: String,
    val status: String,
    val conclusion: String,
    val branch: String,
    val htmlUrl: String,
    val failedDetails: String = ""
)

class ExternalAutomationService(
    private val context: Context,
    private val tokenStore: SecureTokenStore = SecureTokenStore(context)
) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private object Keys {
        // Legacy plaintext keys retained solely for one-time migration & deletion
        val LEGACY_GITHUB_TOKEN = stringPreferencesKey("github_token")
        val LEGACY_TELEGRAM_BOT_TOKEN = stringPreferencesKey("telegram_bot_token")
        val LEGACY_TELEGRAM_CHAT_ID = stringPreferencesKey("telegram_chat_id")
        val LEGACY_INSTAGRAM_USER_ID = stringPreferencesKey("instagram_user_id")
        val LEGACY_INSTAGRAM_ACCESS_TOKEN = stringPreferencesKey("instagram_access_token")

        val PRIVACY_CONSENT_ACCEPTED = booleanPreferencesKey("privacy_consent_accepted")
        val OWNER_CALL_NAME = stringPreferencesKey("owner_call_name")
        val VOICE_ENROLLED = booleanPreferencesKey("voice_enrolled")
        val VOICE_SAMPLE_BYTES = intPreferencesKey("voice_sample_bytes")
        val VOICE_ENROLLED_AT = longPreferencesKey("voice_enrolled_at")
        val DARYA_PERSONALITY_ID = stringPreferencesKey("darya_personality_id")
        val SARA_PERSONALITY_ID = stringPreferencesKey("sara_personality_id")
        val OBEDIENT_PARTNER_MODE = booleanPreferencesKey("obedient_partner_mode")
        val AUTO_BARGE_IN_ENABLED = booleanPreferencesKey("auto_barge_in_enabled")
        val TURN_PATIENCE_SECONDS = floatPreferencesKey("turn_patience_seconds")
        val EDITION_MODE = stringPreferencesKey("edition_mode")
        val PERMANENT_CLIENT_LOCK = booleanPreferencesKey("permanent_client_lock")
        val CLIENT_NAME = stringPreferencesKey("client_name")
        val CLIENT_STUDIO_TITLE = stringPreferencesKey("client_studio_title")
        val CLIENT_CALL_NAME = stringPreferencesKey("client_call_name")
        val ALLOW_EXTERNAL_CODING = booleanPreferencesKey("allow_external_coding")
        val ENABLE_BEAUTY_ACADEMY = booleanPreferencesKey("enable_beauty_academy")
        val ENABLE_STORY_MODELING = booleanPreferencesKey("enable_story_modeling")
        val ENABLE_LANGUAGE_TUTOR = booleanPreferencesKey("enable_language_tutor")
        val CUSTOM_CLIENT_INSTRUCTIONS = stringPreferencesKey("custom_client_instructions")
        val ACTIVE_SALON_ID = longPreferencesKey("active_salon_id")
        val SALON_CATEGORY = stringPreferencesKey("salon_category")
        val SALON_ADDRESS = stringPreferencesKey("salon_address")
        val SALON_PHONE = stringPreferencesKey("salon_phone")
        val SALON_WORKING_HOURS = stringPreferencesKey("salon_working_hours")
        val SALON_EMAIL = stringPreferencesKey("salon_email")
        val SALON_INSTAGRAM = stringPreferencesKey("salon_instagram")
        val SALON_TELEGRAM = stringPreferencesKey("salon_telegram")
        val SALON_EXTERIOR_PHOTO = stringPreferencesKey("salon_exterior_photo")
        val SALON_INTERIOR_PHOTO = stringPreferencesKey("salon_interior_photo")
        val SALON_BRAND_VIBE = stringPreferencesKey("salon_brand_vibe")
        val DEFAULT_CODING_REPO = stringPreferencesKey("default_coding_repo")
        val DEFAULT_CODING_BRANCH = stringPreferencesKey("default_coding_branch")
    }

    val defaultCodingRepoFlow: Flow<Pair<String, String>> = context.connectorDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_CODING_REPO].orEmpty() to prefs[Keys.DEFAULT_CODING_BRANCH].orEmpty().ifBlank { "main" }
    }

    suspend fun saveDefaultCodingRepo(repoFullName: String, branch: String) {
        context.connectorDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_CODING_REPO] = repoFullName.trim()
            prefs[Keys.DEFAULT_CODING_BRANCH] = branch.trim().ifBlank { "main" }
        }
    }

    val privacyConsentFlow: Flow<Boolean> = context.connectorDataStore.data.map { prefs ->
        prefs[Keys.PRIVACY_CONSENT_ACCEPTED] ?: false
    }

    suspend fun savePrivacyConsentAccepted(accepted: Boolean) {
        context.connectorDataStore.edit { prefs ->
            prefs[Keys.PRIVACY_CONSENT_ACCEPTED] = accepted
        }
    }

    val editionConfigFlow: Flow<AppEditionConfig> = context.connectorDataStore.data.map { prefs ->
        val rawMode = prefs[Keys.EDITION_MODE].orEmpty()
        val mode = if (rawMode == AppEditionMode.CLIENT_CUSTOM.name) AppEditionMode.CLIENT_CUSTOM else AppEditionMode.MASTER
        val permanent = prefs[Keys.PERMANENT_CLIENT_LOCK] ?: false
        AppEditionConfig(
            editionMode = mode,
            isPermanentClientLock = permanent,
            clientName = prefs[Keys.CLIENT_NAME].orEmpty(),
            clientStudioTitle = prefs[Keys.CLIENT_STUDIO_TITLE].orEmpty().ifBlank { "AFRINA AI MUSE" },
            clientCallName = prefs[Keys.CLIENT_CALL_NAME].orEmpty().ifBlank { "دوست عزیز" },
            allowAiSelfModification = (mode == AppEditionMode.MASTER && !permanent),
            allowExternalCodingAssistant = prefs[Keys.ALLOW_EXTERNAL_CODING] ?: true,
            enableBeautyAcademy = prefs[Keys.ENABLE_BEAUTY_ACADEMY] ?: true,
            enableStoryAndModeling = prefs[Keys.ENABLE_STORY_MODELING] ?: true,
            enableLanguageTutor = prefs[Keys.ENABLE_LANGUAGE_TUTOR] ?: true,
            customClientInstructions = prefs[Keys.CUSTOM_CLIENT_INSTRUCTIONS].orEmpty(),
            activeSalonId = prefs[Keys.ACTIVE_SALON_ID] ?: 0L,
            salonCategory = prefs[Keys.SALON_CATEGORY].orEmpty(),
            salonAddress = prefs[Keys.SALON_ADDRESS].orEmpty(),
            salonPhone = prefs[Keys.SALON_PHONE].orEmpty(),
            salonWorkingHours = prefs[Keys.SALON_WORKING_HOURS].orEmpty(),
            salonEmail = prefs[Keys.SALON_EMAIL].orEmpty(),
            salonInstagram = prefs[Keys.SALON_INSTAGRAM].orEmpty(),
            salonTelegram = prefs[Keys.SALON_TELEGRAM].orEmpty(),
            salonExteriorPhotoUri = prefs[Keys.SALON_EXTERIOR_PHOTO].orEmpty(),
            salonInteriorPhotoUri = prefs[Keys.SALON_INTERIOR_PHOTO].orEmpty(),
            salonBrandVibeSummary = prefs[Keys.SALON_BRAND_VIBE].orEmpty()
        )
    }

    suspend fun saveEditionConfig(config: AppEditionConfig) {
        context.connectorDataStore.edit { prefs ->
            val alreadyPermanent = prefs[Keys.PERMANENT_CLIENT_LOCK] ?: false
            if (alreadyPermanent) {
                // Once permanently locked for client delivery, cannot revert to MASTER or enable self-modification
                prefs[Keys.EDITION_MODE] = AppEditionMode.CLIENT_CUSTOM.name
                return@edit
            }
            prefs[Keys.EDITION_MODE] = config.editionMode.name
            prefs[Keys.PERMANENT_CLIENT_LOCK] = config.isPermanentClientLock
            prefs[Keys.CLIENT_NAME] = config.clientName.trim()
            prefs[Keys.CLIENT_STUDIO_TITLE] = config.clientStudioTitle.trim().ifBlank { "AFRINA AI MUSE" }
            prefs[Keys.CLIENT_CALL_NAME] = config.clientCallName.trim().ifBlank { "دوست عزیز" }
            prefs[Keys.ALLOW_EXTERNAL_CODING] = config.allowExternalCodingAssistant
            prefs[Keys.ENABLE_BEAUTY_ACADEMY] = config.enableBeautyAcademy
            prefs[Keys.ENABLE_STORY_MODELING] = config.enableStoryAndModeling
            prefs[Keys.ENABLE_LANGUAGE_TUTOR] = config.enableLanguageTutor
            prefs[Keys.CUSTOM_CLIENT_INSTRUCTIONS] = config.customClientInstructions.trim()
            prefs[Keys.ACTIVE_SALON_ID] = config.activeSalonId
            prefs[Keys.SALON_CATEGORY] = config.salonCategory.trim()
            prefs[Keys.SALON_ADDRESS] = config.salonAddress.trim()
            prefs[Keys.SALON_PHONE] = config.salonPhone.trim()
            prefs[Keys.SALON_WORKING_HOURS] = config.salonWorkingHours.trim()
            prefs[Keys.SALON_EMAIL] = config.salonEmail.trim()
            prefs[Keys.SALON_INSTAGRAM] = config.salonInstagram.trim()
            prefs[Keys.SALON_TELEGRAM] = config.salonTelegram.trim()
            prefs[Keys.SALON_EXTERIOR_PHOTO] = config.salonExteriorPhotoUri.trim()
            prefs[Keys.SALON_INTERIOR_PHOTO] = config.salonInteriorPhotoUri.trim()
            prefs[Keys.SALON_BRAND_VIBE] = config.salonBrandVibeSummary.trim()
        }
    }

    val voiceProfileFlow: Flow<UserVoiceProfile> = context.connectorDataStore.data.map { prefs ->
        UserVoiceProfile(
            preferredCallName = prefs[Keys.OWNER_CALL_NAME].orEmpty().ifBlank { "سیاوش جان" },
            isVoiceEnrolled = prefs[Keys.VOICE_ENROLLED] ?: false,
            referenceSampleBytes = prefs[Keys.VOICE_SAMPLE_BYTES] ?: 0,
            enrolledAtMillis = prefs[Keys.VOICE_ENROLLED_AT] ?: 0L,
            daryaPersonalityId = prefs[Keys.DARYA_PERSONALITY_ID].orEmpty().ifBlank { "darya_royal_warm" },
            saraPersonalityId = prefs[Keys.SARA_PERSONALITY_ID].orEmpty().ifBlank { "sara_loyal_engineer" },
            obedientPartnerMode = prefs[Keys.OBEDIENT_PARTNER_MODE] ?: true,
            autoBargeInEnabled = prefs[Keys.AUTO_BARGE_IN_ENABLED] ?: true,
            turnPatienceSeconds = (prefs[Keys.TURN_PATIENCE_SECONDS] ?: 2.6f).coerceIn(1.5f, 4.5f)
        )
    }

    suspend fun savePreferredCallName(callName: String) {
        context.connectorDataStore.edit { prefs ->
            prefs[Keys.OWNER_CALL_NAME] = callName.trim().ifBlank { "سیاوش جان" }
        }
    }

    suspend fun saveVoiceEnrollment(sampleBytes: Int) {
        context.connectorDataStore.edit { prefs ->
            prefs[Keys.VOICE_ENROLLED] = true
            prefs[Keys.VOICE_SAMPLE_BYTES] = sampleBytes
            prefs[Keys.VOICE_ENROLLED_AT] = System.currentTimeMillis()
        }
    }

    suspend fun saveCharacterPersonality(characterId: String, archetypeId: String) {
        context.connectorDataStore.edit { prefs ->
            if (characterId == "eastern_muse") {
                prefs[Keys.DARYA_PERSONALITY_ID] = archetypeId
            } else {
                prefs[Keys.SARA_PERSONALITY_ID] = archetypeId
            }
        }
    }

    suspend fun saveObedientPartnerMode(enabled: Boolean) {
        context.connectorDataStore.edit { prefs ->
            prefs[Keys.OBEDIENT_PARTNER_MODE] = enabled
        }
    }

    suspend fun saveAutoBargeInEnabled(enabled: Boolean) {
        context.connectorDataStore.edit { prefs ->
            prefs[Keys.AUTO_BARGE_IN_ENABLED] = enabled
        }
    }

    suspend fun saveTurnPatienceSeconds(seconds: Float) {
        context.connectorDataStore.edit { prefs ->
            prefs[Keys.TURN_PATIENCE_SECONDS] = seconds.coerceIn(1.5f, 4.5f)
        }
    }

    val credentialsFlow: Flow<ConnectorCredentials> = tokenStore.credentialsFlow

    suspend fun saveCredentials(creds: ConnectorCredentials) = withContext(Dispatchers.IO) {
        tokenStore.saveCredentials(creds)
        clearLegacyPlaintextCredentials()
    }

    suspend fun migrateLegacyPlaintextTokensIfPresent() = withContext(Dispatchers.IO) {
        val prefs = context.connectorDataStore.data.firstOrNull() ?: return@withContext
        val legacy = ConnectorCredentials(
            githubToken = prefs[Keys.LEGACY_GITHUB_TOKEN].orEmpty(),
            telegramBotToken = prefs[Keys.LEGACY_TELEGRAM_BOT_TOKEN].orEmpty(),
            telegramChatId = prefs[Keys.LEGACY_TELEGRAM_CHAT_ID].orEmpty(),
            instagramUserId = prefs[Keys.LEGACY_INSTAGRAM_USER_ID].orEmpty(),
            instagramAccessToken = prefs[Keys.LEGACY_INSTAGRAM_ACCESS_TOKEN].orEmpty()
        )
        tokenStore.migrateLegacyPlaintextIfNeeded(legacy) {
            clearLegacyPlaintextCredentials()
        }
    }

    private suspend fun clearLegacyPlaintextCredentials() {
        context.connectorDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_GITHUB_TOKEN)
            prefs.remove(Keys.LEGACY_TELEGRAM_BOT_TOKEN)
            prefs.remove(Keys.LEGACY_TELEGRAM_CHAT_ID)
            prefs.remove(Keys.LEGACY_INSTAGRAM_USER_ID)
            prefs.remove(Keys.LEGACY_INSTAGRAM_ACCESS_TOKEN)
        }
    }

    suspend fun fetchRepositories(token: String): Result<List<GitHubRepoSummary>> = withContext(Dispatchers.IO) {
        if (token.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("توکن گیت‌هاب (GitHub Personal Access Token) خالی است."))
        }
        try {
            val request = Request.Builder()
                .url("https://api.github.com/user/repos?sort=updated&per_page=15")
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای گیت‌هاب (${response.code}): ${extractMessage(bodyStr)}"))
                }
                val arr = JSONArray(bodyStr)
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            GitHubRepoSummary(
                                fullName = obj.optString("full_name"),
                                defaultBranch = obj.optString("default_branch", "main"),
                                language = obj.optString("language", "Kotlin"),
                                description = obj.optString("description", ""),
                                htmlUrl = obj.optString("html_url")
                            )
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRepoFile(
        token: String,
        repoFullName: String,
        filePath: String
    ): Result<GitHubFileContent> = withContext(Dispatchers.IO) {
        if (token.isBlank() || repoFullName.isBlank() || filePath.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("توکن، نام مخزن و مسیر فایل باید مشخص باشند."))
        }
        try {
            val cleanPath = filePath.trimStart('/')
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/contents/$cleanPath")
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("فایل پیدا نشد (${response.code}): ${extractMessage(bodyStr)}"))
                }
                val obj = JSONObject(bodyStr)
                val encoded = obj.optString("content").replace("\n", "").replace("\r", "")
                val decodedBytes = Base64.decode(encoded, Base64.DEFAULT)
                val decodedText = String(decodedBytes, Charsets.UTF_8)
                Result.success(
                    GitHubFileContent(
                        path = obj.optString("path", cleanPath),
                        sha = obj.optString("sha"),
                        decodedText = decodedText
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun commitRepoFile(
        token: String,
        repoFullName: String,
        filePath: String,
        newContent: String,
        sha: String?,
        commitMessage: String,
        branch: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (token.isBlank() || repoFullName.isBlank() || filePath.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("اطلاعات مخزن گیت‌هاب ناقص است."))
        }
        try {
            val cleanPath = filePath.trimStart('/')
            val encodedBase64 = Base64.encodeToString(newContent.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val jsonBody = JSONObject().apply {
                put("message", commitMessage.ifBlank { "AI Muse self-upgrade / bug fix via Sara" })
                put("content", encodedBase64)
                put("branch", branch.ifBlank { "main" })
                if (!sha.isNullOrBlank()) {
                    put("sha", sha)
                }
            }

            val request = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/contents/$cleanPath")
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .put(jsonBody.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای کامیت در گیت‌هاب (${response.code}): ${extractMessage(bodyStr)}"))
                }
                val commitUrl = JSONObject(bodyStr).optJSONObject("commit")?.optString("html_url").orEmpty()
                Result.success(commitUrl.ifBlank { "کامیت با موفقیت ثبت شد!" })
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchRepoTree(
        token: String,
        repoFullName: String,
        branch: String
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (token.isBlank() || repoFullName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("توکن و نام مخزن برای مرور فایل‌ها لازم است."))
        }
        try {
            val targetBranch = branch.ifBlank { "main" }
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/git/trees/$targetBranch?recursive=1")
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای دریافت ساختار فایل‌ها (${response.code}): ${extractMessage(bodyStr)}"))
                }
                val treeArr = JSONObject(bodyStr).optJSONArray("tree") ?: JSONArray()
                val allowedExts = listOf(".kt", ".kts", ".xml", ".yml", ".yaml", ".json", ".py", ".md", ".pro")
                val files = buildList {
                    for (i in 0 until treeArr.length()) {
                        val item = treeArr.optJSONObject(i) ?: continue
                        if (item.optString("type") == "blob") {
                            val p = item.optString("path")
                            if (allowedExts.any { ext -> p.endsWith(ext, ignoreCase = true) }) {
                                add(p)
                            }
                        }
                    }
                }.take(120)
                Result.success(files)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createBranch(
        token: String,
        repoFullName: String,
        baseBranch: String,
        newBranchName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (token.isBlank() || repoFullName.isBlank() || newBranchName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("نام شاخه جدید و مخزن باید مشخص باشند."))
        }
        try {
            val baseRefReq = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/git/ref/heads/${baseBranch.ifBlank { "main" }}")
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .get()
                .build()
            val baseSha = client.newCall(baseRefReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("شاخه پایه پیدا نشد (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                JSONObject(bodyStr).optJSONObject("object")?.optString("sha").orEmpty()
            }
            if (baseSha.isBlank()) {
                return@withContext Result.failure(RuntimeException("شناسه SHA شاخه پایه دریافت نشد."))
            }

            val cleanNewBranch = newBranchName.trim().replace(" ", "-")
            val bodyJson = JSONObject().apply {
                put("ref", "refs/heads/$cleanNewBranch")
                put("sha", baseSha)
            }
            val createReq = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/git/refs")
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(createReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای ساخت شاخه (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                Result.success(cleanNewBranch)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchWorkflowRuns(
        token: String,
        repoFullName: String
    ): Result<List<GitHubWorkflowRunSummary>> = withContext(Dispatchers.IO) {
        if (token.isBlank() || repoFullName.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("توکن و نام مخزن برای بررسی CI لازم است."))
        }
        try {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/actions/runs?per_page=5")
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای دریافت GitHub Actions (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                val runsArr = JSONObject(bodyStr).optJSONArray("workflow_runs") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until runsArr.length()) {
                        val r = runsArr.optJSONObject(i) ?: continue
                        val runId = r.optLong("id")
                        val conclusion = r.optString("conclusion", r.optString("status", "unknown"))
                        val failedInfo = if (conclusion == "failure") {
                            fetchFailedJobsSummarySync(token, repoFullName, runId)
                        } else ""
                        add(
                            GitHubWorkflowRunSummary(
                                id = runId,
                                name = r.optString("name", "CI Build"),
                                status = r.optString("status", "unknown"),
                                conclusion = conclusion,
                                branch = r.optString("head_branch", "main"),
                                htmlUrl = r.optString("html_url"),
                                failedDetails = failedInfo
                            )
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchFailedJobsSummarySync(token: String, repoFullName: String, runId: Long): String {
        return try {
            val req = Request.Builder()
                .url("https://api.github.com/repos/$repoFullName/actions/runs/$runId/jobs")
                .addHeader("Authorization", "Bearer ${token.trim()}")
                .addHeader("Accept", "application/vnd.github+json")
                .addHeader("X-GitHub-Api-Version", "2022-11-28")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return ""
                val jobsArr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("jobs") ?: return ""
                buildString {
                    for (j in 0 until jobsArr.length()) {
                        val job = jobsArr.optJSONObject(j) ?: continue
                        if (job.optString("conclusion") == "failure") {
                            append("Job '${job.optString("name")}' failed at steps: ")
                            val steps = job.optJSONArray("steps") ?: JSONArray()
                            val failedSteps = buildList {
                                for (s in 0 until steps.length()) {
                                    val st = steps.optJSONObject(s) ?: continue
                                    if (st.optString("conclusion") == "failure") {
                                        add(st.optString("name"))
                                    }
                                }
                            }
                            append(failedSteps.joinToString(", ").ifBlank { "build/test step" })
                        }
                    }
                }
            }
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun sendTelegramMessage(
        botToken: String,
        chatId: String,
        messageText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (botToken.isBlank() || chatId.isBlank() || messageText.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("توکن ربات تلگرام، آیدی چت/کانال و متن پیام را وارد کنید."))
        }
        try {
            val payload = JSONObject().apply {
                put("chat_id", chatId.trim())
                put("text", messageText)
            }
            val request = Request.Builder()
                .url("https://api.telegram.org/bot${botToken.trim()}/sendMessage")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای تلگرام (${response.code}): ${extractMessage(bodyStr)}"))
                }
                Result.success("پست با موفقیت توسط هوش مصنوعی به تلگرام ارسال شد!")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun publishInstagramGraphPost(
        igUserId: String,
        accessToken: String,
        imageUrl: String,
        caption: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (igUserId.isBlank() || accessToken.isBlank() || imageUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("شناسه اکانت اینستاگرام، توکن Graph API و لینک عکس عمومی (HTTPS) لازم است."))
        }
        try {
            val createMediaBody = JSONObject().apply {
                put("image_url", imageUrl.trim())
                put("caption", caption)
                put("access_token", accessToken.trim())
            }
            val createReq = Request.Builder()
                .url("https://graph.facebook.com/v20.0/${igUserId.trim()}/media")
                .post(createMediaBody.toString().toRequestBody(jsonMediaType))
                .build()

            val containerId = client.newCall(createReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای ایجاد مدیا در اینستاگرام (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                JSONObject(bodyStr).optString("id")
            }

            if (containerId.isBlank()) {
                return@withContext Result.failure(RuntimeException("شناسه مدیا از اینستاگرام دریافت نشد."))
            }

            val publishBody = JSONObject().apply {
                put("creation_id", containerId)
                put("access_token", accessToken.trim())
            }
            val publishReq = Request.Builder()
                .url("https://graph.facebook.com/v20.0/${igUserId.trim()}/media_publish")
                .post(publishBody.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(publishReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای انتشار در اینستاگرام (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                Result.success("پست با موفقیت در اینستاگرام منتشر شد (شناسه: ${JSONObject(bodyStr).optString("id")})")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyTelegramBot(botToken: String): Result<String> = withContext(Dispatchers.IO) {
        if (botToken.isBlank()) return@withContext Result.failure(IllegalArgumentException("توکن ربات تلگرام را وارد کنید."))
        try {
            val request = Request.Builder()
                .url("https://api.telegram.org/bot${botToken.trim()}/getMe")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای تایید ربات (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                val result = JSONObject(bodyStr).optJSONObject("result")
                val username = result?.optString("username").orEmpty()
                val firstName = result?.optString("first_name").orEmpty()
                Result.success("ربات «$firstName» (@$username) با موفقیت متصل شد!")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun configureTelegramBotCommands(
        botToken: String,
        commands: List<Pair<String, String>>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (botToken.isBlank()) return@withContext Result.failure(IllegalArgumentException("توکن ربات تلگرام خالی است."))
        try {
            val cmdArr = JSONArray().apply {
                commands.forEach { (cmd, desc) ->
                    put(JSONObject().apply {
                        put("command", cmd.lowercase().trimStart('/'))
                        put("description", desc)
                    })
                }
            }
            val payload = JSONObject().apply { put("commands", cmdArr) }
            val request = Request.Builder()
                .url("https://api.telegram.org/bot${botToken.trim()}/setMyCommands")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطا در تنظیم منوی ربات (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                Result.success("منو و دستورات هوشمند ربات در تلگرام ثبت شدند!")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    data class TelegramIncomingMsg(
        val updateId: Long,
        val chatId: String,
        val senderName: String,
        val text: String
    )

    suspend fun pollTelegramIncomingMessages(
        botToken: String,
        offset: Long
    ): Result<List<TelegramIncomingMsg>> = withContext(Dispatchers.IO) {
        if (botToken.isBlank()) return@withContext Result.failure(IllegalArgumentException("توکن ربات تلگرام خالی است."))
        try {
            val request = Request.Builder()
                .url("https://api.telegram.org/bot${botToken.trim()}/getUpdates?offset=$offset&limit=10")
                .get()
                .build()
            client.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطا در دریافت پیام‌های ربات (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                val arr = JSONObject(bodyStr).optJSONArray("result") ?: JSONArray()
                val msgs = buildList {
                    for (i in 0 until arr.length()) {
                        val upd = arr.optJSONObject(i) ?: continue
                        val msg = upd.optJSONObject("message") ?: continue
                        val chatObj = msg.optJSONObject("chat") ?: continue
                        val text = msg.optString("text")
                        if (text.isNotBlank()) {
                            val sender = msg.optJSONObject("from")?.optString("first_name").orEmpty().ifBlank { "مشتری تلگرام" }
                            add(
                                TelegramIncomingMsg(
                                    updateId = upd.optLong("update_id"),
                                    chatId = chatObj.optLong("id").toString(),
                                    senderName = sender,
                                    text = text
                                )
                            )
                        }
                    }
                }
                Result.success(msgs)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendTelegramPhotoBytes(
        botToken: String,
        chatId: String,
        pngBytes: ByteArray,
        caption: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (botToken.isBlank() || chatId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("توکن ربات و Chat ID برای ارسال تصویر لازم است."))
        }
        try {
            val multipart = okhttp3.MultipartBody.Builder()
                .setType(okhttp3.MultipartBody.FORM)
                .addFormDataPart("chat_id", chatId.trim())
                .addFormDataPart("caption", caption.take(900))
                .addFormDataPart(
                    "photo",
                    "afrina_story.png",
                    pngBytes.toRequestBody("image/png".toMediaType())
                )
                .build()

            val request = Request.Builder()
                .url("https://api.telegram.org/bot${botToken.trim()}/sendPhoto")
                .post(multipart)
                .build()

            client.newCall(request).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(RuntimeException("خطای ارسال عکس در تلگرام (${resp.code}): ${extractMessage(bodyStr)}"))
                }
                Result.success("تصویر/استوری با موفقیت در کانال یا چت تلگرام منتشر شد!")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractMessage(raw: String): String {
        return try {
            val json = JSONObject(raw)
            json.optString("message").ifBlank {
                json.optString("description").ifBlank {
                    json.optJSONObject("error")?.optString("message").orEmpty().ifBlank { raw.take(140) }
                }
            }
        } catch (_: Exception) {
            raw.take(140)
        }
    }
}
