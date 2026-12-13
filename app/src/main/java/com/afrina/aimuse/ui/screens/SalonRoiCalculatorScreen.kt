package com.afrina.aimuse.ui.screens

import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalonRoiCalculatorScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // Sliders for Salon Parameters
    var monthlyClients by remember { mutableFloatStateOf(250f) } // 50 to 1500
    var avgTicketPriceToman by remember { mutableFloatStateOf(1_200_000f) } // 300,000 to 4,000,000
    var overduePercentage by remember { mutableFloatStateOf(25f) } // 10% to 50%
    var winBackSuccessRate by remember { mutableFloatStateOf(30f) } // 15% to 60%
    var bridalVipPackagesMonthly by remember { mutableFloatStateOf(3f) } // 0 to 15
    var bridalPackagePriceToman by remember { mutableFloatStateOf(15_000_000f) } // 5M to 40M

    // Pricing Plans
    val plans = listOf(
        Triple("۱ ماهه", 4_500_000L, "۹۰ تتر (USDT)"),
        Triple("۶ ماهه", 24_000_000L, "۴۸۰ تتر (USDT)"),
        Triple("۱ ساله (پرطرفدار)", 37_000_000L, "۷۴۰ تتر (USDT)"),
        Triple("۵ ساله VIP مادام‌العمر", 120_000_000L, "۲,۴۰۰ تتر (USDT)")
    )
    var selectedPlanIndex by remember { mutableIntStateOf(2) } // default 1-year
    var applyLaunchDiscount by remember { mutableStateOf(true) } // 21% launch discount for first 30 salons

    // Mathematical Calculations
    val overdueClientsCount = (monthlyClients * (overduePercentage / 100f)).toInt()
    val recoveredClientsCount = (overdueClientsCount * (winBackSuccessRate / 100f)).toInt().coerceAtLeast(1)
    val monthlyRecoveredRevenueToman = (recoveredClientsCount * avgTicketPriceToman).toLong()
    val monthlyBridalVipRevenueToman = (bridalVipPackagesMonthly * bridalPackagePriceToman * 0.25f).toLong() // extra 25% upsell from virtual bridal previews
    val totalExtraMonthlyProfitToman = monthlyRecoveredRevenueToman + monthlyBridalVipRevenueToman
    val annualExtraProfitToman = totalExtraMonthlyProfitToman * 12

    val selectedPlan = plans[selectedPlanIndex]
    val planBasePrice = selectedPlan.second
    val finalCost = if (applyLaunchDiscount) (planBasePrice * 0.79).toLong() else planBasePrice
    val paybackDays = if (totalExtraMonthlyProfitToman > 0) {
        ((finalCost.toDouble() / totalExtraMonthlyProfitToman) * 30.0).toInt().coerceAtLeast(1)
    } else 30

    // Voice Pitch from Darya
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var isSpeakingPitch by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsEngine?.setLanguage(Locale.forLanguageTag("fa-IR"))
            }
        }
        ttsEngine = tts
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
                        Text("ماشین‌حساب سودآوری و توجیه اقتصادی سالن", color = ChampagneGold, fontWeight = FontWeight.Bold)
                        Text("محاسبه بازگشت سرمایه و درآمد مضاعف مشتری‌برگردان", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("roi_back_button")) {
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
            // Live Interactive Pitch Card from Darya
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.5.dp, ChampagneGold),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(32.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("پرزنتیشن صوتی هوشمند دریا برای مدیر سالن:", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                Text("با لمس دکمه زیر، دریا با لحن حرفه‌ای محاسبات سود این سالن را با صدا بیان می‌کند.", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        Button(
                            onClick = {
                                val pitchText = "سرکار خانم یا جناب مدیر محترم سالن، با ورود ماهانه ${monthlyClients.toInt()} مشتری به سالن شما، سیستم هوشمند مشتری‌برگردان ما حداقل $recoveredClientsCount مشتری غایب را هر ماه به سالن شما بازمی‌گرداند. این یعنی ماهانه بیش از ${monthlyRecoveredRevenueToman / 1_000_000} میلیون تومان درآمد مستقیم اضافه، و هزینه اشتراک سالانه شما در کمتر از $paybackDays روز کاملاً صفر و جبران می‌شود!"
                                isSpeakingPitch = true
                                ttsEngine?.speak(pitchText, TextToSpeech.QUEUE_FLUSH, null, "roi_pitch")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth().testTag("play_roi_pitch_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = DeepBlack)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("پخش پرزنتیشن صوتی زنده دریا برای سالندار", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Summary Profit Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, Color(0xFF4ADE80)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("خلاصه برآورد سود و بازگشت سرمایه سالن:", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("درآمد اضافی ماهانه:", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                                Text("${totalExtraMonthlyProfitToman / 1_000_000} میلیون تومان", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("سود خالص سالانه سالن:", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                                Text("${annualExtraProfitToman / 1_000_000} میلیون تومان", color = ChampagneGold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }

                        HorizontalDivider(color = CardDark)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("مدت بازگشت کل هزینه نرم‌افزار:", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                                Text("تنها در $paybackDays روز!", color = Color(0xFF60A5FA), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Badge(containerColor = Color(0xFF15803D)) {
                                Text("توجیه اقتصادی قطعی ✓", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                            }
                        }
                    }
                }
            }

            // Sliders for salon parameters
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("تنظیم آمارهای اختصاصی سالن:", color = ChampagneGold, fontWeight = FontWeight.Bold)

                        // 1. Monthly clients
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("تعداد مشتریان در ماه:", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                Text("${monthlyClients.toInt()} نفر", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = monthlyClients,
                                onValueChange = { monthlyClients = it },
                                valueRange = 50f..1200f,
                                colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                            )
                        }

                        // 2. Avg service price
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("میانگین هزینه هر خدمت سالن:", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                Text("${String.format("%,d", (avgTicketPriceToman / 1_000).toLong())} هزار تومان", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = avgTicketPriceToman,
                                onValueChange = { avgTicketPriceToman = it },
                                valueRange = 400_000f..3_500_000f,
                                colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
                            )
                        }

                        // 3. Overdue percentage
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("درصد مشتریان غایب و نیازمند یادآوری:", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                Text("${overduePercentage.toInt()}٪ ($overdueClientsCount نفر)", color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = overduePercentage,
                                onValueChange = { overduePercentage = it },
                                valueRange = 10f..50f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFFF59E0B), activeTrackColor = Color(0xFFF59E0B))
                            )
                        }

                        // 4. Recovery rate
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("نرخ بازگشت با پیامک هوشمند و آفر وفاداری:", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                Text("${winBackSuccessRate.toInt()}٪ ($recoveredClientsCount بازگشتی)", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold)
                            }
                            Slider(
                                value = winBackSuccessRate,
                                onValueChange = { winBackSuccessRate = it },
                                valueRange = 15f..60f,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFF4ADE80), activeTrackColor = Color(0xFF4ADE80))
                            )
                        }
                    }
                }
            }

            // Subscription Plan Selection with 21% discount & Tether (USDT)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("پلن‌های اشتراک نرم‌افزار و پرداخت ارزی/ریالی:", color = ChampagneGold, fontWeight = FontWeight.Bold)

                        plans.forEachIndexed { index, (title, priceToman, tether) ->
                            val isSelected = selectedPlanIndex == index
                            val finalPrice = if (applyLaunchDiscount) (priceToman * 0.79).toLong() else priceToman
                            Surface(
                                color = if (isSelected) SurfaceDark else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                border = if (isSelected) BorderStroke(1.5.dp, ChampagneGold) else BorderStroke(0.5.dp, WarmIvoryMuted.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedPlanIndex = index },
                                        colors = RadioButtonDefaults.colors(selectedColor = ChampagneGold)
                                    )
                                    Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                                        Text(title, color = if (isSelected) ChampagneGoldLight else WarmIvory, fontWeight = FontWeight.Bold)
                                        Text("معادل $tether (پرداخت با تتر برای خارج از کشور)", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${finalPrice / 1_000_000} م ت", color = ChampagneGold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        if (applyLaunchDiscount) {
                                            Text("${priceToman / 1_000_000} م ت", color = Color(0xFFF87171), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تخفیف ۲۱٪ ویژه ۳۰ سالن اول تهران و برندها:", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = applyLaunchDiscount,
                                onCheckedChange = { applyLaunchDiscount = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                            )
                        }

                        // Share Estimate Button
                        OutlinedButton(
                            onClick = {
                                val shareText = """
                                    📊 گزارش برآورد سودآوری سیستم هوشمند آفرینا برای سالن:
                                    - درآمد ماهانه اضافه: ${totalExtraMonthlyProfitToman / 1_000_000} میلیون تومان
                                    - سود سالانه اضافه: ${annualExtraProfitToman / 1_000_000} میلیون تومان
                                    - بازگشت کل هزینه پلن: تنها در $paybackDays روز
                                    - پلن انتخابی: ${selectedPlan.first} با مبلغ ${finalCost / 1_000_000} میلیون تومان (${selectedPlan.third})
                                """.trimIndent()
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(share, "ارسال برآورد سود به سالندار"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = ChampagneGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ارسال گزارش سودآوری به واتساپ مدیر سالن", color = ChampagneGold)
                        }
                    }
                }
            }
        }
    }
}
