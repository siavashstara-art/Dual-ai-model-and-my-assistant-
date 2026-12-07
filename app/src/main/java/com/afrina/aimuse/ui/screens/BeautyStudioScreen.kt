package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeautyStudioScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    var selectedMakeup by remember { mutableStateOf("Gulf Glamorous Smokey") }
    var selectedHairstyle by remember { mutableStateOf("Bridal Chignon & Diadem") }
    var selectedHairColor by remember { mutableStateOf("Raven Black with Gold Highlights") }
    var selectedSkinTone by remember { mutableStateOf("Golden Hour Radiance") }
    var selectedPrivacyMode by remember { mutableStateOf("None") } // "None", "Blur", "Pixelate", "Gold Veil Covering"
    var proportionScale by remember { mutableFloatStateOf(1.0f) }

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

    val skinToneOptions = listOf(
        "Golden Hour Radiance",
        "Warm Arabian Bronze",
        "Luminous Ivory Glow",
        "Alabaster Silk"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Beauty & Appearance Atelier", color = ChampagneGold) },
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "LIVE BEAUTY & PRIVACY SIMULATOR",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChampagneGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Visual Canvas rendering the simulated face with privacy tools
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .background(SurfaceDark, shape = RoundedCornerShape(12.dp))
                                .border(1.dp, ChampagneGold, shape = RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val canvasWidth = size.width
                                val canvasHeight = size.height

                                // Draw aesthetic background gradient
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFF221F1B), DeepBlack),
                                        center = Offset(canvasWidth / 2, canvasHeight / 2),
                                        radius = canvasWidth / 1.5f
                                    )
                                )

                                // Base portrait silhouette
                                val faceCenter = Offset(canvasWidth / 2, canvasHeight / 2)
                                val faceRadius = 60f * proportionScale

                                val skinColor = when (selectedSkinTone) {
                                    "Golden Hour Radiance" -> Color(0xFFDCA776)
                                    "Warm Arabian Bronze" -> Color(0xFFB87D4B)
                                    "Luminous Ivory Glow" -> Color(0xFFF7E2D0)
                                    else -> Color(0xFFECD5C5)
                                }

                                // Face contour
                                drawCircle(
                                    color = skinColor,
                                    radius = faceRadius,
                                    center = faceCenter
                                )

                                // Hair crown outline
                                drawArc(
                                    color = if (selectedHairColor.contains("Raven")) Color(0xFF151515) else Color(0xFF5A3825),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(faceCenter.x - faceRadius - 10f, faceCenter.y - faceRadius - 20f),
                                    size = Size(faceRadius * 2 + 20f, faceRadius * 2)
                                )

                                // Privacy filters
                                when (selectedPrivacyMode) {
                                    "Blur" -> {
                                        // Simulated Gaussian Blur layer
                                        for (i in 1..8) {
                                            drawCircle(
                                                color = skinColor.copy(alpha = 0.25f),
                                                radius = faceRadius + (i * 4f),
                                                center = faceCenter
                                            )
                                        }
                                        drawCircle(
                                            color = Color.Black.copy(alpha = 0.35f),
                                            radius = faceRadius,
                                            center = faceCenter
                                        )
                                    }
                                    "Pixelate" -> {
                                        // Simulated 8-bit privacy pixelation grid
                                        val gridSize = 16f
                                        val startX = faceCenter.x - faceRadius
                                        val startY = faceCenter.y - faceRadius
                                        for (x in 0..6) {
                                            for (y in 0..6) {
                                                val alpha = if ((x + y) % 2 == 0) 0.85f else 0.65f
                                                drawRect(
                                                    color = Color(0xFF2A201A).copy(alpha = alpha),
                                                    topLeft = Offset(startX + x * gridSize, startY + y * gridSize),
                                                    size = Size(gridSize - 2f, gridSize - 2f)
                                                )
                                            }
                                        }
                                    }
                                    "Gold Veil Covering" -> {
                                        // Royal silk gold veil covering
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(ChampagneGold.copy(alpha = 0.85f), AccentBronze.copy(alpha = 0.9f))
                                            ),
                                            topLeft = Offset(faceCenter.x - faceRadius - 5f, faceCenter.y - 15f),
                                            size = Size(faceRadius * 2 + 10f, faceRadius + 25f)
                                        )
                                    }
                                    "Rose Flower" -> {
                                        // High-fashion Blooming Crimson Rose covering face
                                        // Emerald foliage leaves
                                        drawArc(
                                            color = Color(0xFF2E7D32),
                                            startAngle = 135f,
                                            sweepAngle = 90f,
                                            useCenter = true,
                                            topLeft = Offset(faceCenter.x - faceRadius - 12f, faceCenter.y + 10f),
                                            size = Size(32f, 22f)
                                        )
                                        drawArc(
                                            color = Color(0xFF1B5E20),
                                            startAngle = 315f,
                                            sweepAngle = 90f,
                                            useCenter = true,
                                            topLeft = Offset(faceCenter.x + faceRadius - 18f, faceCenter.y - 20f),
                                            size = Size(32f, 22f)
                                        )
                                        // Outer rose petals (Deep crimson velvet)
                                        drawCircle(
                                            color = Color(0xFF880E4F),
                                            radius = faceRadius * 0.95f,
                                            center = faceCenter
                                        )
                                        // Layered blooming petals
                                        drawCircle(
                                            color = Color(0xFFC2185B),
                                            radius = faceRadius * 0.78f,
                                            center = Offset(faceCenter.x - 4f, faceCenter.y - 3f)
                                        )
                                        drawCircle(
                                            color = Color(0xFFE91E63),
                                            radius = faceRadius * 0.60f,
                                            center = Offset(faceCenter.x + 3f, faceCenter.y + 3f)
                                        )
                                        drawCircle(
                                            color = Color(0xFFFF4081),
                                            radius = faceRadius * 0.42f,
                                            center = Offset(faceCenter.x - 2f, faceCenter.y + 1f)
                                        )
                                        // Inner swirl
                                        drawArc(
                                            color = Color(0xFF880E4F),
                                            startAngle = 30f,
                                            sweepAngle = 260f,
                                            useCenter = false,
                                            topLeft = Offset(faceCenter.x - 14f, faceCenter.y - 14f),
                                            size = Size(28f, 28f),
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                                        )
                                        // Gold pollen center
                                        drawCircle(
                                            color = ChampagneGold,
                                            radius = 7f,
                                            center = faceCenter
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "Filter: $selectedPrivacyMode | Tone: $selectedSkinTone",
                                color = WarmIvory,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(8.dp)
                            )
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
        }
    }
}
