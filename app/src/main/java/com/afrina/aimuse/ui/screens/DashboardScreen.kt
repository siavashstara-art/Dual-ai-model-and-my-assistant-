package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrina.aimuse.navigation.Screen
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: AfrinaViewModel,
    onNavigate: (String) -> Unit
) {
    val characters by viewModel.characters.collectAsState(initial = emptyList())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Afrina Executive Dashboard", color = ChampagneGold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark),
                actions = {
                    TextButton(
                        onClick = {
                            val next = when (currentLanguage) {
                                com.afrina.aimuse.ui.viewmodel.AppLanguage.FA -> com.afrina.aimuse.ui.viewmodel.AppLanguage.AR
                                com.afrina.aimuse.ui.viewmodel.AppLanguage.AR -> com.afrina.aimuse.ui.viewmodel.AppLanguage.EN
                                com.afrina.aimuse.ui.viewmodel.AppLanguage.EN -> com.afrina.aimuse.ui.viewmodel.AppLanguage.FA
                            }
                            viewModel.setLanguage(next)
                        }
                    ) {
                        Text(currentLanguage.code, color = ChampagneGold, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onNavigate(Screen.Settings.route) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = ChampagneGold)
                    }
                }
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
                Text(
                    text = "ACTIVE INTELLIGENCES",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
            }

            items(characters) { character ->
                val isSelected = character.id == selectedCharId
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) SurfaceDark else CardDark
                    ),
                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.selectCharacter(character.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (character.avatarType == "Eastern") Icons.Default.Star else Icons.Default.Code,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = character.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = character.role,
                                style = MaterialTheme.typography.bodyMedium,
                                color = WarmIvoryMuted
                            )
                        }
                        if (isSelected) {
                            Badge(containerColor = ChampagneGold) {
                                Text("Active", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "STUDIO MODULES",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleButton(
                        title = "Avatar Studio",
                        icon = Icons.Default.Person,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.AvatarStudio.route) }

                    ModuleButton(
                        title = "Wardrobe",
                        icon = Icons.Default.Checkroom,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.Wardrobe.route) }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleButton(
                        title = "Beauty Studio",
                        icon = Icons.Default.Face,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.BeautyStudio.route) }

                    ModuleButton(
                        title = "AI Chat",
                        icon = Icons.Default.Chat,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.AiChat.route) }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleButton(
                        title = "Voice & Live",
                        icon = Icons.Default.Mic,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.Voice.route) }

                    ModuleButton(
                        title = "Task Coordinator",
                        icon = Icons.Default.Task,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.TaskCoordinator.route) }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleButton(
                        title = "Content Creation",
                        icon = Icons.Default.Create,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.ContentCreation.route) }

                    ModuleButton(
                        title = "Agent Factory",
                        icon = Icons.Default.SmartToy,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.AgentFactory.route) }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleButton(
                        title = "Education & Training",
                        icon = Icons.Default.School,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.Education.route) }

                    ModuleButton(
                        title = "Integrations",
                        icon = Icons.Default.Share,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.Integrations.route) }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleButton(
                        title = "Character Profiles",
                        icon = Icons.Default.Badge,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.CharacterProfile.route) }

                    ModuleButton(
                        title = "3-Tier Memory",
                        icon = Icons.Default.Memory,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(Screen.History.route) }
                }
            }
        }
    }
}

@Composable
fun ModuleButton(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        modifier = modifier
            .height(90.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = ChampagneGold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmIvory,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
