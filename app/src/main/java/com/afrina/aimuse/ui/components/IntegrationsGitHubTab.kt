package com.afrina.aimuse.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.afrina.aimuse.ai.CodePatchProposal
import com.afrina.aimuse.ai.CodingAssistantMode
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.network.GitHubRepoSummary
import com.afrina.aimuse.network.GitHubWorkflowRunSummary
import com.afrina.aimuse.ui.theme.CardDark
import com.afrina.aimuse.ui.theme.ChampagneGold
import com.afrina.aimuse.ui.theme.ChampagneGoldLight
import com.afrina.aimuse.ui.theme.DeepBlack
import com.afrina.aimuse.ui.theme.SurfaceDark
import com.afrina.aimuse.ui.theme.WarmIvory
import com.afrina.aimuse.ui.theme.WarmIvoryMuted
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@Composable
fun IntegrationsGitHubTabContent(
    viewModel: AfrinaViewModel,
    savedCreds: ConnectorCredentials,
    editionConfig: AppEditionConfig,
    onReadClipboard: () -> String,
    onCopyText: (String) -> Unit,
    incomingCode: String = "",
    incomingFilePath: String = "",
    onConsumedIncomingCode: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val rememberedRepo by viewModel.defaultCodingRepo.collectAsState(initial = "" to "main")

    var codingMode by remember {
        mutableStateOf(
            if (editionConfig.effectiveCanSelfModify) CodingAssistantMode.SELF_UPGRADE_THIS_APP
            else CodingAssistantMode.AI_STUDIO_COPILOT
        )
    }
    var githubToken by remember(savedCreds.githubToken) { mutableStateOf(savedCreds.githubToken) }
    var showToken by remember { mutableStateOf(false) }
    var repos by remember { mutableStateOf<List<GitHubRepoSummary>>(emptyList()) }
    var repoTreePaths by remember { mutableStateOf<List<String>>(emptyList()) }
    var workflowRuns by remember { mutableStateOf<List<GitHubWorkflowRunSummary>>(emptyList()) }

    var selectedRepoFullName by remember { mutableStateOf("") }
    var selectedBranch by remember { mutableStateOf("main") }
    var repoFilePath by remember { mutableStateOf("app/src/main/java/com/afrina/aimuse/MainActivity.kt") }
    var loadedFileSha by remember { mutableStateOf<String?>(null) }

    var codeOrLogInput by remember { mutableStateOf("") }
    var codeTaskPrompt by remember { mutableStateOf("باگ‌ها و خطاهای احتمالی رو پیدا کن، کد رو ارتقا بده و نسخه کامل اصلاح‌شده بده.") }
    var proposedPatch by remember { mutableStateOf<CodePatchProposal?>(null) }
    var patchAppliedToEditor by remember { mutableStateOf(false) }
    var commitMessage by remember { mutableStateOf("AI Upgrade & Repair via Sara (AFRINA AI MUSE)") }
    var pushToUpgradeBranch by remember { mutableStateOf(true) }

    var githubBusy by remember { mutableStateOf(false) }
    var githubStatus by remember { mutableStateOf("") }

    LaunchedEffect(rememberedRepo) {
        if (selectedRepoFullName.isBlank() && rememberedRepo.first.isNotBlank()) {
            selectedRepoFullName = rememberedRepo.first
            selectedBranch = rememberedRepo.second
        }
    }

    LaunchedEffect(incomingCode, incomingFilePath) {
        if (incomingCode.isNotBlank()) {
            codeOrLogInput = incomingCode
            if (incomingFilePath.isNotBlank()) {
                repoFilePath = incomingFilePath
            }
            loadedFileSha = null
            patchAppliedToEditor = true
            commitMessage = "Add generated Neural / Affective Network module via Sara"
            githubStatus = "کد شبکه عصبی از آزمایشگاه وارد ویرایشگر شد؛ آماده Push به گیت‌هاب یا کپی در Google AI Studio است."
            onConsumedIncomingCode()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
        // Coding Mode Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("دستیار مهندسی کد، رفع باگ و Google AI Studio + GitHub", color = ChampagneGold, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CodingAssistantMode.entries) { mode ->
                        val isSelected = codingMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { codingMode = mode },
                            label = { Text(mode.titleFa, color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                        )
                    }
                }
                Text(codingMode.hintFa, color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val uri = "https://aistudio.google.com/".toUri()
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        },
                        modifier = Modifier.weight(1f).testTag("open_ai_studio_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open Google AI Studio", tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("باز کردن Google AI Studio", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val logs = viewModel.readRuntimeCrashLogs()
                                if (logs.isBlank()) {
                                    githubStatus = "هنوز کرش یا خطای ثبت‌شده‌ای در برنامه نیست ✅"
                                } else {
                                    codingMode = CodingAssistantMode.FIX_CRASH_OR_CI
                                    codeOrLogInput = logs
                                    codeTaskPrompt = "این لاگ کرش/خطای واقعی برنامه است؛ علت اصلی را پیدا کن و کد اصلاح‌شده بده."
                                    githubStatus = "لاگ واقعی خطای برنامه بارگذاری شد؛ دکمه «رفع باگ با سارا» را بزنید."
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("load_runtime_crash_logs_button")
                    ) {
                        Icon(Icons.Default.BugReport, contentDescription = "Load Crash Logs", tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("خواندن کرش/ارور برنامه", color = Color(0xFFF59E0B), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Section 1: Real GitHub Connection & Repo Browser & CI Status
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("۱. اتصال به گیت‌هاب، مرور فایل‌ها و بررسی بیلد (CI/CD)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            val pasted = onReadClipboard().trim()
                            if (pasted.isNotEmpty()) {
                                githubToken = pasted
                                viewModel.saveConnectorCredentials(savedCreds.copy(githubToken = pasted))
                                githubStatus = "توکن امن در گوشی ذخیره شد."
                            } else {
                                githubStatus = "کلیپ‌بورد خالی است."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("چسباندن توکن (Paste)", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            val uri = "https://github.com/settings/tokens/new?scopes=repo,workflow&description=AfrinaAiMuse".toUri()
                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ساخت توکن (repo+workflow)", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedTextField(
                    value = githubToken,
                    onValueChange = { githubToken = it },
                    label = { Text("GitHub Personal Access Token") },
                    visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showToken = !showToken }) {
                            Icon(
                                imageVector = if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle GitHub token visibility",
                                tint = ChampagneGold
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            viewModel.saveConnectorCredentials(savedCreds.copy(githubToken = githubToken))
                            if (selectedRepoFullName.isNotBlank()) {
                                viewModel.saveDefaultCodingRepo(selectedRepoFullName, selectedBranch)
                            }
                            githubStatus = "توکن و مخزن پیش‌فرض به‌صورت رمزنگاری‌شده ذخیره شد."
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ذخیره امن", color = ChampagneGold)
                    }
                    Button(
                        onClick = {
                            githubBusy = true
                            githubStatus = "در حال دریافت مخازن واقعی از GitHub..."
                            scope.launch {
                                viewModel.saveConnectorCredentials(savedCreds.copy(githubToken = githubToken))
                                val result = viewModel.fetchGitHubRepos(githubToken)
                                githubBusy = false
                                result.onSuccess { list ->
                                    repos = list
                                    if (list.isNotEmpty() && selectedRepoFullName.isBlank()) {
                                        selectedRepoFullName = list.first().fullName
                                        selectedBranch = list.first().defaultBranch
                                    }
                                    githubStatus = "${list.size} مخزن واقعی دریافت شد."
                                }.onFailure { err ->
                                    githubStatus = err.message ?: "خطا در اتصال به گیت‌هاب"
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                        modifier = Modifier.weight(1f).testTag("fetch_github_repos_button")
                    ) {
                        Text("دریافت مخازن", color = DeepBlack, fontWeight = FontWeight.Bold)
                    }
                }

                if (repos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(repos) { repo ->
                            val isSelected = selectedRepoFullName == repo.fullName
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedRepoFullName = repo.fullName
                                    selectedBranch = repo.defaultBranch
                                    viewModel.saveDefaultCodingRepo(repo.fullName, repo.defaultBranch)
                                },
                                label = { Text(repo.fullName, color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedRepoFullName,
                        onValueChange = { selectedRepoFullName = it },
                        label = { Text("مخزن (owner/repo)") },
                        modifier = Modifier.weight(1.7f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                    )
                    OutlinedTextField(
                        value = selectedBranch,
                        onValueChange = { selectedBranch = it },
                        label = { Text("شاخه") },
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            githubBusy = true
                            githubStatus = "در حال دریافت لیست فایل‌های مخزن..."
                            scope.launch {
                                val res = viewModel.fetchGitHubRepoTree(githubToken, selectedRepoFullName, selectedBranch)
                                githubBusy = false
                                res.onSuccess { paths ->
                                    repoTreePaths = paths
                                    githubStatus = "${paths.size} فایل سورس در مخزن پیدا شد."
                                }.onFailure { err ->
                                    githubStatus = err.message ?: "خطا در مرور فایل‌ها"
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("browse_repo_tree_button")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Browse repository files", tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مرور فایل‌ها", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = {
                            githubBusy = true
                            githubStatus = "در حال بررسی آخرین بیلدهای GitHub Actions..."
                            scope.launch {
                                val res = viewModel.fetchGitHubWorkflowRuns(githubToken, selectedRepoFullName)
                                githubBusy = false
                                res.onSuccess { runs ->
                                    workflowRuns = runs
                                    githubStatus = if (runs.isEmpty()) "هنوز اجرای CI ثبت نشده." else "${runs.size} اجرای CI اخیر دریافت شد."
                                }.onFailure { err ->
                                    githubStatus = err.message ?: "خطا در خواندن GitHub Actions"
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("fetch_workflow_runs_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = "Inspect GitHub Actions CI", tint = WarmIvory, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("وضعیت بیلد (CI)", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                    }
                }

                if (repoTreePaths.isNotEmpty()) {
                    Text("فایل‌های مخزن (لمس برای بارگذاری مسیر):", color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(repoTreePaths.take(30)) { path ->
                            val shortName = path.substringAfterLast('/')
                            FilterChip(
                                selected = repoFilePath == path,
                                onClick = { repoFilePath = path },
                                label = { Text(shortName, color = if (repoFilePath == path) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                            )
                        }
                    }
                }

                if (workflowRuns.isNotEmpty()) {
                    Surface(color = SurfaceDark, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            workflowRuns.take(3).forEach { run ->
                                val isFail = run.conclusion == "failure"
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${if (isFail) "❌" else "✅"} ${run.name} (${run.branch})",
                                        color = if (isFail) Color(0xFFF87171) else Color(0xFF4ADE80),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isFail) {
                                        TextButton(onClick = {
                                            codingMode = CodingAssistantMode.FIX_CRASH_OR_CI
                                            codeOrLogInput = "GitHub Actions Failed Run #${run.id} (${run.name}, branch=${run.branch}):\n${run.failedDetails}\nURL: ${run.htmlUrl}"
                                            codeTaskPrompt = "این خطای بیلد GitHub Actions را ریشه‌یابی و فایل تنظیمات یا کد مرتبط را اصلاح کن."
                                            githubStatus = "خطای CI در سارا بارگذاری شد."
                                        }) {
                                            Text("رفع با سارا", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = repoFilePath,
                    onValueChange = { repoFilePath = it },
                    label = { Text("مسیر فایل هدف (مثلاً app/src/main/java/... یا فایل جدید)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                )

                Button(
                    onClick = {
                        githubBusy = true
                        githubStatus = "در حال خواندن کد فایل از گیت‌هاب..."
                        scope.launch {
                            val res = viewModel.fetchGitHubFile(githubToken, selectedRepoFullName, repoFilePath)
                            githubBusy = false
                            res.onSuccess { file ->
                                codeOrLogInput = file.decodedText
                                loadedFileSha = file.sha
                                patchAppliedToEditor = false
                                githubStatus = "فایل «${file.path}» بارگذاری شد (${file.decodedText.length} کاراکتر)."
                            }.onFailure { err ->
                                githubStatus = err.message ?: "خطا در خواندن فایل"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, ChampagneGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = "Fetch file from GitHub", tint = ChampagneGold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("خواندن کد فایل از گیت‌هاب", color = ChampagneGold)
                }
            }
        }

        // Section 2: Sara Structured Patch Engine + Apply Fix + AI Studio Copy + Safe Branch Commit
        Card(colors = CardDefaults.cardColors(containerColor = CardDark), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("۲. تحلیل، رفع ارور و ارتقای کد با سارا + ثبت واقعی روی گیت‌هاب", color = ChampagneGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = codeTaskPrompt,
                    onValueChange = { codeTaskPrompt = it },
                    label = { Text("دستور مهندسی (ارتقای خود برنامه / رفع باگ / ساخت AI جدید)") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                )
                OutlinedTextField(
                    value = codeOrLogInput,
                    onValueChange = { codeOrLogInput = it },
                    label = { Text("کد ویرایشگر یا متن خطا (برای ساخت AI جدید می‌توانید شرح معماری بنویسید)") },
                    minLines = 5,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                )

                Button(
                    onClick = {
                        if (codeOrLogInput.isBlank() && codeTaskPrompt.isBlank()) {
                            githubStatus = "ابتدا کد، لاگ خطا یا توضیح ویژگی جدید را بنویسید."
                            return@Button
                        }
                        githubBusy = true
                        githubStatus = "سارا در حال تحلیل عمیق و تولید پچ کد ساختاریافته است..."
                        scope.launch {
                            val proposal = viewModel.analyzeAndProposeCodePatch(
                                mode = codingMode,
                                targetFilePath = repoFilePath,
                                taskDescription = codeTaskPrompt,
                                sourceCodeOrLog = codeOrLogInput.ifBlank { codeTaskPrompt }
                            )
                            githubBusy = false
                            proposedPatch = proposal
                            patchAppliedToEditor = false
                            if (proposal.commitMessage.isNotBlank()) commitMessage = proposal.commitMessage
                            githubStatus = "تحلیل و پچ کد آماده شد؛ قبل از Push می‌توانید بررسی و اعمال کنید."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                    modifier = Modifier.fillMaxWidth().testTag("sara_analyze_code_button")
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = "Analyze and repair code with Sara", tint = DeepBlack)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تولید کد / رفع باگ با سارا (Gemini)", color = DeepBlack, fontWeight = FontWeight.Bold)
                }

                if (githubBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                }
                if (githubStatus.isNotEmpty()) {
                    Text(githubStatus, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                }

                proposedPatch?.let { proposal ->
                    Surface(color = SurfaceDark, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("تحلیل مهندسی سارا:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Text(proposal.explanationFa, color = WarmIvory, style = MaterialTheme.typography.bodySmall)

                            if (proposal.updatedCode.isNotBlank()) {
                                Button(
                                    onClick = {
                                        codeOrLogInput = proposal.updatedCode
                                        patchAppliedToEditor = true
                                        githubStatus = "کد اصلاح‌شده سارا جایگزین ویرایشگر شد و آماده Push واقعی است ✅"
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (patchAppliedToEditor) Color(0xFF15803D) else ChampagneGold
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("apply_sara_patch_button")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = if (patchAppliedToEditor) Color.White else DeepBlack)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (patchAppliedToEditor) "پچ سارا در ویرایشگر اعمال شد ✅" else "اعمال پچ کد اصلاح‌شده در ویرایشگر",
                                        color = if (patchAppliedToEditor) Color.White else DeepBlack,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                TextButton(
                                    onClick = {
                                        onCopyText(proposal.updatedCode.ifBlank { proposal.rawReply })
                                        githubStatus = "کد کپی شد!"
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("کپی کد", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(
                                    onClick = {
                                        onCopyText(proposal.aiStudioCopyPrompt.ifBlank { proposal.rawReply })
                                        githubStatus = "پرامپت آماده Google AI Studio کپی شد!"
                                    },
                                    modifier = Modifier.weight(1.3f).testTag("copy_ai_studio_prompt_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("کپی برای AI Studio", color = Color(0xFF60A5FA), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                if (codeOrLogInput.isNotBlank() && selectedRepoFullName.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ثبت ایمن روی شاخه جدید ارتقا (ai-upgrade/...)", color = WarmIvory, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = pushToUpgradeBranch,
                            onCheckedChange = { pushToUpgradeBranch = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                        )
                    }

                    OutlinedTextField(
                        value = commitMessage,
                        onValueChange = { commitMessage = it },
                        label = { Text("پیام کامیت گیت‌هاب") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                    )

                    Button(
                        onClick = {
                            githubBusy = true
                            githubStatus = "در حال آماده‌سازی شاخه و Push فایل روی گیت‌هاب..."
                            scope.launch {
                                val contentToCommit = if (!patchAppliedToEditor && proposedPatch?.updatedCode?.isNotBlank() == true) {
                                    proposedPatch!!.updatedCode
                                } else {
                                    codeOrLogInput
                                }
                                val targetBranch = if (pushToUpgradeBranch) {
                                    val newName = "ai-upgrade-${System.currentTimeMillis() / 1000}"
                                    val branchRes = viewModel.createGitHubBranch(githubToken, selectedRepoFullName, selectedBranch, newName)
                                    branchRes.getOrElse { selectedBranch }
                                } else {
                                    selectedBranch
                                }
                                val res = viewModel.commitGitHubPatch(
                                    token = githubToken,
                                    repoFullName = selectedRepoFullName,
                                    filePath = repoFilePath,
                                    newContent = contentToCommit,
                                    sha = loadedFileSha,
                                    commitMessage = commitMessage,
                                    branch = targetBranch
                                )
                                githubBusy = false
                                githubStatus = res.fold(
                                    onSuccess = { url -> "کامیت روی شاخه '$targetBranch' ثبت شد ✅\n$url" },
                                    onFailure = { err -> err.message ?: "خطای کامیت" }
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                        modifier = Modifier.fillMaxWidth().testTag("push_github_commit_button")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = "Push commit to GitHub", tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ثبت و Push فایل روی گیت‌هاب", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
