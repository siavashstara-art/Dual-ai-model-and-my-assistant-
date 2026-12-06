package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.data.database.AvatarConfigEntity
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

    val environments = listOf(
        "Home Atelier",
        "Modern High-Tech Office",
        "Sunset Riviera Beach",
        "Infinity Pool Lounge",
        "Wild Alpine Nature",
        "Royal Persian Garden",
        "Global Conference Hall",
        "Paris Fashion Studio",
        "Haute Couture Showroom",
        "Neo-Tokyo Future Loft"
    )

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
    var selectedWig by remember { mutableStateOf(wigOptions.first().first) }
    var selectedWigColor by remember { mutableStateOf(wigOptions.first().second) }
    var selectedLens by remember { mutableStateOf(lensOptions.first()) }
    var selectedSkinTone by remember { mutableStateOf(skinToneOptions.first()) }
    var selectedSilhouette by remember { mutableStateOf(silhouetteOptions.first()) }
    var curvatureFactor by remember { mutableFloatStateOf(1.25f) } // Hourglass / Curvaceous scale
    var jewelry by remember(avatarConfig) { mutableStateOf(avatarConfig?.jewelry ?: "Diamond & Gold Diadem") }
    var environment by remember(avatarConfig) { mutableStateOf(avatarConfig?.environment ?: "Haute Couture Showroom") }
    var presetStatus by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Full-Body Avatar Studio", color = ChampagneGold) },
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

            // Full-Body Canvas Rendering with Curvaceous / Hourglass Silhouette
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
                            text = if (selectedCharId == "eastern_muse") "Darya (دریا) - Haute Couture Curvaceous Silhouette" else "Sara (سارا) - Tech Executive Curvaceous Silhouette",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                                .background(SurfaceDark, shape = RoundedCornerShape(12.dp))
                                .border(1.dp, ChampagneGold, shape = RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height

                                // Virtual Environment Gradient
                                val envColors = when {
                                    "Beach" in environment || "Pool" in environment -> listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
                                    "Office" in environment -> listOf(Color(0xFF141E30), Color(0xFF243B55))
                                    "Garden" in environment || "Nature" in environment -> listOf(Color(0xFF0A1F13), Color(0xFF1A3826))
                                    "Future" in environment -> listOf(Color(0xFF1F0C2E), Color(0xFF35124E))
                                    else -> listOf(Color(0xFF1F1A14), DeepBlack)
                                }

                                drawRect(
                                    brush = Brush.verticalGradient(envColors),
                                    size = size
                                )

                                val centerX = w / 2

                                // Head & Neck with Selected Skin Tone
                                drawCircle(
                                    color = selectedSkinTone.second,
                                    radius = 28f,
                                    center = Offset(centerX, 60f)
                                )

                                // Eye Contact Lenses (Colored Iris dots)
                                drawCircle(
                                    color = selectedLens.second,
                                    radius = 3.5f,
                                    center = Offset(centerX - 10f, 60f)
                                )
                                drawCircle(
                                    color = selectedLens.second,
                                    radius = 3.5f,
                                    center = Offset(centerX + 10f, 60f)
                                )

                                // Selected Wig / Hair
                                drawArc(
                                    color = selectedWigColor,
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(centerX - 32f, 32f),
                                    size = Size(64f, 54f)
                                )
                                // Long flowing hair strands down the sides
                                drawRect(
                                    color = selectedWigColor,
                                    topLeft = Offset(centerX - 30f, 60f),
                                    size = Size(8f, 55f)
                                )
                                drawRect(
                                    color = selectedWigColor,
                                    topLeft = Offset(centerX + 22f, 60f),
                                    size = Size(8f, 55f)
                                )

                                // Crown / Diadem
                                if (selectedCharId == "eastern_muse") {
                                    drawArc(
                                        color = ChampagneGold,
                                        startAngle = 190f,
                                        sweepAngle = 160f,
                                        useCenter = false,
                                        topLeft = Offset(centerX - 24f, 26f),
                                        size = Size(48f, 22f)
                                    )
                                }

                                // Outfit Color
                                val outfitColorObj = when (outfitColor) {
                                    "Champagne Gold" -> ChampagneGold
                                    "Obsidian Black" -> Color(0xFF18181E)
                                    "Warm Ivory" -> WarmIvory
                                    "Emerald Green" -> Color(0xFF1B4D3E)
                                    else -> Color(0xFF7E1929)
                                }

                                // Curvaceous / Hourglass Silhouette Path
                                // Dynamic bust curves, cinched waist, and flared hips
                                val bustRadius = 26f * curvatureFactor
                                val waistRadius = 15f / (curvatureFactor * 0.9f)
                                val hipRadius = 34f * curvatureFactor

                                val bodyPath = Path().apply {
                                    moveTo(centerX - bustRadius, 92f)
                                    // Bust curve
                                    cubicTo(
                                        centerX - bustRadius - 8f, 105f,
                                        centerX - bustRadius, 120f,
                                        centerX - waistRadius, 135f // Cinched waist
                                    )
                                    // Hip & Thigh flare
                                    cubicTo(
                                        centerX - hipRadius, 155f,
                                        centerX - hipRadius - 10f, 180f,
                                        centerX - (hipRadius + 8f), 240f
                                    )
                                    // Bottom hem
                                    lineTo(centerX + (hipRadius + 8f), 240f)
                                    // Right Hip & Thigh curve
                                    cubicTo(
                                        centerX + hipRadius + 10f, 180f,
                                        centerX + hipRadius, 155f,
                                        centerX + waistRadius, 135f // Cinched waist
                                    )
                                    // Right Bust curve
                                    cubicTo(
                                        centerX + bustRadius, 120f,
                                        centerX + bustRadius + 8f, 105f,
                                        centerX + bustRadius, 92f
                                    )
                                    close()
                                }

                                drawPath(
                                    path = bodyPath,
                                    color = outfitColorObj
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$outfitName | Lens: ${selectedLens.first.split(" (").first()} | Hair: ${selectedWig.split(" (").first()}",
                                    color = WarmIvory,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Silhouette: Hourglass (${(curvatureFactor * 100).toInt()}%) | Complexion: ${selectedSkinTone.first.split(" (").first()}",
                                    color = ChampagneGoldLight,
                                    style = MaterialTheme.typography.bodySmall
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            lensOptions.forEach { lens ->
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            skinToneOptions.forEach { skin ->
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
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            colorOptions.forEach { colorPair ->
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
                        Text("Virtual Environments (10 Presets)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(environments) { env ->
                                val isSelected = environment == env
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { environment = env },
                                    label = { Text(env, color = if (isSelected) DeepBlack else WarmIvory) },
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
                                presetStatus = "Bespoke avatar preset and curvaceous proportions saved to Room database!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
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
