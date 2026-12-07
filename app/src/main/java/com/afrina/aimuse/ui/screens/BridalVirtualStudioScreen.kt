package com.afrina.aimuse.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.afrina.aimuse.ai.WeddingSceneCatalog
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.util.PhotoCaptureHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BridalVirtualStudioScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedGallery by viewModel.bridalPreviews.collectAsState(initial = emptyList())

    var bridePhotoUri by remember { mutableStateOf("") }
    var groomPhotoUri by remember { mutableStateOf("") }
    var brideBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var groomBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var selectedGown by remember { mutableStateOf(WeddingSceneCatalog.bridalGownStyles.first()) }
    var selectedSuit by remember { mutableStateOf(WeddingSceneCatalog.groomSuitStyles.first()) }
    var selectedScene by remember { mutableStateOf(WeddingSceneCatalog.scenes.first()) }

    var isGenerating by remember { mutableStateOf(false) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var renderedUri by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    var captureTargetIsBride by remember { mutableStateOf(true) }
    var pendingCameraUri by remember { mutableStateOf("") }

    fun loadBitmapForSlot(uri: String, isBride: Boolean) {
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                PhotoCaptureHelper.decodeScaledBitmap(context, uri, 1024)
            }
            if (isBride) {
                bridePhotoUri = uri
                brideBitmap = bmp
            } else {
                groomPhotoUri = uri
                groomBitmap = bmp
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && pendingCameraUri.isNotBlank()) {
            loadBitmapForSlot(pendingCameraUri, captureTargetIsBride)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(
                context = context,
                folderName = "salon_photos",
                prefix = if (captureTargetIsBride) "bride" else "groom"
            )
            pendingCameraUri = fileUri
            takePictureLauncher.launch(contentUri)
        } else {
            errorMessage = "دسترسی دوربین داده نشد؛ از گالری عکس انتخاب کنید."
        }
    }

    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val copied = PhotoCaptureHelper.copyPickerUriToInternalStorage(
                context = context,
                sourceUri = uri,
                folderName = "salon_photos",
                prefix = if (captureTargetIsBride) "bride" else "groom"
            )
            if (!copied.isNullOrBlank()) {
                loadBitmapForSlot(copied, captureTargetIsBride)
            }
        }
    }

    fun startCamera(isBride: Boolean) {
        captureTargetIsBride = isBride
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(
                context = context,
                folderName = "salon_photos",
                prefix = if (isBride) "bride" else "groom"
            )
            pendingCameraUri = fileUri
            takePictureLauncher.launch(contentUri)
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun startPicker(isBride: Boolean) {
        captureTargetIsBride = isBride
        pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    fun shareImageUri(uriStr: String) {
        val path = Uri.parse(uriStr).path ?: return
        val file = File(path)
        if (!file.exists()) return
        val shareUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, shareUri)
            putExtra(Intent.EXTRA_TEXT, "پرو مجازی لباس عروس در صحنه «${selectedScene.titleFa}»")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "ارسال تصویر پرو عروس برای مشتری"))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("پرو مجازی لباس عروس و صحنه تالار", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text("ترکیب چهره عروس و داماد با استودیوی AI", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("bridal_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = ChampagneGold)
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
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("۱. عکس عروس و داماد را بگیرید یا از گالری انتخاب کنید", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BridalPhotoSlot(
                                title = "عکس عروس / دونفره *",
                                photoUri = bridePhotoUri,
                                modifier = Modifier.weight(1f),
                                onCamera = { startCamera(true) },
                                onGallery = { startPicker(true) }
                            )
                            BridalPhotoSlot(
                                title = "عکس داماد (اختیاری)",
                                photoUri = groomPhotoUri,
                                modifier = Modifier.weight(1f),
                                onCamera = { startCamera(false) },
                                onGallery = { startPicker(false) }
                            )
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("۲. انتخاب صحنه تالار و لحظه عروسی", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        WeddingSceneCatalog.scenes.forEach { scene ->
                            val isSelected = selectedScene.key == scene.key
                            Surface(
                                color = if (isSelected) ChampagneGold.copy(alpha = 0.16f) else SurfaceDark,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isSelected) ChampagneGold else Color.Transparent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedScene = scene }
                                    .testTag("scene_${scene.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = when (scene.key) {
                                            "hall_entrance" -> Icons.Default.Celebration
                                            "wedding_car" -> Icons.Default.DirectionsCar
                                            "hall_stage" -> Icons.Default.AutoAwesome
                                            else -> Icons.Default.Favorite
                                        },
                                        contentDescription = null,
                                        tint = ChampagneGold
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(scene.titleFa, color = if (isSelected) ChampagneGold else WarmIvory, fontWeight = FontWeight.Bold)
                                        Text(scene.subtitleFa, color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (isSelected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ChampagneGold)
                                }
                            }
                        }
                    }
                }
            }

            // Vivid Photographic Scene Description Card for Bride & Groom
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("توصیف تصویر و قاب سینمایی عروس و داماد:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Badge(containerColor = ChampagneGold) {
                                Text(selectedScene.visualAtmosphereBadge, color = DeepBlack, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                            }
                        }
                        Text(
                            text = selectedScene.visualDescriptionFa,
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(16.dp))
                            Text("لباس عروس: $selectedGown", color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(16.dp))
                            Text("تاکسیدو و استایل داماد: $selectedSuit", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("۳. مدل لباس عروس و استایل داماد", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(WeddingSceneCatalog.bridalGownStyles) { gown ->
                                val active = selectedGown == gown
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedGown = gown },
                                    label = { Text(gown, color = if (active) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(WeddingSceneCatalog.groomSuitStyles) { suit ->
                                val active = selectedSuit == suit
                                FilterChip(
                                    selected = active,
                                    onClick = { selectedSuit = suit },
                                    label = { Text(suit, color = if (active) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val baseBmp = brideBitmap
                        if (baseBmp == null) {
                            errorMessage = "ابتدا عکس عروس (یا عکس دونفره عروس و داماد) را انتخاب کنید."
                            return@Button
                        }
                        errorMessage = ""
                        isGenerating = true
                        scope.launch {
                            val res = viewModel.composeAndSaveBridalScene(
                                primaryBitmap = baseBmp,
                                optionalGroomBitmap = groomBitmap,
                                gownStyle = selectedGown,
                                suitStyle = selectedSuit,
                                scenePreset = selectedScene
                            )
                            isGenerating = false
                            res.onSuccess { (bmp, uri) ->
                                renderedBitmap = bmp
                                renderedUri = uri
                            }.onFailure { err ->
                                errorMessage = err.localizedMessage ?: "خطا در تولید تصویر صحنه عروسی"
                            }
                        }
                    },
                    enabled = !isGenerating,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("render_bridal_scene_button")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = DeepBlack)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGenerating) "در حال طراحی و ترکیب صحنه (۳۰ تا ۶۰ ثانیه)..." else "ساخت تصویر پرو عروس در «${selectedScene.titleFa}»",
                        color = DeepBlack,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isGenerating) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark)) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = ChampagneGold)
                            Text("در حال رندر لباس عروس و چهره‌ها در لوکیشن تالار...", color = ChampagneGoldLight)
                        }
                    }
                }
            }

            if (errorMessage.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        border = BorderStroke(1.dp, ErrorRed)
                    ) {
                        Text(errorMessage, color = ErrorRed, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            renderedBitmap?.let { bmp ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = BorderStroke(1.5.dp, ChampagneGold)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("نتیجه آماده نمایش به عروس و داماد ✨", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = selectedScene.titleFa,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 280.dp, max = 420.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DeepBlack)
                            )
                            if (renderedUri.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { shareImageUri(renderedUri) },
                                    modifier = Modifier.fillMaxWidth().testTag("share_bridal_result_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = ChampagneGold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ارسال عکس برای عروس (واتساپ / تلگرام / گالری)", color = ChampagneGold)
                                }
                            }
                        }
                    }
                }
            }

            if (savedGallery.isNotEmpty()) {
                item {
                    Text("گالری پروهای ذخیره‌شده سالن (${savedGallery.size})", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(savedGallery) { prev ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = CardDark),
                                modifier = Modifier
                                    .width(170.dp)
                                    .clickable { shareImageUri(prev.savedImagePath) }
                            ) {
                                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AsyncImage(
                                        model = prev.savedImagePath,
                                        contentDescription = prev.weddingSceneLabel,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Text(prev.weddingSceneLabel, color = ChampagneGold, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                    Text(prev.brideGownStyle, color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BridalPhotoSlot(
    title: String,
    photoUri: String,
    modifier: Modifier = Modifier,
    onCamera: () -> Unit,
    onGallery: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceDark)
            .border(1.dp, ChampagneGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        if (photoUri.isNotBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(8.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeepBlack)
                    .clickable(onClick = onCamera),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.PersonAddAlt1, contentDescription = title, tint = WarmIvoryMuted, modifier = Modifier.size(32.dp))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(onClick = onCamera, contentPadding = PaddingValues(4.dp), modifier = Modifier.weight(1f).height(34.dp)) {
                Text("دوربین", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = onGallery, contentPadding = PaddingValues(4.dp), modifier = Modifier.weight(1f).height(34.dp)) {
                Text("گالری", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
