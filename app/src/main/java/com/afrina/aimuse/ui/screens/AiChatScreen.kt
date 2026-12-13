package com.afrina.aimuse.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.model.PersonalityCatalog
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.ui.viewmodel.AppLanguage
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val messages by viewModel.chatMessages.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val voiceProfile by viewModel.voiceProfile.collectAsState(initial = UserVoiceProfile())
    val activeArchetypes = remember(selectedCharId) { PersonalityCatalog.archetypesFor(selectedCharId) }
    val activeArchetypeId = if (selectedCharId == "eastern_muse") voiceProfile.daryaPersonalityId else voiceProfile.saraPersonalityId
    val activeArchetype = remember(selectedCharId, activeArchetypeId) {
        PersonalityCatalog.findById(selectedCharId, activeArchetypeId)
    }
    var inputText by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember(context) {
        TextToSpeech(context) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
    }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun speakMessage(text: String) {
        if (!ttsReady) return
        val locale = when (currentLanguage) {
            AppLanguage.FA -> Locale.forLanguageTag("fa-IR")
            AppLanguage.AR -> Locale.forLanguageTag("ar-SA")
            AppLanguage.EN -> Locale.US
        }
        tts.setLanguage(locale)
        tts.setPitch(activeArchetype.ttsPitch)
        tts.setSpeechRate(activeArchetype.ttsSpeechRate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "chat_tts_${System.currentTimeMillis()}")
    }

    val characterRole = if (selectedCharId == "eastern_muse") {
        "Darya (دریا - Eastern Muse)"
    } else {
        "Sara (سارا - Western Muse)"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(characterRole, color = ChampagneGold, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(connectionStatus.label, color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                    }
                },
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
        ) {
            // Quick Character Switcher Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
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
                        "دریا (Darya)",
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
                        "سارا (Sara)",
                        color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeArchetypes) { archetype ->
                    val isSel = archetype.id == activeArchetypeId
                    FilterChip(
                        selected = isSel,
                        onClick = { viewModel.setCharacterPersonality(selectedCharId, archetype.id) },
                        label = { Text(archetype.titleFa, color = if (isSel) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                            Text(
                                text = if (selectedCharId == "eastern_muse") {
                                    "دریا: سلام عزیزم! آماده‌ام با هم درباره مد، لباس، میکاپ یا سناریوهای تبلیغاتی صحبت کنیم."
                                } else {
                                    "سارا: سلام دوست خوبم! هر سوالی درباره کد، معماری برنامه، یا هماهنگی پروژه‌ها داری بپرس."
                                },
                                modifier = Modifier.padding(14.dp),
                                color = ChampagneGoldLight
                            )
                        }
                    }
                }

                items(messages) { msg ->
                    val isUser = msg.sender == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isUser) ChampagneGold else CardDark
                            ),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.text,
                                    color = if (isUser) DeepBlack else WarmIvory
                                )
                                if (!isUser) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(
                                            onClick = { speakMessage(msg.text) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Filled.VolumeUp,
                                                contentDescription = "Listen to message",
                                                tint = ChampagneGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isGenerating) {
                    item {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = ChampagneGold,
                            trackColor = SurfaceDark
                        )
                    }
                }
            }

            Surface(
                color = SurfaceDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("پیامت رو به فارسی، عربی یا انگلیسی بنویس...", color = WarmIvoryMuted) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ChampagneGold,
                            unfocusedBorderColor = WarmIvoryMuted,
                            focusedTextColor = WarmIvory,
                            unfocusedTextColor = WarmIvory
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                viewModel.sendMessage(inputText, characterRole)
                                inputText = ""
                            }
                        },
                        modifier = Modifier.testTag("chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ChampagneGold)
                    }
                }
            }
        }
    }
}
