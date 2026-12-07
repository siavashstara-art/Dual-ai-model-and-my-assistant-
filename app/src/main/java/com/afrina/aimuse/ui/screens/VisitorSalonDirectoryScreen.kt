package com.afrina.aimuse.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.afrina.aimuse.data.database.SalonDirectoryEntity
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.util.PhotoCaptureHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitorSalonDirectoryScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit,
    onCustomizedShowDashboard: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val salons by viewModel.tehranSalons.collectAsState(initial = emptyList())
    val editionConfig by viewModel.editionConfig.collectAsState(initial = AppEditionConfig())

    var searchQuery by remember { mutableStateOf("") }
    var genderFilter by remember { mutableStateOf("همه") } // "همه", "زنانه", "مردانه"
    var previewAsClientEdition by remember { mutableStateOf(true) }
    var isCustomizingId by remember { mutableStateOf<Long?>(null) }
    var statusBanner by remember { mutableStateOf("") }
    var editingSalon by remember { mutableStateOf<SalonDirectoryEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    // Camera & Photo Picker target tracking (salonId + isExterior)
    var pendingCaptureSalon by remember { mutableStateOf<SalonDirectoryEntity?>(null) }
    var pendingIsExterior by remember { mutableStateOf(true) }
    var pendingCameraFileUri by remember { mutableStateOf("") }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val target = pendingCaptureSalon
        if (success && target != null && pendingCameraFileUri.isNotBlank()) {
            val updated = if (pendingIsExterior) {
                target.copy(exteriorPhotoUri = pendingCameraFileUri)
            } else {
                target.copy(interiorPhotoUri = pendingCameraFileUri)
            }
            viewModel.upsertSalon(updated)
            statusBanner = "عکس ${if (pendingIsExterior) "نمای بیرونی" else "دکور داخلی"} «${target.name}» ثبت شد."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingCaptureSalon
        if (granted && target != null) {
            val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(
                context = context,
                folderName = "salon_photos",
                prefix = if (pendingIsExterior) "ext_${target.id}" else "int_${target.id}"
            )
            pendingCameraFileUri = fileUri
            takePictureLauncher.launch(contentUri)
        } else {
            statusBanner = "دسترسی دوربین داده نشد؛ می‌توانید از گالری (Photo Picker) عکس انتخاب کنید."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val target = pendingCaptureSalon
        if (uri != null && target != null) {
            val storedUri = PhotoCaptureHelper.copyPickerUriToInternalStorage(
                context = context,
                sourceUri = uri,
                folderName = "salon_photos",
                prefix = if (pendingIsExterior) "ext_${target.id}" else "int_${target.id}"
            )
            if (!storedUri.isNullOrBlank()) {
                val updated = if (pendingIsExterior) {
                    target.copy(exteriorPhotoUri = storedUri)
                } else {
                    target.copy(interiorPhotoUri = storedUri)
                }
                viewModel.upsertSalon(updated)
                statusBanner = "تصویر ${if (pendingIsExterior) "بیرونی" else "داخلی"} «${target.name}» از گالری ذخیره شد."
            }
        }
    }

    fun launchSalonCamera(salon: SalonDirectoryEntity, isExterior: Boolean) {
        pendingCaptureSalon = salon
        pendingIsExterior = isExterior
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            val (contentUri, fileUri) = PhotoCaptureHelper.createCameraImageUri(
                context = context,
                folderName = "salon_photos",
                prefix = if (isExterior) "ext_${salon.id}" else "int_${salon.id}"
            )
            pendingCameraFileUri = fileUri
            takePictureLauncher.launch(contentUri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchSalonPicker(salon: SalonDirectoryEntity, isExterior: Boolean) {
        pendingCaptureSalon = salon
        pendingIsExterior = isExterior
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val filteredSalons = remember(salons, searchQuery, genderFilter) {
        salons.filter { salon ->
            val matchesGender = when (genderFilter) {
                "زنانه" -> "زنانه" in salon.genderCategory || "عروس" in salon.genderCategory
                "مردانه" -> "مردانه" in salon.genderCategory
                else -> true
            }
            val q = searchQuery.trim()
            val matchesSearch = q.isEmpty() ||
                salon.name.contains(q, ignoreCase = true) ||
                salon.district.contains(q, ignoreCase = true) ||
                salon.address.contains(q, ignoreCase = true) ||
                salon.instagramHandle.contains(q, ignoreCase = true)
            matchesGender && matchesSearch
        }
    }

    var showPricingModal by remember { mutableStateOf(false) }

    if (showPricingModal) {
        AlertDialog(
            onDismissRequest = { showPricingModal = false },
            containerColor = SurfaceDark,
            title = { Text("تعرفه‌های اختصاصی و جشنواره ۳۰ سالن اول", color = ChampagneGold, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.heightIn(max = 440.dp)) {
                    item {
                        Surface(color = CardDark, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, ChampagneGold)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("جشنواره ویژه: ۲۱٪ تخفیف برای ۳۰ سالن اول 🎉", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text("• اشتراک ۱ ماهه: ۳,۵۵۵,۰۰۰ تومان (به جای ۴.۵ میلیون)\n• اشتراک ۶ ماهه: ۱۸,۹۶۰,۰۰۰ تومان (به جای ۲۴ میلیون)\n• اشتراک ۱ ساله: ۲۹,۲۳۰,۰۰۰ تومان (به جای ۳۷ میلیون)\n• شخصی‌سازی انحصاری ۵ ساله: ۹۴,۸۰۰,۰۰۰ تومان (به جای ۱۲۰ میلیون)", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    item {
                        Surface(color = CardDark, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFF4ADE80))) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("پرداخت ارزی و بین‌المللی با تتر (USDT) 🌐", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                                Text("برای سالن‌های خارج از کشور یا پرداخت ارزی:\n• تتر (TRC20 / ERC20): معادل ارزی تعرفه‌ها\n• کیف پول تتر پشتیبانی‌شده در بخش تنظیمات و اتصال ثبت می‌گردد.", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showPricingModal = false }, colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold)) {
                    Text("متوجه شدم", color = DeepBlack, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showAddDialog || editingSalon != null) {
        SalonEditDialog(
            initialSalon = editingSalon,
            onDismiss = {
                showAddDialog = false
                editingSalon = null
            },
            onSave = { saved ->
                viewModel.upsertSalon(saved)
                showAddDialog = false
                editingSalon = null
                statusBanner = "اطلاعات «${saved.name}» ذخیره شد."
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("منوی مخفی ویزیتور • سالن‌های تهران", color = ChampagneGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("شخصی‌سازی درجا جلوی چشم مدیر سالن", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("visitor_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = ChampagneGold)
                    }
                },
                actions = {
                    TextButton(onClick = { showPricingModal = true }) {
                        Text("تعرفه‌ها و تتر", color = ChampagneGold, fontWeight = FontWeight.Bold)
                    }
                    if (editionConfig.hasSalonBranding) {
                        TextButton(onClick = {
                            viewModel.resetSalonBrandingToDefaultMaster()
                            statusBanner = "برنامه به حالت پیش‌فرض نسخه مادر (AFRINA) برگشت."
                        }) {
                            Text("ریست برند", color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_salon_button")) {
                        Icon(Icons.Default.AddBusiness, contentDescription = "افزودن سالن", tint = ChampagneGold)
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "راهنمای سریع ویزیتور در حضور سالن‌دار:",
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "۱. اسم سالن را جستجو یا از لیست انتخاب کنید.\n۲. با دوربین یا گالری عکس نمای بیرونی و دکور داخل سالن را بگیرید.\n۳. دکمه «شخصی‌سازی درجا» را بزنید تا صفحه اصلی فوراً با نام، آدرس، ساعت کار، سوشیال و عکس خود سالن تغییر کند.",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نمایش در قالب قفل نسخه مشتری", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = previewAsClientEdition,
                                onCheckedChange = { previewAsClientEdition = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                            )
                        }
                    }
                }
            }

            if (statusBanner.isNotBlank()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        border = BorderStroke(1.dp, Color(0xFF4ADE80))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(statusBanner, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = onCustomizedShowDashboard,
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.fillMaxWidth().testTag("view_branded_home_button")
                            ) {
                                Text("نمایش فوری صفحه اصلی شخصی‌سازی‌شده", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("جستجوی نام سالن، منطقه (فرشته، سعادت‌آباد، زعفرانیه...)", color = WarmIvoryMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = ChampagneGold) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("salon_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = WarmIvoryMuted,
                        focusedTextColor = WarmIvory,
                        unfocusedTextColor = WarmIvory
                    )
                )
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("همه", "زنانه", "مردانه").forEach { filter ->
                        val selected = genderFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { genderFilter = filter },
                            label = {
                                Text(
                                    when (filter) {
                                        "زنانه" -> "آرایشگاه زنانه"
                                        "مردانه" -> "آرایشگاه مردانه"
                                        else -> "همه (${salons.size})"
                                    },
                                    color = if (selected) DeepBlack else WarmIvory
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            items(filteredSalons, key = { it.id }) { salon ->
                val isCurrentBrand = editionConfig.activeSalonId == salon.id && editionConfig.hasSalonBranding
                val isWomen = "زنانه" in salon.genderCategory || "عروس" in salon.genderCategory
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(
                        width = if (isCurrentBrand) 2.dp else 1.dp,
                        color = if (isCurrentBrand) Color(0xFF4ADE80) else ChampagneGold.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("salon_card_${salon.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(salon.name, color = ChampagneGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = if (isWomen) Color(0xFF9D174D) else Color(0xFF1E3A8A),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = salon.genderCategory,
                                            color = WarmIvory,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(salon.district, color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(onClick = { editingSalon = salon }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش اطلاعات سالن", tint = ChampagneGold)
                            }
                        }

                        SalonDetailRow(Icons.Default.LocationOn, salon.address)
                        SalonDetailRow(Icons.Default.Phone, salon.phone)
                        SalonDetailRow(Icons.Default.Schedule, salon.workingHours)
                        SalonDetailRow(Icons.Default.Email, salon.emailOrWebsite)
                        SalonDetailRow(
                            Icons.Default.Public,
                            buildString {
                                append("اینستاگرام: ${salon.instagramHandle}")
                                if (salon.telegramHandle.isNotBlank()) append(" | تلگرام: ${salon.telegramHandle}")
                            }
                        )

                        // Exterior & Interior Live Photo Capture
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SalonPhotoCaptureSlot(
                                title = "نمای بیرونی سالن",
                                photoUri = salon.exteriorPhotoUri,
                                modifier = Modifier.weight(1f),
                                onTakeCamera = { launchSalonCamera(salon, true) },
                                onPickGallery = { launchSalonPicker(salon, true) }
                            )
                            SalonPhotoCaptureSlot(
                                title = "فضای داخلی سالن",
                                photoUri = salon.interiorPhotoUri,
                                modifier = Modifier.weight(1f),
                                onTakeCamera = { launchSalonCamera(salon, false) },
                                onPickGallery = { launchSalonPicker(salon, false) }
                            )
                        }

                        if (salon.brandVibeSummary.isNotBlank()) {
                            Surface(color = SurfaceDark, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "تحلیل دکور AI: ${salon.brandVibeSummary}",
                                    color = WarmIvoryMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    isCustomizingId = salon.id
                                    val res = viewModel.customizeAppForSalonLive(
                                        salon = salon,
                                        switchToClientEdition = previewAsClientEdition,
                                        analyzeDecorPhotos = salon.exteriorPhotoUri.isNotBlank() || salon.interiorPhotoUri.isNotBlank()
                                    )
                                    isCustomizingId = null
                                    res.onSuccess { msg ->
                                        statusBanner = msg
                                    }.onFailure { err ->
                                        statusBanner = err.localizedMessage ?: "خطا در شخصی‌سازی سالن"
                                    }
                                }
                            },
                            enabled = isCustomizingId != salon.id,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCurrentBrand) Color(0xFF22C55E) else ChampagneGold
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("customize_salon_${salon.id}_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isCustomizingId == salon.id -> "در حال تحلیل فضا و شخصی‌سازی برنامه..."
                                    isCurrentBrand -> "فعال است ✓ (بروزرسانی و نمایش در خانه)"
                                    else -> "شخصی‌سازی درجا جلوی چشم آرایشگاه"
                                },
                                color = DeepBlack,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SalonDetailRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    if (text.isBlank()) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(icon, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(15.dp))
        Text(text, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SalonPhotoCaptureSlot(
    title: String,
    photoUri: String,
    modifier: Modifier = Modifier,
    onTakeCamera: () -> Unit,
    onPickGallery: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceDark)
            .border(1.dp, ChampagneGold.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DeepBlack)
                    .clickable(onClick = onTakeCamera),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = title, tint = WarmIvoryMuted)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedButton(
                onClick = onTakeCamera,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier.weight(1f).height(34.dp)
            ) {
                Text("دوربین", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onPickGallery,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                modifier = Modifier.weight(1f).height(34.dp)
            ) {
                Text("گالری", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun SalonEditDialog(
    initialSalon: SalonDirectoryEntity?,
    onDismiss: () -> Unit,
    onSave: (SalonDirectoryEntity) -> Unit
) {
    var name by remember { mutableStateOf(initialSalon?.name.orEmpty()) }
    var category by remember { mutableStateOf(initialSalon?.genderCategory ?: "زنانه / عروس VIP") }
    var district by remember { mutableStateOf(initialSalon?.district.orEmpty()) }
    var address by remember { mutableStateOf(initialSalon?.address.orEmpty()) }
    var phone by remember { mutableStateOf(initialSalon?.phone.orEmpty()) }
    var hours by remember { mutableStateOf(initialSalon?.workingHours ?: "شنبه تا پنج‌شنبه ۱۰:۰۰ تا ۲۰:۰۰") }
    var email by remember { mutableStateOf(initialSalon?.emailOrWebsite.orEmpty()) }
    var instagram by remember { mutableStateOf(initialSalon?.instagramHandle.orEmpty()) }
    var telegram by remember { mutableStateOf(initialSalon?.telegramHandle.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text(if (initialSalon == null) "افزودن سالن جدید" else "ویرایش مشخصات سالن", color = ChampagneGold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("زنانه / عروس VIP", "مردانه VIP").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                item { SalonTextField("نام سالن / آرایشگاه", name) { name = it } }
                item { SalonTextField("محله / منطقه تهران", district) { district = it } }
                item { SalonTextField("آدرس دقیق", address) { address = it } }
                item { SalonTextField("شماره تلفن", phone) { phone = it } }
                item { SalonTextField("ایام و ساعات پذیرایی", hours) { hours = it } }
                item { SalonTextField("پست الکترونیکی یا سایت", email) { email = it } }
                item { SalonTextField("آیدی اینستاگرام", instagram) { instagram = it } }
                item { SalonTextField("آیدی تلگرام / واتساپ", telegram) { telegram = it } }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            (initialSalon ?: SalonDirectoryEntity(
                                name = name,
                                genderCategory = category,
                                district = district,
                                address = address,
                                phone = phone,
                                workingHours = hours,
                                emailOrWebsite = email,
                                instagramHandle = instagram,
                                telegramHandle = telegram,
                                isCustomAdded = true
                            )).copy(
                                name = name.trim(),
                                genderCategory = category,
                                district = district.trim(),
                                address = address.trim(),
                                phone = phone.trim(),
                                workingHours = hours.trim(),
                                emailOrWebsite = email.trim(),
                                instagramHandle = instagram.trim(),
                                telegramHandle = telegram.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold)
            ) {
                Text("ذخیره", color = DeepBlack, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("لغو", color = WarmIvoryMuted) }
        }
    )
}

@Composable
private fun SalonTextField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ChampagneGold,
            unfocusedBorderColor = WarmIvoryMuted,
            focusedTextColor = WarmIvory,
            unfocusedTextColor = WarmIvory
        )
    )
}
