package com.afrina.aimuse.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExecutiveSecretaryScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedCreds by viewModel.connectorCredentials.collectAsState(initial = ConnectorCredentials())

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Call & Negotiation, 1 = Email & SMS, 2 = Telegram Bot Builder

    // Call & Negotiation State
    var callMode by remember { mutableStateOf("ANSWER_CALL") } // "ANSWER_CALL" or "OUTBOUND_NEGOTIATION"
    var counterpartyName by remember { mutableStateOf("") }
    var counterpartyPhone by remember { mutableStateOf("") }
    var callTopic by remember { mutableStateOf("هماهنگی همکاری مدلینگ، رزرو نوبت سالن VIP و قرارداد تبلیغاتی") }
    var callScriptOutput by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    // Email & SMS State
    var emailAddress by remember { mutableStateOf("") }
    var smsPhone by remember { mutableStateOf("") }
    var commSubjectOrTopic by remember { mutableStateOf("دعوت‌نامه همکاری اختصاصی و معرفی خدمات هوش مصنوعی") }
    var commDraft by remember { mutableStateOf("") }

    // Telegram Bot Builder State
    var botToken by remember(savedCreds.telegramBotToken) { mutableStateOf(savedCreds.telegramBotToken) }
    var botPurpose by remember { mutableStateOf("پاسخگویی هوشمند مشتریان سالن زیبایی، رزرو نوبت و معرفی پکیج عروس") }
    var botOffset by remember { mutableLongStateOf(0L) }
    var botStatus by remember { mutableStateOf("") }
    var botReplyLogs by remember { mutableStateOf<List<String>>(emptyList()) }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        TextToSpeech(context) { status -> ttsReady = (status == TextToSpeech.SUCCESS) }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("منشی هوشمند، ربات تلگرام و مذاکره کاری", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text("پاسخ تلفن، تماس و مذاکره کاری، ایمیل، پیامک و ربات‌ساز", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("secretary_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = ChampagneGold)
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
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            label = { Text("تماس و مذاکره کاری", color = if (selectedTab == 0) DeepBlack else WarmIvory) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("tab_call_negotiation")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            label = { Text("ایمیل و پیامک", color = if (selectedTab == 1) DeepBlack else WarmIvory) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("tab_email_sms")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            label = { Text("ربات‌ساز تلگرام", color = if (selectedTab == 2) DeepBlack else WarmIvory) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("tab_telegram_bot")
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("پاسخگویی تماس و مذاکره تجاری بجای شما", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = callMode == "ANSWER_CALL",
                                    onClick = { callMode = "ANSWER_CALL" },
                                    label = { Text("پاسخ به تماس ورودی", color = if (callMode == "ANSWER_CALL") DeepBlack else WarmIvory) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = callMode == "OUTBOUND_NEGOTIATION",
                                    onClick = { callMode = "OUTBOUND_NEGOTIATION" },
                                    label = { Text("تماس و مذاکره کاری", color = if (callMode == "OUTBOUND_NEGOTIATION") DeepBlack else WarmIvory) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = counterpartyName,
                                onValueChange = { counterpartyName = it },
                                label = { Text("نام تماس‌گیرنده یا مدیر طرف مذاکره") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = counterpartyPhone,
                                onValueChange = { counterpartyPhone = it },
                                label = { Text("شماره تلفن جهت برقراری تماس") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = callTopic,
                                onValueChange = { callTopic = it },
                                label = { Text("موضوع تماس / هدف مذاکره تجاری") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            Button(
                                onClick = {
                                    isBusy = true
                                    scope.launch {
                                        val (reply, _) = viewModel.generateExecutiveSecretaryAction(
                                            actionKind = callMode,
                                            counterpartyName = counterpartyName,
                                            topicOrOffer = callTopic
                                        )
                                        callScriptOutput = reply
                                        isBusy = false
                                    }
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.fillMaxWidth().testTag("generate_call_negotiation_button")
                            ) {
                                Text(
                                    if (isBusy) "در حال آماده‌سازی دیالوگ منشی..." else if (callMode == "ANSWER_CALL") "تولید پاسخ تلفنی منشی AI" else "آماده‌سازی سناریوی مذاکره کاری",
                                    color = DeepBlack,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (callScriptOutput.isNotBlank()) {
                                Surface(color = SurfaceDark, shape = RoundedCornerShape(10.dp)) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(callScriptOutput, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (ttsReady) {
                                                        tts.setLanguage(Locale.forLanguageTag("fa-IR"))
                                                        tts.speak(callScriptOutput, TextToSpeech.QUEUE_FLUSH, null, "sec_tts")
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = ChampagneGold)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("پخش صدای منشی", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                            }
                                            Button(
                                                onClick = {
                                                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${counterpartyPhone.trim()}"))
                                                    context.startActivity(dialIntent)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Call, contentDescription = null, tint = Color.White)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("شروع تماس کاری", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTab == 1) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("نگارش و ارسال ایمیل رسمی یا پیامک (SMS)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = emailAddress,
                                onValueChange = { emailAddress = it },
                                label = { Text("آدرس ایمیل گیرنده") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = smsPhone,
                                onValueChange = { smsPhone = it },
                                label = { Text("شماره موبایل برای پیامک") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = commSubjectOrTopic,
                                onValueChange = { commSubjectOrTopic = it },
                                label = { Text("موضوع ایمیل یا پیامک") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        isBusy = true
                                        scope.launch {
                                            val (reply, _) = viewModel.generateExecutiveSecretaryAction("EMAIL", counterpartyName, commSubjectOrTopic)
                                            commDraft = reply
                                            isBusy = false
                                        }
                                    },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("نگارش ایمیل با AI", color = DeepBlack, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = {
                                        isBusy = true
                                        scope.launch {
                                            val (reply, _) = viewModel.generateExecutiveSecretaryAction("SMS", counterpartyName, commSubjectOrTopic)
                                            commDraft = reply
                                            isBusy = false
                                        }
                                    },
                                    enabled = !isBusy,
                                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark),
                                    border = BorderStroke(1.dp, ChampagneGold),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("نگارش پیامک با AI", color = ChampagneGold, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            OutlinedTextField(
                                value = commDraft,
                                onValueChange = { commDraft = it },
                                label = { Text("متن نهایی ایمیل / پیامک (قابل ویرایش)") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val firstSubject = commDraft.lineSequence()
                                            .firstOrNull { it.startsWith("Subject:", ignoreCase = true) }
                                            ?.substringAfter(":")?.trim()
                                            ?: commSubjectOrTopic
                                        val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${emailAddress.trim()}")).apply {
                                            putExtra(Intent.EXTRA_SUBJECT, firstSubject)
                                            putExtra(Intent.EXTRA_TEXT, commDraft)
                                        }
                                        context.startActivity(Intent.createChooser(emailIntent, "ارسال ایمیل از طریق اپلیکیشن ایمیل"))
                                    },
                                    modifier = Modifier.weight(1f).testTag("launch_email_intent_button")
                                ) {
                                    Icon(Icons.Default.Email, contentDescription = null, tint = ChampagneGold)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ارسال ایمیل", color = ChampagneGold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${smsPhone.trim()}")).apply {
                                            putExtra("sms_body", commDraft)
                                        }
                                        context.startActivity(smsIntent)
                                    },
                                    modifier = Modifier.weight(1f).testTag("launch_sms_intent_button")
                                ) {
                                    Icon(Icons.Default.Sms, contentDescription = null, tint = Color(0xFF4ADE80))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ارسال پیامک", color = Color(0xFF4ADE80))
                                }
                            }
                        }
                    }
                }
            }

            if (selectedTab == 2) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("ساخت و راه‌اندازی ربات هوشمند تلگرام (Telegram Bot Builder)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Text(
                                "۱. در تلگرام داخل @BotFather با دستور /newbot یک ربات بسازید و توکن آن را اینجا بگذارید.\n۲. دکمه اتصال و ثبت دستورات را بزنید تا منوی ربات ساخته شود و هر زمان «بررسی و پاسخ خودکار» را بزنید، دریا/سارا با هوش مصنوعی جواب تمام پیام‌های مشتریان در ربات را می‌دهند.",
                                color = WarmIvoryMuted,
                                style = MaterialTheme.typography.bodySmall
                            )

                            OutlinedTextField(
                                value = botToken,
                                onValueChange = { botToken = it },
                                label = { Text("Telegram Bot Token (از @BotFather)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )
                            OutlinedTextField(
                                value = botPurpose,
                                onValueChange = { botPurpose = it },
                                label = { Text("نقش و وظیفه پاسخگویی ربات") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.saveConnectorCredentials(savedCreds.copy(telegramBotToken = botToken))
                                        isBusy = true
                                        scope.launch {
                                            val res = viewModel.verifyTelegramBot(botToken)
                                            isBusy = false
                                            botStatus = res.getOrElse { it.message ?: "خطای اتصال ربات" }
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("verify_telegram_bot_button")
                                ) {
                                    Text("تایید ربات", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        isBusy = true
                                        scope.launch {
                                            val res = viewModel.configureTelegramBotCommands(
                                                botToken = botToken,
                                                commands = listOf(
                                                    "start" to "شروع و خوش‌آمدگویی هوشمند",
                                                    "reserve" to "رزرو نوبت آنلاین و مشاوره",
                                                    "services" to "خدمات زیبایی، عروس و مدلینگ",
                                                    "contact" to "آدرس و شماره تماس سالن"
                                                )
                                            )
                                            isBusy = false
                                            botStatus = res.getOrElse { it.message ?: "خطا در تنظیم منو" }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("ساخت منوی ربات", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                                }
                            }

                            Button(
                                onClick = {
                                    viewModel.saveConnectorCredentials(savedCreds.copy(telegramBotToken = botToken))
                                    isBusy = true
                                    botStatus = "در حال دریافت پیام‌های جدید و پاسخ خودکار با Gemini..."
                                    scope.launch {
                                        val res = viewModel.pollAndAutoReplyTelegramBot(botToken, botOffset, botPurpose)
                                        isBusy = false
                                        res.onSuccess { (nextOff, logs) ->
                                            botOffset = nextOff
                                            if (logs.isEmpty()) {
                                                botStatus = "پیام جدید پاسخ‌داده‌نشده‌ای در ربات نیست."
                                            } else {
                                                botReplyLogs = logs + botReplyLogs
                                                botStatus = "به ${logs.size} پیام در تلگرام پاسخ خودکار ارسال شد ✅"
                                            }
                                        }.onFailure { err ->
                                            botStatus = err.message ?: "خطا در پاسخگویی خودکار ربات"
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.fillMaxWidth().testTag("poll_autoreply_telegram_bot_button")
                            ) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, tint = DeepBlack)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("دریافت پیام‌ها و پاسخ خودکار زنده ربات", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }

                            if (botStatus.isNotBlank()) {
                                Text(botStatus, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                            }

                            botReplyLogs.forEach { entry ->
                                Surface(color = SurfaceDark, shape = RoundedCornerShape(8.dp)) {
                                    Text(entry, color = WarmIvory, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
