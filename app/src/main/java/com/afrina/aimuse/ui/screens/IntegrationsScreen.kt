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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrationsScreen(
    onBack: () -> Unit
) {
    val connectors = listOf(
        Pair("GitHub Repository", "Connected for software engineering and version control."),
        Pair("Google AI Studio", "Connected for Firebase AI Logic & Gemini API."),
        Pair("Firebase Backend", "Connected for Firestore, Auth & App Check."),
        Pair("Telegram Bot", "Prepared for messaging and notifications."),
        Pair("Instagram Graph API", "Prepared for fashion advertising and post publishing."),
        Pair("YouTube API", "Prepared for video tutorials and content streaming."),
        Pair("Android Build Tools", "Configured for Gradle APK and AAB compilation.")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tool & Platform Integrations", color = ChampagneGold) },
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
                    text = "MODULAR CONNECTORS",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(connectors) { connector ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(connector.first, style = MaterialTheme.typography.titleMedium, color = WarmIvory, fontWeight = FontWeight.Bold)
                            Badge(containerColor = ChampagneGold) {
                                Text("Ready", color = DeepBlack)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(connector.second, style = MaterialTheme.typography.bodyMedium, color = WarmIvoryMuted)
                    }
                }
            }
        }
    }
}
