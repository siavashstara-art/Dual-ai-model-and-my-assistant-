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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrina.aimuse.ui.components.STUDIO_ENVIRONMENTS
import com.afrina.aimuse.ui.components.drawEnvironmentBackdrop
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentCreationScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val projects by viewModel.contentProjects.collectAsState(initial = emptyList())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()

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
    var campaignTitle by remember { mutableStateOf("Sovereign Elegance Collection") }
    var headlineText by remember { mutableStateOf("درخشش ابدی در تار و پود حریر و طلا") }
    var statusNotice by remember { mutableStateOf("") }

    val characterName = if (selectedCharId == "eastern_muse") "Darya (دریا)" else "Sara (سارا)"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fashion Advertising & Poster Atelier", color = ChampagneGold) },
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
                                "HIGH-FASHION POSTER PREVIEW",
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Badge(containerColor = ChampagneGold) {
                                Text(selectedFormat.split(" ").first(), color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        // High Fashion Poster Canvas
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .background(DeepBlack, shape = RoundedCornerShape(12.dp))
                                .border(1.5.dp, ChampagneGold, shape = RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height

                                // Rich Virtual Scene Backdrop
                                drawEnvironmentBackdrop(selectedEnvironment)

                                // Inner Gold Framing Line
                                val inset = 16f
                                drawRect(
                                    color = ChampagneGold.copy(alpha = 0.4f),
                                    topLeft = Offset(inset, inset),
                                    size = Size(w - (inset * 2), h - (inset * 2)),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                                )

                                // Character Silhouette wearing chosen outfit
                                val centerX = w / 2

                                // Head
                                drawCircle(
                                    color = if (selectedCharId == "eastern_muse") Color(0xFFE8B88A) else Color(0xFFF3D5C0),
                                    radius = 26f,
                                    center = Offset(centerX, 70f)
                                )

                                // Hairstyle / Diadem
                                if (selectedCharId == "eastern_muse") {
                                    drawCircle(
                                        color = Color(0xFF141414),
                                        radius = 29f,
                                        center = Offset(centerX, 64f)
                                    )
                                    drawArc(
                                        color = ChampagneGold,
                                        startAngle = 190f,
                                        sweepAngle = 160f,
                                        useCenter = false,
                                        topLeft = Offset(centerX - 20f, 40f),
                                        size = Size(40f, 20f)
                                    )
                                } else {
                                    drawArc(
                                        color = Color(0xFFE5D298),
                                        startAngle = 180f,
                                        sweepAngle = 180f,
                                        useCenter = true,
                                        topLeft = Offset(centerX - 26f, 46f),
                                        size = Size(52f, 44f)
                                    )
                                }

                                // Body coloring based on chosen outfit category
                                val outfitColor = when {
                                    "Wedding" in selectedOutfit -> ChampagneGold
                                    "Casual" in selectedOutfit -> Color(0xFF4A5568)
                                    "Sportswear" in selectedOutfit -> Color(0xFF2B6CB0)
                                    "Swimwear" in selectedOutfit -> Color(0xFF2C7A7B)
                                    "Sleepwear" in selectedOutfit || "Lingerie" in selectedOutfit -> Color(0xFF805AD5)
                                    else -> Color(0xFF742A2A)
                                }

                                // Upper garment
                                drawRect(
                                    color = outfitColor,
                                    topLeft = Offset(centerX - 20f, 98f),
                                    size = Size(40f, 55f)
                                )

                                // Lower garment / Dress flare
                                drawArc(
                                    color = outfitColor,
                                    startAngle = 0f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(centerX - 42f, 138f),
                                    size = Size(84f, 105f)
                                )
                            }

                            // Poster Typography Overlays
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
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
                                        color = WarmIvoryMuted,
                                        style = MaterialTheme.typography.bodySmall,
                                        letterSpacing = 1.sp
                                    )
                                }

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
                            value = headlineText,
                            onValueChange = { headlineText = it },
                            label = { Text("Promotional Headline / Slogan") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                viewModel.createContentProject(
                                    title = "$campaignTitle - $selectedOutfit",
                                    type = selectedFormat,
                                    text = headlineText,
                                    preset = "Gold Haute Couture",
                                    lang = selectedLanguage
                                )
                                statusNotice = "Ad poster published and archived to Room database!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Campaign, contentDescription = null, tint = DeepBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PUBLISH FASHION POSTER", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }

                        if (statusNotice.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(statusNotice, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Saved Projects & Posters
            item {
                Text(
                    text = "ARCHIVED AD POSTERS & CAMPAIGNS",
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
                            Text(project.title, style = MaterialTheme.typography.titleMedium, color = WarmIvory, fontWeight = FontWeight.Bold)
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
