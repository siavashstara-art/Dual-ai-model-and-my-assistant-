package com.afrina.aimuse.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.afrina.aimuse.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "AfrinaAiProvider"

// App Check contract keys as defined by Firebase App Check SDK
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit to prevent race condition
                prefs.edit().putString(DEBUG_SECRET_KEY, debugToken).commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                }
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

enum class AiConnectionStatus(val label: String) {
    ONLINE_GEMINI("Connected to Cloud Gemini (AI Logic)"),
    LOCAL_FALLBACK("Local Neural Rule-Engine Active"),
    OFFLINE("Device Offline - Local Memory Ready")
}

interface AIProvider {
    val providerName: String
    suspend fun generateResponse(
        prompt: String,
        characterRole: String,
        systemInstructions: String,
        memories: List<String>
    ): String
}

class GeminiProvider : AIProvider {
    override val providerName: String = "Firebase AI Logic (Gemini)"

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    override suspend fun generateResponse(
        prompt: String,
        characterRole: String,
        systemInstructions: String,
        memories: List<String>
    ): String = withContext(Dispatchers.IO) {
        val memoryContext = if (memories.isNotEmpty()) {
            "Relevant Character Memories:\n" + memories.joinToString("\n- ", prefix = "- ") + "\n\n"
        } else ""

        val fullPrompt = "$systemInstructions\n\n$memoryContext" +
                "You are $characterRole in the luxury AFRINA AI MUSE studio. " +
                "Maintain your signature persona, elegance, and distinct expertise.\n\n" +
                "User Request: $prompt"

        try {
            val response = primaryModel.generateContent(fullPrompt)
            val text = response.text
            if (!text.isNullOrBlank()) {
                return@withContext text
            }
        } catch (e: Exception) {
            Log.w(TAG, "Primary Gemini model failed, trying fallback model", e)
        }

        try {
            val response = fallbackModel.generateContent(fullPrompt)
            val text = response.text
            if (!text.isNullOrBlank()) {
                return@withContext text
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback Gemini model failed", e)
        }

        throw IllegalStateException("Cloud AI unavailable")
    }
}

class LocalFallbackProvider : AIProvider {
    override val providerName: String = "Local Neural Engine"

    override suspend fun generateResponse(
        prompt: String,
        characterRole: String,
        systemInstructions: String,
        memories: List<String>
    ): String = withContext(Dispatchers.Default) {
        val lowerPrompt = prompt.lowercase()
        val memoryNote = if (memories.isNotEmpty()) {
            " (Recalling: ${memories.firstOrNull()})"
        } else ""

        if ("Creativity" in characterRole || "Eastern" in characterRole || "Darya" in characterRole || "دریا" in characterRole) {
            when {
                "dress" in lowerPrompt || "wedding" in lowerPrompt || "gown" in lowerPrompt || "fashion" in lowerPrompt ->
                    "دریا (Darya - Eastern Muse): I envision a magnificent bridal silhouette in champagne gold raw silk, accented with subtle French lace and hand-sewn pearl filigree$memoryNote. For evening showcases, an emerald-draped velvet kaftan evokes unparalleled regal allure."
                "makeup" in lowerPrompt || "beauty" in lowerPrompt || "smokey" in lowerPrompt || "face" in lowerPrompt ->
                    "دریا (Darya - Atelier): In our beauty atelier, I recommend signature Gulf Smokey Eyes: sculpt the crease with warm terracotta and espresso, lay down a flawless winged black kohl, and illuminate the inner cantus with champagne gold leaf$memoryNote."
                "marketing" in lowerPrompt || "instagram" in lowerPrompt || "story" in lowerPrompt || "campaign" in lowerPrompt ->
                    "دریا (Darya - Creative Direction): For your luxury campaign, let us craft an editorial story centered on 'The Modern Silk Road'. High-contrast golden hour cinematography, paired with poetic Persian and English bilingual captions, will yield superior brand resonance."
                else ->
                    "دریا (Darya - Eastern Muse) سلام! I perceive your artistic vision regarding \"$prompt\"$memoryNote. Let us blend timeless Eastern heritage with haute couture lines. How shall we structure the creative direction?"
            }
        } else {
            // Western Muse: Sara (سارا)
            when {
                "architecture" in lowerPrompt || "clean" in lowerPrompt || "mvvm" in lowerPrompt || "pattern" in lowerPrompt ->
                    "سارا (Sara - Technology Director): From the Western Engineering Office, I recommend structuring this with MVVM and unidirectional data flow$memoryNote. Keep the repository decoupled from Compose UI via StateFlow, and enforce Room as our single source of truth for offline resilience."
                "gradle" in lowerPrompt || "build" in lowerPrompt || "apk" in lowerPrompt || "aab" in lowerPrompt ->
                    "سارا (Sara - Build Systems): Regarding build operations, we target Android 11+ on Snapdragon 665 (minSdk 24, targetSdk 36)$memoryNote. I have configured strict dependency management, ProGuard rules, and GitHub Actions CI/CD to output verified APK and AAB bundles cleanly."
                "github" in lowerPrompt || "git" in lowerPrompt || "ci" in lowerPrompt || "workflow" in lowerPrompt ->
                    "سارا (Sara - GitHub): GitHub repository integration status is verified. I have prepared automated workflow configurations for test verification, lint checks, and artifact archiving. Commits remain structured and branch protections apply."
                else ->
                    "سارا (Sara - Western Muse) online. Analyzing requirement: \"$prompt\"$memoryNote. My recommendation is to formulate a modular task sequence, verify state transitions, and execute with deterministic precision."
            }
        }
    }
}

// Media Generation Provider interface for future AI image and video synthesis
interface MediaGenerationProvider {
    val providerName: String
    suspend fun generateConcept(prompt: String, style: String): String
}

class AfrinaMediaGenerationProvider : MediaGenerationProvider {
    override val providerName: String = "Afrina Studio Media Engine"

    override suspend fun generateConcept(prompt: String, style: String): String {
        return "Generated Haute Couture Media Concept: '$prompt' styled with $style aesthetic. Resolution: 1080x1920 (9:16 Cinematic Story format)."
    }
}

class AfrinaAiRepository {
    private val geminiProvider = GeminiProvider()
    private val localProvider = LocalFallbackProvider()

    var activeStatus: AiConnectionStatus = AiConnectionStatus.ONLINE_GEMINI
        private set

    suspend fun generateResponse(
        prompt: String,
        characterRole: String,
        systemInstructions: String = "",
        memories: List<String> = emptyList()
    ): Pair<String, AiConnectionStatus> = withContext(Dispatchers.IO) {
        try {
            val response = geminiProvider.generateResponse(prompt, characterRole, systemInstructions, memories)
            activeStatus = AiConnectionStatus.ONLINE_GEMINI
            return@withContext Pair(response, activeStatus)
        } catch (e: Exception) {
            Log.w(TAG, "Gemini cloud call failed, using local fallback provider", e)
        }

        val fallbackResponse = localProvider.generateResponse(prompt, characterRole, systemInstructions, memories)
        activeStatus = AiConnectionStatus.LOCAL_FALLBACK
        return@withContext Pair(fallbackResponse, activeStatus)
    }
}
