package com.afrina.aimuse.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.afrina.aimuse.ui.theme.*

@Composable
fun PrivacyConsentDialog(
    onAccept: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    requireExplicitDecision: Boolean = false
) {
    Dialog(
        onDismissRequest = { if (!requireExplicitDecision) onDismiss?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = !requireExplicitDecision,
            dismissOnClickOutside = !requireExplicitDecision
        )
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            border = BorderStroke(1.5.dp, ChampagneGold),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("privacy_consent_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "حریم خصوصی و امنیت داده‌ها",
                        tint = ChampagneGold
                    )
                    Text(
                        text = "شفافیت داده و رضایت‌نامه حریم خصوصی",
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Text(
                    text = "پیش از استفاده از استودیو، لطفاً نحوه نگهداری و پردازش اطلاعات در AFRINA AI MUSE را مرور کنید:",
                    color = WarmIvory,
                    style = MaterialTheme.typography.bodySmall
                )

                PrivacyBulletRow(
                    icon = Icons.Default.Lock,
                    title = "۱. داده‌های کاملاً محلی روی گوشی شما",
                    body = "دفتر مشتری‌برگردان (CRM)، دفتر مالی، سوابق گفتگو و حافظه کاراکترها فقط در دیتابیس محلی Room ذخیره می‌شوند. توکن‌های اتصال (گیت‌هاب، تلگرام، اینستاگرام) با رمزنگاری AES-256-GCM در Android Keystore محافظت شده و بکاپ ابری غیرفعال است."
                )

                PrivacyBulletRow(
                    icon = Icons.Default.CloudUpload,
                    title = "۲. چه چیزی به سرویس ابری Gemini می‌رود؟",
                    body = "فقط زمانی که با اینترنت به چت، تماس صوتی یا تحلیل تصویر/پرو عروس فرمان می‌دهید، همان پیام یا تصویر انتخابی به Google Firebase AI Logic ارسال می‌شود. در حالت آفلاین هیچ داده‌ای به خارج از گوشی ارسال نمی‌شود."
                )

                PrivacyBulletRow(
                    icon = Icons.Default.CameraAlt,
                    title = "۳. تصاویر مشتریان و سلف‌مدلینگ خانگی",
                    body = "ابزارهای سانسور چهره (پیکسل، مات‌کردن و گل رز) کاملاً آفلاین روی دستگاه اجرا می‌شوند و تا زمانی که خودتان ارسال نکنید در اینترنت آپلود نمی‌شوند."
                )

                PrivacyBulletRow(
                    icon = Icons.Default.Mic,
                    title = "۴. دسترسی دوربین و میکروفون",
                    body = "دوربین و میکروفون فقط پس از اجازه صریح شما و صرفاً در لحظه ضبط صدا یا ثبت تصویر فعال هستند و هر زمان می‌توانید از بخش تنظیمات رضایت خود را تغییر دهید."
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onDismiss != null && !requireExplicitDecision) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("بستن", color = ChampagneGold)
                        }
                    }
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accept_privacy_consent_button")
                    ) {
                        Text(
                            text = "مطالعه کردم و موافقم",
                            color = DeepBlack,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyBulletRow(
    icon: ImageVector,
    title: String,
    body: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ChampagneGoldLight,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = body,
                    color = WarmIvoryMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
