package com.afrina.aimuse.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.afrina.aimuse.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "AfrinaAiProvider"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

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
        memories: List<String>,
        languageCode: String = "FA"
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

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    override suspend fun generateResponse(
        prompt: String,
        characterRole: String,
        systemInstructions: String,
        memories: List<String>,
        languageCode: String
    ): String = withContext(Dispatchers.IO) {
        val memoryContext = if (memories.isNotEmpty()) {
            "Relevant Character Memories:\n" + memories.joinToString("\n- ", prefix = "- ") + "\n\n"
        } else ""

        val styleRule = when (languageCode) {
            "FA" -> "CRITICAL PERSIAN TONE RULE: When speaking Persian (فارسی), speak in warm, natural, ultra-fluent colloquial everyday Tehrani Persian (فارسی محاوره‌ای، صمیمی و روان مثل گفت‌وگوی طبیعی روزمره، با افعالی مثل می‌تونم، بریم، قشنگه، بذار، حتماً، عزیزم) — NEVER use stiff, robotic, or literal bookish translations."
            "AR" -> "CRITICAL ARABIC TONE RULE: Speak eloquent, natural, warm modern Gulf/MSA Arabic tailored to luxury fashion and technology."
            else -> "Respond in polished, natural, articulate English matching your executive persona."
        }

        val fullPrompt = "$systemInstructions\n$styleRule\n\n$memoryContext" +
                "You are $characterRole in the luxury AFRINA AI MUSE studio. " +
                "Maintain your signature persona, warmth, elegance, and distinct expertise.\n\n" +
                "User Request: $prompt"

        var shouldFallback = false
        try {
            val response = withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContent(fullPrompt)
            }
            val text = response.text
            if (!text.isNullOrBlank()) {
                return@withContext text
            }
            shouldFallback = true
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; trying fallback", e)
            shouldFallback = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Primary Gemini model failed with non-transient error", e)
                throw e
            }
            Log.w(TAG, "Primary Gemini model hit transient error; trying fallback", e)
            shouldFallback = true
        }

        if (shouldFallback) {
            try {
                val response = withTimeout(FALLBACK_TIMEOUT_MS) {
                    fallbackModel.generateContent(fullPrompt)
                }
                val text = response.text
                if (!text.isNullOrBlank()) {
                    return@withContext text
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.e(TAG, "Fallback Gemini model timed out", e)
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Fallback Gemini model failed", e)
                throw e
            }
        }

        throw IllegalStateException("Cloud AI unavailable")
    }

    suspend fun generateAudioResponse(
        audioBytes: ByteArray,
        mimeType: String,
        characterRole: String,
        systemInstructions: String,
        memories: List<String>,
        languageCode: String,
        referenceVoiceBytes: ByteArray? = null,
        ownerCallName: String = "سیاوش جان",
        interruptedContext: String = ""
    ): String = withContext(Dispatchers.IO) {
        val memoryContext = if (memories.isNotEmpty()) {
            "Relevant Character Memories:\n" + memories.joinToString("\n- ", prefix = "- ") + "\n\n"
        } else ""

        val styleRule = when (languageCode) {
            "FA" -> "Listen carefully to the user's Persian voice clip and reply naturally in ultra-fluent, warm colloquial Tehrani Persian (فارسی محاوره‌ای و صمیمی) in 2-4 concise spoken sentences. Address the owner warmly as '$ownerCallName'."
            "AR" -> "Listen carefully to the user's Arabic voice clip and reply warmly in 2-4 concise spoken sentences. Address the owner warmly as '$ownerCallName'."
            else -> "Listen carefully to the user's voice clip and reply naturally in 2-4 concise spoken sentences. Address the owner warmly as '$ownerCallName'."
        }

        val referenceMimeType = if (referenceVoiceBytes != null &&
            referenceVoiceBytes.size >= 4 &&
            referenceVoiceBytes[0] == 'R'.code.toByte() &&
            referenceVoiceBytes[1] == 'I'.code.toByte() &&
            referenceVoiceBytes[2] == 'F'.code.toByte() &&
            referenceVoiceBytes[3] == 'F'.code.toByte()
        ) {
            "audio/wav"
        } else {
            "audio/mp4"
        }

        val interruptionRule = if (interruptedContext.isNotBlank()) {
            "\nINTERRUPTION & CONTINUATION RULE: $ownerCallName started speaking while you were talking ($interruptedContext). " +
                "First, listen attentively and answer or obey what $ownerCallName just said; then, smoothly pick up or finish your previous thought if it's still helpful.\n"
        } else ""

        val audioPrompt = content {
            if (referenceVoiceBytes != null && referenceVoiceBytes.isNotEmpty()) {
                inlineData(referenceVoiceBytes, referenceMimeType)
                text("Reference Voice Sample #1 belongs to your creator & primary owner '$ownerCallName'.")
            }
            inlineData(audioBytes, mimeType)
            text(
                "$systemInstructions\n$styleRule$interruptionRule\n\n$memoryContext" +
                    (if (referenceVoiceBytes != null) {
                        "Compare Voice Clip #2 against Reference Voice Sample #1. Briefly confirm naturally if it sounds like '$ownerCallName' (or welcome guest politely if clearly different) and obey/respond directly to what was spoken."
                    } else {
                        "You are $characterRole on a live voice/video call inside AFRINA AI MUSE. Listen carefully, obey, and respond directly to what '$ownerCallName' just said."
                    })
            )
        }

        var shouldFallback = false
        try {
            val response = withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContent(audioPrompt)
            }
            val text = response.text
            if (!text.isNullOrBlank()) {
                return@withContext text
            }
            shouldFallback = true
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary audio model timed out; trying fallback", e)
            shouldFallback = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Primary audio model failed", e)
                throw e
            }
            shouldFallback = true
        }

        if (shouldFallback) {
            val response = withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackModel.generateContent(audioPrompt)
            }
            val text = response.text
            if (!text.isNullOrBlank()) {
                return@withContext text
            }
        }

        throw IllegalStateException("Cloud audio AI unavailable")
    }
}

