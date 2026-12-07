package com.afrina.aimuse.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@Composable
fun ClientEditionBuilderCard(
    viewModel: AfrinaViewModel,
    currentEdition: AppEditionConfig
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var clientName by remember(currentEdition.clientName) { mutableStateOf(currentEdition.clientName.ifBlank { "استودیو مشتری" }) }
    var studioTitle by remember(currentEdition.clientStudioTitle) { mutableStateOf(currentEdition.clientStudioTitle) }
    var callName by remember(currentEdition.clientCallName) { mutableStateOf(currentEdition.clientCallName) }
    var customNotes by remember(currentEdition.customClientInstructions) { mutableStateOf(currentEdition.customClientInstructions) }
    var allowExternalCoding by remember(currentEdition.allowExternalCodingAssistant) { mutableStateOf(currentEdition.allowExternalCodingAssistant) }
    var enableBeauty by remember(currentEdition.enableBeautyAcademy) { mutableStateOf(currentEdition.enableBeautyAcademy) }
    var enableModeling by remember(currentEdition.enableStoryAndModeling) { mutableStateOf(currentEdition.enableStoryAndModeling) }
    var enableLang by remember(currentEdition.enableLanguageTutor) { mutableStateOf(currentEdition.enableLanguageTutor) }

    var isGeneratingPackage by remember { mutableStateOf(false) }
    var generatedPackageOutput by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("") }

    fun buildDraftClientConfig(permanent: Boolean = false): AppEditionConfig = AppEditionConfig(
        editionMode = AppEditionMode.CLIENT_CUSTOM,
        isPermanentClientLock = permanent,
        clientName = clientName,
        clientStudioTitle = studioTitle.ifBlank { "Custom AI Muse" },
        clientCallName = callName.ifBlank { "رئیس عزیز" },
        allowAiSelfModification = false,
        allowExternalCodingAssistant = allowExternalCoding,
        enableBeautyAcademy = enableBeauty,
        enableStoryAndModeling = enableModeling,
        enableLanguageTutor = enableLang,
        customClientInstructions = customNotes
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Active Edition Security Banner
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(
                1.dp,
                if (currentEdition.editionMode == AppEditionMode.MASTER) Color(0xFF4ADE80) else Color(0xFFF59E0B)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (currentEdition.editionMode == AppEditionMode.MASTER) Icons.Default.VerifiedUser else Icons.Default.Lock,
                    contentDescription = null,
                    tint = if (currentEdition.editionMode == AppEditionMode.MASTER) Color(0xFF4ADE80) else Color(0xFFF59E0B)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (currentEdition.editionMode == AppEditionMode.MASTER) {
                            "نسخه مادر فعال (Master Edition)"
                        } else {
                            "نسخه سفارشی مشتری فعال (${currentEdition.clientStudioTitle})"
                        },
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (currentEdition.editionMode == AppEditionMode.MASTER) {
                            "ارتقای خودکار AI و ساخت نسخه سفارشی برای مشتریان در این نسخه باز است."
                        } else {
                            "خودتغییری AI قفل است 🔒 | کدنویسی در محیط‌های خارجی مشتری: ${if (currentEdition.allowExternalCodingAssistant) "آزاد ✓" else "بسته"}"
                        },
                        color = WarmIvoryMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (currentEdition.editionMode == AppEditionMode.CLIENT_CUSTOM && !currentEdition.isPermanentClientLock) {
            Button(
                onClick = {
                    viewModel.updateEditionConfig(currentEdition.copy(editionMode = AppEditionMode.MASTER, allowAiSelfModification = true))
                    statusText = "حالت پیش‌نمایش بسته شد و به نسخه مادر بازگشتید ✅"
                },
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                modifier = Modifier.fillMaxWidth().testTag("return_to_master_button")
            ) {
                Text("بازگشت از پیش‌نمایش به نسخه مادر (Master)", color = DeepBlack, fontWeight = FontWeight.Bold)
            }
        }

        if (currentEdition.editionMode == AppEditionMode.MASTER && !currentEdition.isPermanentClientLock) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = ChampagneGold)
                        Text("ساخت نسخه سفارشی برای سفارش‌دهندگان (مشتریان)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "دریا و سارا می‌توانند این اپ را برای مشتری شخصی‌سازی کنند. در تمام نسخه‌های سفارشی، تغییر و ارتقای خودکار AI قفل می‌شود، اما دستیار برنامه‌نویسی در پروژه‌های خارجی مشتری همچنان کار می‌کند.",
                        color = WarmIvoryMuted,
                        style = MaterialTheme.typography.bodySmall
                    )

                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it },
                        label = { Text("نام سفارش‌دهنده / برند مشتری") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                    )
                    OutlinedTextField(
                        value = studioTitle,
                        onValueChange = { studioTitle = it },
                        label = { Text("نام اختصاصی برنامه مشتری") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                    )
                    OutlinedTextField(
                        value = callName,
                        onValueChange = { callName = it },
                        label = { Text("لقب صدا زدن مشتری (مثلاً: جناب مهندس / خانم ...)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                    )
                    OutlinedTextField(
                        value = customNotes,
                        onValueChange = { customNotes = it },
                        label = { Text("تخصص یا نیاز خاص سفارش‌دهنده (مثلاً: مزون عروس / برنامه‌نویسی اندروید)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
                    )

                    // Mandatory Lock Toggle (Always Locked in Client Edition)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("قفل خودتغییری AI در نسخه مشتری (اجباری 🔒)", color = Color(0xFFF87171), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                            Text("در نسخه سفارشی هوش مصنوعی حق تغییر خودش را ندارد (فقط نسخه مادر)", color = WarmIvoryMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        Switch(checked = true, onCheckedChange = null, enabled = false)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("اجازه کدنویسی برای مشتری در محیط‌های دیگر و گیت‌هاب", color = WarmIvory, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = allowExternalCoding,
                            onCheckedChange = { allowExternalCoding = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("آموزش آرایشگری و زیبایی", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = enableBeauty,
                            onCheckedChange = { enableBeauty = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("داستان‌سرایی، مدلینگ و پوستر", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = enableModeling,
                            onCheckedChange = { enableModeling = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("آموزش زبان سه‌زبانه", color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = enableLang,
                            onCheckedChange = { enableLang = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                        )
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                isGeneratingPackage = true
                                val (pkg, _) = viewModel.generateClientEditionPackage(buildDraftClientConfig())
                                generatedPackageOutput = pkg
                                isGeneratingPackage = false
                                statusText = "پکیج اختصاصی مشتری با قفل خودتغییری تولید شد ✅"
                            }
                        },
                        enabled = !isGeneratingPackage,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                        modifier = Modifier.fillMaxWidth().testTag("generate_client_edition_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = DeepBlack)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isGeneratingPackage) "در حال آماده‌سازی نسخه مشتری..." else "تولید نسخه سفارشی مشتری با دریا و سارا", color = DeepBlack, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.updateEditionConfig(buildDraftClientConfig(permanent = false))
                            statusText = "حالت پیش‌نمایش نسخه سفارشی فعال شد! اکنون تب «ارتقای مغز AI» قفل شده ولی «کد و گیت‌هاب» برای پروژه‌های مشتری کار می‌کند."
                        },
                        modifier = Modifier.fillMaxWidth().testTag("preview_client_edition_button")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = ChampagneGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تست و پیش‌نمایش در حالت نسخه سفارشی", color = ChampagneGold)
                    }

                    if (isGeneratingPackage) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
                    }
                    if (statusText.isNotEmpty()) {
                        Text(statusText, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                    }

                    if (generatedPackageOutput.isNotBlank()) {
                        Surface(color = SurfaceDark, shape = MaterialTheme.shapes.medium) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(generatedPackageOutput, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(generatedPackageOutput))
                                            statusText = "پکیج نسخه مشتری کپی شد!"
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ChampagneGold)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("کپی", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, generatedPackageOutput)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "ارسال پکیج نسخه مشتری"))
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, tint = ChampagneGold)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("اشتراک‌گذاری", color = ChampagneGold, style = MaterialTheme.typography.bodySmall)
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
