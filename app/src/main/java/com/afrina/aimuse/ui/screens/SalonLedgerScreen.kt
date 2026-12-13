package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.afrina.aimuse.data.database.SalonFinancialLedgerEntity
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalonLedgerScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit,
    onNavigateToRoi: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ledgerEntries by viewModel.salonFinancialLedger.collectAsState(initial = emptyList())
    val editionConfig by viewModel.editionConfig.collectAsState(initial = AppEditionConfig())

    var showAddDialog by remember { mutableStateOf(false) }

    val totalRevenue = ledgerEntries.sumOf { it.totalRevenueToman }
    val totalMaterialCost = ledgerEntries.sumOf { it.materialCostToman }
    val totalCommission = ledgerEntries.sumOf { (it.totalRevenueToman * it.stylistCommissionPercent) / 100 }
    val netSalonProfit = totalRevenue - totalMaterialCost - totalCommission

    if (showAddDialog) {
        AddLedgerEntryDialog(
            onDismiss = { showAddDialog = false },
            onSave = { newEntry ->
                viewModel.upsertFinancialLedger(newEntry)
                showAddDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("مدیریت مالی، پورسانت، معرف و متریال آرایشگاه", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (editionConfig.hasSalonBranding) editionConfig.clientStudioTitle else "حسابداری، بدهکار/طلبکار، معرف و رضایت‌سنجی",
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ledger_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت", tint = ChampagneGold)
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToRoi) {
                        Icon(Icons.Default.Calculate, contentDescription = "ماشین‌حساب سود", tint = ChampagneGold)
                    }
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_ledger_entry_button")) {
                        Icon(Icons.Default.Addchart, contentDescription = "ثبت تراکنش مالی", tint = ChampagneGold)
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
            // ROI & Economic Justification Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, ChampagneGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onNavigateToRoi() }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ماشین‌حساب سودآوری و توجیه اقتصادی سالن 📈", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Text("محاسبه دقیق سود ماهانه مشتری‌برگردان، تخفیف ۲۱٪ افتتاحیه و جبران کل هزینه در کمتر از ۲۱ روز", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ChampagneGold)
                    }
                }
            }

            // Financial Summary Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("خلاصه وضعیت مالی و عملکرد کل سالن:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LedgerSummaryItem("کل درآمد", "$totalRevenue تومان", Color(0xFF4ADE80))
                            LedgerSummaryItem("هزینه متریال", "$totalMaterialCost تومان", Color(0xFFF87171))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            LedgerSummaryItem("پورسانت آرایشگران", "$totalCommission تومان", ChampagneGoldLight)
                            LedgerSummaryItem("سود خالص سالن", "$netSalonProfit تومان", ChampagneGold)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("لیست تراکنش‌ها و خدمات (${ledgerEntries.size})", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ثبت خدمت جدید", color = ChampagneGold)
                    }
                }
            }

            items(ledgerEntries, key = { it.id }) { entry ->
                val commissionToman = (entry.totalRevenueToman * entry.stylistCommissionPercent) / 100
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, if (entry.isDebtor) Color(0xFFF59E0B) else ChampagneGold.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${entry.clientName} • ${entry.serviceName}", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text("آرایشگر: ${entry.stylistName} (${entry.clientSource})", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { viewModel.deleteFinancialLedger(entry.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = ErrorRed, modifier = Modifier.size(20.dp))
                            }
                        }

                        // Referrer & Satisfaction Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("رضایت: ", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                                repeat(entry.satisfactionScore) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(14.dp))
                                }
                            }
                            if (entry.referrerName.isNotBlank()) {
                                Text("معرف: ${entry.referrerName}", color = ChampagneGoldLight, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // Feedback
                        if (entry.customerFeedback.isNotBlank()) {
                            Surface(color = SurfaceDark, shape = RoundedCornerShape(6.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "نظر و انتقاد مشتری: ${entry.customerFeedback}",
                                    color = WarmIvory,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(6.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = SurfaceDark)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("درآمد کل: ${entry.totalRevenueToman} تومان", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                            Text("متریال: ${entry.materialCostToman} تومان", color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("پورسانت (${entry.stylistCommissionPercent}%): $commissionToman تومان", color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                            if (entry.discountToman > 0) Text("تخفیف: ${entry.discountToman} تومان", color = Color(0xFF60A5FA), style = MaterialTheme.typography.bodySmall)
                        }
                        if (entry.bonusToman > 0) {
                            Text("پاداش: ${entry.bonusToman} تومان", color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Badge(containerColor = if (entry.isDebtor) Color(0xFFF59E0B) else Color(0xFF4ADE80)) {
                                Text(
                                    text = if (entry.isDebtor) "بدهکار: ${entry.debtCreditAmountToman} تومان" else "طلبکار / تسویه: ${entry.debtCreditAmountToman} تومان",
                                    color = DeepBlack,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (entry.notes.isNotBlank()) {
                                Text(entry.notes, color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerSummaryItem(title: String, value: String, color: Color) {
    Column {
        Text(title, color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AddLedgerEntryDialog(
    onDismiss: () -> Unit,
    onSave: (SalonFinancialLedgerEntity) -> Unit
) {
    var clientName by remember { mutableStateOf("") }
    var serviceName by remember { mutableStateOf("") }
    var stylistName by remember { mutableStateOf("دریا") }
    var clientSource by remember { mutableStateOf("مشتری سالن") } // "مشتری سالن" یا "مشتری شخصی آرایشگر"
    var totalRev by remember { mutableStateOf("1000000") }
    var materialCost by remember { mutableStateOf("150000") }
    var commissionPercent by remember { mutableStateOf("50") }
    var discount by remember { mutableStateOf("0") }
    var bonus by remember { mutableStateOf("0") }
    var isDebtor by remember { mutableStateOf(false) }
    var debtCreditAmount by remember { mutableStateOf("0") }
    var referrerName by remember { mutableStateOf("") }
    var satisfactionScore by remember { mutableIntStateOf(5) }
    var customerFeedback by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("ثبت خدمت، پورسانت، متریال و معرف", color = ChampagneGold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 440.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("مشتری سالن", "مشتری شخصی آرایشگر").forEach { src ->
                            FilterChip(
                                selected = clientSource == src,
                                onClick = { clientSource = src },
                                label = { Text(src, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                item { LedgerTextField("نام مشتری", clientName) { clientName = it } }
                item { LedgerTextField("عنوان خدمت (رنگ، کوتاهی، میکاپ...)", serviceName) { serviceName = it } }
                item { LedgerTextField("نام آرایشگر / استایلیست", stylistName) { stylistName = it } }
                item { LedgerTextField("نام معرف (همکار، مشتری یا آتلیه)", referrerName) { referrerName = it } }

                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("میزان رضایت مشتری از این خدمت:", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..5).forEach { star ->
                                Icon(
                                    imageVector = if (star <= satisfactionScore) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "$star ستاره",
                                    tint = if (star <= satisfactionScore) ChampagneGold else WarmIvoryMuted,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clickable { satisfactionScore = star }
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("$satisfactionScore از ۵", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    LedgerTextField("پیشنهاد یا انتقاد مشتری", customerFeedback) { customerFeedback = it }
                }

                item { LedgerTextField("کل درآمد دریافتی (تومان)", totalRev) { totalRev = it.filter(Char::isDigit) } }
                item { LedgerTextField("هزینه متریال مصرفی (تومان)", materialCost) { materialCost = it.filter(Char::isDigit) } }
                item { LedgerTextField("درصد پورسانت آرایشگر (مثلاً ۵۰)", commissionPercent) { commissionPercent = it.filter(Char::isDigit) } }
                item { LedgerTextField("تخفیف (تومان)", discount) { discount = it.filter(Char::isDigit) } }
                item { LedgerTextField("پاداش (تومان)", bonus) { bonus = it.filter(Char::isDigit) } }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("وضعیت تسویه (بدهکار / طلبکار)", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = isDebtor,
                            onCheckedChange = { isDebtor = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                        )
                    }
                }
                item { LedgerTextField("مبلغ بدهی / طلبکاری (تومان)", debtCreditAmount) { debtCreditAmount = it.filter(Char::isDigit) } }
                item { LedgerTextField("یادداشت مالی", notes) { notes = it } }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (clientName.isNotBlank() && serviceName.isNotBlank()) {
                        onSave(
                            SalonFinancialLedgerEntity(
                                clientName = clientName.trim(),
                                serviceName = serviceName.trim(),
                                stylistName = stylistName.trim(),
                                clientSource = clientSource,
                                totalRevenueToman = totalRev.toLongOrNull() ?: 0L,
                                materialCostToman = materialCost.toLongOrNull() ?: 0L,
                                stylistCommissionPercent = commissionPercent.toIntOrNull() ?: 50,
                                discountToman = discount.toLongOrNull() ?: 0L,
                                bonusToman = bonus.toLongOrNull() ?: 0L,
                                isDebtor = isDebtor,
                                debtCreditAmountToman = debtCreditAmount.toLongOrNull() ?: 0L,
                                notes = notes.trim(),
                                referrerName = referrerName.trim(),
                                satisfactionScore = satisfactionScore,
                                customerFeedback = customerFeedback.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold)
            ) {
                Text("ثبت در دفتر مالی", color = DeepBlack, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("لغو", color = WarmIvoryMuted) }
        }
    )
}

@Composable
private fun LedgerTextField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ChampagneGold,
            unfocusedBorderColor = WarmIvoryMuted,
            focusedTextColor = WarmIvory,
            unfocusedTextColor = WarmIvory
        )
    )
}
