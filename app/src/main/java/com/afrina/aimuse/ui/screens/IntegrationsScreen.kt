package com.afrina.aimuse.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.navigation.Screen
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.ui.components.ClientEditionBuilderCard
import com.afrina.aimuse.ui.components.IntegrationsGitHubTabContent
import com.afrina.aimuse.ui.components.IntegrationsNeuralLabCard
import com.afrina.aimuse.ui.components.IntegrationsSocialTabContent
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
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val savedCreds by viewModel.connectorCredentials.collectAsState(initial = ConnectorCredentials())
    val editionConfig by viewModel.editionConfig.collectAsState(initial = AppEditionConfig())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val characters by viewModel.characters.collectAsState(initial = emptyList())
    val activeChar = characters.find { it.id == selectedCharId }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Self-Upgrade, 1 = Code & GitHub, 2 = Social, 3 = Client Customizer
    var pendingNeuralCodeForGitHub by remember { mutableStateOf("") }
    var pendingNeuralPathForGitHub by remember { mutableStateOf("") }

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
                item {
                    IntegrationsNeuralLabCard(
                        viewModel = viewModel,
                        editionConfig = editionConfig,
                        onCopyCode = { clipboard.setText(AnnotatedString(it)) },
                        onSendCodeToGitHubTab = { code, suggestedPath ->
                            pendingNeuralCodeForGitHub = code
                            pendingNeuralPathForGitHub = suggestedPath
                            selectedTab = 1
                        }
                    )
                }
            }

            // TAB 1: REAL GITHUB REST API + EXTERNAL CLIENT CODING ENVIRONMENT
            if (selectedTab == 1) {
                item {
                    IntegrationsGitHubTabContent(
                        viewModel = viewModel,
                        savedCreds = savedCreds,
                        editionConfig = editionConfig,
                        onReadClipboard = { clipboard.getText()?.text.orEmpty() },
                        onCopyText = { clipboard.setText(AnnotatedString(it)) },
                        incomingCode = pendingNeuralCodeForGitHub,
                        incomingFilePath = pendingNeuralPathForGitHub,
                        onConsumedIncomingCode = {
                            pendingNeuralCodeForGitHub = ""
                            pendingNeuralPathForGitHub = ""
                        }
                    )
                }
            }

            // TAB 2: REAL TELEGRAM BOT API + INSTAGRAM GRAPH API + DIRECT SHARE SHEET
            if (selectedTab == 2) {
                item {
                    IntegrationsSocialTabContent(
                        viewModel = viewModel,
                        savedCreds = savedCreds
                    )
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
