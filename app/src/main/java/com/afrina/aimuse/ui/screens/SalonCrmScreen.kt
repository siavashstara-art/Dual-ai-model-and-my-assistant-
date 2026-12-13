package com.afrina.aimuse.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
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
import com.afrina.aimuse.data.database.SalonClientEntity
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalonCrmScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clients by viewModel.salonClients.collectAsState(initial = emptyList())
    val editionConfig by viewModel.editionConfig.collectAsState(initial = AppEditionConfig())

    var filterOverdueOnly by remember { mutableStateOf(false) }
    var showAddClientDialog by remember { mutableStateOf(false) }
    var activeCampaignOffer by remember { mutableStateOf("۲۰٪ تخفیف ویژه ترمیم و فیشیال مشتریان وفادار این هفته") }
    var generatingClientId by remember { mutableStateOf<Long?>(null) }

    val now = System.currentTimeMillis()
    val overdueCount = clients.count { ((now - it.lastVisitMillis) / 86_400_000L) >= it.returnCycleDays }
    val visibleClients = remember(clients, filterOverdueOnly) {
        if (filterOverdueOnly) {
            clients.filter { ((now - it.lastVisitMillis) / 86_400_000L) >= it.returnCycleDays }
        } else {
            clients
        }
    }

    val avgSatisfaction = remember(clients) {
        if (clients.isNotEmpty()) String.format("%.1f", clients.map { it.satisfactionScore }.average()) else "5.0"
    }
    val avgReturnRate = remember(clients) {
        if (clients.isNotEmpty()) (clients.map { it.returnProbabilityPercent }.average()).toInt() else 85
    }

    if (showAddClientDialog) {
        AddSalonClientDialog(
            onDismiss = { showAddClientDialog = false },
            onSave = { newClient ->
                viewModel.upsertSalonClient(newClient)
                showAddClientDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("مشتری‌برگردان، رضایت و باشگاه مشتریان", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (editionConfig.hasSalonBranding) editionConfig.clientStudioTitle else "سیستم هوشمند نرخ بازگشت، معرف و رضایت‌سنجی",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("crm_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = ChampagneGold)
                    }
                },
                actions = {
                    IconButton(onClick = { showAddClientDialog = true }, modifier = Modifier.testTag("add_crm_client_button")) {
                        Icon(Icons.Default.PersonAdd, contentDescription = "افزودن مشتری", tint = ChampagneGold)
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("کل مشتریان ثبت‌شده: ${clients.size} نفر", color = WarmIvory, fontWeight = FontWeight.Bold)
                                Text(
                                    "مشتریان نیازمند بازگشت: $overdueCount نفر",
                                    color = if (overdueCount > 0) Color(0xFFF59E0B) else Color(0xFF4ADE80),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            FilterChip(
                                selected = filterOverdueOnly,
                                onClick = { filterOverdueOnly = !filterOverdueOnly },
                                label = { Text("فقط غایبان ($overdueCount)", color = if (filterOverdueOnly) DeepBlack else WarmIvory) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                            )
                        }

                        // Analytics Bar: Average Return Rate & Satisfaction
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).padding(end = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                                    Column {
                                        Text("نرخ بازگشت کل", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                                        Text("$avgReturnRate٪", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).padding(start = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                    Column {
                                        Text("میانگین رضایت", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                                        Text("$avgSatisfaction از ۵", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = activeCampaignOffer,
                            onValueChange = { activeCampaignOffer = it },
                            label = { Text("پیشنهاد تشویقی کمپین مشتری‌برگردان") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )
                    }
                }
            }

            items(visibleClients, key = { it.id }) { client ->
                val daysAgo = ((now - client.lastVisitMillis) / 86_400_000L).coerceAtLeast(0L)
                val isOverdue = daysAgo >= client.returnCycleDays
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, if (isOverdue) Color(0xFFF59E0B) else ChampagneGold.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${client.fullName} (${client.gender})", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text("خدمت: ${client.lastService}", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "$daysAgo روز از آخرین مراجعه گذشته (سیکل هر ${client.returnCycleDays} روز) • امتیاز: ${client.loyaltyPoints}",
                                    color = if (isOverdue) Color(0xFFF59E0B) else Color(0xFF4ADE80),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    color = if (client.loyaltyPoints >= 500) ChampagneGold else SurfaceDark,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (client.loyaltyPoints >= 500) "VIP طلایی" else "${client.visitCount} مراجعه",
                                        color = if (client.loyaltyPoints >= 500) DeepBlack else ChampagneGoldLight,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    color = if (client.returnProbabilityPercent >= 80) Color(0xFF15803D).copy(alpha = 0.3f) else Color(0xFFB45309).copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "بازگشت: ${client.returnProbabilityPercent}٪",
                                        color = if (client.returnProbabilityPercent >= 80) Color(0xFF4ADE80) else Color(0xFFF59E0B),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Satisfaction Rating Stars & Referrer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("رضایت: ", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                                repeat(client.satisfactionScore) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                }
                                repeat(5 - client.satisfactionScore) {
                                    Icon(Icons.Default.StarBorder, contentDescription = null, tint = WarmIvoryMuted, modifier = Modifier.size(16.dp))
                                }
                            }

                            if (client.referrerName.isNotBlank()) {
                                Text("معرف: ${client.referrerName}", color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // Customer Feedback & Suggestions Box
                        if (client.customerFeedback.isNotBlank()) {
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.5.dp, ChampagneGold.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.RateReview, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "پیشنهاد/انتقاد مشتری: ${client.customerFeedback}",
                                        color = WarmIvory,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        if (client.notes.isNotBlank()) {
                            Text("یادداشت سالن: ${client.notes}", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    generatingClientId = client.id
                                    scope.launch {
                                        viewModel.generateWinBackOffer(client, activeCampaignOffer)
                                        generatingClientId = null
                                    }
                                },
                                enabled = generatingClientId != client.id,
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    if (generatingClientId == client.id) "در حال نگارش..." else "تولید پیام مشتری‌برگردان",
                                    color = DeepBlack,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            OutlinedButton(
                                onClick = { viewModel.markClientVisitedToday(client) },
                                modifier = Modifier.weight(0.75f)
                            ) {
                                Text("+ ثبت مراجعه امروز", color = Color(0xFF4ADE80), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (client.lastWinBackMessage.isNotBlank()) {
                            Surface(color = SurfaceDark, shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(client.lastWinBackMessage, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${client.phone}")).apply {
                                                    putExtra("sms_body", client.lastWinBackMessage)
                                                }
                                                context.startActivity(smsIntent)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Sms, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("پیامک", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${client.phone}"))
                                                context.startActivity(dial)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Call, contentDescription = null, tint = Color(0xFF4ADE80), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("تماس", color = Color(0xFF4ADE80), style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, client.lastWinBackMessage)
                                                }
                                                context.startActivity(Intent.createChooser(share, "ارسال به واتساپ یا تلگرام"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, tint = WarmIvory, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("واتساپ", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSalonClientDialog(
    onDismiss: () -> Unit,
    onSave: (SalonClientEntity) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("خانم") }
    var service by remember { mutableStateOf("") }
    var cycleDays by remember { mutableStateOf("30") }
    var notes by remember { mutableStateOf("") }
    var referrerName by remember { mutableStateOf("") }
    var satisfactionScore by remember { mutableIntStateOf(5) }
    var customerFeedback by remember { mutableStateOf("") }
    var returnProbabilityPercent by remember { mutableIntStateOf(88) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("ثبت مشتری، معرف و رضایت‌سنجی", color = ChampagneGold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("خانم", "آقا").forEach { g ->
                            FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                        }
                    }
                }
                item { OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("نام و نام خانوادگی") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("شماره موبایل") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = service, onValueChange = { service = it }, label = { Text("خدمت انجام‌شده (رنگ مو، فید، میکاپ...)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = referrerName, onValueChange = { referrerName = it }, label = { Text("نام معرف (مشتری دیگر، همکار یا آتلیه)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }

                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("میزان رضایت مشتری:", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..5).forEach { star ->
                                Icon(
                                    imageVector = if (star <= satisfactionScore) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "$star ستاره",
                                    tint = if (star <= satisfactionScore) ChampagneGold else WarmIvoryMuted,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clickable { satisfactionScore = star }
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("$satisfactionScore از ۵", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = customerFeedback,
                        onValueChange = { customerFeedback = it },
                        label = { Text("پیشنهادات و انتقادات مشتری") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("درصد احتمال بازگشت در مراجعات بعدی:", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                        Text("$returnProbabilityPercent٪", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = returnProbabilityPercent.toFloat(),
                        onValueChange = { returnProbabilityPercent = it.toInt() },
                        valueRange = 10f..100f,
                        steps = 18,
                        colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                    )
                }

                item { OutlinedTextField(value = cycleDays, onValueChange = { cycleDays = it.filter(Char::isDigit) }, label = { Text("سیکل یادآوری بازگشت (مثلاً ۳۰ روز)") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("توضیحات فرمول رنگ / مدل") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isNotBlank()) {
                        onSave(
                            SalonClientEntity(
                                fullName = fullName.trim(),
                                phone = phone.trim(),
                                gender = gender,
                                preferredStylist = if (gender == "خانم") "دریا" else "سارا",
                                lastService = service.ifBlank { "خدمات زیبایی و استایل" },
                                lastVisitMillis = System.currentTimeMillis(),
                                returnCycleDays = cycleDays.toIntOrNull()?.coerceIn(7, 180) ?: 30,
                                notes = notes.trim(),
                                referrerName = referrerName.trim(),
                                satisfactionScore = satisfactionScore,
                                customerFeedback = customerFeedback.trim(),
                                returnProbabilityPercent = returnProbabilityPercent
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold)
            ) {
                Text("ثبت مشتری", color = DeepBlack, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("لغو", color = WarmIvoryMuted) }
        }
    )
}
