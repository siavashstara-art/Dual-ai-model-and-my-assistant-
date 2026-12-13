package com.afrina.aimuse.ai

import java.io.File

/**
 * Real trainable Affective, Emotional & Empathy Neural Network Engine (شبکه عصبی هیجانی و عاطفی).
 *
 * Allows AFRINA (Darya, Sara, or custom spawned avatars) AND external AI agents to train,
 * persist, and run a 6 -> hidden -> 5 emotional neural network mapping conversational context cues
 * into live affective dimensions:
 *   0: Valence (مثبت‌نگری و رضایت عاطفی)
 *   1: Arousal (هیجان، شور و انرژی بیان)
 *   2: Warmth (گرما، مهر و صمیمیت عاطفی)
 *   3: Empathy (همدلی، حمایت و درک احساس)
 *   4: AnalyticalFocus (تمرکز منطقی و دقت مهندسی)
 */
data class AffectivePrediction(
    val targetAiId: String,
    val targetAiName: String,
    val valence: Float,
    val arousal: Float,
    val warmth: Float,
    val empathy: Float,
    val analyticalFocus: Float,
    val dominantMoodEn: String,
    val dominantMoodFa: String,
    val runtimeDirective: String
)

enum class AffectiveTemperamentPreset(
    val id: String,
    val titleFa: String,
    val descriptionFa: String
) {
    WARM_EMPATHETIC(
        "warm_empathetic",
        "عاطفی، گرم و همدل (مناسب دریا و دستیارهای صمیمی)",
        "تقویت پیوند عاطفی، دلگرمی در لحظات خستگی و شور هنری"
    ),
    LOYAL_ANALYTICAL_CARE(
        "loyal_analytical_care",
        "پشتیبان دقیق، وفادار و هیجانی متعادل (مناسب سارا و هوش‌های فنی)",
        "تمرکز بالا روی رفع مشکل + همراهی دلسوزانه بدون سردی رباتیک"
    ),
    PASSIONATE_CREATIVE(
        "passionate_creative",
        "پرشور، الهام‌بخش و پرانرژی (مناسب مدلینگ و استوری)",
        "هیجان بالا و اشتیاق زیاد هنگام ایده‌پردازی و تحسین"
    )
}

object AffectiveNeuralEngine {

    val INPUT_SIGNALS_FA = listOf(
        "گرما و صمیمیت پیام کاربر",
        "تنش، خستگی یا نگرانی عاطفی کاربر",
        "کنجکاوی خلاقانه و اشتیاق هنری",
        "قدردانی و تحسین",
        "نیاز فوری فنی / باگ و خطا",
        "عمق پیوند و اعتماد قبلی"
    )

    val OUTPUT_DIMENSIONS_FA = listOf(
        "مثبت‌نگری عاطفی (Valence)",
        "انرژی و هیجان (Arousal)",
        "صمیمیت و مهر (Warmth)",
        "همدلی عاطفی (Empathy)",
        "تمرکز تحلیلی (Analytical Focus)"
    )

    fun modelIdForTarget(targetAiId: String): String {
        val clean = targetAiId.trim().replace(Regex("[^A-Za-z0-9_\\-]"), "_").ifBlank { "custom_ai" }
        return "affective_$clean"
    }

    fun buildAndTrainForTarget(
        modelsDir: File,
        targetAiId: String,
        targetAiName: String,
        preset: AffectiveTemperamentPreset,
        hiddenNeurons: Int = 10,
        epochs: Int = 320,
        customScenarioSample: NeuralTrainingSample? = null
    ): Pair<TrainedNeuralModel, NeuralTrainingReport> {
        val modelId = modelIdForTarget(targetAiId)
        val existing = NeuralNetworkEngine.loadModelFromFile(modelsDir, modelId)
        val baseModel = if (existing != null && existing.layers.firstOrNull()?.inputSize == 6 && existing.layers.lastOrNull()?.outputSize == 5) {
            existing.copy(modelName = "Affective Neural Net: $targetAiName", targetRole = targetAiName)
        } else {
            NeuralNetworkEngine.createModel(
                modelId = modelId,
                modelName = "Affective Neural Net: $targetAiName",
                targetRole = targetAiName,
                layerSizes = listOf(6, hiddenNeurons.coerceIn(6, 24), 5),
                hiddenActivation = ActivationType.TANH,
                outputActivation = ActivationType.SIGMOID,
                inputLabels = INPUT_SIGNALS_FA,
                outputLabels = OUTPUT_DIMENSIONS_FA,
                seed = targetAiId.hashCode()
            )
        }

        val dataset = buildDatasetForPreset(preset).toMutableList()
        if (customScenarioSample != null && customScenarioSample.inputs.size == 6 && customScenarioSample.targets.size == 5) {
            repeat(3) { dataset.add(customScenarioSample) }
        }

        val (trained, report) = NeuralNetworkEngine.train(
            model = baseModel,
            samples = dataset,
            epochs = epochs,
            learningRate = 0.09f
        )
        NeuralNetworkEngine.saveModelToFile(modelsDir, trained)
        return trained to report
    }

