package com.afrina.aimuse.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.afrina.aimuse.R
import com.afrina.aimuse.audio.VoiceTurnController
import com.afrina.aimuse.model.PersonalityCatalog
import com.afrina.aimuse.ui.components.drawEnvironmentBackdrop
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.ui.viewmodel.AppLanguage
import kotlinx.coroutines.delay
import java.util.Locale

private fun splitSentencesForTts(text: String): List<String> {
    return text.split(Regex("(?<=[.!؟?\\n])\\s+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .ifEmpty { listOf(text.trim()).filter { it.isNotEmpty() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val currentEmotion by viewModel.currentEmotion.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val avatarConfig by viewModel.avatarConfig.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val voiceProfile by viewModel.voiceProfile.collectAsState(initial = com.afrina.aimuse.network.UserVoiceProfile())

    val activeArchetypes = remember(selectedCharId) { PersonalityCatalog.archetypesFor(selectedCharId) }
    val activeArchetypeId = if (selectedCharId == "eastern_muse") voiceProfile.daryaPersonalityId else voiceProfile.saraPersonalityId
    val activeArchetype = remember(selectedCharId, activeArchetypeId) {
        PersonalityCatalog.findById(selectedCharId, activeArchetypeId)
    }

    var isVideoMode by remember { mutableStateOf(true) }
    var isCallActive by remember { mutableStateOf(false) }
    var callSeconds by remember { mutableIntStateOf(0) }
    var isListening by remember { mutableStateOf(false) }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var isEnrollingVoice by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var liveMicLevel by remember { mutableFloatStateOf(0f) }
    var customCallName by remember(voiceProfile.preferredCallName) { mutableStateOf(voiceProfile.preferredCallName) }

    var pendingSegments by remember { mutableStateOf<List<String>>(emptyList()) }
    var spokenSegmentIndex by remember { mutableIntStateOf(0) }
    var activeBatchToken by remember { mutableLongStateOf(0L) }
    var interruptedContextForNextTurn by remember { mutableStateOf("") }

    var voicePitch by remember(selectedCharId, activeArchetype.id) {
        mutableFloatStateOf(activeArchetype.ttsPitch)
    }
    var speechRate by remember(selectedCharId, activeArchetype.id) {
        mutableFloatStateOf(activeArchetype.ttsSpeechRate)
    }
    var statusMessage by remember {
        mutableStateOf("برای شروع مکالمه زنده، دکمه سبز «برقراری تماس» را بزن.")
    }
    var liveSubtitle by remember { mutableStateOf("") }
    var quickInput by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsNeedsPersianPack by remember { mutableStateOf(false) }
    var lastSpokenMsgId by remember { mutableLongStateOf(-1L) }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val turnController = remember { VoiceTurnController() }

    // Call timer loop
    LaunchedEffect(isCallActive) {
        if (isCallActive) {
            callSeconds = 0
            while (isCallActive) {
                delay(1000L)
                callSeconds++
            }
        }
    }

    // Android TextToSpeech Engine with segment tracking for live interruption & continuation
    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isSpeaking = true
                        val parts = utteranceId.orEmpty().split("_")
                        val segIdx = parts.getOrNull(2)?.toIntOrNull()
                        if (segIdx != null) {
                            spokenSegmentIndex = segIdx
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        val parts = utteranceId.orEmpty().split("_")
                        val batch = parts.getOrNull(1)?.toLongOrNull()
                        val segIdx = parts.getOrNull(2)?.toIntOrNull()
                        if (batch == activeBatchToken && (segIdx == null || segIdx >= pendingSegments.lastIndex)) {
                            isSpeaking = false
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isSpeaking = false
                    }
                })
            } else {
                statusMessage = "موتور TTS سیستم در دسترس نیست؛ پاسخ‌ها به‌صورت زیرنویس زنده نمایش داده می‌شوند."
            }
        }
        engine
    }

    fun captureInterruptedSpeechContext() {
        if (pendingSegments.isNotEmpty()) {
            val spoken = pendingSegments.take((spokenSegmentIndex + 1).coerceAtMost(pendingSegments.size)).joinToString(" ")
            val remaining = pendingSegments.drop(spokenSegmentIndex + 1).joinToString(" ")
            interruptedContextForNextTurn = if (remaining.isNotBlank()) {
                "Spoken so far: '$spoken' | Interrupted before saying: '$remaining'"
            } else {
                "Just finished: '$spoken'"
            }
        }
    }

    fun startPatientVoiceSession(enrollMode: Boolean = false, bargeInMonitor: Boolean = false) {
        val charRole = if (selectedCharId == "eastern_muse") "Darya (دریا - Eastern Muse)" else "Sara (سارا - Western Muse)"
        if (!bargeInMonitor) {
            tts.stop()
            isSpeaking = false
        }
        isEnrollingVoice = enrollMode
        isRecordingAudio = !bargeInMonitor
        if (!isCallActive && !enrollMode && !bargeInMonitor) isCallActive = true

        if (!bargeInMonitor) {
            statusMessage = if (enrollMode) {
                "در حال ضبط صدای مرجع شما (۳ تا ۵ ثانیه واضح صحبت کن)..."
            } else {
                "گوش‌به‌زنگم! راحت صحبت کن؛ تا جمله‌ات کامل نشود وسط حرفت نمی‌آیم..."
            }
        }

        turnController.startSession(
            scope = coroutineScope,
            startInBargeInMonitor = bargeInMonitor,
            autoStopOnSilence = true,
            silencePatienceMs = if (enrollMode) 2200L else (voiceProfile.turnPatienceSeconds * 1000L).toLong(),
            onBargeInDetected = {
                captureInterruptedSpeechContext()
                tts.stop()
                isSpeaking = false
                isEnrollingVoice = false
                isRecordingAudio = true
                statusMessage = "صدایت را شنیدم! حرفم را قطع کردم؛ بفرما گوش می‌کنم..."
            },
            onSpeechStarted = {
                if (!enrollMode) {
                    statusMessage = "می‌شنوم... وقتی کامل تمام کردی خودش با صبر ارسال می‌شود."
                }
            },
            onAmplitude = { amp -> liveMicLevel = amp },
            onCapturedWav = { wavBytes ->
                isRecordingAudio = false
                val wasEnroll = isEnrollingVoice
                isEnrollingVoice = false
                if (wasEnroll) {
                    viewModel.enrollOwnerVoice(wavBytes)
                    statusMessage = "نمونه صدای شما (${voiceProfile.preferredCallName}) ثبت شد! ✅"
                } else {
                    val ctx = interruptedContextForNextTurn
                    interruptedContextForNextTurn = ""
                    statusMessage = "صدایت کامل دریافت شد (${wavBytes.size / 1024} KB)؛ در حال پاسخ..."
                    viewModel.sendAudioMessage(
                        audioBytes = wavBytes,
                        mimeType = "audio/wav",
                        characterRole = charRole,
                        interruptedContext = ctx
                    )
                }
            },
            onTooShort = {
                isRecordingAudio = false
                isEnrollingVoice = false
                statusMessage = "ضبط بسیار کوتاه بود؛ لطفاً کمی واضح‌تر صحبت کن."
            },
            onError = { err ->
                isRecordingAudio = false
                isEnrollingVoice = false
                statusMessage = "خطای میکروفون: $err"
            }
        )
    }

    fun playSubtleCallChime() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 180)
        } catch (_: Exception) {
        }
    }

    fun speakWithBeautifulVoice(text: String) {
        liveSubtitle = text
        if (isMuted || !ttsReady) return

        turnController.stopAll()
        tts.stop()

        val targetLocale = when (currentLanguage) {
            AppLanguage.FA -> Locale("fa", "IR")
            AppLanguage.AR -> Locale("ar", "SA")
            AppLanguage.EN -> Locale.US
        }
        val availability = tts.setLanguage(targetLocale)
        if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (currentLanguage == AppLanguage.FA) {
                ttsNeedsPersianPack = true
                val arAvailability = tts.setLanguage(Locale("ar", "SA"))
                if (arAvailability == TextToSpeech.LANG_MISSING_DATA || arAvailability == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.language = Locale.getDefault()
                }
            } else {
                tts.language = Locale.getDefault()
            }
        } else {
            ttsNeedsPersianPack = false
            try {
                val bestVoice = tts.voices?.firstOrNull {
                    it.locale.language == targetLocale.language && !it.isNetworkConnectionRequired
                } ?: tts.voices?.firstOrNull {
                    it.locale.language == targetLocale.language
                }
                if (bestVoice != null) {
                    tts.voice = bestVoice
                }
            } catch (_: Exception) {
            }
        }

        tts.setPitch(voicePitch)
        tts.setSpeechRate(speechRate)

        val segments = splitSentencesForTts(text)
        pendingSegments = segments
        spokenSegmentIndex = 0
        val batch = System.currentTimeMillis()
        activeBatchToken = batch

        if (segments.isEmpty()) return
        isSpeaking = true
        segments.forEachIndexed { idx, segment ->
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts.speak(segment, mode, null, "seg_${batch}_$idx")
        }
    }

    // Automatically activate live barge-in listener whenever TTS is speaking during an active call
    LaunchedEffect(isSpeaking, isCallActive, hasAudioPermission, voiceProfile.autoBargeInEnabled, isRecordingAudio) {
        if (isSpeaking && isCallActive && hasAudioPermission && voiceProfile.autoBargeInEnabled && !isRecordingAudio && !turnController.isRunning) {
            startPatientVoiceSession(enrollMode = false, bargeInMonitor = true)
        }
    }

    // Automatically speak newly received character messages during an active call
    LaunchedEffect(chatMessages.size, isCallActive) {
        if (isCallActive) {
            val latest = chatMessages.lastOrNull()
            if (latest != null && latest.sender == "character" && latest.id != lastSpokenMsgId) {
                lastSpokenMsgId = latest.id
                speakWithBeautifulVoice(latest.text)
            }
        }
    }

    fun stopAndSendRecordedVoice() {
        turnController.finishAndDeliver()
    }

    fun interruptAvatarAndListenNow() {
        captureInterruptedSpeechContext()
        tts.stop()
        isSpeaking = false
        if (turnController.isRunning) {
            isRecordingAudio = true
            isEnrollingVoice = false
            turnController.triggerManualCaptureNow()
            statusMessage = "صحبت آواتار قطع شد؛ گوش‌به‌زنگ شما هستم..."
        } else if (hasAudioPermission) {
            startPatientVoiceSession(enrollMode = false, bargeInMonitor = false)
        }
    }

    // SpeechRecognizer (Fast dictation when Google App is present) + ActivityResult fallback dialog
    val recognitionDialogLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull().orEmpty()
        if (spoken.isNotBlank()) {
            if (!isCallActive) isCallActive = true
            val role = if (selectedCharId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
            val ctx = interruptedContextForNextTurn
            interruptedContextForNextTurn = ""
            statusMessage = "شنیدم: «$spoken»"
            viewModel.sendMessage(spoken, role, interruptedContext = ctx)
        }
    }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer, tts) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusMessage = "گوش‌به‌زنگم... تا جمله‌ات تمام نشود قطعش نمی‌کنم!"
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }
            override fun onError(error: Int) {
                isListening = false
                statusMessage = "تایپ صوتی سریع پاسخ نداد (کد $error). از دکمه «صحبت مستقیم با AI» استفاده کن!"
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull().orEmpty()
                if (spoken.isNotBlank()) {
                    val role = if (selectedCharId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
                    val ctx = interruptedContextForNextTurn
                    interruptedContextForNextTurn = ""
                    statusMessage = "شنیدم: «$spoken» — در حال پاسخ..."
                    viewModel.sendMessage(spoken, role, interruptedContext = ctx)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        onDispose {
            turnController.stopAll()
            speechRecognizer?.destroy()
            tts.stop()
            tts.shutdown()
        }
    }

    fun startSpeechDictation() {
        captureInterruptedSpeechContext()
        tts.stop()
        isSpeaking = false
        turnController.stopAll()
        val patienceMs = (voiceProfile.turnPatienceSeconds * 1000L).toLong()
        val localeTag = when (currentLanguage) {
            AppLanguage.FA -> "fa-IR"
            AppLanguage.AR -> "ar-SA"
            AppLanguage.EN -> "en-US"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "با دریا یا سارا صحبت کن...")
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, patienceMs)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, (patienceMs * 85L) / 100L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
        }
        if (speechRecognizer != null) {
            try {
                speechRecognizer.startListening(intent)
                return
            } catch (_: Exception) {
            }
        }
        try {
            recognitionDialogLauncher.launch(intent)
        } catch (_: Exception) {
            statusMessage = "سرویس گفتار گوگل نصب نیست؛ از دکمه «صحبت مستقیم با AI» استفاده کن!"
        }
    }

    val callPermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasAudioPermission = results[Manifest.permission.RECORD_AUDIO] == true || hasAudioPermission
        hasCameraPermission = results[Manifest.permission.CAMERA] == true || hasCameraPermission
        if (hasAudioPermission) {
            statusMessage = if (hasCameraPermission) {
                "دوربین و میکروفون آماده شدند! می‌تونی صحبت کنی."
            } else {
                "میکروفون آماده است! برای شروع صحبت، دکمه ضبط صدا رو بزن."
            }
        }
    }

    val audioOnlyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            startPatientVoiceSession(enrollMode = false, bargeInMonitor = false)
        } else {
            statusMessage = "اجازه میکروفون داده نشد؛ می‌توانی از تایپ سریع داخل تماس استفاده کنی."
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "call_anim")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val breathingScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isSpeaking) 1.04f else 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val characterName = if (selectedCharId == "eastern_muse") "دریا (Darya)" else "سارا (Sara)"
    val avatarDrawable = if (selectedCharId == "eastern_muse") R.drawable.img_darya_avatar else R.drawable.img_sara_avatar
    val portraitDrawable = if (selectedCharId == "eastern_muse") R.drawable.img_darya_portrait else R.drawable.img_sara_portrait
    val activeEnv = avatarConfig?.environment ?: "Grand Home Living Salon"

    val greetingLine = remember(selectedCharId, currentLanguage, voiceProfile.preferredCallName) {
        val owner = voiceProfile.preferredCallName
        when (currentLanguage) {
            AppLanguage.FA -> if (selectedCharId == "eastern_muse") {
                "سلام $owner! تماس تصویری وصل شد. من دریام؛ دکمه میکروفون رو بزن و بگو امروز چطور کمکت کنم؟"
            } else {
                "سلام $owner! من سارا هستم و تماس برقرار شد. هر کاری داری بگو تا سریع انجامش بدیم!"
            }
            AppLanguage.AR -> if (selectedCharId == "eastern_muse") {
                "أهلاً $owner! أنا درية، يسعدني التحدث معك الآن."
            } else {
                "أهلاً $owner! أنا سارة، جميع الأنظمة جاهزة لخدمتك."
            }
            AppLanguage.EN -> if (selectedCharId == "eastern_muse") {
                "Hey $owner! I'm Darya, our live call is connected. Tap speak and tell me what we should create today!"
            } else {
                "Hi $owner! Sara here on live call. Tap speak and let's build something extraordinary."
            }
        }
    }

    val formattedTimer = remember(callSeconds) {
        val m = callSeconds / 60
        val s = callSeconds % 60
        "%02d:%02d".format(m, s)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("تماس صوتی و تصویری زنده", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isCallActive) "در حال مکالمه با $characterName • $formattedTimer" else "آماده برقراری تماس با آواتار",
                            color = if (isCallActive) Color(0xFF4ADE80) else WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("voice_back_button")) {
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
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Character Switcher & Call Type Toggle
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
                        Text("دریا (Darya)", color = if (selectedCharId == "eastern_muse") DeepBlack else WarmIvory, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.selectCharacter("western_muse") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedCharId == "western_muse") ChampagneGold else CardDark
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("سارا (Sara)", color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isVideoMode,
                        onClick = { isVideoMode = true },
                        label = { Text("تماس تصویری (Video)", color = if (isVideoMode) DeepBlack else WarmIvory) },
                        leadingIcon = { Icon(Icons.Default.VideoCall, contentDescription = null, tint = if (isVideoMode) DeepBlack else ChampagneGold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isVideoMode,
                        onClick = { isVideoMode = false },
                        label = { Text("تماس صوتی (Audio)", color = if (!isVideoMode) DeepBlack else WarmIvory) },
                        leadingIcon = { Icon(Icons.Default.Call, contentDescription = null, tint = if (!isVideoMode) DeepBlack else ChampagneGold) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Personality Archetype Switcher
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "تیپ شخصیتی فعلی: ${activeArchetype.titleFa} (${activeArchetype.badgeFa})",
                        color = ChampagneGoldLight,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(activeArchetypes) { archetype ->
                            val selected = archetype.id == activeArchetype.id
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    viewModel.setCharacterPersonality(selectedCharId, archetype.id)
                                    statusMessage = "تیپ شخصیتی به «${archetype.titleFa}» تغییر کرد ✨"
                                },
                                label = {
                                    Text(
                                        text = archetype.titleFa,
                                        color = if (selected) DeepBlack else WarmIvory,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                                modifier = Modifier.testTag("personality_chip_${archetype.id}")
                            )
                        }
                    }
                }
            }

            // Live Video Call Stage (with real CameraX Self-View PiP) OR Voice Call Stage
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isVideoMode) 330.dp else 210.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            width = if (isSpeaking || isCallActive) 2.5.dp else 1.5.dp,
                            color = if (isCallActive) Color(0xFF4ADE80) else ChampagneGold,
                            shape = RoundedCornerShape(20.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawEnvironmentBackdrop(activeEnv)
                    }

                    if (isVideoMode) {
                        Image(
                            painter = painterResource(id = avatarDrawable),
                            contentDescription = characterName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = breathingScale
                                    scaleY = breathingScale
                                }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.45f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.80f)
                                        )
                                    )
                                )
                        )

                        // Self-view Front Camera PiP window in top-end when call + camera permission active
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .size(width = 86.dp, height = 114.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .border(1.5.dp, ChampagneGold, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCallActive && hasCameraPermission) {
                                AndroidView(
                                    factory = { ctx ->
                                        PreviewView(ctx).apply {
                                            scaleType = PreviewView.ScaleType.FILL_CENTER
                                        }
                                    },
                                    update = { previewView ->
                                        val providerFuture = ProcessCameraProvider.getInstance(context)
                                        providerFuture.addListener({
                                            try {
                                                val cameraProvider = providerFuture.get()
                                                val preview = Preview.Builder().build().also {
                                                    it.surfaceProvider = previewView.surfaceProvider
                                                }
                                                cameraProvider.unbindAll()
                                                val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                                } else {
                                                    CameraSelector.DEFAULT_BACK_CAMERA
                                                }
                                                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                                            } catch (_: Exception) {
                                            }
                                        }, ContextCompat.getMainExecutor(context))
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (hasCameraPermission) Icons.Default.Videocam else Icons.Default.VideocamOff,
                                        contentDescription = null,
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isCallActive) "دوربین شما" else "تصویر شما",
                                        color = WarmIvory,
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(id = portraitDrawable),
                                contentDescription = characterName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(110.dp)
                                    .graphicsLayer {
                                        scaleX = breathingScale
                                        scaleY = breathingScale
                                    }
                                    .clip(CircleShape)
                                    .border(2.5.dp, if (isSpeaking) Color(0xFF4ADE80) else ChampagneGold, CircleShape)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth(0.7f)
                                    .height(34.dp)
                            ) {
                                val w = size.width
                                val h = size.height
                                val barCount = 24
                                val barW = w / (barCount * 1.6f)
                                for (i in 0 until barCount) {
                                    val amp = if (isListening || isRecordingAudio || isSpeaking || isCallActive) {
                                        kotlin.math.sin(Math.toRadians((wavePhase + i * 24).toDouble())).toFloat()
                                    } else 0.15f
                                    val bh = (h * 0.8f * kotlin.math.abs(amp)).coerceAtLeast(4f)
                                    drawRect(
                                        color = ChampagneGold,
                                        topLeft = Offset(i * (barW * 1.6f), (h - bh) / 2f),
                                        size = Size(barW, bh)
                                    )
                                }
                            }
                        }
                    }

                    // Top Status Pill
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = when {
                                isRecordingAudio -> "🎙️ در حال ضبط صدا..."
                                isCallActive -> "● زنده • $formattedTimer"
                                else -> "آماده تماس • $currentEmotion"
                            },
                            color = when {
                                isRecordingAudio -> Color(0xFFF87171)
                                isCallActive -> Color(0xFF4ADE80)
                                else -> ChampagneGoldLight
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    // Live Subtitle Overlay
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (liveSubtitle.isNotEmpty()) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.76f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = liveSubtitle,
                                    color = WarmIvory,
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "$characterName • ${activeEnv.substringBefore(" (")}",
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // Primary Call Controls Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Start / End Call Button
                    Button(
                        onClick = {
                            if (!isCallActive) {
                                isCallActive = true
                                playSubtleCallChime()
                                val missing = buildList {
                                    if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
                                    if (isVideoMode && !hasCameraPermission) add(Manifest.permission.CAMERA)
                                }
                                if (missing.isNotEmpty()) {
                                    callPermissionsLauncher.launch(missing.toTypedArray())
                                }
                                statusMessage = "تماس برقرار شد! دکمه میکروفون رو بزن و با دریا/سارا صحبت کن."
                                speakWithBeautifulVoice(greetingLine)
                            } else {
                                isCallActive = false
                                isListening = false
                                isRecordingAudio = false
                                turnController.stopAll()
                                speechRecognizer?.stopListening()
                                tts.stop()
                                isSpeaking = false
                                statusMessage = "تماس پایان یافت."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCallActive) Color(0xFFDC2626) else Color(0xFF16A34A)
                        ),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("call_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isCallActive) Icons.Default.CallEnd else if (isVideoMode) Icons.Default.VideoCall else Icons.Default.Call,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isCallActive) "قطع تماس" else "برقراری تماس",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Primary Voice Record -> Direct Gemini Multimodal Audio Understanding + Barge-in interrupt
                    FilledIconButton(
                        onClick = {
                            if (isRecordingAudio) {
                                stopAndSendRecordedVoice()
                            } else if (isSpeaking) {
                                interruptAvatarAndListenNow()
                            } else if (hasAudioPermission) {
                                startPatientVoiceSession(enrollMode = false, bargeInMonitor = false)
                            } else {
                                audioOnlyPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isRecordingAudio) Color(0xFFDC2626) else ChampagneGold
                        ),
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("voice_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isRecordingAudio) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "ضبط صدای زنده",
                            tint = if (isRecordingAudio) Color.White else DeepBlack
                        )
                    }

                    // Mute / Unmute TTS Speaker
                    FilledIconButton(
                        onClick = {
                            isMuted = !isMuted
                            if (isMuted) {
                                turnController.stopAll()
                                tts.stop()
                                isSpeaking = false
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = CardDark),
                        modifier = Modifier
                            .size(52.dp)
                            .border(1.dp, WarmIvoryMuted, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            contentDescription = "بلندگو",
                            tint = if (isMuted) Color(0xFFF87171) else ChampagneGold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(statusMessage, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)

                if (liveMicLevel > 0.03f || isRecordingAudio || (isSpeaking && voiceProfile.autoBargeInEnabled)) {
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { liveMicLevel.coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (isRecordingAudio) Color(0xFF4ADE80) else ChampagneGold,
                        trackColor = CardDark
                    )
                }

                if (isSpeaking) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { interruptAvatarAndListenNow() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("interrupt_and_listen_button")
                    ) {
                        Icon(Icons.Default.FrontHand, contentDescription = null, tint = ChampagneGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("صحبتش را قطع کن و حرف بزن (یا همین الان صحبت کن!)", color = ChampagneGold)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isRecordingAudio) stopAndSendRecordedVoice()
                            else if (isSpeaking) interruptAvatarAndListenNow()
                            else if (hasAudioPermission) startPatientVoiceSession(enrollMode = false, bargeInMonitor = false)
                            else audioOnlyPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_native_record_button")
                    ) {
                        Icon(
                            imageVector = if (isRecordingAudio) Icons.Default.Stop else Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = if (isRecordingAudio) Color(0xFFF87171) else ChampagneGold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRecordingAudio) "توقف و ارسال صدا" else "صحبت مستقیم با AI",
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (hasAudioPermission) {
                                if (!isCallActive) isCallActive = true
                                startSpeechDictation()
                            } else {
                                audioOnlyPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_google_stt_button")
                    ) {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = ChampagneGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("دیکته گوگل (STT)", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Missing Persian TTS Voice Pack Helper
            if (ttsNeedsPersianPack) {
                item {
                    OutlinedButton(
                        onClick = {
                            try {
                                val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                                context.startActivity(installIntent)
                            } catch (_: Exception) {
                                statusMessage = "از بخش تنظیمات گوشی > زبان و ورودی، بسته صدای فارسی Google TTS را نصب کنید."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = ChampagneGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("نصب بسته صدای فارسی اندروید (Google TTS)", color = ChampagneGold)
                    }
                }
            }

            // Instant In-Call Conversation Box
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "صحبت سریع یا تایپ داخل تماس (با پاسخ صوتی):",
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )

                        val quickPrompts = if (selectedCharId == "eastern_muse") {
                            listOf(
                                "سلام دریا! برام یه استایل لب استخر پیشنهاد بده",
                                "برای آرایش عروس و گل رز چیکار کنم؟",
                                "یه سناریو تبلیغاتی جذاب بساز"
                            )
                        } else {
                            listOf(
                                "سلام سارا! وضعیت کد و اپ چطوره؟",
                                "حافظه سه‌لایه چطور کار می‌کنه؟",
                                "یه دستیار جدید بسازیم"
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickPrompts) { prompt ->
                                SuggestionChip(
                                    onClick = {
                                        if (!isCallActive) isCallActive = true
                                        val role = if (selectedCharId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
                                        viewModel.sendMessage(prompt, role)
                                    },
                                    label = { Text(prompt, color = WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = SuggestionChipDefaults.suggestionChipColors(containerColor = SurfaceDark)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = quickInput,
                                onValueChange = { quickInput = it },
                                placeholder = { Text("اینجا بنویس تا با صدا جواب بده...", color = WarmIvoryMuted) },
                                modifier = Modifier.weight(1f),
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
                                    if (quickInput.isNotBlank()) {
                                        if (!isCallActive) isCallActive = true
                                        val role = if (selectedCharId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
                                        viewModel.sendMessage(quickInput, role)
                                        quickInput = ""
                                    }
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = ChampagneGold)
                            }
                        }

                        if (isGenerating) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                        }
                    }
                }
            }

            // Voice Timbre Customization
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("تنظیم زیر و بم و لطافت صدا (Voice Timbre)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Pitch: ${"%.2f".format(voicePitch)}x | Speed: ${"%.2f".format(speechRate)}x", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = voicePitch,
                            onValueChange = { voicePitch = it },
                            valueRange = 0.8f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                        )
                        Slider(
                            value = speechRate,
                            onValueChange = { speechRate = it },
                            valueRange = 0.8f..1.25f,
                            colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                        )
                        Button(
                            onClick = { speakWithBeautifulVoice(greetingLine) },
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("play_voice_sample_button")
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تست پخش صدای $characterName", color = ChampagneGold)
                        }
                    }
                }
            }

            // Obedience ("Eyes, Ears & Voice"), Turn Patience & Auto Barge-in Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "فرمان‌بری کامل، صبر و تشخیص قطع صحبت شما",
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("چشم، گوش و زبان من (حالت کاملاً مطیع)", color = WarmIvory, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("بی‌چون‌وچرا گوش به فرمان، مؤدب و همراه کامل شما", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = voiceProfile.obedientPartnerMode,
                                onCheckedChange = { viewModel.setObedientPartnerMode(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold),
                                modifier = Modifier.testTag("obedient_mode_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تشخیص خودکار صحبت شما حین پخش صدا", color = WarmIvory, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("وقتی حرف می‌زنید فوری ساکت می‌شوند، گوش می‌کنند و سپس ادامه می‌دهند", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = voiceProfile.autoBargeInEnabled,
                                onCheckedChange = { viewModel.setAutoBargeInEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold),
                                modifier = Modifier.testTag("barge_in_switch")
                            )
                        }

                        Text(
                            text = "صبر قبل از پاسخ (تا حرفتان کامل تمام نشود نپرند): ${"%.1f".format(voiceProfile.turnPatienceSeconds)} ثانیه",
                            color = ChampagneGoldLight,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = voiceProfile.turnPatienceSeconds,
                            onValueChange = { viewModel.setTurnPatienceSeconds(it) },
                            valueRange = 1.5f..4.5f,
                            colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                        )
                    }
                }
            }

            // Owner Voiceprint Enrollment (Voice ID) & Nickname Picker
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "تشخیص صدای شما (Voice ID) و لقب صدا زدن",
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (voiceProfile.isVoiceEnrolled) {
                                "✅ نمونه صدای شما ثبت شده است (${voiceProfile.referenceSampleBytes / 1024} KB). دریا و سارا در تماس‌های بعدی صدایتان را تشخیص می‌دهند و شما را «${voiceProfile.preferredCallName}» صدا می‌زنند."
                            } else {
                                "یک نمونه ۴ ثانیه‌ای از صدایت ثبت کن تا دریا و سارا صدایت را بشناسند و نام دلخواهت را انتخاب کن:"
                            },
                            color = if (voiceProfile.isVoiceEnrolled) Color(0xFF4ADE80) else WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Button(
                            onClick = {
                                if (isRecordingAudio && isEnrollingVoice) {
                                    stopAndSendRecordedVoice()
                                } else if (hasAudioPermission) {
                                    startPatientVoiceSession(enrollMode = true, bargeInMonitor = false)
                                } else {
                                    audioOnlyPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecordingAudio && isEnrollingVoice) Color(0xFFDC2626) else ChampagneGold
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("enroll_voice_button")
                        ) {
                            Icon(
                                imageVector = if (isRecordingAudio && isEnrollingVoice) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
                                contentDescription = null,
                                tint = if (isRecordingAudio && isEnrollingVoice) Color.White else DeepBlack
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRecordingAudio && isEnrollingVoice) "توقف و ذخیره بصمه صدا" else "ثبت صدای من برای شناسایی (۴ ثانیه)",
                                color = if (isRecordingAudio && isEnrollingVoice) Color.White else DeepBlack,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val suggestedCallNames = listOf(
                            "سیاوش جان",
                            "خالق و طراح عزیز",
                            "آقای مهندس",
                            "رئیس"
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(suggestedCallNames) { title ->
                                val isSel = customCallName == title
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        customCallName = title
                                        viewModel.savePreferredCallName(title)
                                        statusMessage = "از این به بعد شما را «$title» صدا می‌زنند!"
                                    },
                                    label = { Text(title, color = if (isSel) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = customCallName,
                                onValueChange = { customCallName = it },
                                label = { Text("نام یا لقب دلخواه شما") },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ChampagneGold,
                                    unfocusedBorderColor = WarmIvoryMuted,
                                    focusedTextColor = WarmIvory,
                                    unfocusedTextColor = WarmIvory
                                )
                            )
                            Button(
                                onClick = {
                                    viewModel.savePreferredCallName(customCallName)
                                    statusMessage = "نام صدا زدن شما به «$customCallName» تغییر یافت."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark)
                            ) {
                                Text("ثبت", color = ChampagneGold)
                            }
                        }
                    }
                }
            }
        }
    }
}
