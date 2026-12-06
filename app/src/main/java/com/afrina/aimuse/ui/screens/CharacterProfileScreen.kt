package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
fun CharacterProfileScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val characters by viewModel.characters.collectAsState(initial = emptyList())
    val selectedId by viewModel.selectedCharacterId.collectAsState()
    val character = characters.find { it.id == selectedId } ?: characters.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(character?.name ?: "Character Profile", color = ChampagneGold) },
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
        if (character == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text("No character found", color = WarmIvory)
            }
        } else {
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
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Professional Role", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(character.role, color = WarmIvory)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Personality", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(character.personality, color = WarmIvory)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Communication Style", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(character.communicationStyle, color = WarmIvory)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Voice Configuration", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(character.voiceConfig, color = WarmIvory)
                        }
                    }
                }
            }
        }
    }
}
