package com.afrina.aimuse.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.navigation.Screen
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.network.GitHubRepoSummary
import com.afrina.aimuse.ui.components.ClientEditionBuilderCard
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrationsScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit,
    onOpenVisitorDirectory: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val savedCreds by viewModel.connectorCredentials.collectAsState(initial = ConnectorCredentials())
    val editionConfig by viewModel.editionConfig.collectAsState(initial = AppEditionConfig())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val characters by viewModel.characters.collectAsState(initial = emptyList())
    val activeChar = characters.find { it.id == selectedCharId }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Self-Upgrade, 1 = Code & GitHub, 2 = Social, 3 = Client Customizer

    // Self-Upgrade State
    var upgradeRuleInput by remember { mutableStateOf("") }
    var upgradeStatus by remember { mutableStateOf("") }

    // Master-Only: Face/Body Evolution & New Avatar Coding State
    var bodyEvolutionCmd by remember { mutableStateOf("") }
    var bodyScaleSlider by remember { mutableFloatStateOf(1.0f) }
    var regenPortraitOnEvolve by remember { mutableStateOf(true) }
    var evolveBusy by remember { mutableStateOf(false) }
    var evolvedPortraitUri by remember { mutableStateOf("") }
    var evolvedCodePatch by remember { mutableStateOf("") }

    var newAvatarName by remember { mutableStateOf("") }
    var newAvatarRole by remember { mutableStateOf("طراح مد و مشاور VIP") }
    var newAvatarAppearance by remember { mutableStateOf("") }
    var newAvatarPersonality by remember { mutableStateOf("صمیمی، حرفه‌ای، دقیق و مودب") }
    var genNewAvatarPortrait by remember { mutableStateOf(true) }
    var spawnAvatarBusy by remember { mutableStateOf(false) }
    var spawnedAvatarCode by remember { mutableStateOf("") }
    var spawnStatus by remember { mutableStateOf("") }

    // GitHub & Code Doctor State
    var githubToken by remember(savedCreds.githubToken) { mutableStateOf(savedCreds.githubToken) }
    var showToken by remember { mutableStateOf(false) }
    var repos by remember { mutableStateOf<List<GitHubRepoSummary>>(emptyList()) }
    var selectedRepoFullName by remember { mutableStateOf("") }
    var selectedBranch by remember { mutableStateOf("main") }
    var repoFilePath by remember { mutableStateOf("app/src/main/java/com/afrina/aimuse/MainActivity.kt") }
    var loadedFileSha by remember { mutableStateOf<String?>(null) }
    var codeOrLogInput by remember { mutableStateOf("") }
    var codeTaskPrompt by remember { mutableStateOf("باگ‌ها رو پیدا کن، کد رو بهینه کن و نسخه‌ اصلاح‌شده بده.") }
    var saraOutput by remember { mutableStateOf("") }
    var commitMessage by remember { mutableStateOf("AI Self-Upgrade & Fix via Sara (AFRINA AI MUSE)") }
    var githubBusy by remember { mutableStateOf(false) }
    var githubStatus by remember { mutableStateOf("") }

    // Social Media State
    var tgBotToken by remember(savedCreds.telegramBotToken) { mutableStateOf(savedCreds.telegramBotToken) }
    var tgChatId by remember(savedCreds.telegramChatId) { mutableStateOf(savedCreds.telegramChatId) }
    var igUserId by remember(savedCreds.instagramUserId) { mutableStateOf(savedCreds.instagramUserId) }
    var igToken by remember(savedCreds.instagramAccessToken) { mutableStateOf(savedCreds.instagramAccessToken) }
    var igImageUrl by remember { mutableStateOf("") }
    var postTopic by remember { mutableStateOf("معرفی کالکشن طلایی و استایل لب استخر با دریا") }
    var postDraft by remember { mutableStateOf("") }
    var socialBusy by remember { mutableStateOf(false) }
    var socialStatus by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("مرکز ارتقای AI، کد و شبکه‌ها", color = ChampagneGold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("integrations_back_button")) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Zero-Config Firebase & Gemini AI Automation Notice
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFF4ADE80))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("فایربیس و Gemini AI کاملاً اتوماتیک فعال‌اند", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            Text("هیچ API Key یا فایل تنظیماتی برای فایربیس لازم نیست وارد کنید؛ همه چیز داخل برنامه آماده است.", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // Section Switcher Tabs
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            label = { Text(if (editionConfig.effectiveCanSelfModify) "ارتقای مغز AI" else "ارتقای AI 🔒", color = if (selectedTab == 0) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("tab_self_upgrade")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            label = { Text("کدنویسی خارجی و گیت‌هاب", color = if (selectedTab == 1) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("tab_github_code")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            label = { Text("تلگرام و اینستا", color = if (selectedTab == 2) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("tab_social")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            label = { Text("سفارش مشتری", color = if (selectedTab == 3) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("tab_client_edition")
                        )
                    }
                }
            }

            // TAB 0: REAL LIVE AI BRAIN SELF-UPGRADE IN THE APP (MASTER EDITION ONLY)
            if (selectedTab == 0) {
                item {
                    if (!editionConfig.effectiveCanSelfModify) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFF59E0B))
                                    Text("قفل امنیتی نسخه سفارشی مشتری", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = "در نسخه‌های سفارشی‌شده برای مشتریان، هوش مصنوعی اجازه ندارد خودش یا قوانین برنامه را تغییر دهد و ارتقا بدهد (این قابلیت انحصاری نسخه مادر است). اما برای کار و برنامه‌نویسی روی پروژه‌های خودتان در محیط‌های دیگر، از تب «کدنویسی خارجی و گیت‌هاب» استفاده کنید.",
                                    color = WarmIvory,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (!editionConfig.isPermanentClientLock) {
                                    OutlinedButton(onClick = { selectedTab = 3 }, modifier = Modifier.fillMaxWidth()) {
                                        Text("مدیریت و بازگشت به نسخه مادر", color = ChampagneGold)
                                    }
                                }
                            }
                        }
                    } else {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("ارتقای مستقیم توانایی‌های دریا و سارا در خود برنامه", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Text(
                                text = "هر دستور یا مهارتی اینجا اضافه کنی، بلافاصله در دستورالعمل هسته (System Prompt) و حافظه بلندمدت شخصیت ذخیره می‌شه و از همین لحظه در چت و تماس عمل می‌کنه.",
                                color = WarmIvoryMuted,
                                style = MaterialTheme.typography.bodySmall
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { viewModel.selectCharacter("eastern_muse") },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (selectedCharId == "eastern_muse") ChampagneGold else SurfaceDark),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("ارتقای دریا", color = if (selectedCharId == "eastern_muse") DeepBlack else WarmIvory)
                                }
                                Button(
                                    onClick = { viewModel.selectCharacter("western_muse") },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (selectedCharId == "western_muse") ChampagneGold else SurfaceDark),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("ارتقای سارا", color = if (selectedCharId == "western_muse") DeepBlack else WarmIvory)
                                }
                            }

                            val presetUpgrades = listOf(
                                "در مکالمات همیشه بسیار صمیمی، خودمانی و در ۲ الی ۳ جمله کوتاه و کاربردی جواب بده.",
                                "در تحلیل کد، همیشه خطای اصلی را با راه‌حل Kotlin و Jetpack Compose اصلاح‌شده بنویس.",
                                "برای کمپین‌های اینستاگرام و تلگرام، کپشن فارسی جذاب با ایموجی و هشتگ خلاق بساز."
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(presetUpgrades) { preset ->
                                    SuggestionChip(
                                        onClick = { upgradeRuleInput = preset },
                                        label = { Text(preset.take(36) + "...", color = WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = SurfaceDark)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = upgradeRuleInput,
                                onValueChange = { upgradeRuleInput = it },
                                label = { Text("مهارت یا رفتار جدید برای ارتقای AI") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ChampagneGold,
                                    unfocusedBorderColor = WarmIvoryMuted,
                                    focusedTextColor = WarmIvory,
                                    unfocusedTextColor = WarmIvory
                                )
                            )

                            Button(
                                onClick = {
                                    if (upgradeRuleInput.isNotBlank()) {
                                        scope.launch {
                                            val ok = viewModel.upgradeCharacterBrain(selectedCharId, upgradeRuleInput)
                                            if (ok) {
                                                upgradeStatus = "توانایی جدید با موفقیت به هسته ${activeChar?.name ?: selectedCharId} اضافه و ذخیره شد!"
                                                upgradeRuleInput = ""
                                            } else {
                                                upgradeStatus = "قفل نسخه مشتری فعال است؛ فقط نسخه مادر اجازه ارتقای خودکار دارد."
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.fillMaxWidth().testTag("apply_ai_upgrade_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اعمال ارتقای فوری در مغز هوش مصنوعی", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }

                            if (upgradeStatus.isNotEmpty()) {
                                Text(upgradeStatus, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("دستورالعمل زنده فعلی (${activeChar?.name ?: ""}):", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeChar?.systemInstructions ?: "در حال بارگذاری...",
                                color = WarmIvoryMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                if (editionConfig.effectiveCanSelfModify) {
                    // Master-Only Card: Live Self Face/Body Evolution & Kotlin Code Generation
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("تغییر چهره، اندام و کدنویسی خودکار مدل‌ها (انحصاری نسخه مادر)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "طبق دستور شما چهره، تناسب اندام و کد کاتلین آواتار انتخابی ارتقا می‌یابد و تصویر جدید تولید و روی پروفایلش ذخیره می‌شود.",
                                    color = WarmIvoryMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedTextField(
                                    value = bodyEvolutionCmd,
                                    onValueChange = { bodyEvolutionCmd = it },
                                    label = { Text("دستور تغییر چهره، استایل بدنی یا قابلیت مدل (مثلاً: چهره کلاسیک‌تر و قد بلندتر با موی موج‌دار طلایی)") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                Text("مقیاس تناسب اندام: ${(bodyScaleSlider * 100).toInt()}%", color = ChampagneGoldLight, style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = bodyScaleSlider,
                                    onValueChange = { bodyScaleSlider = it },
                                    valueRange = 0.85f..1.25f,
                                    colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("تولید چهره/تصویر جدید AI و جایگزینی زنده", color = WarmIvory, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = regenPortraitOnEvolve,
                                        onCheckedChange = { regenPortraitOnEvolve = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (bodyEvolutionCmd.isBlank()) {
                                            upgradeStatus = "ابتدا دستور تغییر چهره یا اندام را بنویسید."
                                            return@Button
                                        }
                                        evolveBusy = true
                                        upgradeStatus = "در حال ارتقای چهره، اندام و تولید پچ کد Kotlin..."
                                        scope.launch {
                                            val res = viewModel.evolveAvatarFaceBodyAndCode(
                                                characterId = selectedCharId,
                                                visualAndBodyCommand = bodyEvolutionCmd,
                                                bodyScale = bodyScaleSlider,
                                                generateNewAvatarImage = regenPortraitOnEvolve
                                            )
                                            evolveBusy = false
                                            res.onSuccess { (codePatch, uri) ->
                                                evolvedCodePatch = codePatch
                                                if (uri.isNotBlank()) evolvedPortraitUri = uri
                                                upgradeStatus = "تغییر چهره/اندام و کد پچ با موفقیت روی مدل اعمال شد ✅"
                                            }.onFailure { err ->
                                                upgradeStatus = err.message ?: "خطا در ارتقای مدل"
                                            }
                                        }
                                    },
                                    enabled = !evolveBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier.fillMaxWidth().testTag("evolve_avatar_face_body_button")
                                ) {
                                    Icon(Icons.Default.FaceRetouchingNatural, contentDescription = null, tint = DeepBlack)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (evolveBusy) "در حال ارتقا و کدنویسی..." else "اجرای تغییر چهره، اندام و کدنویسی", color = DeepBlack, fontWeight = FontWeight.Bold)
                                }

                                if (evolveBusy) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                                }
                                if (evolvedPortraitUri.isNotBlank()) {
                                    AsyncImage(
                                        model = evolvedPortraitUri,
                                        contentDescription = "تصویر ارتقایافته مدل",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(220.dp),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                                    )
                                }
                                if (evolvedCodePatch.isNotBlank()) {
                                    Surface(color = SurfaceDark, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = evolvedCodePatch,
                                            color = WarmIvory,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Master-Only Card: Code & Spawn Brand-New Live AI Avatar
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardDark),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("کدنویسی و اجرای آواتار جدید زنده (Master Only)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "سارا کد کاتلین آواتار جدید را می‌نویسد، تصویرش را می‌سازد و فوراً به عنوان عضو زنده به استودیو و دیتابیس برنامه اضافه می‌کند.",
                                    color = WarmIvoryMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedTextField(
                                    value = newAvatarName,
                                    onValueChange = { newAvatarName = it },
                                    label = { Text("نام آواتار جدید (مثلاً: نیلوفر یا آرش)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                OutlinedTextField(
                                    value = newAvatarRole,
                                    onValueChange = { newAvatarRole = it },
                                    label = { Text("تخصص و نقش آواتار") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                OutlinedTextField(
                                    value = newAvatarAppearance,
                                    onValueChange = { newAvatarAppearance = it },
                                    label = { Text("توصیف چهره، استایل و اندام آواتار جدید") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                OutlinedTextField(
                                    value = newAvatarPersonality,
                                    onValueChange = { newAvatarPersonality = it },
                                    label = { Text("ویژگی شخصیتی و لحن صحبت") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("تولید پرتره AI اختصاصی برای آواتار جدید", color = WarmIvory, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = genNewAvatarPortrait,
                                        onCheckedChange = { genNewAvatarPortrait = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (newAvatarName.isBlank() || newAvatarAppearance.isBlank()) {
                                            spawnStatus = "نام و توصیف ظاهر آواتار جدید را وارد کنید."
                                            return@Button
                                        }
                                        spawnAvatarBusy = true
                                        spawnStatus = "در حال کدنویسی و ساخت آواتار زنده..."
                                        scope.launch {
                                            val res = viewModel.codeAndSpawnLiveAvatar(
                                                avatarName = newAvatarName,
                                                roleTitle = newAvatarRole,
                                                appearanceAndBodyPrompt = newAvatarAppearance,
                                                personalityNotes = newAvatarPersonality,
                                                generatePortraitImage = genNewAvatarPortrait
                                            )
                                            spawnAvatarBusy = false
                                            res.onSuccess { (entity, code) ->
                                                spawnedAvatarCode = code
                                                spawnStatus = "آواتار «${entity.name}» کدنویسی و به لیست شخصیت‌های فعال اضافه شد ✅"
                                                viewModel.selectCharacter(entity.id)
                                                newAvatarName = ""
                                            }.onFailure { err ->
                                                spawnStatus = err.message ?: "خطا در ساخت آواتار جدید"
                                            }
                                        }
                                    },
                                    enabled = !spawnAvatarBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier.fillMaxWidth().testTag("spawn_coded_avatar_button")
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, tint = DeepBlack)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (spawnAvatarBusy) "در حال کدنویسی و اجرا..." else "کدنویسی و اجرای فوری آواتار جدید", color = DeepBlack, fontWeight = FontWeight.Bold)
                                }
                                if (spawnAvatarBusy) {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                                }
                                if (spawnStatus.isNotEmpty()) {
                                    Text(spawnStatus, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
                                }
                                if (spawnedAvatarCode.isNotBlank()) {
                                    Surface(color = SurfaceDark, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = spawnedAvatarCode,
                                            color = WarmIvory,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TAB 1: REAL GITHUB REST API + EXTERNAL CLIENT CODING ENVIRONMENT
            if (selectedTab == 1) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("برنامه‌نویسی در پروژه‌های خارجی و محیط‌های دیگر (GitHub / AI Studio)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (editionConfig.editionMode == AppEditionMode.CLIENT_CUSTOM) {
                                    "شما در نسخه سفارشی هستید: تغییر خود برنامه آفرینا قفل است، اما سارا می‌تواند آزادانه برای شما در پروژه‌ها و مخازن گیت‌هاب و محیط‌های برنامه‌نویسی دیگر کدنویسی و رفع باگ کند."
                                } else {
                                    "هر پروژه نیمه‌تمامت را از AI Studio روی GitHub خروجی بگیر؛ سارا کدهایش را اینجا می‌خواند، باگ‌ها را رفع می‌کند و مستقیم کامیت جدید می‌زند."
                                },
                                color = WarmIvoryMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("۱. اتصال واقعی به گیت‌هاب (GitHub API v3)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val pasted = clipboard.getText()?.text.orEmpty().trim()
                                        if (pasted.isNotEmpty()) {
                                            githubToken = pasted
                                            viewModel.saveConnectorCredentials(savedCreds.copy(githubToken = pasted))
                                            githubStatus = "توکن از حافظه گوشی چسبانده و ذخیره شد."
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
                                        val uri = Uri.parse("https://github.com/settings/tokens/new?scopes=repo&description=AfrinaAiMuse")
                                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("ساخت خودکار در گیت‌هاب", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            OutlinedTextField(
                                value = githubToken,
                                onValueChange = { githubToken = it },
                                label = { Text("GitHub Personal Access Token (repo scope)") },
                                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showToken = !showToken }) {
                                        Icon(
                                            imageVector = if (showToken) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = "نمایش توکن",
                                            tint = ChampagneGold
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ChampagneGold,
                                    unfocusedBorderColor = WarmIvoryMuted,
                                    focusedTextColor = WarmIvory,
                                    unfocusedTextColor = WarmIvory
                                )
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.saveConnectorCredentials(savedCreds.copy(githubToken = githubToken))
                                        githubStatus = "توکن امن در گوشی ذخیره شد."
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("ذخیره توکن", color = ChampagneGold)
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
                                                githubStatus = "${list.size} مخزن واقعی از گیت‌هاب دریافت شد."
                                            }.onFailure { err ->
                                                githubStatus = err.message ?: "خطا در اتصال به گیت‌هاب"
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier.weight(1f).testTag("fetch_github_repos_button")
                                ) {
                                    Text("دریافت مخازن من", color = DeepBlack, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (repos.isNotEmpty()) {
                                Text("مخازن شما (برای انتخاب لمس کن):", color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(repos) { repo ->
                                        val isSelected = selectedRepoFullName == repo.fullName
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedRepoFullName = repo.fullName
                                                selectedBranch = repo.defaultBranch
                                            },
                                            label = { Text(repo.fullName, color = if (isSelected) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = selectedRepoFullName,
                                onValueChange = { selectedRepoFullName = it },
                                label = { Text("نام مخزن (مثلاً username/repo)") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            OutlinedTextField(
                                value = repoFilePath,
                                onValueChange = { repoFilePath = it },
                                label = { Text("مسیر فایل داخل مخزن") },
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
                                            githubStatus = "فایل «${file.path}» با موفقیت خوانده شد (${file.decodedText.length} کاراکتر)."
                                        }.onFailure { err ->
                                            githubStatus = err.message ?: "خطا در خواندن فایل"
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                                border = BorderStroke(1.dp, ChampagneGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("خواندن کد فایل از گیت‌هاب", color = ChampagneGold)
                            }
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("۲. تحلیل، رفع باگ و ارتقای کد توسط سارا (Gemini)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = codeTaskPrompt,
                                onValueChange = { codeTaskPrompt = it },
                                label = { Text("دستور مهندسی (رفع ارور / ارتقای قابلیت)") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = codeOrLogInput,
                                onValueChange = { codeOrLogInput = it },
                                label = { Text("کد پروژه یا متن خطا/باگ را اینجا بگذارید یا از گیت‌هاب بخوانید") },
                                minLines = 5,
                                maxLines = 10,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            Button(
                                onClick = {
                                    if (codeOrLogInput.isBlank()) {
                                        githubStatus = "ابتدا کد یا متن ارور را وارد کن یا از گیت‌هاب بخوان."
                                        return@Button
                                    }
                                    githubBusy = true
                                    githubStatus = "سارا در حال بررسی و نوشتن کد اصلاح‌شده است..."
                                    scope.launch {
                                        val (reply, _) = viewModel.analyzeCodeWithSara(codeTaskPrompt, codeOrLogInput)
                                        githubBusy = false
                                        saraOutput = reply
                                        githubStatus = "تحلیل و کد پیشنهادی سارا آماده شد."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.fillMaxWidth().testTag("sara_analyze_code_button")
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null, tint = DeepBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("رفع باگ و تولید کد با سارا (Gemini)", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }

                            if (githubBusy) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                            }
                            if (githubStatus.isNotEmpty()) {
                                Text(githubStatus, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                            }

                            if (saraOutput.isNotEmpty()) {
                                Surface(
                                    color = SurfaceDark,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("نتیجه سارا:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                            TextButton(onClick = {
                                                clipboard.setText(AnnotatedString(saraOutput))
                                                githubStatus = "کپی شد!"
                                            }) {
                                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("کپی", color = ChampagneGold)
                                            }
                                        }
                                        Text(saraOutput, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                    }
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
                                        githubStatus = "در حال ثبت کامیت در GitHub..."
                                        scope.launch {
                                            val contentToCommit = codeOrLogInput
                                            val res = viewModel.commitGitHubPatch(
                                                token = githubToken,
                                                repoFullName = selectedRepoFullName,
                                                filePath = repoFilePath,
                                                newContent = contentToCommit,
                                                sha = loadedFileSha,
                                                commitMessage = commitMessage,
                                                branch = selectedBranch
                                            )
                                            githubBusy = false
                                            githubStatus = res.getOrElse { it.message ?: "خطای کامیت" }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ثبت و Push فایل اصلاح‌شده روی گیت‌هاب", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // TAB 2: REAL TELEGRAM BOT API + INSTAGRAM GRAPH API + DIRECT SHARE SHEET
            if (selectedTab == 2) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("تولید و انتشار واقعی پست در تلگرام و اینستاگرام", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = postTopic,
                                onValueChange = { postTopic = it },
                                label = { Text("موضوع پست (برای تولید متن با دریا/سارا)") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            Button(
                                onClick = {
                                    socialBusy = true
                                    socialStatus = "در حال نوشتن کپشن توسط هوش مصنوعی..."
                                    scope.launch {
                                        val (caption, _) = viewModel.generateSocialPost("Instagram و Telegram", postTopic)
                                        socialBusy = false
                                        postDraft = caption
                                        socialStatus = "متن آماده شد! می‌تونی مستقیم به تلگرام، اینستاگرام یا هر اپی بفرستی."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.fillMaxWidth().testTag("generate_social_post_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("نوشتن پست هوشمند با دریا / سارا", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }

                            OutlinedTextField(
                                value = postDraft,
                                onValueChange = { postDraft = it },
                                label = { Text("متن نهایی پست (قابل ویرایش)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            // Zero-token Share Directly to Apps Installed on Phone
                            OutlinedButton(
                                onClick = {
                                    val shareText = postDraft.ifBlank { postTopic }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "ارسال به تلگرام، اینستاگرام و..."))
                                },
                                modifier = Modifier.fillMaxWidth().testTag("direct_share_social_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اشتراک‌گذاری فوری در اپ‌های گوشی (بدون نیاز به توکن)", color = ChampagneGold)
                            }
                        }
                    }
                }

                // Real Telegram Bot API Publishing
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("ارسال خودکار با ربات تلگرام (Telegram Bot API)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = tgBotToken,
                                onValueChange = { tgBotToken = it },
                                label = { Text("Telegram Bot Token") },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = tgChatId,
                                onValueChange = { tgChatId = it },
                                label = { Text("Chat ID یا @ChannelUsername") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            Button(
                                onClick = {
                                    val msg = postDraft.ifBlank { postTopic }
                                    socialBusy = true
                                    socialStatus = "در حال ارسال واقعی به تلگرام..."
                                    scope.launch {
                                        viewModel.saveConnectorCredentials(
                                            savedCreds.copy(
                                                telegramBotToken = tgBotToken,
                                                telegramChatId = tgChatId
                                            )
                                        )
                                        val res = viewModel.sendTelegramPost(tgBotToken, tgChatId, msg)
                                        socialBusy = false
                                        socialStatus = res.getOrElse { it.message ?: "خطای تلگرام" }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7)),
                                modifier = Modifier.fillMaxWidth().testTag("send_telegram_bot_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ارسال مستقیم به کانال / چت تلگرام", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Real Instagram Graph API Publishing
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("انتشار با Instagram Graph API رسمی", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = igUserId,
                                onValueChange = { igUserId = it },
                                label = { Text("Instagram Business Account ID") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = igToken,
                                onValueChange = { igToken = it },
                                label = { Text("Graph API Access Token") },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = igImageUrl,
                                onValueChange = { igImageUrl = it },
                                label = { Text("لینک HTTPS عمومی تصویر برای پست") },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            Button(
                                onClick = {
                                    val msg = postDraft.ifBlank { postTopic }
                                    socialBusy = true
                                    socialStatus = "در حال انتشار در اینستاگرام..."
                                    scope.launch {
                                        viewModel.saveConnectorCredentials(
                                            savedCreds.copy(
                                                instagramUserId = igUserId,
                                                instagramAccessToken = igToken
                                            )
                                        )
                                        val res = viewModel.publishInstagramPost(igUserId, igToken, igImageUrl, msg)
                                        socialBusy = false
                                        socialStatus = res.getOrElse { it.message ?: "خطای اینستاگرام" }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC13584)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("انتشار پست در اینستاگرام", color = Color.White, fontWeight = FontWeight.Bold)
                            }

                            if (socialBusy) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                            }
                            if (socialStatus.isNotEmpty()) {
                                Text(socialStatus, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // TAB 3: CLIENT EDITION CUSTOMIZER (MASTER ONLY) & LOCK PREVIEW
            if (selectedTab == 3) {
                if (editionConfig.editionMode == AppEditionMode.MASTER) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onOpenVisitorDirectory,
                                modifier = Modifier.fillMaxWidth().testTag("open_visitor_directory_from_master")
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("مدیریت آرایشگاه‌های تهران و شخصی‌سازی درجا", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onNavigate(Screen.SalonLedger.route) },
                                modifier = Modifier.fillMaxWidth().testTag("open_salon_ledger_from_master")
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("دفتر مالی، پورسانت آرایشگر و هزینه متریال", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                item {
                    ClientEditionBuilderCard(
                        viewModel = viewModel,
                        currentEdition = editionConfig
                    )
                }
            }
        }
    }
}
