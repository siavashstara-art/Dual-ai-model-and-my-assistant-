package com.afrina.aimuse.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

enum class ActivationType(val labelFa: String) {
    RELU("ReLU (سریع و غیرخطی)"),
    TANH("Tanh (متقارن هیجانی)"),
    SIGMOID("Sigmoid (احتمال ۰ تا ۱)")
}

data class NeuralTrainingSample(
    val inputs: FloatArray,
    val targets: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is NeuralTrainingSample) return false
        return inputs.contentEquals(other.inputs) && targets.contentEquals(other.targets)
    }

    override fun hashCode(): Int {
        var result = inputs.contentHashCode()
        result = 31 * result + targets.contentHashCode()
        return result
    }
}

data class NeuralLayerWeights(
    val inputSize: Int,
    val outputSize: Int,
    val activation: ActivationType,
    val weights: FloatArray, // flattened [outputSize * inputSize]
    val biases: FloatArray   // [outputSize]
)

data class NeuralTrainingReport(
    val modelId: String,
    val modelName: String,
    val architectureLabel: String,
    val epochsCompleted: Int,
    val initialLoss: Float,
    val finalLoss: Float,
    val accuracyPercent: Float,
    val elapsedMs: Long
)

data class TrainedNeuralModel(
    val modelId: String,
    val modelName: String,
    val targetRole: String,
    val inputLabels: List<String>,
    val outputLabels: List<String>,
    val layers: List<NeuralLayerWeights>,
    val lastLoss: Float = 0f,
    val lastAccuracyPercent: Float = 0f,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun predict(input: FloatArray): FloatArray = NeuralNetworkEngine.forward(this, input)

    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("modelId", modelId)
            put("modelName", modelName)
            put("targetRole", targetRole)
            put("lastLoss", lastLoss.toDouble())
            put("lastAccuracyPercent", lastAccuracyPercent.toDouble())
            put("updatedAtMillis", updatedAtMillis)
            put("inputLabels", JSONArray(inputLabels))
            put("outputLabels", JSONArray(outputLabels))
            val layersArr = JSONArray()
            layers.forEach { l ->
                val lObj = JSONObject().apply {
                    put("inputSize", l.inputSize)
                    put("outputSize", l.outputSize)
                    put("activation", l.activation.name)
                    put("weights", JSONArray().apply { l.weights.forEach { put(it.toDouble()) } })
                    put("biases", JSONArray().apply { l.biases.forEach { put(it.toDouble()) } })
                }
                layersArr.put(lObj)
            }
            put("layers", layersArr)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): TrainedNeuralModel {
            val inLabels = buildList {
                val arr = obj.optJSONArray("inputLabels") ?: JSONArray()
                for (i in 0 until arr.length()) add(arr.optString(i))
            }
            val outLabels = buildList {
                val arr = obj.optJSONArray("outputLabels") ?: JSONArray()
                for (i in 0 until arr.length()) add(arr.optString(i))
            }
            val layersArr = obj.optJSONArray("layers") ?: JSONArray()
            val parsedLayers = buildList {
                for (i in 0 until layersArr.length()) {
                    val lObj = layersArr.getJSONObject(i)
                    val wArr = lObj.getJSONArray("weights")
                    val bArr = lObj.getJSONArray("biases")
                    val weights = FloatArray(wArr.length()) { idx -> wArr.getDouble(idx).toFloat() }
                    val biases = FloatArray(bArr.length()) { idx -> bArr.getDouble(idx).toFloat() }
                    add(
                        NeuralLayerWeights(
                            inputSize = lObj.getInt("inputSize"),
                            outputSize = lObj.getInt("outputSize"),
                            activation = ActivationType.valueOf(lObj.getString("activation")),
                            weights = weights,
                            biases = biases
                        )
                    )
                }
            }
            return TrainedNeuralModel(
                modelId = obj.getString("modelId"),
                modelName = obj.getString("modelName"),
                targetRole = obj.optString("targetRole", "AI Network"),
                inputLabels = inLabels,
                outputLabels = outLabels,
                layers = parsedLayers,
                lastLoss = obj.optDouble("lastLoss", 0.0).toFloat(),
                lastAccuracyPercent = obj.optDouble("lastAccuracyPercent", 0.0).toFloat(),
                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
            )
        }
    }
}

object NeuralNetworkEngine {

