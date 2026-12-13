package com.afrina.aimuse.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.network.ConnectorCredentials
import com.afrina.aimuse.ui.theme.CardDark
import com.afrina.aimuse.ui.theme.ChampagneGold
import com.afrina.aimuse.ui.theme.ChampagneGoldLight
import com.afrina.aimuse.ui.theme.DeepBlack
import com.afrina.aimuse.ui.theme.WarmIvory
import com.afrina.aimuse.ui.theme.WarmIvoryMuted
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@Composable
fun IntegrationsSocialTabContent(
    viewModel: AfrinaViewModel,
    savedCreds: ConnectorCredentials
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tgBotToken by remember(savedCreds.telegramBotToken) { mutableStateOf(savedCreds.telegramBotToken) }
    var tgChatId by remember(savedCreds.telegramChatId) { mutableStateOf(savedCreds.telegramChatId) }
    var igUserId by remember(savedCreds.instagramUserId) { mutableStateOf(savedCreds.instagramUserId) }
    var igToken by remember(savedCreds.instagramAccessToken) { mutableStateOf(savedCreds.instagramAccessToken) }
    var igImageUrl by remember { mutableStateOf("") }
    var postTopic by remember { mutableStateOf("معرفی کالکشن طلایی و استایل لب استخر با دریا") }
    var postDraft by remember { mutableStateOf("") }
    var socialBusy by remember { mutableStateOf(false) }
    var socialStatus by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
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
