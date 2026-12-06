package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

    var selectedCategory by remember { mutableStateOf(categories.first()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Haute Couture Wardrobe", color = ChampagneGold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ChampagneGold)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "CATEGORIZED COLLECTIONS",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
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
                                text = "Featured items: Royal Silk, Gold Embroidery, Velvet Tailoring, Luxury Finishing.",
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
