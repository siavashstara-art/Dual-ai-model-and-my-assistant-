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
        "French Lace Wedding Gown",
        "High-Collar Evening Dress",
        "Athletic Luxury Bodysuit"
    )

    val colorOptions = listOf(
        Pair("Champagne Gold", ChampagneGold),
        Pair("Obsidian Black", DeepBlack),
        Pair("Warm Ivory", WarmIvory),
        Pair("Emerald Green", Color(0xFF1B4D3E)),
        Pair("Royal Crimson", Color(0xFF7E1929))
    )

    var outfitName by remember(avatarConfig) { mutableStateOf(avatarConfig?.outfitName ?: "Royal Gold Silk Gown") }
    var outfitColor by remember(avatarConfig) { mutableStateOf(avatarConfig?.outfitColor ?: "Champagne Gold") }
    var hairStyle by remember(avatarConfig) { mutableStateOf(avatarConfig?.hairstyle ?: "Bridal Updo with Crown") }
    var makeupStyle by remember(avatarConfig) { mutableStateOf(avatarConfig?.makeupStyle ?: "Gulf Glamour") }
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
            item {
                // Character Switcher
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
                            "Eastern Muse (Afrina)",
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
                            "Western Muse (Elena)",
                            color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                // Full-body Canvas rendering
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (selectedCharId == "eastern_muse") "Eastern Muse (Afrina) - Haute Couture Full Body" else "Western Muse (Elena) - Tech Executive Full Body",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .background(SurfaceDark, shape = RoundedCornerShape(12.dp))
                                .border(1.dp, ChampagneGold, shape = RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height

                                // Environment background gradient
                                val envColors = when {
                                    "Beach" in environment -> listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364))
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

                                // Head & Face
                                drawCircle(
                                    color = if (selectedCharId == "eastern_muse") Color(0xFFE8B88A) else Color(0xFFF3D5C0),
                                    radius = 28f,
                                    center = Offset(centerX, 60f)
                                )

                                // Hairstyle / Crown
                                if (selectedCharId == "eastern_muse") {
                                    // Crown / Chignon
                                    drawCircle(
                                        color = Color(0xFF151515),
                                        radius = 32f,
                                        center = Offset(centerX, 54f)
                                    )
                                    // Diadem highlight
                                    drawArc(
                                        color = ChampagneGold,
                                        startAngle = 190f,
                                        sweepAngle = 160f,
                                        useCenter = false,
                                        topLeft = Offset(centerX - 24f, 26f),
                                        size = Size(48f, 24f)
                                    )
                                } else {
                                    // Sleek bob
                                    drawArc(
                                        color = Color(0xFFE5D298),
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = true,
                                        topLeft = Offset(centerX - 30f, 32f),
                                        size = Size(60f, 50f)
                                    )
                                }

                                // Body silhouette (Dress / Blazer)
                                val outfitColorObj = when (outfitColor) {
                                    "Champagne Gold" -> ChampagneGold
                                    "Obsidian Black" -> Color(0xFF1C1C24)
                                    "Warm Ivory" -> WarmIvory
                                    "Emerald Green" -> Color(0xFF1B4D3E)
                                    else -> Color(0xFF7E1929)
                                }

                                // Torso
                                drawRect(
                                    color = outfitColorObj,
                                    topLeft = Offset(centerX - 22f, 90f),
                                    size = Size(44f, 60f)
                                )

                                // Full skirt / trousers
                                drawArc(
                                    color = outfitColorObj,
                                    startAngle = 0f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(centerX - 45f, 130f),
                                    size = Size(90f, 110f)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$outfitName ($outfitColor) | $jewelry",
                                    color = WarmIvory,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Environment: $environment",
                                    color = ChampagneGoldLight,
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
                        Text("Virtual Environments (10 Presets)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Wardrobe Selection", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        clothingOptions.forEach { cloth ->
                            val isSelected = outfitName == cloth
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { outfitName = cloth }
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(cloth, color = if (isSelected) ChampagneGoldLight else WarmIvory)
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = ChampagneGold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Color Palette Variations", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Jewelry & Accessories", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = jewelry,
                            onValueChange = { jewelry = it },
                            label = { Text("Jewelry, Crown & Accessories") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                viewModel.updateAvatarConfig(
                                    AvatarConfigEntity(
                                        characterId = selectedCharId,
                                        outfitCategory = "Haute Couture",
                                        outfitName = outfitName,
                                        outfitColor = outfitColor,
                                        hairstyle = hairStyle,
                                        hairColor = "Raven Black",
                                        makeupStyle = makeupStyle,
                                        accessories = "Royal Diadem",
                                        jewelry = jewelry,
                                        environment = environment,
                                        presetName = "$outfitName Preset"
                                    )
                                )
                                presetStatus = "Configuration saved successfully to Room database!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = DeepBlack)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SAVE APPEARANCE PRESET", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }

                        if (presetStatus.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = presetStatus,
                                color = ChampagneGoldLight,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}
