package com.afrina.aimuse.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val scope = rememberCoroutineScope()
    val lessons by viewModel.lessons.collectAsState(initial = emptyList())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Language Tutor, 1 = Makeup/Beauty Tutor, 2 = Custom Lesson
    var selectedLanguageFilter by remember { mutableStateOf("ALL") }

    // Language Tutor state
    var targetLanguage by remember { mutableStateOf("انگلیسی (English)") }
    var targetLevel by remember { mutableStateOf("مبتدی تا کاربردی") }
    var targetTopic by remember { mutableStateOf("مکالمه روزمره و کار در فشن") }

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
            "AR" -> Locale("ar", "SA")
            else -> Locale("fa", "IR")
        }
        tts.setLanguage(locale)
        tts.setPitch(if (selectedCharId == "eastern_muse") 1.12f else 0.98f)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "academy_tts_${System.currentTimeMillis()}")
    }

    val filteredLessons = remember(lessons, selectedLanguageFilter) {
        if (selectedLanguageFilter == "ALL") lessons
        else lessons.filter { it.language == selectedLanguageFilter }
    }

    val activeModelName = if (selectedCharId == "eastern_muse") "دریا (Darya)" else "سارا (Sara)"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("آکادمی زیبایی، مدلینگ و زبان", color = ChampagneGold, fontWeight = FontWeight.Bold) },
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
                        Text("استاد دریا (مد و آرایش)", color = if (selectedCharId == "eastern_muse") DeepBlack else WarmIvory, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.selectCharacter("western_muse") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedCharId == "western_muse") ChampagneGold else CardDark
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("استاد سارا (زبان و تکنیک)", color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Academy Mode Switcher
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            Triple(0, "آموزش زبان با AI", Icons.Default.Translate),
                            Triple(1, "آموزش آرایشگری مدلینگ", Icons.Default.Brush),
                            Triple(2, "ثبت درس شخصی", Icons.Default.School)
                        )
                    ) { (idx, label, icon) ->
                        val selected = selectedTab == idx
                        FilterChip(
                            selected = selected,
                            onClick = { selectedTab = idx },
                            leadingIcon = { Icon(icon, contentDescription = null, tint = if (selected) DeepBlack else ChampagneGold) },
                            label = { Text(label, color = if (selected) DeepBlack else WarmIvory, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                        )
                    }
                }
            }

            // Active Academy Interactive Panel
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        when (selectedTab) {
                            0 -> {
                                Text("معلم زبان خصوصی با $activeModelName", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("انگلیسی (English)", "عربی (العربية)", "فارسی (ادبی و رسمی)")) { langOpt ->
                                        val sel = targetLanguage == langOpt
                                        FilterChip(
                                            selected = sel,
                                            onClick = { targetLanguage = langOpt },
                                            label = { Text(langOpt, color = if (sel) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                        )
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("مبتدی تا کاربردی", "مکالمه سریع سفر", "تجاری و مدلینگ پیشرفته")) { lvl ->
                                        val sel = targetLevel == lvl
                                        FilterChip(
                                            selected = sel,
                                            onClick = { targetLevel = lvl },
                                            label = { Text(lvl, color = if (sel) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = targetTopic,
                                    onValueChange = { targetTopic = it },
                                    label = { Text("موضوع کلاس زبان (مثلاً: مصاحبه کاری، سفارش غذا، فشن)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ChampagneGold,
                                        unfocusedBorderColor = WarmIvoryMuted,
                                        focusedTextColor = WarmIvory,
                                        unfocusedTextColor = WarmIvory
                                    )
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            isTeaching = true
                                            val (lessonText, _) = viewModel.teachLanguageLesson(
                                                targetLang = targetLanguage,
                                                level = targetLevel,
                                                topic = targetTopic,
                                                characterId = selectedCharId
                                            )
                                            latestAiLesson = lessonText
                                            creationStatus = "کلاس زبان جدید توسط $activeModelName آماده و ذخیره شد ✅"
                                            isTeaching = false
                                        }
                                    },
                                    enabled = !isTeaching,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("start_language_lesson_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepBlack)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isTeaching) "در حال تدریس و تنظیم درس..." else "شروع کلاس زبان با $activeModelName", color = DeepBlack, fontWeight = FontWeight.Bold)
                                }
                            }

                            1 -> {
                                Text("کلاس گام‌به‌گام آرایشگری و گریم با $activeModelName", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = beautyMakeupTopic,
                                    onValueChange = { beautyMakeupTopic = it },
                                    label = { Text("سبک میکاپ یا گریم") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ChampagneGold,
                                        unfocusedBorderColor = WarmIvoryMuted,
                                        focusedTextColor = WarmIvory,
                                        unfocusedTextColor = WarmIvory
                                    )
                                )
                                OutlinedTextField(
                                    value = beautyHairTopic,
                                    onValueChange = { beautyHairTopic = it },
                                    label = { Text("مدل مو و شینیون") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ChampagneGold,
                                        unfocusedBorderColor = WarmIvoryMuted,
                                        focusedTextColor = WarmIvory,
                                        unfocusedTextColor = WarmIvory
                                    )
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
                                            creationStatus = "آموزش آرایشگری آماده و در آکادمی ذخیره شد ✅"
                                            isTeaching = false
                                        }
                                    },
                                    enabled = !isTeaching,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("start_makeup_lesson_button")
                                ) {
                                    Icon(Icons.Default.Brush, contentDescription = null, tint = DeepBlack)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isTeaching) "در حال نگارش آموزش..." else "آموزش گام‌به‌گام آرایشگری با $activeModelName", color = DeepBlack, fontWeight = FontWeight.Bold)
                                }
                            }

                            else -> {
                                Text("ثبت درس یا جزوه آموزشی جدید", color = ChampagneGold, fontWeight = FontWeight.Bold)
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
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ChampagneGold,
                                        unfocusedBorderColor = WarmIvoryMuted,
                                        focusedTextColor = WarmIvory,
                                        unfocusedTextColor = WarmIvory
                                    )
                                )
                                OutlinedTextField(
                                    value = newLessonContent,
                                    onValueChange = { newLessonContent = it },
                                    label = { Text("متن و مراحل آموزش") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ChampagneGold,
                                        unfocusedBorderColor = WarmIvoryMuted,
                                        focusedTextColor = WarmIvory,
                                        unfocusedTextColor = WarmIvory
                                    )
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
                            Text(creationStatus, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                        }

                        if (latestAiLesson.isNotBlank()) {
                            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(latestAiLesson, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(
                                        onClick = { speakLesson(latestAiLesson, "FA") },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = ChampagneGold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تلفظ و خواندن درس با صدا", color = ChampagneGold)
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
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = ChampagneGold)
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
