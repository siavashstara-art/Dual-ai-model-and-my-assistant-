package com.afrina.aimuse.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.afrina.aimuse.R
import com.afrina.aimuse.ai.SkinBeautyDiagnosticReport
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.util.PhotoCaptureHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeautyStudioScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit,
    onOpenBridalStudio: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    var selectedMakeup by remember { mutableStateOf("Gulf Glamorous Smokey") }
    var selectedHairstyle by remember { mutableStateOf("Bridal Chignon & Diadem") }
    var selectedPrivacyMode by remember { mutableStateOf("None") } // "None", "Blur", "Pixelate", "Rose Flower", "Gold Veil Covering"
    var proportionScale by remember { mutableFloatStateOf(1.0f) }
    var isTeachingBeauty by remember { mutableStateOf(false) }
    var beautyLessonOutput by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }

    // Perfect Beauty Engine State (Skin Diagnostics + Virtual Try-On)
    var perfectClientGender by remember { mutableStateOf("بانوان (میکاپ و مو)") }
    var clientSelfieBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var virtualPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var skinReport by remember { mutableStateOf<SkinBeautyDiagnosticReport?>(null) }
    var isScanningSkin by remember { mutableStateOf(false) }
    var isApplyingVto by remember { mutableStateOf(false) }
    var perfectStatusError by remember { mutableStateOf("") }
    var selectedVtoPreset by remember { mutableStateOf("Gulf Smokey Eyes & Matte Berry Lips + Caramel Balayage") }
    var pendingSelfieUri by remember { mutableStateOf("") }

    val selfieCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && pendingSelfieUri.isNotBlank()) {
            scope.launch {
                clientSelfieBitmap = withContext(Dispatchers.IO) {
                    PhotoCaptureHelper.decodeScaledBitmap(context, pendingSelfieUri, 1024)
                }
                virtualPreviewBitmap = null
                perfectStatusError = ""
            }
        }
    }

    val selfiePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(context, "salon_photos", "client_vto")
            pendingSelfieUri = fileUri
            selfieCameraLauncher.launch(contentUri)
        } else {
            perfectStatusError = "دسترسی دوربین داده نشد؛ از گالری عکس مشتری را انتخاب کنید."
        }
    }

    val selfiePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val stored = PhotoCaptureHelper.copyPickerUriToInternalStorage(context, uri, "salon_photos", "client_vto")
                if (!stored.isNullOrBlank()) {
                    clientSelfieBitmap = withContext(Dispatchers.IO) {
                        PhotoCaptureHelper.decodeScaledBitmap(context, stored, 1024)
                    }
                    virtualPreviewBitmap = null
                    perfectStatusError = ""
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

    val makeupOptions = listOf(
        "Gulf Glamorous Smokey",
        "Classic French Chic",
        "Minimalist Haute Nude",
        "Royal Arabic Kohl & Emerald",
        "Sunset Bronze Glow"
    )

    val hairOptions = listOf(
        "Bridal Chignon & Diadem",
        "Sleek High Ponytail",
        "Voluminous Hollywood Waves",
        "Architectural Precision Bob",
        "Intricate Braided Crown"
    )

    val portraitDrawable = if (selectedCharId == "eastern_muse") {
        R.drawable.img_darya_portrait
    } else {
        R.drawable.img_sara_portrait
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("آتلیه زیبایی و فیلتر چهره", color = ChampagneGold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("beauty_back_button")) {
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
            // Bridal Virtual Studio Shortcut Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, ChampagneGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("پرو مجازی لباس عروس و صحنه تالار 👰", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Text("ترکیب عکس عروس و داماد در ورود به تالار، ماشین عروس، سن و رقص", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onOpenBridalStudio,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold)
                        ) {
                            Text("شروع پرو عروس", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // PERFECT BEAUTY ENGINE: AI Skin Diagnostic & Virtual Makeup/Hair/Beard Try-On
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("موتور هوشمند پرفکت (Perfect AI Skin & Virtual Try-On)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text(
                            "سلفی مشتری را بگیرید یا از گالری انتخاب کنید تا هوش مصنوعی سلامت پوست، فرم صورت و تست زنده آرایش، رنگ مو یا ریش و مدل موی مردانه را روی چهره واقعی خودش نمایش دهد.",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("بانوان (میکاپ و مو)", "آقایان (مدل مو و ریش)").forEach { focus ->
                                val active = perfectClientGender == focus
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        perfectClientGender = focus
                                        selectedVtoPreset = if ("بانوان" in focus) {
                                            "Gulf Smokey Eyes & Matte Berry Lips + Caramel Balayage"
                                        } else {
                                            "Crisp Mid Skin Fade Haircut + Sculpted Sharp Boxed Beard + Grooming Glow"
                                        }
                                    },
                                    label = { Text(focus, color = if (active) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(context, "salon_photos", "client_vto")
                                        pendingSelfieUri = fileUri
                                        selfieCameraLauncher.launch(contentUri)
                                    } else {
                                        selfiePermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("سلفی با دوربین", color = ChampagneGold)
                            }
                            OutlinedButton(
                                onClick = {
                                    selfiePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = WarmIvory, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("انتخاب از گالری", color = WarmIvory)
                            }
                        }

                        val selfieBmp = clientSelfieBitmap
                        val previewBmp = virtualPreviewBitmap
                        if (selfieBmp != null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("قبل (عکس مشتری)", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Image(
                                        bitmap = selfieBmp.asImageBitmap(),
                                        contentDescription = "عکس اصلی مشتری",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(175.dp).clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("نتیجه پرفکت AI", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(175.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SurfaceDark)
                                            .border(1.dp, ChampagneGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            isApplyingVto -> CircularProgressIndicator(color = ChampagneGold)
                                            previewBmp != null -> Image(
                                                bitmap = previewBmp.asImageBitmap(),
                                                contentDescription = "پیش‌نمایش تست مجازی",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            else -> Text("استایل را انتخاب و اعمال کنید", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        val vtoPresets = if ("بانوان" in perfectClientGender) {
                            listOf(
                                "Gulf Smokey Eyes & Matte Berry Lips + Caramel Balayage",
                                "Soft Rose Bridal Glam + Platinum Blonde Waves",
                                "Espresso Gloss Hair + Bronzed Glow Makeup",
                                "Copper Auburn Voluminous Waves + Classic Red Lip"
                            )
                        } else {
                            listOf(
                                "Crisp Mid Skin Fade Haircut + Sculpted Sharp Boxed Beard + Grooming Glow",
                                "Textured French Crop + Designer Stubble Beard",
                                "Classic Executive Pompadour + Full Well-Groomed Beard",
                                "Silver Ash Highlights + Modern Taper Fade"
                            )
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(vtoPresets) { preset ->
                                val active = selectedVtoPreset == preset
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedVtoPreset = preset },
                                    label = { Text(preset.take(28) + "...", color = if (active) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val bmp = clientSelfieBitmap
                                    if (bmp == null) {
                                        perfectStatusError = "لطفاً ابتدا عکس مشتری را بگیرید یا از گالری انتخاب کنید."
                                        return@Button
                                    }
                                    perfectStatusError = ""
                                    isScanningSkin = true
                                    scope.launch {
                                        val res = viewModel.analyzeClientSkinAndBeauty(bmp, perfectClientGender)
                                        isScanningSkin = false
                                        res.onSuccess { report -> skinReport = report }
                                            .onFailure { err -> perfectStatusError = err.localizedMessage ?: "خطا در اسکن پوست" }
                                    }
                                },
                                enabled = !isScanningSkin,
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                                border = BorderStroke(1.dp, ChampagneGold),
                                modifier = Modifier.weight(1f).testTag("perfect_skin_scan_button")
                            ) {
                                Text(if (isScanningSkin) "در حال اسکن..." else "اسکن پوست و چهره", color = ChampagneGold, style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = {
                                    val bmp = clientSelfieBitmap
                                    if (bmp == null) {
                                        perfectStatusError = "ابتدا عکس مشتری را انتخاب کنید."
                                        return@Button
                                    }
                                    perfectStatusError = ""
                                    isApplyingVto = true
                                    scope.launch {
                                        val res = viewModel.applyVirtualSalonLook(bmp, selectedVtoPreset)
                                        isApplyingVto = false
                                        res.onSuccess { outBmp -> virtualPreviewBitmap = outBmp }
                                            .onFailure { err -> perfectStatusError = err.localizedMessage ?: "خطا در رندر تست مجازی" }
                                    }
                                },
                                enabled = !isApplyingVto,
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.weight(1f).testTag("perfect_vto_apply_button")
                            ) {
                                Text(if (isApplyingVto) "در حال اعمال..." else "تست مجازی روی عکس", color = DeepBlack, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (perfectStatusError.isNotBlank()) {
                            Text(perfectStatusError, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                        }

                        skinReport?.let { rep ->
                            Surface(color = SurfaceDark, shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("گزارش اسکن پوست پرفکت • امتیاز کل: ${rep.overallScore}/100", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                    Text("رطوبت: ${rep.hydrationScore}% | منافذ: ${rep.poresSmoothnessScore}% | شفافیت: ${rep.radianceScore}%", color = Color(0xFF4ADE80), style = MaterialTheme.typography.labelSmall)
                                    Text("ته‌رنگ پوست: ${rep.skinUndertone} | فرم صورت: ${rep.faceShape}", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                    Text("پیشنهاد خدمات سالن: ${rep.recommendedServicesFa}", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                                    Text("تجویز رنگ و استایل: ${rep.shadeAndHairPrescriptionFa}", color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            // Character switcher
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("beauty_select_darya")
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("beauty_select_sara")
                    ) {
                        Text(
                            "سارا (Sara)",
                            color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "شبیه‌ساز زنده آرایش و پوشاندن چهره",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Real Muse Portrait with Live Privacy Filters (Blur, Pixelate, Crimson Rose, Gold Veil)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(270.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceDark)
                                .border(1.5.dp, ChampagneGold, shape = RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = portraitDrawable),
                                contentDescription = if (selectedCharId == "eastern_muse") "پرتره دریا" else "پرتره سارا",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = proportionScale
                                        scaleY = proportionScale
                                    }
                                    .then(
                                        if (selectedPrivacyMode == "Blur") Modifier.blur(20.dp) else Modifier
                                    )
                            )

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val canvasWidth = size.width
                                val canvasHeight = size.height
                                val faceCenter = Offset(canvasWidth / 2f, canvasHeight * 0.44f)
                                val faceRadius = (minOf(canvasWidth, canvasHeight) * 0.24f) * proportionScale

                                when (selectedPrivacyMode) {
                                    "Blur" -> {
                                        // Frosted veil ensuring blur privacy across all Android API levels
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    Color(0xFFF3DEC9).copy(alpha = 0.72f),
                                                    Color(0xFFD8B799).copy(alpha = 0.55f),
                                                    Color.Transparent
                                                ),
                                                center = faceCenter,
                                                radius = faceRadius * 1.45f
                                            ),
                                            radius = faceRadius * 1.45f,
                                            center = faceCenter
                                        )
                                    }

                                    "Pixelate" -> {
                                        // 8-bit Mosaic grid over face area
                                        val blockSize = 24f
                                        val cols = 6
                                        val rows = 6
                                        val startX = faceCenter.x - (cols * blockSize) / 2f
                                        val startY = faceCenter.y - (rows * blockSize) / 2f
                                        val palette = listOf(
                                            Color(0xFFD8A47F),
                                            Color(0xFFC68E68),
                                            Color(0xFFB57B56),
                                            Color(0xFFE7BA98),
                                            Color(0xFF9C6644)
                                        )
                                        for (gx in 0 until cols) {
                                            for (gy in 0 until rows) {
                                                val tileColor = palette[(gx * 3 + gy * 2) % palette.size]
                                                drawRect(
                                                    color = tileColor.copy(alpha = 0.94f),
                                                    topLeft = Offset(startX + gx * blockSize, startY + gy * blockSize),
                                                    size = Size(blockSize - 2f, blockSize - 2f)
                                                )
                                            }
                                        }
                                    }

                                    "Gold Veil Covering" -> {
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    ChampagneGold.copy(alpha = 0.9f),
                                                    AccentBronze.copy(alpha = 0.94f)
                                                )
                                            ),
                                            topLeft = Offset(faceCenter.x - faceRadius * 1.15f, faceCenter.y - 8f),
                                            size = Size(faceRadius * 2.3f, canvasHeight - faceCenter.y)
                                        )
                                    }

                                    "Rose Flower" -> {
                                        // Emerald leaves
                                        drawArc(
                                            color = Color(0xFF2E7D32),
                                            startAngle = 135f,
                                            sweepAngle = 90f,
                                            useCenter = true,
                                            topLeft = Offset(faceCenter.x - faceRadius - 14f, faceCenter.y + 12f),
                                            size = Size(42f, 28f)
                                        )
                                        drawArc(
                                            color = Color(0xFF1B5E20),
                                            startAngle = 315f,
                                            sweepAngle = 90f,
                                            useCenter = true,
                                            topLeft = Offset(faceCenter.x + faceRadius - 22f, faceCenter.y - 24f),
                                            size = Size(42f, 28f)
                                        )
                                        // Layered velvet crimson rose petals covering face
                                        drawCircle(
                                            color = Color(0xFF880E4F),
                                            radius = faceRadius * 1.05f,
                                            center = faceCenter
                                        )
                                        drawCircle(
                                            color = Color(0xFFC2185B),
                                            radius = faceRadius * 0.85f,
                                            center = Offset(faceCenter.x - 5f, faceCenter.y - 4f)
                                        )
                                        drawCircle(
                                            color = Color(0xFFE91E63),
                                            radius = faceRadius * 0.65f,
                                            center = Offset(faceCenter.x + 4f, faceCenter.y + 4f)
                                        )
                                        drawCircle(
                                            color = Color(0xFFFF4081),
                                            radius = faceRadius * 0.45f,
                                            center = Offset(faceCenter.x - 2f, faceCenter.y + 2f)
                                        )
                                        drawArc(
                                            color = Color(0xFF880E4F),
                                            startAngle = 30f,
                                            sweepAngle = 260f,
                                            useCenter = false,
                                            topLeft = Offset(faceCenter.x - 16f, faceCenter.y - 16f),
                                            size = Size(32f, 32f),
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                                        )
                                        drawCircle(
                                            color = ChampagneGold,
                                            radius = 8f,
                                            center = faceCenter
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, DeepBlack.copy(alpha = 0.88f))
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "فیلتر: $selectedPrivacyMode | آرایش: $selectedMakeup",
                                    color = WarmIvory,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Image Privacy & Anonymization Tools (بلر، پیکسل‌گذاری، گل رز، روبنده)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(listOf("None", "Blur", "Pixelate", "Rose Flower", "Gold Veil Covering")) { mode ->
                                val isSelected = selectedPrivacyMode == mode
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedPrivacyMode = mode },
                                    label = {
                                        Text(
                                            when (mode) {
                                                "Rose Flower" -> "Rose (گل رز)"
                                                "Gold Veil Covering" -> "Veil (روبنده)"
                                                "Blur" -> "Blur (بلر)"
                                                "Pixelate" -> "Pixel (پیکسل)"
                                                else -> "None"
                                            },
                                            color = if (isSelected) DeepBlack else WarmIvory,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ChampagneGold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Gulf & International Makeup Styles", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        makeupOptions.forEach { makeup ->
                            val isSelected = selectedMakeup == makeup
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(makeup, color = WarmIvory)
                                IconButton(onClick = { selectedMakeup = makeup }) {
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = ChampagneGold)
                                    } else {
                                        Icon(Icons.Default.Visibility, contentDescription = null, tint = WarmIvoryMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Hairstyling, Bridal Cuts & Chignons", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        hairOptions.forEach { hair ->
                            val isSelected = selectedHairstyle == hair
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(hair, color = WarmIvory)
                                IconButton(onClick = { selectedHairstyle = hair }) {
                                    if (isSelected) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = ChampagneGold)
                                    } else {
                                        Icon(Icons.Default.Visibility, contentDescription = null, tint = WarmIvoryMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Controlled Body Proportion Scaling", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Scale: ${(proportionScale * 100).toInt()}% (Cinematic Posture Simulation)",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = proportionScale,
                            onValueChange = { proportionScale = it },
                            valueRange = 0.8f..1.2f,
                            colors = SliderDefaults.colors(
                                thumbColor = ChampagneGold,
                                activeTrackColor = ChampagneGold,
                                inactiveTrackColor = SurfaceDark
                            )
                        )
                    }
                }
            }

            // Live AI Makeup & Hairdressing Coach by Selected Model
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "آموزش آرایشگری و گریم مدلینگ توسط ${if (selectedCharId == "eastern_muse") "دریا" else "سارا"}",
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "مدل انتخاب‌شده همین میکاپ ($selectedMakeup) و مدل مو ($selectedHairstyle) را گام‌به‌گام به شما یاد می‌دهد و در آکادمی ذخیره می‌کند.",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    isTeachingBeauty = true
                                    val (lesson, _) = viewModel.teachBeautyMasterclass(
                                        makeupStyle = selectedMakeup,
                                        hairstyle = selectedHairstyle,
                                        characterId = selectedCharId
                                    )
                                    beautyLessonOutput = lesson
                                    isTeachingBeauty = false
                                }
                            },
                            enabled = !isTeachingBeauty,
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("teach_beauty_button")
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = DeepBlack)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTeachingBeauty) "در حال آماده‌سازی درس آرایشگری..." else "آموزش همین آرایش و مو توسط مدل",
                                color = DeepBlack,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (beautyLessonOutput.isNotBlank()) {
                            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(beautyLessonOutput, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                    OutlinedButton(
                                        onClick = {
                                            if (ttsReady) {
                                                tts.setLanguage(Locale.forLanguageTag("fa-IR"))
                                                tts.speak(beautyLessonOutput, TextToSpeech.QUEUE_FLUSH, null, "beauty_tts")
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = ChampagneGold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("خواندن آموزش با صدای مدل", color = ChampagneGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
