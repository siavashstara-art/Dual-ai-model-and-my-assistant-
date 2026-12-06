package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.data.database.MemoryTier
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationHistoryScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val memories by viewModel.characterMemories.collectAsState()

    var selectedTierFilter by remember { mutableStateOf("ALL") } // "ALL", "SHORT_TERM", "MEDIUM_TERM", "LONG_TERM"
    var newMemoryKey by remember { mutableStateOf("") }
    var newMemoryVal by remember { mutableStateOf("") }
    var newMemoryTier by remember { mutableStateOf(MemoryTier.LONG_TERM) }

    val filteredMemories = remember(memories, selectedTierFilter) {
        if (selectedTierFilter == "ALL") memories
        else memories.filter { it.memoryTier == selectedTierFilter }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Three-Tier Cognitive Memory Atelier", color = ChampagneGold) },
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
            // Character Selection Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.selectCharacter("eastern_muse") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedCharId == "eastern_muse") ChampagneGold else CardDark
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            "Darya (دریا) Memories",
                            color = if (selectedCharId == "eastern_muse") DeepBlack else WarmIvory,
                            style = MaterialTheme.typography.bodyMedium,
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
                            "Sara (سارا) Memories",
                            color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Three-Tier Filter Tabs
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Cognitive Memory Layer Filter", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Pair("ALL", "All Layers"),
                                Pair("SHORT_TERM", "Short-Term"),
                                Pair("MEDIUM_TERM", "Medium-Term"),
                                Pair("LONG_TERM", "Long-Term")
                            ).forEach { (tierKey, label) ->
                                val isSelected = selectedTierFilter == tierKey
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedTierFilter = tierKey },
                                    label = { Text(label, color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                    }
                }
            }

            // Store New Memory Card with Tier Selection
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
                                "Store Memory into Tier Layer",
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.Psychology, contentDescription = null, tint = ChampagneGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        // Tier Radio Selector
                        Text("Select Target Layer:", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Pair(MemoryTier.SHORT_TERM, "Short-Term (Session)"),
                                Pair(MemoryTier.MEDIUM_TERM, "Medium-Term (Project)"),
                                Pair(MemoryTier.LONG_TERM, "Long-Term (Identity)")
                            ).forEach { (tier, label) ->
                                val isSelected = newMemoryTier == tier
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { newMemoryTier = tier },
                                    label = { Text(label, color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = newMemoryKey,
                            onValueChange = { newMemoryKey = it },
                            label = { Text("Memory Topic / Identifier") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = newMemoryVal,
                            onValueChange = { newMemoryVal = it },
                            label = { Text("Context & Factual Knowledge") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (newMemoryKey.isNotBlank() && newMemoryVal.isNotBlank()) {
                                    viewModel.addMemory(
                                        charId = selectedCharId,
                                        key = newMemoryKey,
                                        value = newMemoryVal,
                                        category = if (selectedCharId == "eastern_muse") "Fashion" else "Architecture",
                                        tier = newMemoryTier,
                                        importance = if (newMemoryTier == MemoryTier.LONG_TERM) 5 else 3
                                    )
                                    newMemoryKey = ""
                                    newMemoryVal = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("SAVE TO ${newMemoryTier.name.replace('_', ' ')}", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "ACTIVE ROOM MEMORIES (${filteredMemories.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
            }

            items(filteredMemories) { memory ->
                val badgeColor = when (memory.memoryTier) {
                    "SHORT_TERM" -> Color(0xFF3B82F6) // Blue for Short-Term
                    "MEDIUM_TERM" -> Color(0xFF10B981) // Emerald for Medium-Term
                    else -> ChampagneGold // Gold for Long-Term
                }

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
                                text = memory.memoryKey,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory,
                                fontWeight = FontWeight.Bold
                            )
                            Badge(containerColor = badgeColor) {
                                Text(
                                    text = memory.memoryTier.replace('_', ' '),
                                    color = if (badgeColor == ChampagneGold) DeepBlack else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = memory.memoryValue,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmIvoryMuted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Category: ${memory.category} | Importance: ${memory.importance}/5",
                                color = ChampagneGoldLight,
                                style = MaterialTheme.typography.bodySmall
                            )
                            IconButton(onClick = { viewModel.deleteMemory(memory.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Memory", tint = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }
}
