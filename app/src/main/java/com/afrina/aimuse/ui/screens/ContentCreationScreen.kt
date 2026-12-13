package com.afrina.aimuse.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.afrina.aimuse.R
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.ui.components.STUDIO_ENVIRONMENTS
import com.afrina.aimuse.ui.components.StoryDirectorCard
import com.afrina.aimuse.ui.components.drawEnvironmentBackdrop
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.util.PhotoCaptureHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentCreationScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val projects by viewModel.contentProjects.collectAsState(initial = emptyList())
    val scenarios by viewModel.cinematicScenarios.collectAsState(initial = emptyList())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val editionConfig by viewModel.editionConfig.collectAsState(initial = AppEditionConfig())
    val savedCreds by viewModel.connectorCredentials.collectAsState(initial = ConnectorCredentials())

    val outfitCategories = listOf(
        "Royal Wedding Gown (لباس عروس فاخر)",
        "Everyday Chic Casual (لباس معمولی و کژوال)",
        "Fitness & Sportswear (لباس اسپرت و ورزشی)",
        "Luxury One-Piece Swimwear (مایو یک‌تکه استخری)",
        "Two-Piece Resort Swimwear (مایو دوتکه ساحلی)",
        "Silk Sleepwear & Lingerie (لباس خواب و لباس راحتی ابریشمی)",
        "Executive Tailored Suit (کت و شلوار رسمی)",
        "Imperial Gold Kaftan (قفطان سلطنتی)"
    )

    val formatOptions = listOf(
        "9:16 Story / Reel Poster",
        "4:5 Luxury Magazine Ad",
        "16:9 Cinematic Billboard"
    )

    val languageOptions = listOf(
        Pair("FA", "فارسی"),
        Pair("EN", "English"),
        Pair("AR", "العربية")
    )

    var selectedOutfit by remember { mutableStateOf(outfitCategories.first()) }
    var selectedEnvironment by remember { mutableStateOf(STUDIO_ENVIRONMENTS.first().id) }
    var selectedFormat by remember { mutableStateOf(formatOptions.first()) }
    var selectedLanguage by remember { mutableStateOf(languageOptions.first().first) }
    var topicNote by remember { mutableStateOf("") }
    var headlineText by remember { mutableStateOf("درخشش ابدی در تار و پود حریر و طلا") }
    var storyCtaText by remember { mutableStateOf("رزرو نوبت VIP استودیو") }
    var storyIgHandle by remember(editionConfig.salonInstagram) {
        mutableStateOf(editionConfig.salonInstagram.ifBlank { "@afrina.aimuse" })
    }
    var statusNotice by remember { mutableStateOf("") }
    var aiGeneratedStoryOrAd by remember { mutableStateOf("") }
    var isGeneratingContent by remember { mutableStateOf(false) }
    var isGeneratingVisual by remember { mutableStateOf(false) }
    var renderedKeyFrameBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderedStoryPngBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderedStoryPngUri by remember { mutableStateOf("") }
    var userOutfitBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var dressedAdResultBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var dressedAdResultUri by remember { mutableStateOf("") }
    var pendingOutfitCameraUri by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }

    val outfitCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && pendingOutfitCameraUri.isNotBlank()) {
            scope.launch {
                userOutfitBitmap = withContext(Dispatchers.IO) {
                    PhotoCaptureHelper.decodeScaledBitmap(context, pendingOutfitCameraUri, 1024)
                }
            }
        }
    }

    val outfitPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(context, "salon_photos", "suggested_outfit")
            pendingOutfitCameraUri = fileUri
            outfitCameraLauncher.launch(contentUri)
        } else {
            statusNotice = "دسترسی دوربین داده نشد؛ از گالری عکس لباس را انتخاب کنید."
        }
    }

    val outfitPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val stored = PhotoCaptureHelper.copyPickerUriToInternalStorage(context, uri, "salon_photos", "suggested_outfit")
                if (!stored.isNullOrBlank()) {
                    userOutfitBitmap = withContext(Dispatchers.IO) {
                        PhotoCaptureHelper.decodeScaledBitmap(context, stored, 1024)
                    }
                }
            }
        }
    }

    val tts = remember(context) {
        TextToSpeech(context) { status -> ttsReady = (status == TextToSpeech.SUCCESS) }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val characterName = if (selectedCharId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"
    val posterMuseDrawable = if (selectedCharId == "eastern_muse") {
        R.drawable.img_darya_avatar
    } else {
        R.drawable.img_sara_avatar
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("آتلیه پوستر و تبلیغات مد", color = ChampagneGold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("content_back_button")) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Character Switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { viewModel.selectCharacter("eastern_muse") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedCharId == "eastern_muse") ChampagneGold else CardDark
                        ),
                        modifier = Modifier.weight(1f).testTag("poster_select_darya")
                    ) {
                        Text(
                            "مدل دریا (Darya)",
                            color = if (selectedCharId == "eastern_muse") DeepBlack else WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = { viewModel.selectCharacter("western_muse") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedCharId == "western_muse") ChampagneGold else CardDark
                        ),
                        modifier = Modifier.weight(1f).testTag("poster_select_sara")
                    ) {
                        Text(
                            "مدل سارا (Sara)",
                            color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Story, Screenplay & Cinema Directing Studio Card
            item {
                StoryDirectorCard(
                    viewModel = viewModel,
                    selectedLanguageCode = selectedLanguage,
                    onSpeakScript = { scriptText ->
                        if (ttsReady) {
                            val locale = when (selectedLanguage) {
                                "EN" -> Locale.US
                                "AR" -> Locale.forLanguageTag("ar-SA")
                                else -> Locale.forLanguageTag("fa-IR")
                            }
                            tts.setLanguage(locale)
                            tts.speak(scriptText.take(3500), TextToSpeech.QUEUE_FLUSH, null, "director_tts")
                        }
                    }
                )
            }

            // Live Ad Poster Preview Canvas
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "پیش‌نمایش زنده پوستر تبلیغاتی",
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Badge(containerColor = ChampagneGold) {
                                Text(selectedFormat.split(" ").first(), color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        // High Fashion Poster Stage
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(330.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(DeepBlack)
                                .border(1.5.dp, ChampagneGold, shape = RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height

                                // Rich Virtual Scene Backdrop
                                drawEnvironmentBackdrop(selectedEnvironment)

                                // Inner Gold Couture Framing Line
                                val inset = 16f
                                drawRect(
                                    color = ChampagneGold.copy(alpha = 0.55f),
                                    topLeft = Offset(inset, inset),
                                    size = Size(w - (inset * 2), h - (inset * 2)),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
                                )
                            }

                            // Real Full-Body Muse Model inside the Poster Frame
                            Image(
                                painter = painterResource(id = posterMuseDrawable),
                                contentDescription = characterName,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(top = 42.dp, bottom = 68.dp)
                            )

                            // Poster Typography Overlays with Soft Top/Bottom Scrims
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(DeepBlack.copy(alpha = 0.85f), Color.Transparent)
                                        )
                                    )
                                    .padding(top = 14.dp, bottom = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "AFRINA HAUTE COUTURE",
                                        color = ChampagneGold,
                                        style = MaterialTheme.typography.labelLarge,
                                        letterSpacing = 3.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "MUSE: $characterName",
                                        color = WarmIvory,
                                        style = MaterialTheme.typography.bodySmall,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, DeepBlack.copy(alpha = 0.92f))
                                        )
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = headlineText,
                                        color = WarmIvory,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = selectedOutfit.split(" (").first(),
                                        color = ChampagneGoldLight,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Outfit Selection Filter for Poster
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Select Outfit for Poster Campaign", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(outfitCategories) { outfit ->
                                val isSelected = selectedOutfit == outfit
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedOutfit = outfit },
                                    label = { Text(outfit.split(" (").first(), color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Shooting Location / لوکیشن عکاسی و پوستر", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(STUDIO_ENVIRONMENTS) { env ->
                                val isSelected = selectedEnvironment == env.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedEnvironment = env.id },
                                    label = { Text("${env.labelEn} (${env.labelFa})", color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                    }
                }
            }

            // Format & Language Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Poster Aspect Ratio & Slogan Language", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            formatOptions.forEach { fmt ->
                                val isSelected = selectedFormat == fmt
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedFormat = fmt },
                                    label = { Text(fmt.split(" ").first(), color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            languageOptions.forEach { (code, label) ->
                                val isSelected = selectedLanguage == code
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedLanguage = code
                                        headlineText = when (code) {
                                            "AR" -> "الفخامة الملكية وسحر الإطلالة الشرقية الخالدة"
                                            "EN" -> "Sovereign Elegance Crafted in Pure Gold & Silk"
                                            else -> "درخشش ابدی در تار و پود حریر و طلا"
                                        }
                                    },
                                    label = { Text(label, color = if (isSelected) DeepBlack else WarmIvory) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = topicNote,
                            onValueChange = { topicNote = it },
                            label = { Text("موضوع داستان یا محصول تبلیغاتی (مثلاً: تبلیغ عطر، لباس مجلسی یا داستان کوتاه)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = headlineText,
                            onValueChange = { headlineText = it },
                            label = { Text("تیتر روی پوستر (Headline)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        isGeneratingContent = true
                                        val (res, _) = viewModel.generateModelingCampaignAndStory(
                                            isStoryMode = false,
                                            outfit = selectedOutfit,
                                            environment = selectedEnvironment,
                                            topicNote = topicNote,
                                            languageCode = selectedLanguage
                                        )
                                        aiGeneratedStoryOrAd = res
                                        val firstLine = res.lineSequence().firstOrNull { it.isNotBlank() }?.take(58)
                                        if (!firstLine.isNullOrBlank()) {
                                            headlineText = firstLine.replace("-", "").replace("*", "").trim()
                                        }
                                        statusNotice = "کمپین تبلیغاتی مدلینگ تولید و ذخیره شد ✅"
                                        isGeneratingContent = false
                                    }
                                },
                                enabled = !isGeneratingContent,
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("generate_modeling_ad_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تبلیغ مدلینگ با AI", color = ChampagneGold, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    scope.launch {
                                        isGeneratingContent = true
                                        val (res, _) = viewModel.generateModelingCampaignAndStory(
                                            isStoryMode = true,
                                            outfit = selectedOutfit,
                                            environment = selectedEnvironment,
                                            topicNote = topicNote,
                                            languageCode = selectedLanguage
                                        )
                                        aiGeneratedStoryOrAd = res
                                        statusNotice = "محتوای داستانی جدید با بازی دریا و سارا ساخته شد ✅"
                                        isGeneratingContent = false
                                    }
                                },
                                enabled = !isGeneratingContent,
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("generate_story_content_button")
                            ) {
                                Icon(Icons.Default.MovieCreation, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ساخت داستان با AI", color = ChampagneGold, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (isGeneratingContent) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.createContentProject(
                                    title = topicNote.ifBlank { "پوستر مدلینگ - $selectedOutfit" },
                                    type = selectedFormat,
                                    text = headlineText,
                                    preset = "Gold Haute Couture",
                                    lang = selectedLanguage
                                )
                                statusNotice = "پوستر در آرشیو پروژه ذخیره شد!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = DeepBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ثبت و انتشار پوستر تبلیغاتی", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }

                        if (statusNotice.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(statusNotice, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                        }

                        if (aiGeneratedStoryOrAd.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(aiGeneratedStoryOrAd, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                if (ttsReady) {
                                                    tts.setLanguage(Locale.forLanguageTag("fa-IR"))
                                                    tts.speak(aiGeneratedStoryOrAd, TextToSpeech.QUEUE_FLUSH, null, "story_tts")
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = ChampagneGold)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("روایت صوتی", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, aiGeneratedStoryOrAd)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری محتوای مدلینگ"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, tint = ChampagneGold)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("ارسال به شبکه", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // INSTAGRAM 9:16 STORY MAKER & SHORT FILM KEYFRAME DIRECTOR
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("استوری‌ساز اینستاگرام (۹:۱۶) و ساخت سکانس فیلم کوتاه 🎬", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text(
                            "دریا و سارا تصویر سینمایی فیلم کوتاه یا پس‌زمینه استوری می‌سازند، قالب استوری ۹:۱۶ آماده می‌کنند و مستقیم به استوری اینستاگرام یا کانال تلگرام می‌فرستند.",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )

                        OutlinedTextField(
                            value = storyCtaText,
                            onValueChange = { storyCtaText = it },
                            label = { Text("متن دکمه استوری (CTA)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                        )
                        OutlinedTextField(
                            value = storyIgHandle,
                            onValueChange = { storyIgHandle = it },
                            label = { Text("آیدی اینستاگرام نمایش‌داده‌شده در استوری") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    isGeneratingVisual = true
                                    statusNotice = "در حال کارگردانی و رندر سکانس تصویری فیلم کوتاه..."
                                    scope.launch {
                                        val scenePrompt = "${topicNote.ifBlank { headlineText }}, featuring luxury fashion model, $selectedOutfit in $selectedEnvironment"
                                        val res = viewModel.generateShortFilmKeyframe(scenePrompt)
                                        isGeneratingVisual = false
                                        res.onSuccess { (bmp, _) ->
                                            renderedKeyFrameBitmap = bmp
                                            statusNotice = "فریم فیلم کوتاه آماده شد! حالا می‌تونی تبدیل به استوری ۹:۱۶ کنی."
                                        }.onFailure { err ->
                                            statusNotice = err.localizedMessage ?: "خطا در رندر سکانس فیلم کوتاه"
                                        }
                                    }
                                },
                                enabled = !isGeneratingVisual,
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                                border = BorderStroke(1.dp, ChampagneGold),
                                modifier = Modifier.weight(1f).testTag("render_film_frame_button")
                            ) {
                                Text(if (isGeneratingVisual) "در حال رندر..." else "تولید فریم فیلم AI", color = ChampagneGold, style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        val result = withContext(Dispatchers.IO) {
                                            val fallbackAvatarBmp = if (renderedKeyFrameBitmap != null) renderedKeyFrameBitmap else {
                                                android.graphics.BitmapFactory.decodeResource(context.resources, posterMuseDrawable)
                                            }
                                            PhotoCaptureHelper.renderInstagramStoryPng(
                                                context = context,
                                                backdropBitmap = fallbackAvatarBmp,
                                                studioTitle = if (editionConfig.hasSalonBranding) editionConfig.clientStudioTitle else "AFRINA AI MUSE",
                                                headline = headlineText,
                                                ctaText = storyCtaText,
                                                instagramHandle = storyIgHandle
                                            )
                                        }
                                        if (result != null) {
                                            renderedStoryPngBitmap = result.first
                                            renderedStoryPngUri = result.second
                                            statusNotice = "استوری اینستاگرام ۱۰۸۰×۱۹۲۰ آماده ارسال شد ✅"
                                        } else {
                                            statusNotice = "خطا در ساخت فایل استوری"
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.weight(1f).testTag("build_ig_story_button")
                            ) {
                                Text("ساخت فایل استوری ۹:۱۶", color = DeepBlack, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (isGeneratingVisual) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                        }

                        renderedStoryPngBitmap?.let { storyBmp ->
                            Image(
                                bitmap = storyBmp.asImageBitmap(),
                                contentDescription = "پیش‌نمایش استوری اینستاگرام",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DeepBlack)
                                    .border(1.dp, ChampagneGold, RoundedCornerShape(14.dp))
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val path = Uri.parse(renderedStoryPngUri).path ?: return@Button
                                        val file = File(path)
                                        if (!file.exists()) return@Button
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        val igIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
                                            setDataAndType(uri, "image/png")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            putExtra("top_background_color", "#0B0B0E")
                                            putExtra("bottom_background_color", "#1C1C24")
                                        }
                                        val resolved = context.packageManager.resolveActivity(igIntent, 0)
                                        if (resolved != null) {
                                            context.startActivity(igIntent)
                                        } else {
                                            val fallbackShare = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_TEXT, headlineText)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(fallbackShare, "ارسال استوری به اینستاگرام / واتساپ"))
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC13584)),
                                    modifier = Modifier.weight(1f).testTag("send_to_ig_story_button")
                                ) {
                                    Text("ارسال به استوری اینستا", color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            if (savedCreds.telegramBotToken.isBlank() || savedCreds.telegramChatId.isBlank()) {
                                                statusNotice = "برای انتشار مستقیم در تلگرام، توکن ربات و Chat ID را در بخش ربات/اتصال وارد کنید."
                                            } else {
                                                val res = viewModel.publishStoryBitmapToTelegram(
                                                    botToken = savedCreds.telegramBotToken,
                                                    chatId = savedCreds.telegramChatId,
                                                    bitmap = storyBmp,
                                                    caption = "$headlineText\n$storyIgHandle"
                                                )
                                                statusNotice = res.getOrElse { it.message ?: "خطای تلگرام" }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("انتشار به تلگرام", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            // DRESS DARYA / SARA IN USER'S SUGGESTED OUTFIT PHOTO & CREATE AD PHOTOS/POSTERS
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("پوشیدن عکس لباس پیشنهادی شما و ساخت عکس تبلیغی 👗📸", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text(
                            "عکس هر لباس یا استایلی که دوست دارید را از گالری یا دوربین بدهید تا $characterName دقیقاً همان لباس را در لوکیشن انتخاب‌شده ($selectedEnvironment) بپوشد و عکس تبلیغاتی یا پوستر بسازد.",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val granted = androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(context, "salon_photos", "suggested_outfit")
                                        pendingOutfitCameraUri = fileUri
                                        outfitCameraLauncher.launch(contentUri)
                                    } else {
                                        outfitPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("عکاسی از لباس", color = ChampagneGold)
                            }
                            OutlinedButton(
                                onClick = {
                                    outfitPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("انتخاب عکس لباس از گالری", color = WarmIvory)
                            }
                        }

                        val outfitPreviewBitmap = userOutfitBitmap
                        if (outfitPreviewBitmap != null) {
                            Image(
                                bitmap = outfitPreviewBitmap.asImageBitmap(),
                                contentDescription = "عکس لباس پیشنهادی کاربر",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DeepBlack)
                            )
                        }

                        Button(
                            onClick = {
                                val outfitBmp = userOutfitBitmap
                                if (outfitBmp == null) {
                                    statusNotice = "ابتدا عکس لباس پیشنهادی را با دوربین بگیرید یا از گالری انتخاب کنید."
                                    return@Button
                                }
                                isGeneratingVisual = true
                                statusNotice = "$characterName در حال پوشیدن لباس پیشنهادی و عکاسی تبلیغاتی در $selectedEnvironment..."
                                scope.launch {
                                    val res = viewModel.dressModelInUserOutfitAndCreateAdPhoto(
                                        characterId = selectedCharId,
                                        userOutfitPhotoBitmap = outfitBmp,
                                        targetEnvironment = selectedEnvironment,
                                        posterSlogan = headlineText
                                    )
                                    isGeneratingVisual = false
                                    res.onSuccess { (outBmp, uriStr) ->
                                        dressedAdResultBitmap = outBmp
                                        dressedAdResultUri = uriStr
                                        renderedKeyFrameBitmap = outBmp
                                        statusNotice = "عکس تبلیغاتی $characterName با لباس شما ساخته شد و برای تبدیل به استوری هم آماده است ✅"
                                    }.onFailure { err ->
                                        statusNotice = err.localizedMessage ?: "خطا در پوشاندن لباس و ساخت عکس تبلیغاتی"
                                    }
                                }
                            },
                            enabled = !isGeneratingVisual,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth().testTag("dress_user_outfit_ad_button")
                        ) {
                            Text(
                                text = if (isGeneratingVisual) "در حال ساخت عکس تبلیغاتی..." else "پوشیدن لباس و ساخت عکس تبلیغاتی در این لوکیشن",
                                color = DeepBlack,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        dressedAdResultBitmap?.let { adBmp ->
                            Image(
                                bitmap = adBmp.asImageBitmap(),
                                contentDescription = "عکس تبلیغاتی مدل با لباس کاربر",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(290.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DeepBlack)
                                    .border(1.5.dp, ChampagneGold, RoundedCornerShape(12.dp))
                            )
                            if (dressedAdResultUri.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val path = Uri.parse(dressedAdResultUri).path ?: return@OutlinedButton
                                        val file = File(path)
                                        if (!file.exists()) return@OutlinedButton
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_TEXT, headlineText)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "انتشار عکس تبلیغاتی مدل"))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = ChampagneGold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("انتشار عکس تبلیغاتی / پوستر", color = ChampagneGold)
                                }
                            }
                        }
                    }
                }
            }

            if (scenarios.isNotEmpty()) {
                item {
                    Text(
                        text = "سناریوها و داستان‌های ساخته‌شده (${scenarios.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampagneGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(scenarios.take(5)) { scenario ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(scenario.title, color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Text(scenario.sceneDirections, color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)
                            Text(scenario.storyScriptFA, color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Saved Projects & Posters
            item {
                Text(
                    text = "پوسترها و کمپین‌های مدلینگ آرشیوشده (${projects.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
            }

            items(projects) { project ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(project.title, style = MaterialTheme.typography.titleMedium, color = WarmIvory, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Badge(containerColor = ChampagneGold) {
                                Text(project.language, color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("Format: ${project.contentType}", style = MaterialTheme.typography.bodySmall, color = ChampagneGoldLight)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(project.contentText, style = MaterialTheme.typography.bodyMedium, color = WarmIvoryMuted)
                    }
                }
            }
        }
    }
}
