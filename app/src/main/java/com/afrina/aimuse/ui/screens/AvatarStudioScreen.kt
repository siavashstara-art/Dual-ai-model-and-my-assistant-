package com.afrina.aimuse.ui.screens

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.R
import com.afrina.aimuse.data.database.AvatarConfigEntity
import com.afrina.aimuse.ui.components.STUDIO_ENVIRONMENTS
import com.afrina.aimuse.ui.components.drawEnvironmentBackdrop
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarStudioScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val avatarConfig by viewModel.avatarConfig.collectAsState()
    val autoStyleEnabled by viewModel.autoStyleEnabled.collectAsState()
    val autonomousStyleSummary by viewModel.autonomousStyleSummary.collectAsState()

    val environments = STUDIO_ENVIRONMENTS

    val clothingOptions = listOf(
        "Royal Gold Silk Gown",
        "Executive Velvet Blazer",
        "Two-Piece Luxury Swimwear",
        "One-Piece Poolside Swimwear",
        "Silk Sleepwear & Lingerie",
        "French Lace Wedding Gown",
        "Athletic Bodysuit"
    )

    val colorOptions = listOf(
        Pair("Champagne Gold", ChampagneGold),
        Pair("Obsidian Black", DeepBlack),
        Pair("Warm Ivory", WarmIvory),
        Pair("Emerald Green", Color(0xFF1B4D3E)),
        Pair("Royal Crimson", Color(0xFF7E1929))
    )

    // Wigs & Hairstyles
    val wigOptions = listOf(
        Pair("Cascading Silk Waves (موج‌های بلند)", Color(0xFF1E1712)),
        Pair("Voluminous Persian Curls (فرهای پرپشت فشن)", Color(0xFF2C1E14)),
        Pair("Royal Diadem Chignon (شینیون تاجی)", Color(0xFF141414)),
        Pair("Sleek Platinum Bob (باب لَخت پلاتینیومی)", Color(0xFFE5D8B8)),
        Pair("Auburn Sunset Waves (موج‌های بلوطی)", Color(0xFF5A2518))
    )

    // Eye Contact Lenses
    val lensOptions = listOf(
        Pair("Persian Honey Amber (عسلی)", Color(0xFFD49B35)),
        Pair("Emerald Green (سبز زمردی)", Color(0xFF2E8540)),
        Pair("Sapphire Blue (آبی یاقوتی)", Color(0xFF2B6CB0)),
        Pair("Smokey Hazel (فندقی دودی)", Color(0xFF6E5642)),
        Pair("Obsidian Black (مشکی براق)", Color(0xFF151515))
    )

    // Skin Tones & Complexion
    val skinToneOptions = listOf(
        Pair("Warm Bronze Tan (برنزه گرم)", Color(0xFFB8784B)),
        Pair("Sun-Kissed Golden Honey (عسلی تابستانی)", Color(0xFFD69E68)),
        Pair("Luminous Persian Ivory (عاجی درخشان)", Color(0xFFF7DECB)),
        Pair("Deep Terracotta (تراکوتا لوکس)", Color(0xFF9E5C38))
    )

    // Body Silhouettes
    val silhouetteOptions = listOf(
        "Hourglass Curvaceous (سیلوئت ساعت‌شنی و گلدانی لوکس)",
        "Statuesque Runway Model (اندام کشیده مانکنی)",
        "Athletic Fitness Tone (ورزشی و فیت)",
        "Classic Modest Couture (کلاسیک باوقار)"
    )

    var outfitName by remember(avatarConfig) { mutableStateOf(avatarConfig?.outfitName ?: "Royal Gold Silk Gown") }
    var outfitColor by remember(avatarConfig) { mutableStateOf(avatarConfig?.outfitColor ?: "Champagne Gold") }
    var selectedWig by remember(avatarConfig) { mutableStateOf(avatarConfig?.hairstyle ?: wigOptions.first().first) }
    var selectedWigColor by remember { mutableStateOf(wigOptions.first().second) }
    var selectedLens by remember { mutableStateOf(lensOptions.first()) }
    var selectedSkinTone by remember { mutableStateOf(skinToneOptions.first()) }
    var selectedSilhouette by remember { mutableStateOf(silhouetteOptions.first()) }
    var curvatureFactor by remember { mutableFloatStateOf(1.25f) }
    var environment by remember(avatarConfig) { mutableStateOf(avatarConfig?.environment ?: "Haute Couture Showroom") }
    var presetStatus by remember { mutableStateOf("") }

    val avatarDrawable = if (selectedCharId == "eastern_muse") {
        R.drawable.img_darya_avatar
    } else {
        R.drawable.img_sara_avatar
    }

    val outfitColorObj = when (outfitColor) {
        "Champagne Gold" -> ChampagneGold
        "Obsidian Black" -> Color(0xFF18181E)
        "Warm Ivory" -> WarmIvory
        "Emerald Green" -> Color(0xFF1B4D3E)
        else -> Color(0xFF7E1929)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("استودیوی آواتار تمام‌قد", color = ChampagneGold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("avatar_back_button")) {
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("avatar_select_darya")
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
                            .testTag("avatar_select_sara")
                    ) {
                        Text(
                            "سارا (Sara)",
                            color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Autonomous Wardrobe & Accessories Picker Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("انتخاب خودکار لباس و اکسسوری توسط آواتار", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text(
                                    "لازم نیست خودت همیشه انتخاب کنی؛ آواتارها بر اساس حال‌وهوا و کمدشون استایل می‌چینن.",
                                    color = WarmIvoryMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(
                                checked = autoStyleEnabled,
                                onCheckedChange = { viewModel.setAutoStyleEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = ChampagneGold)
                            )
                        }
                        Button(
                            onClick = { viewModel.letAvatarChooseStyle(selectedCharId) },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth().testTag("avatar_auto_choose_button")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بگذار خودش از کمد لباس و استایل جدید بچیند!", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                        if (autonomousStyleSummary.isNotEmpty()) {
                            Text(autonomousStyleSummary, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Full-Body Avatar Showcase over Rich Virtual Scene Backdrop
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
                            text = if (selectedCharId == "eastern_muse") "دریا (Darya) - نمای زنده استودیوی مد" else "سارا (Sara) - نمای زنده استودیوی تک و مد",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(350.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceDark)
                                .border(1.5.dp, ChampagneGold, shape = RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            // Background scene canvas
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawEnvironmentBackdrop(environment)
                            }

                            // Subtle radial spotlight matching chosen outfit color
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                outfitColorObj.copy(alpha = 0.24f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            // Full-body photographic muse artwork
                            Image(
                                painter = painterResource(id = avatarDrawable),
                                contentDescription = if (selectedCharId == "eastern_muse") "آواتار تمام‌قد دریا" else "آواتار تمام‌قد سارا",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(top = 12.dp, bottom = 54.dp)
                                    .graphicsLayer {
                                        scaleX = 0.88f + (curvatureFactor - 1.0f) * 0.45f
                                        scaleY = 0.96f
                                    }
                            )

                            // Top badge strip showing lens + hair swatch
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(DeepBlack.copy(alpha = 0.72f))
                                    .border(1.dp, ChampagneGold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(selectedLens.second)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(selectedWigColor)
                                        .border(0.5.dp, WarmIvoryMuted, CircleShape)
                                )
                                Text(
                                    text = environment,
                                    color = ChampagneGoldLight,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }

                            // Bottom caption bar with gradient scrim
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, DeepBlack.copy(alpha = 0.9f))
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$outfitName | ${selectedLens.first.split(" (").first()}",
                                    color = WarmIvory,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "تناسب اندام: ${(curvatureFactor * 100).toInt()}% | رنگ پوست: ${selectedSkinTone.first.split(" (").first()}",
                                    color = ChampagneGoldLight,
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Curvaceous & Hourglass Silhouette Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Body Silhouette & Proportions (فرم اندام و سیلوئت لوکس)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        silhouetteOptions.forEach { sil ->
                            val isSelected = selectedSilhouette == sil
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSilhouette = sil }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(sil, color = if (isSelected) ChampagneGoldLight else WarmIvory, style = MaterialTheme.typography.bodyMedium)
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = ChampagneGold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Curvature & Proportions: ${(curvatureFactor * 100).toInt()}% (Hourglass Curvature)",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = curvatureFactor,
                            onValueChange = { curvatureFactor = it },
                            valueRange = 1.0f..1.5f,
                            colors = SliderDefaults.colors(
                                thumbColor = ChampagneGold,
                                activeTrackColor = ChampagneGold,
                                inactiveTrackColor = SurfaceDark
                            )
                        )
                    }
                }
            }

            // Wigs & Hair Selection
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Wigs, Extensions & Hair Colors (کلاه‌گیس و رنگ مو)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(wigOptions) { wigPair ->
                                val isSelected = selectedWig == wigPair.first
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedWig = wigPair.first
                                        selectedWigColor = wigPair.second
                                    },
                                    label = { Text(wigPair.first.split(" (").first(), color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                    }
                }
            }

            // Contact Lenses & Skin Complexion Selection
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Contact Lenses (لنز چشم رنگی)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(lensOptions) { lens ->
                                val isSelected = selectedLens.first == lens.first
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedLens = lens },
                                    label = { Text(lens.first.split(" (").first(), color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Skin Complexion & Tan (رنگ بدن و پوست)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(skinToneOptions) { skin ->
                                val isSelected = selectedSkinTone.first == skin.first
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedSkinTone = skin },
                                    label = { Text(skin.first.split(" (").first(), color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                    }
                }
            }

            // Clothing & Color Options
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Outfits (لباس عروس، مایو یک‌تکه و دوتکه، لباس خواب، کژوال)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        clothingOptions.forEach { cloth ->
                            val isSelected = outfitName == cloth
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { outfitName = cloth }
                                    .padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cloth, color = if (isSelected) ChampagneGoldLight else WarmIvory, style = MaterialTheme.typography.bodyMedium)
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = ChampagneGold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Color Variations", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(colorOptions) { colorPair ->
                                val isSelected = outfitColor == colorPair.first
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { outfitColor = colorPair.first },
                                    label = { Text(colorPair.first, color = if (isSelected) DeepBlack else WarmIvory) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                    }
                }
            }

            // Virtual Environments & Save Preset
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Virtual Environments / موقعیت‌های مکانی (${environments.size} صحنه)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "لب استخر، کنار ساحل، دفتر کار، اتاق خواب و روی تخت، آشپزخانه، سالن منزل و...",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(environments) { env ->
                                val isSelected = environment == env.id || environment.contains(env.labelEn, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { environment = env.id },
                                    label = { Text("${env.labelEn} (${env.labelFa})", color = if (isSelected) DeepBlack else WarmIvory) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                viewModel.updateAvatarConfig(
                                    AvatarConfigEntity(
                                        characterId = selectedCharId,
                                        outfitCategory = "Curvaceous Couture",
                                        outfitName = outfitName,
                                        outfitColor = outfitColor,
                                        hairstyle = selectedWig,
                                        hairColor = "Raven Black",
                                        makeupStyle = "Gulf Smokey Eyes",
                                        accessories = "Lens: ${selectedLens.first.split(" (").first()}",
                                        jewelry = "Silhouette: Hourglass (${(curvatureFactor * 100).toInt()}%)",
                                        environment = environment,
                                        presetName = "$outfitName Curvaceous Preset"
                                    )
                                )
                                presetStatus = "Bespoke avatar preset and environment saved to Room database!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_avatar_preset_button")
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = DeepBlack)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SAVE COMPLETE AVATAR PRESET", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }

                        if (presetStatus.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(presetStatus, color = ChampagneGoldLight, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
