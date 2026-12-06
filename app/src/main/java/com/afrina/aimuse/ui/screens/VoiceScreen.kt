package com.afrina.aimuse.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val currentEmotion by viewModel.currentEmotion.collectAsState()
    var isListening by remember { mutableStateOf(false) }
    var speechSimulationText by remember { mutableStateOf("") }

    val infiniteTransition = rememberInfiniteTransition(label = "audio_wave")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val characterName = if (selectedCharId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
    val voiceType = if (selectedCharId == "eastern_muse") "Melodic Persian/English Soprano (Pitch 1.1x)" else "Crisp Analytical Alto (Pitch 0.95x)"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Voice Interaction & Emotion Presence", color = ChampagneGold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark)
            )
        },
        containerColor = DeepBlack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Character Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.selectCharacter("eastern_muse") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedCharId == "eastern_muse") ChampagneGold else CardDark
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Darya (دریا)",
                        color = if (selectedCharId == "eastern_muse") DeepBlack else WarmIvory,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { viewModel.selectCharacter("western_muse") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedCharId == "western_muse") ChampagneGold else CardDark
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Sara (سارا)",
                        color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Emotion State Badge
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(14.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Active Persona: $characterName", color = WarmIvory, fontWeight = FontWeight.Bold)
                        Text(voiceType, color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    Badge(containerColor = ChampagneGold) {
                        Text("Mood: $currentEmotion", color = DeepBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Live Audio Waveform Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(SurfaceDark, shape = RoundedCornerShape(16.dp))
                    .border(1.dp, ChampagneGold, shape = RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val centerY = h / 2
                    val barCount = 32
                    val barWidth = w / (barCount * 1.5f)

                    for (i in 0 until barCount) {
                        val factor = if (isListening) {
                            kotlin.math.sin(Math.toRadians((wavePhase + (i * 20)).toDouble())).toFloat()
                        } else {
                            kotlin.math.sin(Math.toRadians((wavePhase * 0.3 + (i * 10)).toDouble())).toFloat() * 0.3f
                        }
                        val barHeight = (h * 0.35f * kotlin.math.abs(factor)).coerceAtLeast(6f)
                        val x = i * (barWidth * 1.5f) + 12f

                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(ChampagneGoldLight, ChampagneGold, AccentBronze)
                            ),
                            topLeft = Offset(x, centerY - barHeight / 2),
                            size = Size(barWidth, barHeight)
                        )
                    }
                }

                if (isListening) {
                    Text(
                        text = "Real-time Persian & English Audio Analysis...",
                        color = WarmIvory,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                    )
                }
            }

            // Interactive Microphone Center Button
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = if (isListening) listOf(ChampagneGold, DeepBlack) else listOf(SurfaceDark, CardDark)
                        ),
                        shape = CircleShape
                    )
                    .border(2.dp, ChampagneGold, shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = {
                        isListening = !isListening
                        if (isListening) {
                            speechSimulationText = if (selectedCharId == "eastern_muse") {
                                "دریا: سلام! گوش فرامی‌دهم به دیدگاه شما در مورد پالت رنگ و لباس‌های شب فاخر."
                            } else {
                                "سارا: سیستم‌های تحلیل کاتلین و معماری آماده دریافت دستورات مهندسی شماست."
                            }
                        }
                    },
                    modifier = Modifier.size(90.dp)
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.VolumeUp else Icons.Default.Mic,
                        contentDescription = "Microphone",
                        tint = if (isListening) DeepBlack else ChampagneGold,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Text(
                text = if (isListening) "Listening (Tap to interrupt/pause)..." else "Tap microphone to speak",
                style = MaterialTheme.typography.titleMedium,
                color = WarmIvory,
                fontWeight = FontWeight.Bold
            )

            if (speechSimulationText.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Live Speech Utterance", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(speechSimulationText, color = WarmIvory, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