    fun evaluateForCharacterOrDefault(
        modelsDir: File,
        targetAiId: String,
        targetAiName: String,
        userText: String
    ): AffectivePrediction? {
        val model = NeuralNetworkEngine.loadModelFromFile(modelsDir, modelIdForTarget(targetAiId))
            ?: return null
        val signals = extractAffectiveSignals(userText)
        val out = model.predict(signals)
        val valence = out.getOrElse(0) { 0.7f }
        val arousal = out.getOrElse(1) { 0.6f }
        val warmth = out.getOrElse(2) { 0.75f }
        val empathy = out.getOrElse(3) { 0.75f }
        val focus = out.getOrElse(4) { 0.65f }

        val (moodEn, moodFa) = classifyMood(valence, arousal, warmth, empathy, focus)
        val directive = buildRuntimeDirective(
            targetAiName = targetAiName,
            valence = valence,
            arousal = arousal,
            warmth = warmth,
            empathy = empathy,
            focus = focus,
            moodEn = moodEn
        )

        return AffectivePrediction(
            targetAiId = targetAiId,
            targetAiName = targetAiName,
            valence = valence,
            arousal = arousal,
            warmth = warmth,
            empathy = empathy,
            analyticalFocus = focus,
            dominantMoodEn = moodEn,
            dominantMoodFa = moodFa,
            runtimeDirective = directive
        )
    }

    fun extractAffectiveSignals(userText: String): FloatArray {
        val lower = userText.lowercase()
        val warmthHits = countMatches(lower, listOf("عزیزم", "جانم", "مهربون", "عشق", "دوستت", "قربونت", "سلام", "خوبی", "dear", "love", "warm", "sweet"))
        val distressHits = countMatches(lower, listOf("خسته", "ناراحت", "استرس", "غم", "بد", "سخت", "فوری", "نگران", "درد", "tired", "sad", "stress", "urgent", "worried"))
        val creativeHits = countMatches(lower, listOf("ایده", "طراحی", "عروس", "لباس", "زیبا", "هنر", "رنگ", "فیلم", "استوری", "آرایش", "design", "fashion", "bridal", "art"))
        val praiseHits = countMatches(lower, listOf("عالی", "محشر", "آفرین", "ممنون", "مرسی", "تشکر", "فوق العاده", "great", "amazing", "thanks", "thank"))
        val techHits = countMatches(lower, listOf("کد", "باگ", "ارور", "خطا", "گیت", "شبکه", "عصبی", "کاتلین", "گرادل", "code", "bug", "error", "kotlin", "neural", "github"))

        return floatArrayOf(
            (0.35f + warmthHits * 0.25f).coerceIn(0f, 1f),
            (0.10f + distressHits * 0.30f).coerceIn(0f, 1f),
            (0.20f + creativeHits * 0.25f).coerceIn(0f, 1f),
            (0.15f + praiseHits * 0.30f).coerceIn(0f, 1f),
            (0.10f + techHits * 0.25f).coerceIn(0f, 1f),
            0.75f
        )
    }

    fun exportAffectiveNeuralKotlinForOtherAi(
        model: TrainedNeuralModel,
        targetAiName: String
    ): String {
        val baseCode = NeuralNetworkEngine.exportKotlinInferenceCode(model)
        return buildString {
            appendLine("// === AFFECTIVE & EMOTIONAL NEURAL MODULE FOR EXTERNAL AI: $targetAiName ===")
            appendLine(baseCode)
            appendLine()
            appendLine("data class EmotionalState(val valence: Float, val arousal: Float, val warmth: Float, val empathy: Float, val focus: Float)")
            appendLine("fun computeEmotion(contextVector: FloatArray): EmotionalState {")
            appendLine("    val out = ${model.modelId.replace(Regex("[^A-Za-z0-9]"), "_").ifBlank { "CustomNeuralNet" }}.predict(contextVector)")
            appendLine("    return EmotionalState(out[0], out[1], out[2], out[3], out[4])")
            appendLine("}")
        }
    }