class LocalFallbackProvider : AIProvider {
    override val providerName: String = "Local Neural Engine"

    override suspend fun generateResponse(
        prompt: String,
        characterRole: String,
        systemInstructions: String,
        memories: List<String>,
        languageCode: String
    ): String = withContext(Dispatchers.Default) {
        val lowerPrompt = prompt.lowercase()
        val hasPersianChars = prompt.any { it in '\u0600'..'\u06FF' }
        val isArabicPrompt = "العربية" in prompt || "شلون" in prompt || "كيف" in prompt || "أهلا" in prompt || "تصميم" in prompt || languageCode == "AR"
        val usePersian = (languageCode == "FA" && !isArabicPrompt) || (hasPersianChars && !isArabicPrompt)

        val memorySnippet = memories.firstOrNull()?.substringAfter(": ")?.take(70)
        val isDarya = "Creativity" in characterRole || "Eastern" in characterRole || "Darya" in characterRole || "دریا" in characterRole

        if (isDarya) {
            if (usePersian) {
                when {
                    "لباس" in prompt || "عروس" in prompt || "مایو" in prompt || "مانتو" in prompt || "dress" in lowerPrompt || "fashion" in lowerPrompt ->
                        "دریا: قربونت بشم، چه سلیقه محشری داری! 😍 بذار یه پیشنهاد طلایی بدم؛ روی ترکیب حریر شامپاینی با دوخت‌های ظریف کار کنیم که رو اندام ساعت‌شنی واقعاً معرکه می‌شه. توی بخش آواتار استودیو هم می‌تونی الان لباس و کلاه‌گیس و حتی لوکیشن لب استخر یا ساحل رو امتحان کنی!"
                    "آرایش" in prompt || "میکاپ" in prompt || "رژ" in prompt || "لنز" in prompt || "موی" in prompt || "makeup" in lowerPrompt || "beauty" in lowerPrompt ->
                        "دریا: ای جانم! برای یه میکاپ خلیجی و جذاب، چشم‌ها رو با خط چشم مشکی کشیده و سایه برنزی اسموکی کار می‌کنیم و با یه لنز عسلی یا زمردی حسابی برقش رو می‌بریم بالا. تازه اگه خواستی صورت توی عکس محفوظ بمونه، فیلتر گل رز یا بلر رو هم آماده داریم."
                    "استخر" in prompt || "ساحل" in prompt || "اتاق" in prompt || "تخت" in prompt || "آشپزخانه" in prompt || "سالن" in prompt || "بک" in prompt ->
                        "دریا: عالیه عزیزم! الان لوکیشن‌های لب استخر، کنار ساحل، اتاق خواب و روی تخت، آشپزخانه مدرن و سالن منزل رو کاملاً آماده کردیم تا دقیقاً حس و حال همون فضا رو توی آواتار و پوسترهای تبلیغاتی بیاریم."
                    "تبلیغ" in prompt || "پوستر" in prompt || "سناریو" in prompt || "اینستا" in prompt || "story" in lowerPrompt || "marketing" in lowerPrompt ->
                        "دریا: بریم سراغ یه کمپین خفن! یه پوستر ۹:۱۶ با نور طلایی غروب می‌بندیم و یه سناریوی احساسی سه زبانه براش می‌نویسیم که توی اینستاگرام و یوتیوب بترکونه."
                    else -> {
                        val memText = if (!memorySnippet.isNullOrBlank()) " یادم هست که قبلاً روی «$memorySnippet» تمرکز داشتیم." else ""
                        "دریا: سلام عزیزم! خوش اومدی به استودیو. خیلی خوبه که راجع به «$prompt» صحبت می‌کنیم.$memText بگو ببینم دوست داری با طراحی لباس، استایل آواتار یا ساخت پوستر تبلیغاتی شروع کنیم؟"
                    }
                }
            } else if (isArabicPrompt) {
                "درية (دریا): أهلاً بكِ بكل حب وأناقة! أرى رؤيتك حول \"$prompt\". دعينا ننسج إطلالة فاخرة تجمع بين سحر الشرق وأرقى خطوط الأزياء العالمية بتفاصيل ذهبية مبهرة."
            } else {
                val memoryNote = if (memories.isNotEmpty()) " (Recalling: ${memories.firstOrNull()})" else ""
                when {
                    "dress" in lowerPrompt || "wedding" in lowerPrompt || "gown" in lowerPrompt || "fashion" in lowerPrompt ->
                        "Darya (دریا - Eastern Muse): I envision a magnificent bridal silhouette in champagne gold raw silk, accented with subtle French lace and pearl filigree$memoryNote. Let's preview it in the Avatar Studio!"
                    "makeup" in lowerPrompt || "beauty" in lowerPrompt || "smokey" in lowerPrompt || "face" in lowerPrompt ->
                        "Darya (دریا - Atelier): In our beauty atelier, I recommend signature Gulf Smokey Eyes with winged black kohl and champagne gold shimmer$memoryNote."
                    else ->
                        "Darya (دریا - Eastern Muse): Hello dear! I love your artistic vision regarding \"$prompt\"$memoryNote. Let's blend timeless Eastern heritage with haute couture elegance."
                }
            }
        } else {
            // Western Muse: Sara (سارا)
            if (usePersian) {
                when {
                    "کد" in prompt || "باگ" in prompt || "گرادل" in prompt || "اپ" in prompt || "build" in lowerPrompt || "code" in lowerPrompt || "gradle" in lowerPrompt ->
                        "سارا: سلام! من حواسم کاملاً به زیرساخت و کدهای برنامه هست. الان معماری MVVM، دیتابیس آفلاین Room و خط تولید GitHub Actions طوری تنظیم شدن که روی گوشی‌های با ۴ گیگ رم و اسنپدراگون ۶۶۵ هم مثل ساعت، سریع و بی‌نقص کار کنه. هر باگی هم پیش بیاد خودم عیب‌یابی و تعمیرش می‌کنم!"
                    "حافظه" in prompt || "هوش" in prompt || "دستیار" in prompt || "agent" in lowerPrompt || "memory" in lowerPrompt ->
                        "سارا: دقیقاً! الان هر کدوم از ما سه لایه حافظه کوتاه‌مدت، میان‌مدت و بلندمدت مجزا داریم تا هیچ نکته‌ای فراموش نشه. تازه اگه کار تخصصی‌تری لازم باشه، می‌تونیم یه دستیار متخصص جدید هم خودمون بسازیم."
                    else -> {
                        val memText = if (!memorySnippet.isNullOrBlank()) " بر اساس حافظه فعلی («$memorySnippet»)،" else ""
                        "سارا: سلام دوست خوبم! پیام قشنگت رو درباره «$prompt» گرفتم.$memText خیالت راحت، چه از نظر فنی و کدنویسی و چه برای هماهنگی پروژه‌ها با دریا کنارت هستم. قدم بعدی رو با هم چطور بچینیم؟"
                    }
                }
            } else if (isArabicPrompt) {
                "سارة (سارا): أهلاً بك! من قسم الهندسة والتقنية، قمت بمراجعة طلبك \"$prompt\" وكل الأنظمة، قواعد البيانات المحلية، وخطوط البناء التلقائي تعمل بكفاءة عالية."
            } else {
                val memoryNote = if (memories.isNotEmpty()) " (Recalling: ${memories.firstOrNull()})" else ""
                when {
                    "architecture" in lowerPrompt || "clean" in lowerPrompt || "mvvm" in lowerPrompt || "pattern" in lowerPrompt ->
                        "Sara (سارا - Technology Director): I recommend keeping clean MVVM separation with StateFlow and Room offline persistence$memoryNote."
                    "gradle" in lowerPrompt || "build" in lowerPrompt || "apk" in lowerPrompt || "aab" in lowerPrompt ->
                        "Sara (سارا - Build Systems): Gradle build pipelines and GitHub Actions CI/CD are tuned for Android 11+ (Snapdragon 665 / 4GB RAM)$memoryNote."
                    else ->
                        "Sara (سارا - Western Muse): Online and ready. Analyzing \"$prompt\"$memoryNote with deterministic engineering precision."
                }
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
        memories: List<String> = emptyList(),
        languageCode: String = "FA"
    ): Pair<String, AiConnectionStatus> = withContext(Dispatchers.IO) {
        try {
            val response = geminiProvider.generateResponse(prompt, characterRole, systemInstructions, memories, languageCode)
            activeStatus = AiConnectionStatus.ONLINE_GEMINI
            return@withContext Pair(response, activeStatus)
        } catch (e: Exception) {
            Log.w(TAG, "Gemini cloud call failed, using local fallback provider", e)
        }

        val fallbackResponse = localProvider.generateResponse(prompt, characterRole, systemInstructions, memories, languageCode)
        activeStatus = AiConnectionStatus.LOCAL_FALLBACK
        return@withContext Pair(fallbackResponse, activeStatus)
    }

    suspend fun generateAudioResponse(
        audioBytes: ByteArray,
        mimeType: String,
        characterRole: String,
        systemInstructions: String = "",
        memories: List<String> = emptyList(),
        languageCode: String = "FA",
        referenceVoiceBytes: ByteArray? = null,
        ownerCallName: String = "سیاوش جان",
        interruptedContext: String = ""
    ): Pair<String, AiConnectionStatus> = withContext(Dispatchers.IO) {
        try {
            val response = geminiProvider.generateAudioResponse(
                audioBytes = audioBytes,
                mimeType = mimeType,
                characterRole = characterRole,
                systemInstructions = systemInstructions,
                memories = memories,
                languageCode = languageCode,
                referenceVoiceBytes = referenceVoiceBytes,
                ownerCallName = ownerCallName,
                interruptedContext = interruptedContext
            )
            activeStatus = AiConnectionStatus.ONLINE_GEMINI
            return@withContext Pair(response, activeStatus)
        } catch (e: Exception) {
            Log.w(TAG, "Gemini audio call failed, using local voice fallback", e)
        }

        val fallbackPrompt = if (languageCode == "FA") "سلام، تماس صوتی" else "Hello voice call"
        val fallbackResponse = localProvider.generateResponse(
            fallbackPrompt,
            characterRole,
            systemInstructions,
            memories,
            languageCode
        )
        activeStatus = AiConnectionStatus.LOCAL_FALLBACK
        return@withContext Pair(fallbackResponse, activeStatus)
    }
}
