package com.afrina.aimuse.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "BeautyBridalAiEngine"
private const val PRIMARY_VISION_TIMEOUT_MS = 25_000L
private const val FALLBACK_VISION_TIMEOUT_MS = 35_000L
private const val IMAGE_SYNTHESIS_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

data class SkinBeautyDiagnosticReport(
    val overallScore: Int,
    val hydrationScore: Int,
    val poresSmoothnessScore: Int,
    val radianceScore: Int,
    val skinUndertone: String,
    val faceShape: String,
    val recommendedServicesFa: String,
    val shadeAndHairPrescriptionFa: String
)

data class WeddingScenePreset(
    val key: String,
    val titleFa: String,
    val subtitleFa: String,
    val promptSceneDirective: String,
    val visualDescriptionFa: String = "",
    val visualAtmosphereBadge: String = "VIP عروس و داماد"
)

object WeddingSceneCatalog {
    val scenes = listOf(
        WeddingScenePreset(
            key = "hall_entrance",
            titleFa = "ورود باشکوه عروس و داماد به تالار و تشویق حضار",
            subtitleFa = "فرش قرمز گل‌آرایی‌شده، لوسترهای کریستالی و مهمانان ایستاده در حال دست زدن",
            promptSceneDirective = "breathtaking grand entrance of the bride and groom into a luxurious Persian wedding reception hall, walking down a long red carpet flanked by cascading fresh white roses, glowing crystal chandeliers overhead, warm golden spotlights beaming down, and elegantly dressed wedding guests standing on both sides joyfully applauding, smiling, and cheering with champagne flutes raised as the couple enters",
            visualDescriptionFa = "عروس با لباس پرنسسی دنباله‌دار سفید و تور گیپور ۲ متری در کنار داماد با تاکسیدوی مخمل مشکی، دست در دست، با لبخند گرم از میان دو ردیف مهمانان که با جام‌های بلورین ایستاده و با شور تشویق می‌کنند وارد سالن می‌شوند؛ نورافکن‌های شامپاینی سقف انعکاس طلایی روی زمین آینه‌ای ایجاد کرده است.",
            visualAtmosphereBadge = "فرش قرمز و تشویق حضار 👏✨"
        ),
        WeddingScenePreset(
            key = "wedding_car",
            titleFa = "سوار شدن و قاب رمانتیک کنار ماشین عروس",
            subtitleFa = "خودروی لوکس لیموزین یا پورشه گل‌آرایی‌شده با رزهای سفید و روبان‌های ابریشمی",
            promptSceneDirective = "luxury white wedding limousine decorated with cascading fresh white roses, baby's breath, and champagne satin ribbons parked outside a grand mansion entrance at twilight, as the groom holds the car door open for the bride",
            visualDescriptionFa = "داماد درب خودروی سفید کاپوت‌گل‌آرایی‌شده را با احترام باز نگاه داشته و با نگاهی عاشقانه دست عروس را برای سوار شدن می‌گیرد. بوکه نورهای چراغ‌های عمارت و انعکاس ماه روی بدنه براق خودرو، تصویری سینمایی از یک داستان عاشقانه خلق می‌کند.",
            visualAtmosphereBadge = "لیموزین سفید و نور شب 🚗🌹"
        ),
        WeddingScenePreset(
            key = "hall_stage",
            titleFa = "سن اصلی، جایگاه عروس و داماد و برش کیک کریستالی",
            subtitleFa = "جایگاه گل‌آرایی‌شده معلق تالار با چلچراغ‌های باکارا و کیک چندطبقه",
            promptSceneDirective = "center stage of an opulent wedding reception hall on an ornate white and gold floral bridal stage throne with dramatic backlighting, towering orchid flower arrangements, and golden shimmer drapes",
            visualDescriptionFa = "عروس و داماد در کانون توجه تالار روی مبل سلطنتی عاجی و طلاکوب نشسته‌اند. در پشت سر، آبشاری از گل‌های ارکیده طبیعی و پرده‌های حریر نورانی قرار دارد و کیک ۵ طبقه عروسی با شمع‌های نقره‌ای در کنارشان خودنمایی می‌کند.",
            visualAtmosphereBadge = "سن سلطنتی و جایگاه کیک 🎂👑"
        ),
        WeddingScenePreset(
            key = "romantic_dance",
            titleFa = "رقص دونفره تانگو در مه تالار و فشفشه‌های طلایی",
            subtitleFa = "نورپردازی رمانتیک، مه سرد ابری کف سن و فشفشه‌های سرد ستاره‌ای",
            promptSceneDirective = "romantic first dance in the center of a grand wedding ballroom floor surrounded by soft dry-ice cloud mist, warm golden spotlight beam, cold spark fountains, and softly blurred applauding guests in the background",
            visualDescriptionFa = "داماد دست چپ خود را دور کمر عروس حلقه کرده و دست دیگرشان در هم قفل است؛ دامن لباس عروس روی مه سرد ابرمانند کف سالن شناور به نظر می‌رسد و فشفشه‌های سرد طلایی مثل آبشار ستاره پشت سرشان فوران می‌کنند.",
            visualAtmosphereBadge = "رقص روی ابرها و فشفشه سرد 💃💫"
        )
    )

