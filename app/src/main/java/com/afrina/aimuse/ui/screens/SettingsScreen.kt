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
fun SettingsScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    var rtlEnabled by remember { mutableStateOf(true) }
    var aiProvider by remember { mutableStateOf("Firebase AI Logic (Gemini)") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & AI Configuration", color = ChampagneGold) },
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
                        Text("AI Provider", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Active Engine: $aiProvider", color = WarmIvory)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Status: Connected & Secured via App Check", color = ChampagneGoldLight)
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Persian RTL Support", color = WarmIvory, fontWeight = FontWeight.Bold)
                            Text("Enable right-to-left layout for Persian", color = WarmIvoryMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = rtlEnabled,
                            onCheckedChange = { rtlEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = ChampagneGold)
                        )
                    }
                }
            }
        }
    }
}