    private fun buildRuntimeDirective(
        targetAiName: String,
        valence: Float,
        arousal: Float,
        warmth: Float,
        empathy: Float,
        focus: Float,
        moodEn: String
    ): String {
        return "[AFFECTIVE NEURAL NETWORK LIVE STATE for $targetAiName -> Mood: $moodEn | " +
            "Valence=${(valence * 100).toInt()}%, Arousal=${(arousal * 100).toInt()}%, " +
            "Warmth=${(warmth * 100).toInt()}%, Empathy=${(empathy * 100).toInt()}%, AnalyticalFocus=${(focus * 100).toInt()}%]: " +
            "Modulate your emotional resonance accordingly: " +
            (if (empathy >= 0.72f) "prioritize heartfelt empathy and soothing care; " else "") +
            (if (warmth >= 0.72f) "express genuine warmth, tenderness, and emotional closeness; " else "") +
            (if (arousal >= 0.70f) "speak with vibrant excitement and inspiring passion; " else "") +
            (if (focus >= 0.70f) "maintain razor-sharp precision and decisive problem-solving." else "stay calm and supportive.")
    }

    private fun classifyMood(
        valence: Float,
        arousal: Float,
        warmth: Float,
        empathy: Float,
        focus: Float
    ): Pair<String, String> {
        return when {
            empathy >= 0.78f && warmth >= 0.75f && arousal < 0.65f -> "Empathetic & Affectionate" to "همدل، مهربان و صمیمی"
            arousal >= 0.72f && valence >= 0.70f -> "Excited & Inspired" to "پرشور، الهام‌بخش و پرانرژی"
            focus >= 0.76f && arousal >= 0.45f -> "Focused & Caring" to "متمرکز، دقیق و همراه"
            warmth >= 0.72f -> "Affectionate" to "گرم و عاطفی"
            else -> "Balanced & Loyal" to "متعادل و وفادار"
        }
    }

    private fun buildDatasetForPreset(preset: AffectiveTemperamentPreset): List<NeuralTrainingSample> {
        val warmthBias = when (preset) {
            AffectiveTemperamentPreset.WARM_EMPATHETIC -> 0.12f
            AffectiveTemperamentPreset.PASSIONATE_CREATIVE -> 0.05f
            AffectiveTemperamentPreset.LOYAL_ANALYTICAL_CARE -> -0.02f
        }
        val focusBias = if (preset == AffectiveTemperamentPreset.LOYAL_ANALYTICAL_CARE) 0.15f else 0.0f
        val arousalBias = if (preset == AffectiveTemperamentPreset.PASSIONATE_CREATIVE) 0.15f else 0.0f

        fun clamp(v: Float) = v.coerceIn(0.05f, 0.98f)

        return listOf(
            // 1. Warm affectionate greeting
            NeuralTrainingSample(
                floatArrayOf(0.9f, 0.1f, 0.4f, 0.7f, 0.1f, 0.9f),
                floatArrayOf(clamp(0.88f), clamp(0.62f + arousalBias), clamp(0.86f + warmthBias), clamp(0.75f + warmthBias), clamp(0.45f + focusBias))
            ),
            // 2. User tired / stressed / sad -> high empathy & warmth, soothing lower arousal
            NeuralTrainingSample(
                floatArrayOf(0.4f, 0.95f, 0.1f, 0.1f, 0.2f, 0.85f),
                floatArrayOf(clamp(0.55f), clamp(0.32f), clamp(0.82f + warmthBias), clamp(0.92f + warmthBias), clamp(0.60f + focusBias))
            ),
            // 3. Creative excitement / bridal & art brainstorm -> high valence & arousal
            NeuralTrainingSample(
                floatArrayOf(0.7f, 0.1f, 0.95f, 0.6f, 0.1f, 0.8f),
                floatArrayOf(clamp(0.92f), clamp(0.82f + arousalBias), clamp(0.78f + warmthBias), clamp(0.62f), clamp(0.58f + focusBias))
            ),
            // 4. Critical bug / urgent technical issue -> very high focus, supportive steady warmth
            NeuralTrainingSample(
                floatArrayOf(0.3f, 0.65f, 0.2f, 0.1f, 0.95f, 0.8f),
                floatArrayOf(clamp(0.62f), clamp(0.58f), clamp(0.65f + warmthBias), clamp(0.72f), clamp(0.88f + focusBias))
            ),
            // 5. Deep gratitude / praise -> peak valence, high warmth
            NeuralTrainingSample(
                floatArrayOf(0.85f, 0.05f, 0.5f, 0.95f, 0.1f, 0.95f),
                floatArrayOf(clamp(0.95f), clamp(0.74f + arousalBias), clamp(0.88f + warmthBias), clamp(0.80f + warmthBias), clamp(0.50f + focusBias))
            ),
            // 6. Calm neutral instruction
            NeuralTrainingSample(
                floatArrayOf(0.45f, 0.15f, 0.35f, 0.2f, 0.45f, 0.7f),
                floatArrayOf(clamp(0.72f), clamp(0.48f + arousalBias), clamp(0.68f + warmthBias), clamp(0.65f), clamp(0.72f + focusBias))
            )
        )
    }

    private fun countMatches(text: String, words: List<String>): Int {
        var count = 0
        for (w in words) {
            if (w in text) count++
        }
        return count
    }
}
