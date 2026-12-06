package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentCreationScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val projects by viewModel.contentProjects.collectAsState(initial = emptyList())
    var titleInput by remember { mutableStateOf("") }
    var typeInput by remember { mutableStateOf("Instagram Story") }
    var textInput by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fashion Content Studio", color = ChampagneGold) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Create Content Project", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Project Title") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedLabelColor = ChampagneGold,
                                unfocusedLabelColor = WarmIvoryMuted
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            label = { Text("Promotional Caption / Description") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedLabelColor = ChampagneGold,
                                unfocusedLabelColor = WarmIvoryMuted
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (titleInput.isNotBlank()) {
                                    viewModel.createContentProject(titleInput, typeInput, textInput, "Gold Preset")
                                    titleInput = ""
                                    textInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("SAVE PROJECT", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "SAVED CONTENT PROJECTS",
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
                        Text(project.title, style = MaterialTheme.typography.titleMedium, color = WarmIvory, fontWeight = FontWeight.Bold)
                        Text("Type: ${project.contentType}", style = MaterialTheme.typography.bodyMedium, color = ChampagneGold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(project.contentText, style = MaterialTheme.typography.bodyMedium, color = WarmIvoryMuted)
                    }
                }
            }
        }
    }
}
