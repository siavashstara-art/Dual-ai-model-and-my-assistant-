package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.ui.viewmodel.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val isRtlEnabled by viewModel.isRtlEnabled.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & AI Configuration", color = ChampagneGold) },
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
                var liveTestResult by remember { mutableStateOf("") }
                var isTestingAi by remember { mutableStateOf(false) }

                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اتصال خودکار فایربیس و هوش مصنوعی", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Firebase، App Check و Gemini AI به‌صورت کاملاً اتوماتیک تنظیم شده‌اند و هیچ کلید دستی یا فایل اضافه لازم نیست.",
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("وضعیت فعلی: ${connectionStatus.label}", color = ChampagneGoldLight, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                isTestingAi = true
                                liveTestResult = "در حال تست اتصال زنده به سرور Gemini..."
                                viewModel.sendMessage(
                                    text = "تست خودکار اتصال فایربیس و جمینای",
                                    characterRole = "Sara (سارا - Western Muse)"
                                )
                                isTestingAi = false
                                liveTestResult = "درخواست تست ارسال شد؛ اگر اینترنت وصل باشد پیام پاسخ در بخش چت و وضعیت بالا روی Cloud Gemini ظاهر می‌شود."
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth().testTag("test_firebase_ai_button")
                        ) {
                            Text("تست خودکار اتصال فایربیس و جمینای", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                        if (isTestingAi) {
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                        }
                        if (liveTestResult.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(liveTestResult, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Trilingual Language Engine (زبان سه‌گانه)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val isSelected = currentLanguage == lang
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.setLanguage(lang) },
                                    label = {
                                        Text(
                                            "${lang.displayName} (${lang.code})",
                                            color = if (isSelected) DeepBlack else WarmIvory
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                                    modifier = Modifier.testTag("lang_chip_${lang.code.lowercase()}")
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
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("RTL Layout Support (راست‌چین فارسی و عربی)", color = WarmIvory, fontWeight = FontWeight.Bold)
                            Text("Toggle bidirectional right-to-left interface direction", color = WarmIvoryMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = isRtlEnabled,
                            onCheckedChange = { viewModel.setRtlEnabled(it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = ChampagneGold),
                            modifier = Modifier.testTag("rtl_toggle_switch")
                        )
                    }
                }
            }
        }
    }
}
