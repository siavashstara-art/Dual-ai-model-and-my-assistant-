package com.afrina.aimuse.ui.screens

import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.data.repository.KonkoorGrade
import com.afrina.aimuse.data.repository.KonkoorSubject
import com.afrina.aimuse.data.repository.LanguageStudioMode
import com.afrina.aimuse.data.repository.MasterLanguageTrack
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EducationScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val lessons by viewModel.lessons.collectAsState(initial = emptyList())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Language Master, 1 = Konkoor, 2 = Beauty, 3 = Custom
    var selectedLanguageFilter by remember { mutableStateOf("ALL") }

    // Language Master state (EN / FA / AR — Video & Non-Video)
    var selectedLangTrack by remember { mutableStateOf(MasterLanguageTrack.ENGLISH) }
    var languageStudioMode by remember { mutableStateOf(LanguageStudioMode.VIDEO_PRODUCTION) }
    var targetLevel by remember { mutableStateOf("مبتدی تا پیشرفته (A2-C1)") }
    var targetTopic by remember { mutableStateOf("گرامر کاربردی، مکالمه واقعی و اصطلاحات روزمره") }

    // Konkoor Studio state
    var konkoorSubject by remember { mutableStateOf(KonkoorSubject.MATH) }
    var konkoorGrade by remember { mutableStateOf(KonkoorGrade.FULL_REVIEW) }
    var konkoorTopic by remember { mutableStateOf("") }
    var konkoorVideoMode by remember { mutableStateOf(false) }

    // Beauty Tutor state
    var beautyMakeupTopic by remember { mutableStateOf("آرایش اسموکی و گریم حرفه‌ای عکاسی") }
    var beautyHairTopic by remember { mutableStateOf("شینیون عروس و موج هالیوودی") }

    // Manual Lesson state
    var newLessonTitle by remember { mutableStateOf("") }
    var newLessonContent by remember { mutableStateOf("") }
    var newLessonLang by remember { mutableStateOf("FA") }

    var isTeaching by remember { mutableStateOf(false) }
    var creationStatus by remember { mutableStateOf("") }
    var latestAiLesson by remember { mutableStateOf("") }
    var latestAiTtsCode by remember { mutableStateOf("FA") }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember(context) {
        TextToSpeech(context) { status -> ttsReady = (status == TextToSpeech.SUCCESS) }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun speakLesson(text: String, langCode: String) {
        if (!ttsReady || text.isBlank()) return
        val locale = when (langCode) {
            "EN" -> Locale.US
            "AR" -> Locale.forLanguageTag("ar-SA")
            else -> Locale.forLanguageTag("fa-IR")
        }
        tts.setLanguage(locale)
        tts.setPitch(if (selectedCharId == "eastern_muse") 1.12f else 0.98f)
        tts.speak(text.take(3600), TextToSpeech.QUEUE_FLUSH, null, "academy_tts_${System.currentTimeMillis()}")
    }

    val filteredLessons = remember(lessons, selectedLanguageFilter) {
        if (selectedLanguageFilter == "ALL") lessons
        else lessons.filter { it.language == selectedLanguageFilter }
    }

    val activeModelName = if (selectedCharId == "eastern_muse") "دریا (Darya)" else "سارا (Sara)"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("آکادمی استاد زبان (EN/FA/AR) و کنکور", color = ChampagneGold, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("education_back_button")) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Teacher Switcher (Darya / Sara)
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
                        Text("استاد دریا (ادبیات، عربی، فشن)", color = if (selectedCharId == "eastern_muse") DeepBlack else WarmIvory, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { viewModel.selectCharacter("western_muse") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedCharId == "western_muse") ChampagneGold else CardDark
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("استاد سارا (انگلیسی، ریاضی، فیزیک)", color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Academy Mode Switcher
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            Triple(0, "استاد زبان (ویدیو و جزوه)", Icons.Default.Translate),
                            Triple(1, "کنکور (ریاضی، فیزیک، زبان)", Icons.AutoMirrored.Filled.MenuBook),
                            Triple(2, "آرایش و مدلینگ", Icons.Default.Brush),
                            Triple(3, "ثبت درس شخصی", Icons.Default.School)
                        )
                    ) { (idx, label, icon) ->
                        val selected = selectedTab == idx
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTab = idx },
                            leadingIcon = { Icon(icon, contentDescription = null, tint = if (selected) DeepBlack else ChampagneGold) },
                            label = { Text(label, color = if (selected) DeepBlack else WarmIvory, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("academy_tab_$idx")
                        )
                    }
                }
            }

            // Active Academy Panel
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (selectedTab) {
                            0 -> {
                                Text("استاد تخصصی آموزش زبان (انگلیسی، فارسی و عربی) — $activeModelName", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text("قالب تولید محتوای زبان را انتخاب کنید (محتوای ویدیویی آماده فیلم‌برداری یا محتوای متنی و تست):", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    LanguageStudioMode.entries.forEach { mode ->
                                        val sel = languageStudioMode == mode
                                        FilterChip(
                                            selected = sel,
                                            onClick = { languageStudioMode = mode },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (mode == LanguageStudioMode.VIDEO_PRODUCTION) Icons.Default.Videocam else Icons.AutoMirrored.Filled.MenuBook,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(mode.titleFa, color = if (sel) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Text(languageStudioMode.subtitleFa, color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(MasterLanguageTrack.entries) { track ->
                                        val sel = selectedLangTrack == track
                                        FilterChip(
                                            selected = sel,
                                            onClick = { selectedLangTrack = track },
                                            label = { Text(track.displayFa, color = if (sel) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                        )
                                    }
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("مبتدی تا پیشرفته (A2-C1)", "آیلتس / مکالمه سریع", "نگارش و ادبیات پیشرفته")) { lvl ->
                                        val sel = targetLevel == lvl
                                        FilterChip(
                                            selected = sel,
                                            onClick = { targetLevel = lvl },
                                            label = { Text(lvl, color = if (sel) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = targetTopic,
                                    onValueChange = { targetTopic = it },
                                    label = { Text("موضوع آموزش زبان (مثلاً: جملات شرطی، اصطلاحات تجاری، قواعد عربی)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )

                                Button(
                                    onClick = {
                                        scope.launch {
                                            isTeaching = true
                                            val (lessonText, _) = viewModel.generateLanguageMasterPackage(
                                                track = selectedLangTrack,
                                                level = targetLevel,
                                                topic = targetTopic,
                                                studioMode = languageStudioMode,
                                                characterId = selectedCharId
                                            )
                                            latestAiLesson = lessonText
                                            latestAiTtsCode = selectedLangTrack.ttsCode
                                            creationStatus = "${languageStudioMode.titleFa} برای ${selectedLangTrack.displayFa} آماده و ذخیره شد ✅"
                                            isTeaching = false
                                        }
                                    },
                                    enabled = !isTeaching,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier.fillMaxWidth().testTag("start_language_lesson_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepBlack)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (isTeaching) "در حال تولید محتوای استادی..." else "تولید ${languageStudioMode.titleFa}",
                                        color = DeepBlack,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            1 -> {
                                Text("استودیو محتوای درسی و تست کنکور سراسری 🎓", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text(
                                    "تولید جزوه مفهومی، فرمول‌نامه، دام‌های تستی، تست‌های استاندارد ۴ گزینه‌ای با پاسخ تشریحی و اسکریپت ویدیوی تدریس کنکوری:",
                                    color = WarmIvoryMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )

                                Text("۱. انتخاب درس کنکوری:", color = ChampagneGoldLight, style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(KonkoorSubject.entries) { subj ->
                                        val sel = konkoorSubject == subj
                                        FilterChip(
                                            selected = sel,
                                            onClick = { konkoorSubject = subj },
                                            label = { Text(subj.titleFa, color = if (sel) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                        )
                                    }
                                }

                                Text("۲. مقطع / سطح کنکوری:", color = ChampagneGoldLight, style = MaterialTheme.typography.labelMedium)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(KonkoorGrade.entries) { grade ->
                                        val sel = konkoorGrade == grade
                                        FilterChip(
                                            selected = sel,
                                            onClick = { konkoorGrade = grade },
                                            label = { Text(grade.titleFa, color = if (sel) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("تولید در قالب اسکریپت ویدیوی تدریس (تخته/آپارات)", color = WarmIvory, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = konkoorVideoMode,
                                        onCheckedChange = { konkoorVideoMode = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                                    )
                                }

                                OutlinedTextField(
                                    value = konkoorTopic,
                                    onValueChange = { konkoorTopic = it },
                                    label = { Text("مبحث دقیق (مثلاً: انتگرال، حرکت شناسی، کلوزتست، آرایه ادبی)") },
                                    placeholder = { Text(konkoorSubject.defaultTopicFa) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )

                                Button(
                                    onClick = {
                                        scope.launch {
                                            isTeaching = true
                                            val (lessonText, _) = viewModel.generateKonkoorStudyContent(
                                                subject = konkoorSubject,
                                                grade = konkoorGrade,
                                                topic = konkoorTopic,
                                                isVideoScript = konkoorVideoMode,
                                                testCount = 4,
                                                characterId = selectedCharId
                                            )
                                            latestAiLesson = lessonText
                                            latestAiTtsCode = when (konkoorSubject) {
                                                KonkoorSubject.ENGLISH -> "EN"
                                                KonkoorSubject.ARABIC -> "AR"
                                                else -> "FA"
                                            }
                                            creationStatus = "محتوای کنکوری «${konkoorSubject.titleFa}» ساخته و ذخیره شد ✅"
                                            isTeaching = false
                                        }
                                    },
                                    enabled = !isTeaching,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier.fillMaxWidth().testTag("generate_konkoor_content_button")
                                ) {
                                    Icon(Icons.Default.School, contentDescription = null, tint = DeepBlack)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (isTeaching) "در حال طراحی درس و تست کنکور..." else "تولید جزوه / ویدیو و تست کنکور",
                                        color = DeepBlack,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            2 -> {
                                Text("کلاس گام‌به‌گام آرایشگری و گریم با $activeModelName", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = beautyMakeupTopic,
                                    onValueChange = { beautyMakeupTopic = it },
                                    label = { Text("سبک میکاپ یا گریم") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                OutlinedTextField(
                                    value = beautyHairTopic,
                                    onValueChange = { beautyHairTopic = it },
                                    label = { Text("مدل مو و شینیون") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isTeaching = true
                                            val (lessonText, _) = viewModel.teachBeautyMasterclass(
                                                makeupStyle = beautyMakeupTopic,
                                                hairstyle = beautyHairTopic,
                                                characterId = selectedCharId
                                            )
                                            latestAiLesson = lessonText
                                            latestAiTtsCode = "FA"
                                            creationStatus = "آموزش آرایشگری آماده و در آکادمی ذخیره شد ✅"
                                            isTeaching = false
                                        }
                                    },
                                    enabled = !isTeaching,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier.fillMaxWidth().testTag("start_makeup_lesson_button")
                                ) {
                                    Icon(Icons.Default.Brush, contentDescription = null, tint = DeepBlack)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isTeaching) "در حال نگارش آموزش..." else "آموزش گام‌به‌گام آرایشگری با $activeModelName", color = DeepBlack, fontWeight = FontWeight.Bold)
                                }
                            }

                            else -> {
                                Text("ثبت درس یا جزوه آموزشی شخصی", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("FA" to "فارسی", "AR" to "العربية", "EN" to "English").forEach { (lang, label) ->
                                        val isSelected = newLessonLang == lang
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { newLessonLang = lang },
                                            label = { Text(label, color = if (isSelected) DeepBlack else WarmIvory) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = newLessonTitle,
                                    onValueChange = { newLessonTitle = it },
                                    label = { Text("عنوان درس") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                OutlinedTextField(
                                    value = newLessonContent,
                                    onValueChange = { newLessonContent = it },
                                    label = { Text("متن و مراحل آموزش") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                Button(
                                    onClick = {
                                        if (newLessonTitle.isNotBlank() && newLessonContent.isNotBlank()) {
                                            viewModel.saveLesson(
                                                title = newLessonTitle,
                                                category = "Custom Academy Lesson",
                                                description = "ثبت‌شده با نظارت $activeModelName",
                                                content = newLessonContent,
                                                language = newLessonLang
                                            )
                                            creationStatus = "درس جدید با موفقیت در دیتابیس آکادمی ذخیره شد ✅"
                                            newLessonTitle = ""
                                            newLessonContent = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("ذخیره درس در آکادمی", color = DeepBlack, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (isTeaching) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                        }
                        if (creationStatus.isNotEmpty()) {
                            Text(creationStatus, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
                        }

                        if (latestAiLesson.isNotBlank()) {
                            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(latestAiLesson, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(onClick = { speakLesson(latestAiLesson, latestAiTtsCode) }, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("شنیدن", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(latestAiLesson))
                                                creationStatus = "محتوای درس کپی شد ✅"
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("کپی", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, latestAiLesson)
                                                }
                                                context.startActivity(Intent.createChooser(share, "اشتراک‌گذاری محتوای آموزشی"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, tint = WarmIvory, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("ارسال", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Language Filter & Saved Lessons List
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "آرشیو دروس (${filteredLessons.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("ALL" to "همه", "FA" to "فارسی", "AR" to "عربی", "EN" to "English")) { (code, label) ->
                            val isSelected = selectedLanguageFilter == code
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedLanguageFilter = code },
                                label = { Text(label, color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                            )
                        }
                    }
                }
            }

            items(filteredLessons) { lesson ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Badge(containerColor = ChampagneGold) {
                                Text(lesson.language, color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("${lesson.category} • ${lesson.description}", style = MaterialTheme.typography.bodySmall, color = WarmIvoryMuted)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lesson.content,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChampagneGoldLight
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { speakLesson(lesson.content, lesson.language) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("شنیدن", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = { viewModel.toggleLesson(lesson.id, !lesson.isCompleted) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (lesson.isCompleted) "تکمیل شد ✓" else "ثبت یادگیری", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