    fun createModel(
        modelId: String,
        modelName: String,
        targetRole: String,
        layerSizes: List<Int>,
        hiddenActivation: ActivationType = ActivationType.TANH,
        outputActivation: ActivationType = ActivationType.SIGMOID,
        inputLabels: List<String> = emptyList(),
        outputLabels: List<String> = emptyList(),
        seed: Int = 42
    ): TrainedNeuralModel {
        require(layerSizes.size >= 2) { "Network needs at least input and output layer sizes." }
        val rng = Random(seed)
        val layers = (0 until layerSizes.lastIndex).map { idx ->
            val inSize = layerSizes[idx]
            val outSize = layerSizes[idx + 1]
            val act = if (idx == layerSizes.lastIndex - 1) outputActivation else hiddenActivation
            val scale = when (act) {
                ActivationType.RELU -> sqrt(2.0 / max(1, inSize)).toFloat()
                ActivationType.TANH, ActivationType.SIGMOID -> sqrt(1.0 / max(1, inSize)).toFloat()
            }
            val weights = FloatArray(outSize * inSize) {
                ((rng.nextFloat() * 2f) - 1f) * scale
            }
            val biases = FloatArray(outSize) { 0f }
            NeuralLayerWeights(inSize, outSize, act, weights, biases)
        }
        return TrainedNeuralModel(
            modelId = modelId,
            modelName = modelName,
            targetRole = targetRole,
            inputLabels = inputLabels.ifEmpty { List(layerSizes.first()) { "x$it" } },
            outputLabels = outputLabels.ifEmpty { List(layerSizes.last()) { "y$it" } },
            layers = layers
        )
    }

    fun forward(model: TrainedNeuralModel, input: FloatArray): FloatArray {
        var current = input.copyOf()
        for (layer in model.layers) {
            require(current.size == layer.inputSize) {
                "Input size ${current.size} does not match layer expected ${layer.inputSize}"
            }
            val next = FloatArray(layer.outputSize)
            for (o in 0 until layer.outputSize) {
                var sum = layer.biases[o]
                val rowOffset = o * layer.inputSize
                for (i in 0 until layer.inputSize) {
                    sum += layer.weights[rowOffset + i] * current[i]
                }
                next[o] = activate(sum, layer.activation)
            }
            current = next
        }
        return current
    }

    fun train(
        model: TrainedNeuralModel,
        samples: List<NeuralTrainingSample>,
        epochs: Int = 250,
        learningRate: Float = 0.08f
    ): Pair<TrainedNeuralModel, NeuralTrainingReport> {
        require(samples.isNotEmpty()) { "Training dataset cannot be empty." }
        val startMs = System.currentTimeMillis()
        val workingLayers = model.layers.map {
            it.copy(weights = it.weights.copyOf(), biases = it.biases.copyOf())
        }
        val layerCount = workingLayers.size
        val preActs = Array(layerCount) { FloatArray(0) }
        val acts = Array(layerCount + 1) { FloatArray(0) }

        var initialLoss = -1f
        var finalLoss = 0f

        for (epoch in 0 until epochs) {
            var totalLoss = 0f
            for (sample in samples) {
                acts[0] = sample.inputs
                // Forward keeping pre-activations and activations
                for (l in 0 until layerCount) {
                    val layer = workingLayers[l]
                    val z = FloatArray(layer.outputSize)
                    val a = FloatArray(layer.outputSize)
                    val prevA = acts[l]
                    for (o in 0 until layer.outputSize) {
                        var sum = layer.biases[o]
                        val offset = o * layer.inputSize
                        for (i in 0 until layer.inputSize) {
                            sum += layer.weights[offset + i] * prevA[i]
                        }
                        z[o] = sum
                        a[o] = activate(sum, layer.activation)
                    }
                    preActs[l] = z
                    acts[l + 1] = a
                }

                // Output delta (MSE with gradient clipping)
                val outLayer = workingLayers.last()
                val outAct = acts[layerCount]
                val outZ = preActs[layerCount - 1]
                var delta = FloatArray(outLayer.outputSize)
                for (o in 0 until outLayer.outputSize) {
                    val err = outAct[o] - sample.targets[o]
                    totalLoss += 0.5f * err * err
                    val grad = err * activateDerivative(outZ[o], outAct[o], outLayer.activation)
                    delta[o] = grad.coerceIn(-3f, 3f)
                }

                // Backpropagate & update weights
                for (l in layerCount - 1 downTo 0) {
                    val layer = workingLayers[l]
                    val prevA = acts[l]
                    val nextDelta = if (l > 0) FloatArray(layer.inputSize) else FloatArray(0)

                    for (o in 0 until layer.outputSize) {
                        val d = delta[o]
                        val offset = o * layer.inputSize
                        for (i in 0 until layer.inputSize) {
                            val w = layer.weights[offset + i]
                            if (l > 0) {
                                nextDelta[i] += w * d
                            }
                            layer.weights[offset + i] = w - learningRate * d * prevA[i]
                        }
                        layer.biases[o] -= learningRate * d
                    }

                    if (l > 0) {
                        val prevLayer = workingLayers[l - 1]
                        val prevZ = preActs[l - 1]
                        val prevActOut = acts[l]
                        for (i in 0 until nextDelta.size) {
                            nextDelta[i] = (nextDelta[i] * activateDerivative(prevZ[i], prevActOut[i], prevLayer.activation))
                                .coerceIn(-3f, 3f)
                        }
                        delta = nextDelta
                    }
                }
            }
            val epochAvgLoss = totalLoss / samples.size
            if (initialLoss < 0f) initialLoss = epochAvgLoss
            finalLoss = epochAvgLoss
        }

        val updatedModel = model.copy(
            layers = workingLayers,
            lastLoss = finalLoss,
            updatedAtMillis = System.currentTimeMillis()
        )

        var correctOrClose = 0
        for (sample in samples) {
            val pred = forward(updatedModel, sample.inputs)
            val maxErr = pred.indices.maxOfOrNull { kotlin.math.abs(pred[it] - sample.targets[it]) } ?: 0f
            if (maxErr < 0.25f) correctOrClose++
        }
        val accuracy = (correctOrClose.toFloat() / samples.size.toFloat()) * 100f

        val finalSaved = updatedModel.copy(lastAccuracyPercent = accuracy)
        val archLabel = (listOf(workingLayers.first().inputSize) + workingLayers.map { it.outputSize }).joinToString(" -> ")
        val report = NeuralTrainingReport(
            modelId = finalSaved.modelId,
            modelName = finalSaved.modelName,
            architectureLabel = archLabel,
            epochsCompleted = epochs,
            initialLoss = if (initialLoss < 0f) finalLoss else initialLoss,
            finalLoss = finalLoss,
            accuracyPercent = accuracy,
            elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        )
        return finalSaved to report
    }

