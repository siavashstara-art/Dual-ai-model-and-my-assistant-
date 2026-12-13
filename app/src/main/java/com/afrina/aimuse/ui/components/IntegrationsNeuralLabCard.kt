package com.afrina.aimuse.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.ai.ActivationType
import com.afrina.aimuse.ai.AffectivePrediction
import com.afrina.aimuse.ai.AffectiveTemperamentPreset
import com.afrina.aimuse.ai.NeuralTrainingReport
import com.afrina.aimuse.ai.TrainedNeuralModel
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.ui.theme.CardDark
import com.afrina.aimuse.ui.theme.ChampagneGold
import com.afrina.aimuse.ui.theme.ChampagneGoldLight
import com.afrina.aimuse.ui.theme.DeepBlack
import com.afrina.aimuse.ui.theme.SurfaceDark
import com.afrina.aimuse.ui.theme.WarmIvory
import com.afrina.aimuse.ui.theme.WarmIvoryMuted
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@Composable
fun IntegrationsNeuralLabCard(
    viewModel: AfrinaViewModel,
    editionConfig: AppEditionConfig,
    onCopyCode: (String) -> Unit,
    onSendCodeToGitHubTab: (code: String, suggestedPath: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val savedModels by viewModel.savedNeuralModels.collectAsState()

    var labSubMode by remember { mutableIntStateOf(0) } // 0 = Affective & Emotional NN, 1 = Custom Task MLP
    var targetKind by remember(editionConfig.effectiveCanSelfModify) {
        mutableIntStateOf(if (editionConfig.effectiveCanSelfModify) 0 else 2)
    } // 0 = Darya, 1 = Sara, 2 = External / New AI
    var externalAiName by remember { mutableStateOf("نوا (AI همراه جدید)") }
    var selectedPreset by remember { mutableStateOf(AffectiveTemperamentPreset.WARM_EMPATHETIC) }
    var hiddenNeurons by remember { mutableFloatStateOf(10f) }

    var testPhrase by remember { mutableStateOf("امروز خیلی خسته‌ام ولی یه ایده فوق‌العاده برای استوری عروس دارم") }
    var livePrediction by remember { mutableStateOf<AffectivePrediction?>(null) }

    var customModelName by remember { mutableStateOf("هوش پیش‌بینی بازگشت مشتری و امتیاز VIP") }
    var customActivation by remember { mutableStateOf(ActivationType.RELU) }

    var lastTrainedModel by remember { mutableStateOf<TrainedNeuralModel?>(null) }
    var lastReport by remember { mutableStateOf<NeuralTrainingReport?>(null) }
    var exportedCode by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    val resolvedTargetId = when (targetKind) {
        0 -> "eastern_muse"
        1 -> "western_muse"
        else -> "external_${externalAiName.trim().hashCode().toUInt()}"
    }
    val resolvedTargetName = when (targetKind) {
        0 -> "دریا (Darya)"
        1 -> "سارا (Sara)"
        else -> externalAiName.ifBlank { "External AI" }
    }
    val isInternalTarget = targetKind == 0 || targetKind == 1

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Psychology, contentDescription = null, tint = ChampagneGold)
                Text(
                    "آزمایشگاه شبکه عصبی، هیجانی و عاطفی (برای خود برنامه و AIهای دیگر)",
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "این موتور با ریاضیات واقعی کاتلین (Forward + Backpropagation) کار می‌کند؛ وزن‌های عصبی به‌صورت JSON ذخیره می‌شوند و بدون نقض قوانین گوگل‌پلی، مستقیماً لحن هیجانی و عاطفی دریا، سارا یا هر AI دیگر را هدایت می‌کنند.",
                color = WarmIvoryMuted,
                style = MaterialTheme.typography.bodySmall
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = labSubMode == 0,
                    onClick = { labSubMode = 0 },
                    label = { Text("شبکه هیجانی و عاطفی", color = if (labSubMode == 0) DeepBlack else WarmIvory) },
                    leadingIcon = { Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                    modifier = Modifier.weight(1f).testTag("neural_subtab_affective")
                )
                FilterChip(
                    selected = labSubMode == 1,
                    onClick = { labSubMode = 1 },
                    label = { Text("شبکه عصبی تخصصی (MLP)", color = if (labSubMode == 1) DeepBlack else WarmIvory) },
                    leadingIcon = { Icon(Icons.Default.Memory, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                    modifier = Modifier.weight(1f).testTag("neural_subtab_mlp")
                )
            }

            if (labSubMode == 0) {
                Text("۱. انتخاب مغز هدف:", color = ChampagneGoldLight, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = targetKind == 0,
                        onClick = { targetKind = 0 },
                        label = { Text("دریا", color = if (targetKind == 0) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = targetKind == 1,
                        onClick = { targetKind = 1 },
                        label = { Text("سارا", color = if (targetKind == 1) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = targetKind == 2,
                        onClick = { targetKind = 2 },
                        label = { Text("AI جدید / خارجی", color = if (targetKind == 2) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                        modifier = Modifier.weight(1.3f)
                    )
                }

                if (targetKind == 2) {
                    OutlinedTextField(
                        value = externalAiName,
                        onValueChange = { externalAiName = it },
                        label = { Text("نام هوش مصنوعی جدید یا خارجی") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = WarmIvoryMuted,
                            focusedTextColor = WarmIvory,
                            unfocusedTextColor = WarmIvory
                        )
                    )
                } else if (!editionConfig.effectiveCanSelfModify) {
                    Text(
                        "🔒 در نسخه مشتری تغییر شبکه عاطفی داخلی دریا/سارا قفل است؛ برای هوش‌های مصنوعی جدید از گزینه «AI جدید / خارجی» استفاده کنید.",
                        color = Color(0xFFF59E0B),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text("۲. الگوی خلق‌وخوی عاطفی و هیجانی:", color = ChampagneGoldLight, style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AffectiveTemperamentPreset.entries) { preset ->
                        val selected = selectedPreset == preset
                        FilterChip(
                            selected = selected,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.titleFa, color = if (selected) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                        )
                    }
                }
                Text(selectedPreset.descriptionFa, color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)

                Text("تعداد نرون‌های لایه پنهان عاطفی: ${hiddenNeurons.toInt()} نرون (۶ ورودی حسی ← ${hiddenNeurons.toInt()} ← ۵ خروجی عاطفی)", color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = hiddenNeurons,
                    onValueChange = { hiddenNeurons = it },
                    valueRange = 6f..20f,
                    colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                )

                Button(
                    onClick = {
                        isBusy = true
                        statusText = "در حال آموزش واقعی شبکه عصبی عاطفی برای $resolvedTargetName..."
                        scope.launch {
                            val res = viewModel.buildAndTrainAffectiveNeuralNet(
                                targetAiId = resolvedTargetId,
                                targetAiName = resolvedTargetName,
                                isInternalAfrinaTarget = isInternalTarget,
                                preset = selectedPreset,
                                hiddenNeurons = hiddenNeurons.toInt(),
                                epochs = 320
                            )
                            isBusy = false
                            res.onSuccess { (model, report) ->
                                lastTrainedModel = model
                                lastReport = report
                                statusText = "شبکه عصبی عاطفی برای «$resolvedTargetName» در ${report.elapsedMs}ms آموزش دید و فعال شد ✅"
                                livePrediction = viewModel.evaluateAffectiveState(resolvedTargetId, resolvedTargetName, testPhrase)
                            }.onFailure { err ->
                                statusText = err.message ?: "خطا در آموزش شبکه عصبی"
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                    modifier = Modifier.fillMaxWidth().testTag("train_affective_neural_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = DeepBlack)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ساخت و آموزش شبکه عصبی هیجانی و عاطفی", color = DeepBlack, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = testPhrase,
                    onValueChange = { testPhrase = it },
                    label = { Text("جمله نمونه کاربر برای تست زنده واکنش هیجانی شبکه") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val pred = viewModel.evaluateAffectiveState(resolvedTargetId, resolvedTargetName, testPhrase)
                            if (pred == null) {
                                statusText = "ابتدا شبکه عاطفی برای «$resolvedTargetName» بسازید و آموزش دهید."
                            } else {
                                livePrediction = pred
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("evaluate_affective_neural_button")
                ) {
                    Text("سنجش زنده حس، هیجان و همدلی AI", color = ChampagneGold)
                }

                livePrediction?.let { pred ->
                    Surface(color = SurfaceDark, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("حال‌وهوای زنده ${pred.targetAiName}: ${pred.dominantMoodFa}", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                            EmotionBar("مثبت‌نگری (Valence)", pred.valence, Color(0xFF4ADE80))
                            EmotionBar("هیجان و انرژی (Arousal)", pred.arousal, ChampagneGold)
                            EmotionBar("گرما و صمیمیت (Warmth)", pred.warmth, Color(0xFFF472B6))
                            EmotionBar("همدلی عاطفی (Empathy)", pred.empathy, Color(0xFF60A5FA))
                            EmotionBar("تمرکز تحلیلی (Focus)", pred.analyticalFocus, Color(0xFFA78BFA))
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = customModelName,
                    onValueChange = { customModelName = it },
                    label = { Text("نام شبکه عصبی جدید (مثلاً تحلیل رفتار مشتری / دسته‌بندی تصویر)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ActivationType.entries.forEach { act ->
                        val selected = customActivation == act
                        FilterChip(
                            selected = selected,
                            onClick = { customActivation = act },
                            label = { Text(act.name, color = if (selected) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = {
                        isBusy = true
                        statusText = "در حال ساخت و آموزش شبکه عصبی چندلایه (Backpropagation)..."
                        scope.launch {
                            val id = "mlp_" + customModelName.hashCode().toUInt()
                            val res = viewModel.buildAndTrainCustomNeuralNet(
                                modelId = id,
                                modelName = customModelName.ifBlank { "Custom AI Net" },
                                targetRole = externalAiName.ifBlank { "Standalone AI Module" },
                                hiddenNeurons = hiddenNeurons.toInt(),
                                activation = customActivation,
                                epochs = 320
                            )
                            isBusy = false
                            res.onSuccess { (model, report) ->
                                lastTrainedModel = model
                                lastReport = report
                                statusText = "شبکه ${report.architectureLabel} با موفقیت آموزش دید و ذخیره شد ✅"
                            }.onFailure { err ->
                                statusText = err.message ?: "خطا در آموزش شبکه"
                            }
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                    modifier = Modifier.fillMaxWidth().testTag("train_custom_mlp_button")
                ) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = DeepBlack)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("آموزش و ساخت شبکه عصبی جدید", color = DeepBlack, fontWeight = FontWeight.Bold)
                }
            }

            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
            }
            if (statusText.isNotEmpty()) {
                Text(statusText, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
            }

            lastReport?.let { rep ->
                Surface(color = SurfaceDark, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("گزارش آموزش واقعی (${rep.architectureLabel}):", color = ChampagneGoldLight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        Text(
                            "تکرار: ${rep.epochsCompleted} Epoch | افت خطا (Loss): ${"%.4f".format(rep.initialLoss)} ← ${"%.4f".format(rep.finalLoss)} | دقت: ${"%.1f".format(rep.accuracyPercent)}%",
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            lastTrainedModel?.let { model ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            exportedCode = viewModel.exportNeuralModelCode(
                                model = model,
                                asPyTorch = false,
                                isAffective = model.modelId.startsWith("affective_")
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("export_kotlin_neural_button")
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تولید کد Kotlin", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            exportedCode = viewModel.exportNeuralModelCode(
                                model = model,
                                asPyTorch = true,
                                isAffective = model.modelId.startsWith("affective_")
                            )
                        },
                        modifier = Modifier.weight(1f).testTag("export_pytorch_neural_button")
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, tint = WarmIvory, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تولید کد PyTorch", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (exportedCode.isNotBlank()) {
                Surface(color = SurfaceDark, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("کد شبکه عصبی آماده انتقال به AI دیگر:", color = ChampagneGold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Row {
                                TextButton(onClick = {
                                    onCopyCode(exportedCode)
                                    statusText = "کد شبکه عصبی کپی شد ✅"
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("کپی", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = {
                                    val path = if (exportedCode.contains("import torch")) {
                                        "neural_ai/generated_affective_net.py"
                                    } else {
                                        "app/src/main/java/com/afrina/aimuse/ai/GeneratedNeuralModule.kt"
                                    }
                                    onSendCodeToGitHubTab(exportedCode, path)
                                }) {
                                    Text("ارسال به گیت‌هاب ↗", color = Color(0xFF4ADE80), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Text(exportedCode.take(900), color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (savedModels.isNotEmpty()) {
                HorizontalDivider(color = WarmIvoryMuted.copy(alpha = 0.25f))
                Text("مدل‌های عصبی ذخیره‌شده در گوشی (${savedModels.size}):", color = ChampagneGoldLight, style = MaterialTheme.typography.labelMedium)
                savedModels.take(4).forEach { m ->
                    Text(
                        "• ${m.modelName} | دقت ${"%.0f".format(m.lastAccuracyPercent)}% | خطا ${"%.4f".format(m.lastLoss)}",
                        color = WarmIvoryMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun EmotionBar(label: String, value: Float, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = WarmIvory, style = MaterialTheme.typography.labelSmall)
            Text("${(value * 100).toInt()}%", color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { value.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = color,
            trackColor = DeepBlack
        )
    }
}
