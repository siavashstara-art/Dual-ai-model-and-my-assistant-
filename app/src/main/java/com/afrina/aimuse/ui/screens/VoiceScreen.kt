package com.afrina.aimuse.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.ui.viewmodel.AppLanguage
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val currentEmotion by viewModel.currentEmotion.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()

    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var voicePitch by remember(selectedCharId) {
        mutableFloatStateOf(if (selectedCharId == "eastern_muse") 1.12f else 0.98f)
    }
    var speechRate by remember(selectedCharId) {
        mutableFloatStateOf(if (selectedCharId == "eastern_muse") 0.95f else 1.02f)
    }
    var statusMessage by remember { mutableStateOf("آماده شنیدن صدای شما با لهجه روان و عامیانه") }
    var recognizedText by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsLocaleStatus by remember { mutableStateOf("") }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    // Real Android TextToSpeech Engine
    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isSpeaking = true
                    }
                    override fun onDone(utteranceId: String?) {
                        isSpeaking = false
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isSpeaking = false
                    }
                })
            } else {
                ttsLocaleStatus = "موتور تبدیل متن به گفتار روی این دستگاه فعال نیست."
            }
        }
        engine
    }

    fun speakWithBeautifulVoice(text: String) {
        if (!ttsReady) {
            ttsLocaleStatus = "سرویس TTS در حال آماده‌سازی یا بدون بسته زبانی است."
            return
        }
        val targetLocale = when (currentLanguage) {
            AppLanguage.FA -> Locale("fa", "IR")
            AppLanguage.AR -> Locale("ar", "SA")
            AppLanguage.EN -> Locale.US
        }
        val availability = tts.setLanguage(targetLocale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            ttsLocaleStatus = "بسته صوتی زبان ${currentLanguage.displayName} روی سیستم نصب نیست؛ در صورت پشتیبانی با صدای پیش‌فرض پخش می‌شود."
        } else {
            ttsLocaleStatus = "صدای باکیفیت ${currentLanguage.displayName} آماده است."
        }
        tts.setPitch(voicePitch)
        tts.setSpeechRate(speechRate)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "afrina_voice_${System.currentTimeMillis()}")
    }

    // Real Android SpeechRecognizer
    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer, tts) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusMessage = "در حال گوش دادن... راحت و صمیمی صحبت کن"
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }
            override fun onError(error: Int) {
                isListening = false
                statusMessage = "سرویس تشخیص گفتار خطا داد (کد $error). می‌تونی متن رو توی چت بفرستی یا دوباره بزنی."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    recognizedText = spoken
                    val role = if (selectedCharId == "eastern_muse") "Eastern Muse (Creative Director)" else "Western Muse (Engineering Director)"
                    viewModel.sendMessage(spoken, role)
                    statusMessage = "پیامت دریافت شد و به دستیار ارسال گردید!"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    recognizedText = partial
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        onDispose {
            speechRecognizer?.destroy()
            tts.stop()
            tts.shutdown()
        }
    }

    fun startRealVoiceCapture() {
        if (speechRecognizer == null) {
            statusMessage = "سرویس تشخیص گفتار گوگل/سیستم روی این شبیه‌ساز یا دستگاه نصب نیست."
            return
        }
        val localeTag = when (currentLanguage) {
            AppLanguage.FA -> "fa-IR"
            AppLanguage.AR -> "ar-SA"
            AppLanguage.EN -> "en-US"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer.startListening(intent)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            startRealVoiceCapture()
        } else {
            statusMessage = "برای مکالمه صوتی نیاز به اجازه دسترسی میکروفون داریم."
        }
    }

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
    val voiceType = if (selectedCharId == "eastern_muse") {
        "صدای مخملی و دلنشین سوپرانو (گرم و صمیمی)"
    } else {
        "صدای شفاف و خوش‌آهنگ آلتو (دقیق و پرانرژی)"
    }

    val sampleColloquialLine = remember(selectedCharId, currentLanguage) {
        when (currentLanguage) {
            AppLanguage.FA -> if (selectedCharId == "eastern_muse") {
                "سلام عزیزم! من دریام. بگو ببینم امروز دوست داری چه استایل و لوکیشن محشری رو با هم تست کنیم؟"
            } else {
                "سلام دوست خوبم! من سارا هستم. هر کار فنی، طراحی معماری یا رفع باگی که داری با هم خیلی راحت انجامش می‌دیم."
            }
            AppLanguage.AR -> if (selectedCharId == "eastern_muse") {
                "أهلاً بكِ يا غالية! أنا درية، جاهزة نصمم اليوم أجمل إطلالة ملكية."
            } else {
                "أهلاً بك! أنا سارة، جميع الأنظمة البرمجية جاهزة لخدمتك بأعلى دقة."
            }
            AppLanguage.EN -> if (selectedCharId == "eastern_muse") {
                "Hey darling, I'm Darya! Let's craft an unforgettable haute couture look today."
            } else {
                "Hi there, I'm Sara. All engineering systems and workflows are ready for your command."
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Voice Studio & Colloquial Speech", color = ChampagneGold) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Character Switcher
            item {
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
            }

            // Voice Persona & Mood Card
            item {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Active Persona: $characterName", color = WarmIvory, fontWeight = FontWeight.Bold)
                            Text(voiceType, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                            Text("Language: ${currentLanguage.displayName} (محاوره‌ای و روان)", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Badge(containerColor = ChampagneGold) {
                            Text("Mood: $currentEmotion", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Live Audio Waveform Canvas
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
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
                            val factor = if (isListening || isSpeaking) {
                                kotlin.math.sin(Math.toRadians((wavePhase + (i * 20)).toDouble())).toFloat()
                            } else {
                                kotlin.math.sin(Math.toRadians((wavePhase * 0.3 + (i * 10)).toDouble())).toFloat() * 0.3f
                            }
                            val barHeight = (h * 0.38f * kotlin.math.abs(factor)).coerceAtLeast(6f)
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

                    Text(
                        text = when {
                            isListening -> "در حال شنیدن صحبت شما..."
                            isSpeaking -> "در حال پخش صدای $characterName..."
                            else -> "پروفایل صوتی و طنین صدا آماده است"
                        },
                        color = WarmIvory,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                    )
                }
            }

            // Microphone Action
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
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
                                if (isListening) {
                                    speechRecognizer?.stopListening()
                                    isListening = false
                                } else {
                                    if (hasAudioPermission) {
                                        startRealVoiceCapture()
                                    } else {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier
                                .size(88.dp)
                                .testTag("voice_mic_button")
                        ) {
                            Icon(
                                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = "Microphone",
                                tint = if (isListening) DeepBlack else ChampagneGold,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusMessage,
                        color = ChampagneGoldLight,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Beautiful Voice Timbre Controls & Playback
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تنظیم ظرافت و زیبایی صدا (Voice Timbre)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        }

                        Text("زیر و بم صدا (Pitch): ${"%.2f".format(voicePitch)}x", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = voicePitch,
                            onValueChange = { voicePitch = it },
                            valueRange = 0.8f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                        )

                        Text("سرعت صحبت روان (Speed): ${"%.2f".format(speechRate)}x", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = speechRate,
                            onValueChange = { speechRate = it },
                            valueRange = 0.8f..1.25f,
                            colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                        )

                        Text(
                            text = "نمونه لحن محاوره‌ای: \"$sampleColloquialLine\"",
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val latestReply = chatMessages.lastOrNull { it.sender == "character" }?.text
                                    speakWithBeautifulVoice(latestReply ?: sampleColloquialLine)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("play_voice_sample_button")
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = DeepBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("پخش صدای $characterName", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                            if (isSpeaking) {
                                OutlinedButton(
                                    onClick = {
                                        tts.stop()
                                        isSpeaking = false
                                    }
                                ) {
                                    Text("توقف", color = ChampagneGold)
                                }
                            }
                        }

                        if (ttsLocaleStatus.isNotEmpty()) {
                            Text(ttsLocaleStatus, color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (recognizedText.isNotEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("متن شنیده‌شده:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(recognizedText, color = WarmIvory, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