    val bridalGownStyles = listOf(
        "پف‌دار پرنسسی دنباله‌دار دانتل سفید",
        "مدل ماهی کارشده با سنگ‌دوزی کریستال",
        "ساتن اروپایی مینیمال با تور سر بلند",
        "لباس عقدی مرواریددوزی حریر شامپاینی",
        "لباس عروس آستین‌دار با یقه سلطنتی"
    )

    val groomSuitStyles = listOf(
        "تاکسیدوی مشکی کلاسیک با پاپیون مشکی",
        "کت‌وشلوار سرمه‌ای ایتالیایی با کراوات ابریشمی",
        "تاکسیدوی سفید و مشکی رویال دامادی",
        "کت‌وشلوار طوسی ذغالی اسلیم‌فیت"
    )
}

class BeautyAndBridalAiEngine {

    private val skinSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Overall beauty & skin health score 0-100"),
            "hydrationScore" to Schema.integer(description = "Skin hydration score 0-100"),
            "poresSmoothnessScore" to Schema.integer(description = "Pores and skin texture smoothness 0-100"),
            "radianceScore" to Schema.integer(description = "Even tone & natural radiance score 0-100"),
            "skinUndertone" to Schema.string(description = "Skin tone & undertone in natural Persian (e.g. گندمی با ته‌رنگ گرم)"),
            "faceShape" to Schema.string(description = "Detected face shape in Persian (e.g. بیضی، قلبی، مربعی، گرد)"),
            "recommendedServicesFa" to Schema.string(description = "Top 3 salon treatments & skincare steps in warm Persian"),
            "shadeAndHairPrescriptionFa" to Schema.string(description = "Tailored makeup/lip/hair colors (or beard/fade style for men) in warm Persian")
        )
    )

    private fun createSkinModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are AFRINA Beauty & Skin Diagnostic AI. Analyze portraits strictly as an expert salon aesthetician " +
                        "and return valid JSON matching the schema with warm, accurate Persian advice."
                )
            },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = skinSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primarySkinModel by lazy { createSkinModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackSkinModel by lazy { createSkinModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun createVisionTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are AFRINA AI MUSE visual brand and salon interior stylist. Follow safety and privacy boundaries " +
                        "and reply in natural, refined Persian unless another language is requested."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryVisionTextModel by lazy { createVisionTextModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackVisionTextModel by lazy { createVisionTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val imageSynthesisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithVisionFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_VISION_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary vision model timed out; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(TAG, "Primary vision model transient error; failing over", e)
        }
        return withTimeout(FALLBACK_VISION_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun analyzeSalonExteriorAndInterior(
        salonName: String,
        category: String,
        exteriorBitmap: Bitmap?,
        interiorBitmap: Bitmap?
    ): Result<String> = withContext(Dispatchers.IO) {
        if (exteriorBitmap == null && interiorBitmap == null) {
            return@withContext Result.failure(IllegalArgumentException("حداقل یک عکس از نمای بیرونی یا دکور داخلی سالن ثبت کنید."))
        }
        try {
            val prompt = content {
                exteriorBitmap?.let {
                    image(it)
                    text("عکس نمای بیرونی / تابلو سالن:")
                }
                interiorBitmap?.let {
                    image(it)
                    text("عکس فضای داخلی و دکور سالن:")
                }
                text(
                    "تو دستیار هوشمند آفرینا هستی و ویزیتور الان داخل «$salonName» ($category) برای نمایش قابلیت شخصی‌سازی زنده ایستاده.\n" +
                        "بر اساس رنگ‌بندی، دکوراسیون، نورپردازی و سبک معماری عکس(های) سالن:\n" +
                        "۱. در ۲ جمله فارسی جذاب و حرفه‌ای بگو سبک و هویت بصری این سالن چطور تحلیل شد و برنامه دقیقاً با رنگ و حال‌وهوای همین سالن هماهنگ شد.\n" +
                        "۲. یک جمله خوش‌آمدگویی اختصاصی برای مشتریان این سالن بنویس."
                )
            }
            val text = runWithVisionFallback(primaryVisionTextModel, fallbackVisionTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (text.isBlank()) {
                Result.failure(IllegalStateException("پاسخ تحلیل تصویر از مدل دریافت نشد."))
            } else {
                Result.success(text.trim())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Salon photo analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzeClientSkinAndBeauty(
        clientBitmap: Bitmap,
        clientGenderFocus: String
    ): Result<SkinBeautyDiagnosticReport> = withContext(Dispatchers.IO) {
        try {
            val prompt = content {
                image(clientBitmap)
                text(
                    "Perform a luxury Perfect-Corp style salon skin, face-shape & beauty/grooming diagnostic on this portrait. " +
                        "Client focus: $clientGenderFocus. " +
                        "Return structured JSON with realistic scores (55-96), detected Persian undertone and face shape, " +
                        "top 3 actionable salon treatments (e.g. hydration facial, eyebrow mapping, hair keratin/fade), " +
                        "and exact makeup/hair colors or beard/haircut styles in natural Persian."
                )
            }
            val jsonStr = runWithVisionFallback(primarySkinModel, fallbackSkinModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonStr.isBlank()) {
                return@withContext Result.failure(IllegalStateException("گزارش تحلیل پوست دریافت نشد."))
            }
            val obj = JSONObject(jsonStr)
            Result.success(
                SkinBeautyDiagnosticReport(
                    overallScore = obj.optInt("overallScore", 82).coerceIn(1, 100),
                    hydrationScore = obj.optInt("hydrationScore", 78).coerceIn(1, 100),
                    poresSmoothnessScore = obj.optInt("poresSmoothnessScore", 84).coerceIn(1, 100),
                    radianceScore = obj.optInt("radianceScore", 81).coerceIn(1, 100),
                    skinUndertone = obj.optString("skinUndertone", "گندمی روشن با ته‌رنگ گرم"),
                    faceShape = obj.optString("faceShape", "بیضی متوازن"),
                    recommendedServicesFa = obj.optString("recommendedServicesFa", ""),
                    shadeAndHairPrescriptionFa = obj.optString("shadeAndHairPrescriptionFa", "")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Skin beauty diagnostic failed", e)
            Result.failure(e)
        }
    }

    suspend fun applyVirtualSalonLook(
        clientBitmap: Bitmap,
        lookInstruction: String
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val editContent = content {
                image(clientBitmap)
                text(
                    "Virtual salon makeover preview (Perfect-style VTO): Preserve the exact facial identity, eyes, bone structure, and skin realism of the person in the input photo. " +
                        "Apply ONLY this requested salon beauty/grooming look seamlessly with studio salon lighting: $lookInstruction. " +
                        "Return a clean, realistic high-fashion salon portrait photo."
                )
            }
            val response = withTimeout(IMAGE_SYNTHESIS_TIMEOUT_MS) {
                imageSynthesisModel.generateContent(editContent)
            }
            val outBitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
            if (outBitmap != null) {
                Result.success(outBitmap)
            } else {
                Result.failure(IllegalStateException("مدل تصویر پیش‌نمایش آرایش/مو برنگرداند. لطفاً دوباره امتحان کنید."))
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Result.failure(RuntimeException("زمان پردازش تصویر (۶۰ ثانیه) به پایان رسید. لطفاً دوباره تلاش کنید.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Virtual look synthesis failed", e)
            Result.failure(e)
        }
    }

    suspend fun composeBridalWeddingScene(
        primaryCoupleOrBrideBitmap: Bitmap,
        optionalGroomBitmap: Bitmap?,
        gownStyle: String,
        suitStyle: String,
        scenePreset: WeddingScenePreset,
        salonBrandName: String
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val prompt = content {
                image(primaryCoupleOrBrideBitmap)
                if (optionalGroomBitmap != null) {
                    image(optionalGroomBitmap)
                }
                text(
                    buildString {
                        append("Luxury bridal atelier virtual fitting & photorealistic wedding scene composition")
                        if (salonBrandName.isNotBlank()) append(" for salon '$salonBrandName'")
                        append(". ")
                        if (optionalGroomBitmap != null) {
                            append("Reference photo #1 is the bride and reference photo #2 is the groom. Keep BOTH people's exact faces, likeness, hairlines, and natural expressions. ")
                        } else {
                            append("Keep the exact face(s) and authentic likeness of the bride (and groom if shown in the reference photo; if only the bride is shown, include a handsome complementary groom in the wedding suit alongside her). ")
                        }
                        append("Dress the bride in a bespoke couture bridal gown styled as '$gownStyle' with delicate veil and bridal bouquet. ")
                        append("Dress the groom in a tailored '$suitStyle'. ")
                        append("Composite them photorealistically into this wedding scene: ${scenePreset.promptSceneDirective}. ")
                        append("Shot on 85mm f/1.8 bridal editorial camera, natural skin texture, seamless lighting and shadows matching the wedding venue, zero cartoon look.")
                    }
                )
            }
            val response = withTimeout(IMAGE_SYNTHESIS_TIMEOUT_MS) {
                imageSynthesisModel.generateContent(prompt)
            }
            val outBitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
            if (outBitmap != null) {
                Result.success(outBitmap)
            } else {
                Result.failure(IllegalStateException("تصویر صحنه عروسی تولید نشد. لطفاً عکس واضح‌تری انتخاب کنید یا وضعیت Blaze فایربیس را بررسی کنید."))
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Result.failure(RuntimeException("تولید تصویر صحنه عروسی بیش از ۶۰ ثانیه طول کشید.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Bridal wedding scene generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateShortFilmKeyframe(sceneDescription: String): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val response = withTimeout(IMAGE_SYNTHESIS_TIMEOUT_MS) {
                imageSynthesisModel.generateContent(
                    "Cinematic luxury short-film / Instagram fashion story still frame: $sceneDescription. " +
                        "Rich obsidian and champagne gold color grading, dramatic anamorphic lighting, 35mm cinema aesthetic, ultra sharp."
                )
            }
            val outBitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
            if (outBitmap != null) {
                Result.success(outBitmap)
            } else {
                Result.failure(IllegalStateException("تصویر کی‌فریم فیلم کوتاه تولید نشد."))
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Result.failure(RuntimeException("زمان تولید تصویر (۶۰ ثانیه) به پایان رسید.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Short film keyframe synthesis failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateNewAvatarPortrait(appearancePrompt: String): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val response = withTimeout(IMAGE_SYNTHESIS_TIMEOUT_MS) {
                imageSynthesisModel.generateContent(
                    "Photorealistic full-body studio fashion portrait of an original luxury AI digital muse/model: $appearancePrompt. " +
                        "High-fashion studio dark obsidian and subtle champagne gold lighting, natural skin, full figure framed cleanly."
                )
            }
            val outBitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
            if (outBitmap != null) {
                Result.success(outBitmap)
            } else {
                Result.failure(IllegalStateException("تصویر آواتار جدید تولید نشد."))
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Result.failure(RuntimeException("تولید تصویر آواتار جدید بیش از ۶۰ ثانیه طول کشید.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "New avatar portrait generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun dressModelInUserOutfitAndCreateAdPhoto(
        modelReferenceBitmap: Bitmap,
        userOutfitPhotoBitmap: Bitmap,
        modelName: String,
        targetEnvironment: String,
        posterSlogan: String
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val prompt = content {
                image(modelReferenceBitmap)
                image(userOutfitPhotoBitmap)
                text(
                    "Luxury fashion campaign photoshoot: Image #1 is the model '$modelName' (keep her exact face, likeness, eyes, and natural beauty). " +
                        "Image #2 shows the exact outfit/garment requested by the designer. " +
                        "Dress '$modelName' faithfully in the exact clothing, fabric texture, cut, and color from Image #2, " +
                        "posing confidently as a high-fashion advertising model inside this location: '$targetEnvironment'. " +
                        "Advertising mood & concept: '$posterSlogan'. " +
                        "Photorealistic commercial campaign photography, studio-grade rim lighting, sharp fabric folds."
                )
            }
            val response = withTimeout(IMAGE_SYNTHESIS_TIMEOUT_MS) {
                imageSynthesisModel.generateContent(prompt)
            }
            val outBitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
            if (outBitmap != null) {
                Result.success(outBitmap)
            } else {
                Result.failure(IllegalStateException("تصویر تبلیغاتی مدل با لباس پیشنهادی شما تولید نشد."))
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Result.failure(RuntimeException("تولید عکس تبلیغاتی بیش از ۶۰ ثانیه طول کشید.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Custom outfit ad photo generation failed", e)
            Result.failure(e)
        }
    }
}
