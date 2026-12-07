package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.*
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskCoordinatorScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsState(initial = emptyList())
    val coroutineScope = rememberCoroutineScope()
    var taskTitle by remember { mutableStateOf("") }
    var assignedChar by remember { mutableStateOf("Both") }
    var taskSummary by remember { mutableStateOf("") }
    var selfHealingStatus by remember { mutableStateOf("") }
    var isAnalyzingCode by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("هماهنگی تیمی و دکتر کد AI", color = ChampagneGold) },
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
            // Autonomous Self-Improvement & Bug Fixing Module (Real Gemini Analysis)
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
                                text = "عیب‌یابی و ارتقای هوشمند (سارا)",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(Icons.Default.BugReport, contentDescription = null, tint = ChampagneGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "سارا با موتور جمینای معماری برنامه (Room، ViewModel، Voice/Video و اتصالات) رو بررسی و پیشنهاد اصلاح واقعی تولید می‌کنه.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmIvoryMuted
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    isAnalyzingCode = true
                                    selfHealingStatus = "سارا در حال بررسی معماری برنامه با Gemini است..."
                                    coroutineScope.launch {
                                        val (reply, _) = viewModel.analyzeCodeWithSara(
                                            taskDescription = "بررسی سلامت Room DAO، مدیریت حافظه ۳ لایه و کیفیت تماس صوتی/تصویری در AFRINA AI MUSE",
                                            sourceCodeOrLog = "Stack: Kotlin, Jetpack Compose, Room 2.7, CameraX 1.5, Firebase AI Logic (gemini-4-hydrogen), MediaRecorder + TTS"
                                        )
                                        isAnalyzingCode = false
                                        selfHealingStatus = reply
                                        viewModel.coordinateMultiAgentTask(
                                            title = "گزارش بررسی معماری توسط سارا",
                                            assignedChoice = "Sara (سارا)",
                                            taskSummary = reply.take(450)
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CardDark),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Code, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("بررسی فنی واقعی", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
                            }

                            Button(
                                onClick = {
                                    isAnalyzingCode = true
                                    selfHealingStatus = "در حال تولید پیشنهاد ارتقا..."
                                    coroutineScope.launch {
                                        val (reply, _) = viewModel.analyzeCodeWithSara(
                                            taskDescription = "پیشنهاد ۳ ارتقای کاربردی بعدی برای افزایش سرعت و کیفیت تماس صوتی/تصویری و ادغام GitHub/Telegram",
                                            sourceCodeOrLog = "Modules: VoiceScreen (CameraX + MediaRecorder), IntegrationsScreen (GitHub REST v3, Telegram Bot API, Live System Prompt Upgrade)"
                                        )
                                        isAnalyzingCode = false
                                        selfHealingStatus = reply
                                        viewModel.coordinateMultiAgentTask(
                                            title = "نقشه ارتقای هوشمند بعدی",
                                            assignedChoice = "Both (دریا و سارا)",
                                            taskSummary = reply.take(450)
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("پیشنهاد ارتقای AI", color = DeepBlack, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (isAnalyzingCode) {
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                        }

                        if (selfHealingStatus.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = selfHealingStatus,
                                color = ChampagneGoldLight,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Task Creation Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Assign Collaborative Task", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Eastern Muse", "Western Muse", "Both").forEach { choice ->
                                val isSelected = assignedChar == choice
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { assignedChar = choice },
                                    label = { Text(choice, color = if (isSelected) DeepBlack else WarmIvory) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = taskTitle,
                            onValueChange = { taskTitle = it },
                            label = { Text("Task Objective") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedLabelColor = ChampagneGold,
                                unfocusedLabelColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = taskSummary,
                            onValueChange = { taskSummary = it },
                            label = { Text("Execution Plan & Requirements") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedLabelColor = ChampagneGold,
                                unfocusedLabelColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (taskTitle.isNotBlank()) {
                                    viewModel.coordinateMultiAgentTask(taskTitle, assignedChar, taskSummary)
                                    taskTitle = ""
                                    taskSummary = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("COORDINATE & EXECUTE", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "ACTIVE TASKS & EXECUTIVE REPORTS",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
            }

            items(tasks) { task ->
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
                            Text(task.title, style = MaterialTheme.typography.titleMedium, color = WarmIvory, fontWeight = FontWeight.Bold)
                            Badge(
                                containerColor = if (task.status == "Completed") ChampagneGold else Color(0xFFD97706)
                            ) {
                                Text(task.status, color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Assigned to: ${task.assignedCharacter}", style = MaterialTheme.typography.bodyMedium, color = ChampagneGoldLight)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(task.summary, style = MaterialTheme.typography.bodyMedium, color = WarmIvoryMuted)

                        if (task.finalCombinedReport.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Combined Agent Synthesis", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(task.finalCombinedReport, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        if (task.requiresApproval && !task.isApproved) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { viewModel.approveTask(task.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = DeepBlack)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("APPROVE SENSITIVE ACTION", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
