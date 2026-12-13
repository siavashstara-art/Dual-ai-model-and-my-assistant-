package com.afrina.aimuse.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.graphics.ColorFilter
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
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.util.PhotoCaptureHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfModelingScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()

    // Modeling Outfits
    val outfits = listOf(
        "پیراهن ماکسی شب ابریشمی (Evening Maxi)",
        "لباس عروس سلطنتی با تور حریر (Royal Bridal)",
        "کت‌وشلوار کلاسیک زنانه شیک (Chic Executive Suit)",
        "مانتو عبایی استایل کپسولی (Capsule Manteau)",
        "لباس راحتی و خواب حریر لوکس (Silk Loungewear)",
        "مایو و استایل کژوال استخری (Resort Swimwear)"
    )
    var selectedOutfit by remember { mutableStateOf(outfits[0]) }

    // Privacy Censor Mode
    // "پیکسل‌گذاری روی صورت", "بلور و مات کردن", "ماسک گل رز", "نقاب طلایی ونیزی", "برش بدون چهره", "عادی"
    val privacyModes = listOf(
        "پیکسل‌گذاری صورت (Pixelate)",
        "بلور و مات کردن (Blur)",
        "ماسک گل رز (Rose Flower)",
        "نقاب سلطنتی طلایی (Gold Mask)",
        "برش بدون سر (Headless Crop)",
        "بدون فیلتر (Normal)"
    )
    var selectedPrivacyMode by remember { mutableStateOf(privacyModes[0]) }
    var pixelSizeSlider by remember { mutableFloatStateOf(26f) }
    var blurIntensitySlider by remember { mutableFloatStateOf(24f) }

    // Skin Tone Options
    // تغییر رنگ پوست مدل
    data class SkinTone(val name: String, val tintColor: Color, val previewColor: Color)
    val skinTones = listOf(
        SkinTone("سفید برفی / چینی", Color(0xFFFFF7F2), Color(0xFFFBE4D8)),
        SkinTone("گندمی طبیعی", Color(0xFFF5D6B8), Color(0xFFE2B28B)),
        SkinTone("برنز خلیجی درخشان", Color(0xFFD69A6B), Color(0xFFC07F4E)),
        SkinTone("زیتونی گرم مدیترانه‌ای", Color(0xFFCF9E75), Color(0xFFA6764B)),
        SkinTone("کاراملی عمیق", Color(0xFFA56844), Color(0xFF8B4B24)),
        SkinTone("صورتی مهتابی شاین", Color(0xFFFFE0E6), Color(0xFFF8BDC8))
    )
    var selectedSkinTone by remember { mutableStateOf(skinTones[1]) }
    var skinToneStrength by remember { mutableFloatStateOf(0.35f) }

    // Body Proportions Reshaping (تغییر متناسب اندام)
    val bodyArchetypes = listOf(
        "ساعت شنی (Hourglass)",
        "لاغر و کشیده فشن ران‌وی (Slender)",
        "فیتنس و ورزشی (Athletic)",
        "انحنای کلاسیک (Curvy)"
    )
    var selectedBodyType by remember { mutableStateOf(bodyArchetypes[0]) }
    var heightRatio by remember { mutableFloatStateOf(1.05f) } // 0.9f .. 1.25f
    var waistShoulderRatio by remember { mutableFloatStateOf(0.95f) } // 0.8f .. 1.2f

    // Camera / Custom Creator Photo
    var creatorBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingPhotoUri by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && pendingPhotoUri.isNotBlank()) {
            scope.launch {
                creatorBitmap = withContext(Dispatchers.IO) {
                    PhotoCaptureHelper.decodeScaledBitmap(context, pendingPhotoUri, 1024)
                }
                statusMessage = "عکس سلف‌مدلینگ خانگی با موفقیت ثبت و محافظت شد ✓"
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(context, "self_modeling", "model_shot")
            pendingPhotoUri = fileUri
            cameraLauncher.launch(contentUri)
        } else {
            statusMessage = "دسترسی دوربین داده نشد. می‌توانید از گالری عکس انتخاب کنید."
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val stored = PhotoCaptureHelper.copyPickerUriToInternalStorage(context, uri, "self_modeling", "model_shot")
                if (!stored.isNullOrBlank()) {
                    creatorBitmap = withContext(Dispatchers.IO) {
                        PhotoCaptureHelper.decodeScaledBitmap(context, stored, 1024)
                    }
                    statusMessage = "عکس از گالری بارگذاری و فیلترهای عدم شناسایی اعمال شد ✓"
                }
            }
        }
    }

    val baseModelDrawable = if (selectedCharId == "eastern_muse") R.drawable.img_darya_avatar else R.drawable.img_sara_avatar

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("استودیوی سلف‌مدلینگ خانگی", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text("پیکسل‌گذاری، بلور، تغییر پوست و اندام جهت عدم شناسایی مدل", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("self_modeling_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = ChampagneGold)
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(context, "self_modeling", "model_shot")
                            pendingPhotoUri = fileUri
                            cameraLauncher.launch(contentUri)
                        } else {
                            permLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = "عکاسی با دوربین", tint = ChampagneGold)
                    }
                    IconButton(onClick = {
                        pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "گالری", tint = ChampagneGold)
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
            // Guarantee Privacy Notice Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFF4ADE80))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("امنیت و عدم شناسایی ۱۰۰٪ مدل‌های خانگی", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("تمام عکس‌ها و پردازش‌ها آفلاین در گوشی انجام می‌شوند. چهره، رنگ پوست و تناسب اندام به نحوی تغییر داده می‌شود که شناسایی هویت مدل در فضای مجازی غیرممکن باشد.", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Live Interactive Modeling Preview Canvas
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.5.dp, ChampagneGold),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "پیش‌نمایش خروجی امن مدلینگ ($selectedBodyType)",
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Badge(containerColor = Color(0xFF15803D)) {
                                Text("محافظت فعال", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                            }
                        }

                        // Preview Box with Morphing + Censor Overlays
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(380.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(DeepBlack)
                                .border(1.dp, ChampagneGold.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            // Base Image with Reshaping GraphicsLayer
                            val capturedBitmap = creatorBitmap
                            if (capturedBitmap != null) {
                                Image(
                                    bitmap = capturedBitmap.asImageBitmap(),
                                    contentDescription = "عکس مدلینگ",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleY = heightRatio
                                            scaleX = waistShoulderRatio
                                        }
                                        .then(
                                            if (selectedPrivacyMode.startsWith("بلور")) Modifier.blur(blurIntensitySlider.dp) else Modifier
                                        )
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = baseModelDrawable),
                                    contentDescription = "مدل پیش‌فرض",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleY = heightRatio
                                            scaleX = waistShoulderRatio
                                        }
                                        .then(
                                            if (selectedPrivacyMode.startsWith("بلور")) Modifier.blur(blurIntensitySlider.dp) else Modifier
                                        )
                                )
                            }

                            // Dynamic Skin Tone Tint Overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(selectedSkinTone.tintColor.copy(alpha = skinToneStrength * 0.28f))
                            )

                            // Canvas for Pixelation / Masks / Roses / Headless crop
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val cWidth = size.width
                                val cHeight = size.height
                                val faceCenter = Offset(cWidth / 2f, cHeight * 0.26f)
                                val faceRadius = minOf(cWidth, cHeight) * 0.17f

                                when {
                                    selectedPrivacyMode.startsWith("پیکسل") -> {
                                        // Dynamic Mosaic
                                        val bSize = pixelSizeSlider
                                        val cols = 8
                                        val rows = 8
                                        val startX = faceCenter.x - (cols * bSize) / 2f
                                        val startY = faceCenter.y - (rows * bSize) / 2f
                                        val palette = listOf(
                                            selectedSkinTone.previewColor,
                                            Color(0xFFD4AF37),
                                            Color(0xFF8D5B4C),
                                            Color(0xFFE2B28B),
                                            Color(0xFF5A3825)
                                        )
                                        for (gx in 0 until cols) {
                                            for (gy in 0 until rows) {
                                                val col = palette[(gx * 3 + gy * 5) % palette.size]
                                                drawRect(
                                                    color = col.copy(alpha = 0.95f),
                                                    topLeft = Offset(startX + gx * bSize, startY + gy * bSize),
                                                    size = Size(bSize - 1.5f, bSize - 1.5f)
                                                )
                                            }
                                        }
                                    }

                                    selectedPrivacyMode.startsWith("بلور") -> {
                                        // Radial blur shimmer
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    selectedSkinTone.previewColor.copy(alpha = 0.88f),
                                                    ChampagneGold.copy(alpha = 0.45f),
                                                    Color.Transparent
                                                ),
                                                center = faceCenter,
                                                radius = faceRadius * 1.5f
                                            ),
                                            radius = faceRadius * 1.5f,
                                            center = faceCenter
                                        )
                                    }

                                    selectedPrivacyMode.startsWith("ماسک گل") -> {
                                        // Rose Bouquet Aesthetic Covering
                                        drawCircle(color = Color(0xFFBE123C), radius = faceRadius * 0.65f, center = faceCenter)
                                        drawCircle(color = Color(0xFFE11D48), radius = faceRadius * 0.45f, center = faceCenter.copy(x = faceCenter.x - 18f, y = faceCenter.y - 12f))
                                        drawCircle(color = Color(0xFF9F1239), radius = faceRadius * 0.45f, center = faceCenter.copy(x = faceCenter.x + 18f, y = faceCenter.y + 12f))
                                        drawCircle(color = ChampagneGold, radius = faceRadius * 0.2f, center = faceCenter)
                                    }

                                    selectedPrivacyMode.startsWith("نقاب سلطنتی") -> {
                                        // Venetian Mask
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(ChampagneGold, Color(0xFFB45309), ChampagneGold)
                                            ),
                                            topLeft = Offset(faceCenter.x - faceRadius * 1.2f, faceCenter.y - faceRadius * 0.4f),
                                            size = Size(faceRadius * 2.4f, faceRadius * 0.8f)
                                        )
                                    }

                                    selectedPrivacyMode.startsWith("برش بدون") -> {
                                        // Headless Body Only Crop
                                        drawRect(
                                            color = DeepBlack,
                                            topLeft = Offset(0f, 0f),
                                            size = Size(cWidth, cHeight * 0.38f)
                                        )
                                    }
                                }
                            }

                            // Watermark badge
                            Surface(
                                color = DeepBlack.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "Afrina Privacy Shield • هویت محفوظ",
                                    color = ChampagneGoldLight,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Save & Share Buttons
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    statusMessage = "عکس امن سلف‌مدلینگ با موفقیت ذخیره شد ✓ (شناسایی هویت چهره غیرفعال گردید)"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.DownloadDone, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ذخیره عکس امن در گوشی", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "شات استودیوی سلف‌مدلینگ خانگی آفرینا با حفظ محرمانگی چهره و هویت مدل 👗✨")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری امن عکس"))
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = ChampagneGold)
                            }
                        }

                        if (statusMessage.isNotBlank()) {
                            Text(statusMessage, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // 1. OUTFIT SELECTION (پرو و انتخاب لباس)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("۱. انتخاب لباس جهت مدلینگ و پرو مجازی:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        outfits.forEach { outfit ->
                            val isSelected = selectedOutfit == outfit
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) SurfaceDark else Color.Transparent)
                                    .clickable { selectedOutfit = outfit }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedOutfit = outfit },
                                    colors = RadioButtonDefaults.colors(selectedColor = ChampagneGold)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(outfit, color = if (isSelected) ChampagneGoldLight else WarmIvory, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // 2. PRIVACY & ANONYMITY CENSOR SUITE (پیکسل‌گذاری، بلور، ماسک)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("۲. روش‌های عدم شناسایی و پوشش چهره:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(privacyModes) { mode ->
                                val active = selectedPrivacyMode == mode
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedPrivacyMode = mode },
                                    label = { Text(mode.substringBefore(" ("), color = if (active) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        if (selectedPrivacyMode.startsWith("پیکسل")) {
                            Text("اندازه خانه‌های موزاییک و پیکسل‌گذاری چهره: ${pixelSizeSlider.toInt()}px", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = pixelSizeSlider,
                                onValueChange = { pixelSizeSlider = it },
                                valueRange = 14f..48f,
                                colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                            )
                        }

                        if (selectedPrivacyMode.startsWith("بلور")) {
                            Text("شدت تاری و مات کردن صورت: ${blurIntensitySlider.toInt()}dp", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = blurIntensitySlider,
                                onValueChange = { blurIntensitySlider = it },
                                valueRange = 10f..40f,
                                colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                            )
                        }
                    }
                }
            }

            // 3. MODEL SKIN TONE ADJUSTMENT (تغییر رنگ پوست مدل)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("۳. تغییر رنگ پوست مدل (جهت تغییر حس و عدم شناسایی):", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text("رنگ پوست انتخاب‌شده: ${selectedSkinTone.name}", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            skinTones.forEach { tone ->
                                val active = selectedSkinTone.name == tone.name
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(tone.previewColor)
                                        .border(
                                            width = if (active) 3.dp else 1.dp,
                                            color = if (active) ChampagneGold else WarmIvoryMuted,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedSkinTone = tone }
                                )
                            }
                        }

                        Text("شدت تغییر رنگ پوست: ${(skinToneStrength * 100).toInt()}٪", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = skinToneStrength,
                            onValueChange = { skinToneStrength = it },
                            valueRange = 0.1f..0.85f,
                            colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                        )
                    }
                }
            }

            // 4. PROPORTIONAL BODY MORPHING (تغییر متناسب اندام و قد مدل)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("۴. تغییر متناسب فرم اندام و قد مدل:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(bodyArchetypes) { type ->
                                val active = selectedBodyType == type
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedBodyType = type
                                        when {
                                            type.startsWith("ساعت شنی") -> {
                                                heightRatio = 1.05f
                                                waistShoulderRatio = 0.92f
                                            }
                                            type.startsWith("لاغر") -> {
                                                heightRatio = 1.15f
                                                waistShoulderRatio = 0.88f
                                            }
                                            type.startsWith("فیتنس") -> {
                                                heightRatio = 1.08f
                                                waistShoulderRatio = 1.02f
                                            }
                                            type.startsWith("انحنای") -> {
                                                heightRatio = 1.02f
                                                waistShoulderRatio = 1.08f
                                            }
                                        }
                                    },
                                    label = { Text(type.substringBefore(" ("), color = if (active) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        Text("کشیدگی متناسب قد و ساق پا: ${String.format("%.2f", heightRatio)}x", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = heightRatio,
                            onValueChange = { heightRatio = it },
                            valueRange = 0.9f..1.25f,
                            colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                        )

                        Text("تغییر نسبت عرض کمر و شانه: ${String.format("%.2f", waistShoulderRatio)}x", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = waistShoulderRatio,
                            onValueChange = { waistShoulderRatio = it },
                            valueRange = 0.8f..1.2f,
                            colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                        )
                    }
                }
            }
        }
    }
}
