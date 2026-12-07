package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.data.database.AvatarConfigEntity
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val categories = listOf(
        "Wedding Dresses", "Bridal Clothing", "Groom Suits", "Formal Suits",
        "Blazers & Jackets", "Skirts & Dresses", "Blouses & Shirts", "Evening Dresses",
        "Sportswear", "Fitness Clothing", "Sleepwear", "Lingerie", "Swimwear",
        "Casual Clothing", "Fashion Accessories", "Shoes & Bags", "Jewelry & Crowns"
    )

    val bespokeDrafts by viewModel.coutureDrafts.collectAsState(initial = emptyList())
    val marketplacePackages by viewModel.marketplacePackages.collectAsState(initial = emptyList())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val autonomousStyleSummary by viewModel.autonomousStyleSummary.collectAsState()

    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var bespokePrompt by remember { mutableStateOf("") }
    var bespokeFabric by remember { mutableStateOf("Silk Brocade & French Lace") }
    var bespokeSilhouette by remember { mutableStateOf("Mermaid Train with Royal Cape") }
    var draftStatus by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("کمد لباس، اکسسوری و بازارچه", color = ChampagneGold) },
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
            // Autonomous Avatar Choice Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "قدرت انتخاب مستقل دریا و سارا از کمد لباس و اکسسوری",
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "این دو شخصیت می‌توانند آزادانه از بین ۱۷ کلکسیون لباس، اکسسوری، جواهرات و لوکیشن‌ها بدون نیاز به انتخاب دستی شما استایل امروزشان را برگزینند.",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.letAvatarChooseStyle("eastern_muse") },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("دریا انتخاب کنه", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.letAvatarChooseStyle("western_muse") },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("سارا انتخاب کنه", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (autonomousStyleSummary.isNotEmpty()) {
                            Text(autonomousStyleSummary, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                        } else if (selectedCharId.isNotEmpty()) {
                            Text("برای دیدن انتخاب مستقل فعلی یکی از دکمه‌ها را بزن.", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Generative Haute Couture Studio Section
            item {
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
                            Text(
                                "Darya's Generative Couture Drafting",
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampagneGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Design custom haute couture pieces with AI-assisted fabric and silhouette synthesis.",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = bespokePrompt,
                            onValueChange = { bespokePrompt = it },
                            label = { Text("Describe Your Vision (e.g., Midnight velvet with gold constellations)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = bespokeFabric,
                                onValueChange = { bespokeFabric = it },
                                label = { Text("Fabric Type") },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ChampagneGold,
                                    unfocusedBorderColor = WarmIvoryMuted,
                                    focusedTextColor = WarmIvory,
                                    unfocusedTextColor = WarmIvory
                                )
                            )
                            OutlinedTextField(
                                value = bespokeSilhouette,
                                onValueChange = { bespokeSilhouette = it },
                                label = { Text("Silhouette") },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ChampagneGold,
                                    unfocusedBorderColor = WarmIvoryMuted,
                                    focusedTextColor = WarmIvory,
                                    unfocusedTextColor = WarmIvory
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (bespokePrompt.isNotBlank()) {
                                    viewModel.draftBespokeCouture(
                                        title = "Custom: ${bespokePrompt.take(20)}...",
                                        prompt = bespokePrompt,
                                        fabric = bespokeFabric,
                                        silhouette = bespokeSilhouette,
                                        palette = "Champagne Gold & Obsidian",
                                        embroidery = "Hand-stitched Persian Filigree"
                                    )
                                    draftStatus = "Draft synthesized by Darya and stored in Room atelier!"
                                    bespokePrompt = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("DRAFT BESPOKE COUTURE", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }

                        if (draftStatus.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(draftStatus, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Marketplace Section
            item {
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
                            Text(
                                "AFRINA STYLE & CODE MARKETPLACE",
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = ChampagneGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Curated style presets and autonomous engineering recipes.",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        marketplacePackages.forEach { pkg ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pkg.title, color = WarmIvory, fontWeight = FontWeight.Bold)
                                        Text("By ${pkg.authorCharacter} • ${pkg.packageType}", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
                                        Text(pkg.tags, color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Button(
                                        onClick = {
                                            if (pkg.packageType == "STYLE_PRESET") {
                                                viewModel.updateAvatarConfig(
                                                    AvatarConfigEntity(
                                                        characterId = "eastern_muse",
                                                        outfitCategory = "Marketplace",
                                                        outfitName = pkg.title,
                                                        outfitColor = "Champagne Gold",
                                                        hairstyle = "Bridal Crown Updo",
                                                        hairColor = "Raven Black",
                                                        makeupStyle = "Gulf Glamour",
                                                        accessories = "Royal Diadem",
                                                        jewelry = "Gold & Diamond",
                                                        environment = "Haute Couture Showroom"
                                                    )
                                                )
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Apply", color = DeepBlack, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Categorized Collection
            item {
                Text(
                    text = "CATEGORIZED WARDROBE (17 COLLECTIONS)",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
            }

            items(categories) { category ->
                val isSelected = category == selectedCategory
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) SurfaceDark else CardDark
                    ),
                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedCategory = category }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.titleMedium,
                            color = WarmIvory,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Featured pieces: Royal Silk, Gold Embroidery, Velvet Tailoring, Luxury Finishing.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChampagneGoldLight
                            )
                        }
                    }
                }
            }
        }
    }
}