    fun saveModelToFile(modelsDir: File, model: TrainedNeuralModel): File {
        if (!modelsDir.exists()) modelsDir.mkdirs()
        val safeName = model.modelId.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        val outFile = File(modelsDir, "$safeName.json")
        outFile.writeText(model.toJson().toString(2), Charsets.UTF_8)
        return outFile
    }

    fun loadModelFromFile(modelsDir: File, modelId: String): TrainedNeuralModel? {
        val safeName = modelId.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
        val file = File(modelsDir, "$safeName.json")
        if (!file.exists()) return null
        return try {
            TrainedNeuralModel.fromJson(JSONObject(file.readText(Charsets.UTF_8)))
        } catch (_: Exception) {
            null
        }
    }

    fun listSavedModels(modelsDir: File): List<TrainedNeuralModel> {
        if (!modelsDir.exists()) return emptyList()
        return modelsDir.listFiles { f -> f.extension == "json" }
            ?.mapNotNull { f ->
                try {
                    TrainedNeuralModel.fromJson(JSONObject(f.readText(Charsets.UTF_8)))
                } catch (_: Exception) {
                    null
                }
            }
            ?.sortedByDescending { it.updatedAtMillis }
            .orEmpty()
    }

    fun exportKotlinInferenceCode(model: TrainedNeuralModel): String {
        val sizes = (listOf(model.layers.first().inputSize) + model.layers.map { it.outputSize }).joinToString(", ")
        return buildString {
            appendLine("// Auto-generated by AFRINA AI MUSE (Sara Neural Architect)")
            appendLine("// Target Role: ${model.targetRole} | Last Loss: ${"%.4f".format(model.lastLoss)} | Accuracy: ${"%.1f".format(model.lastAccuracyPercent)}%")
            appendLine("package com.afrina.neural.exported")
            appendLine()
            appendLine("import kotlin.math.exp")
            appendLine("import kotlin.math.max")
            appendLine("import kotlin.math.tanh")
            appendLine()
            appendLine("object ${model.modelId.replace(Regex("[^A-Za-z0-9]"), "_").ifBlank { "CustomNeuralNet" }} {")
            appendLine("    val architecture = listOf($sizes)")
            appendLine("    val inputLabels = listOf(${model.inputLabels.joinToString { "\"$it\"" }})")
            appendLine("    val outputLabels = listOf(${model.outputLabels.joinToString { "\"$it\"" }})")
            model.layers.forEachIndexed { idx, l ->
                val wLiteral = l.weights.take(24).joinToString(", ") { "%.4ff".format(it) } +
                    if (l.weights.size > 24) ", /* ... ${l.weights.size - 24} more weights stored in JSON ... */" else ""
                val bLiteral = l.biases.joinToString(", ") { "%.4ff".format(it) }
                appendLine("    private val w$idx = floatArrayOf($wLiteral)")
                appendLine("    private val b$idx = floatArrayOf($bLiteral)")
            }
            appendLine()
            appendLine("    fun predict(inputs: FloatArray): FloatArray {")
            appendLine("        var current = inputs")
            model.layers.forEachIndexed { idx, l ->
                appendLine("        current = dense(current, ${l.inputSize}, ${l.outputSize}, w$idx, b$idx, \"${l.activation.name}\")")
            }
            appendLine("        return current")
            appendLine("    }")
            appendLine("}")
        }
    }

    fun exportPyTorchCode(model: TrainedNeuralModel): String {
        return buildString {
            appendLine("# Auto-generated PyTorch Neural Network by AFRINA AI MUSE (Sara)")
            appendLine("# Model: ${model.modelName} (${model.targetRole})")
            appendLine("import torch")
            appendLine("import torch.nn as nn")
            appendLine()
            appendLine("class GeneratedNeuralNetwork(nn.Module):")
            appendLine("    def __init__(self):")
            appendLine("        super().__init__()")
            appendLine("        self.net = nn.Sequential(")
            model.layers.forEachIndexed { idx, l ->
                appendLine("            nn.Linear(${l.inputSize}, ${l.outputSize}),")
                val actLine = when (l.activation) {
                    ActivationType.RELU -> "            nn.ReLU(),"
                    ActivationType.TANH -> "            nn.Tanh(),"
                    ActivationType.SIGMOID -> "            nn.Sigmoid(),"
                }
                appendLine(actLine)
            }
            appendLine("        )")
            appendLine()
            appendLine("    def forward(self, x):")
            appendLine("        return self.net(x)")
            appendLine()
            appendLine("if __name__ == '__main__':")
            appendLine("    model = GeneratedNeuralNetwork()")
            appendLine("    sample = torch.rand(1, ${model.layers.first().inputSize})")
            appendLine("    print('Output vector:', model(sample))")
        }
    }

    fun presetSalonChurnDataset(): Pair<List<String>, Pair<List<String>, List<NeuralTrainingSample>>> {
        val inputs = listOf("روز از آخرین مراجعه", "امتیاز رضایت (۰..۱)", "تعداد مراجعات (نرمال)", "واکنش به پیام تخفیف")
        val outputs = listOf("احتمال بازگشت مشتری", "پیشنهاد VIP فوری")
        val samples = listOf(
            NeuralTrainingSample(floatArrayOf(0.15f, 0.95f, 0.80f, 0.90f), floatArrayOf(0.95f, 0.90f)),
            NeuralTrainingSample(floatArrayOf(0.25f, 0.85f, 0.60f, 0.80f), floatArrayOf(0.88f, 0.70f)),
            NeuralTrainingSample(floatArrayOf(0.85f, 0.30f, 0.20f, 0.15f), floatArrayOf(0.18f, 0.85f)),
            NeuralTrainingSample(floatArrayOf(0.75f, 0.50f, 0.30f, 0.60f), floatArrayOf(0.45f, 0.75f)),
            NeuralTrainingSample(floatArrayOf(0.10f, 0.90f, 0.95f, 0.95f), floatArrayOf(0.97f, 0.95f)),
            NeuralTrainingSample(floatArrayOf(0.92f, 0.20f, 0.10f, 0.10f), floatArrayOf(0.10f, 0.90f)),
            NeuralTrainingSample(floatArrayOf(0.45f, 0.75f, 0.50f, 0.55f), floatArrayOf(0.68f, 0.55f)),
            NeuralTrainingSample(floatArrayOf(0.60f, 0.40f, 0.25f, 0.20f), floatArrayOf(0.32f, 0.80f))
        )
        return inputs to (outputs to samples)
    }

    private fun activate(x: Float, type: ActivationType): Float {
        return when (type) {
            ActivationType.RELU -> max(0f, x)
            ActivationType.TANH -> tanh(x.toDouble()).toFloat()
            ActivationType.SIGMOID -> {
                val clamped = x.coerceIn(-18f, 18f)
                (1.0 / (1.0 + exp(-clamped.toDouble()))).toFloat()
            }
        }
    }

    private fun activateDerivative(z: Float, a: Float, type: ActivationType): Float {
        return when (type) {
            ActivationType.RELU -> if (z > 0f) 1f else 0.01f
            ActivationType.TANH -> (1f - a * a)
            ActivationType.SIGMOID -> a * (1f - a)
        }
    }

    @Suppress("unused")
    private fun safeLn(x: Float): Float = ln(max(x, 1e-6f))
}
