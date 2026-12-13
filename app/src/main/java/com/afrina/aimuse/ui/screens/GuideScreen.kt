package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.R
import com.afrina.aimuse.navigation.Screen
import com.afrina.aimuse.ui.theme.*

private data class GuideStep(
    val title: String,
    val description: String,
    val tip: String,
    val buttonText: String,
    val route: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val steps = listOf(
        GuideStep(
            title = "گام ۱: انتخاب شخصیت (دریا یا سارا)",
            description = "در بالای صفحه اصلی روی کارت «دریا» (مدیر مد و زیبایی) یا «سارا» (مدیر فنی و برنامه‌نویسی) ضربه بزن تا فعال شود.",
            tip = "هر کدام از این دو شخصیت، حافظه، صدا و مهارت کاملاً مستقل خودشان را دارند.",
            buttonText = "مشاهده پروفایل شخصیت‌ها",
            route = Screen.CharacterProfile.route,
            icon = Icons.Default.CheckCircle
        ),
        GuideStep(
            title = "گام ۲: تماس صوتی و تصویری زنده",
            description = "وارد بخش «تماس صوتی و تصویری» شو، دکمه سبز «برقراری تماس» را بزن تا تصویر زنده دریا یا سارا ظاهر شود و با هم صحبت کنید.",
            tip = "اگر گوشی سرویس تشخیص گفتار فارسی نداشت، از دکمه‌های آماده یا کادر تایپ داخل تماس استفاده کن تا بلافاصله جواب صوتی بگیری.",
            buttonText = "شروع تماس صوتی / تصویری",
            route = Screen.Voice.route,
            icon = Icons.Default.VideoCall
        ),
        GuideStep(
            title = "گام ۳: استودیوی آواتار، لباس و تغییر مکان",
            description = "اینجا می‌توانی لباس (عروس، مایو، اسپرت، خواب...)، کلاه‌گیس، لنز چشم، فرم اندام و بک‌گراند (لب استخر، ساحل، دفتر کار، اتاق خواب، آشپزخانه، سالن) را عوض کنی.",
            tip = "در پایین صفحه دکمه «SAVE COMPLETE AVATAR PRESET» را بزن تا استایل ذخیره شود.",
            buttonText = "رفتن به استودیو آواتار",
            route = Screen.AvatarStudio.route,
            icon = Icons.Default.Person
        ),
        GuideStep(
            title = "گام ۴: استودیو زیبایی و حفظ حریم چهره",
            description = "مدل آرایش خلیجی را انتخاب کن و برای پوشاندن چهره روی عکس‌ها، فیلترهای بلر (Blur)، پیکسل‌گذاری یا گل رز را روی تصویر تست کن.",
            tip = "می‌توانی با یک لمس بین حالت بدون فیلتر و پوشانده‌شده جابه‌جا شوی.",
            buttonText = "رفتن به استودیو زیبایی",
            route = Screen.BeautyStudio.route,
            icon = Icons.Default.Face
        ),
        GuideStep(
            title = "گام ۵: گفت‌وگوی متنی، پوستر تبلیغاتی و کار تیمی",
            description = "در «چت هوشمند» به فارسی عامیانه صحبت کن، در «پوستر تبلیغاتی» آگهی مد بساز و در «هماهنگی تیمی» یک پروژه را هم‌زمان به دریا و سارا بسپار.",
            tip = "از آیکون چرخ‌دنده (Settings) می‌توانی زبان برنامه را بین فارسی، عربی و انگلیسی عوض کنی.",
            buttonText = "شروع چت با دریا / سارا",
            route = Screen.AiChat.route,
            icon = Icons.AutoMirrored.Filled.Chat
        ),
        GuideStep(
            title = "گام ۶: حافظه سه‌لایه و کارخانه دستیاران",
            description = "اطلاعات مهم را در حافظه کوتاه‌مدت، میان‌مدت یا بلندمدت ذخیره کن و در بخش «ساخت دستیار جدید» متخصص‌های تازه خلق کن.",
            tip = "تمام اطلاعات و حافظه‌ها حتی بدون اینترنت در گوشی شما ذخیره می‌مانند.",
            buttonText = "باز کردن هماهنگی تیمی",
            route = Screen.TaskCoordinator.route,
            icon = Icons.Default.Groups
        )
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("راهنمای گام‌به‌گام کار با برنامه", color = ChampagneGold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy((-12).dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_darya_portrait),
                                contentDescription = "دریا",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, ChampagneGold, CircleShape)
                            )
                            Image(
                                painter = painterResource(id = R.drawable.img_sara_portrait),
                                contentDescription = "سارا",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, ChampagneGold, CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "خوش اومدی به AFRINA AI MUSE!",
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "برای اینکه خیلی راحت با همه بخش‌های برنامه کار کنی، کافیست ۶ قدم زیر رو به ترتیب دنبال کنی یا مستقیم دکمه هر مرحله رو بزنی:",
                                color = WarmIvory,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            itemsIndexed(steps) { index, step ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Badge(containerColor = ChampagneGold) {
                                Text(" ${index + 1} ", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(step.icon, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = step.title,
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = step.description,
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = step.tip,
                                    color = WarmIvoryMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onNavigate(step.route) },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guide_step_${index + 1}_button")
                        ) {
                            Text(step.buttonText, color = DeepBlack, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Step 7: Self-Modeling At-Home & Identity Anonymity
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Badge(containerColor = ChampagneGold) {
                                Text(" ۷ ", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.Security, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "گام ۷: سلف‌مدلینگ خانگی بدون شناسایی هویت",
                                color = ChampagneGoldLight,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "برای کسانی که در منزل کار مدلینگ لباس، پرو یا تولید محتوا می‌کنند و نمی‌خواهند چهره یا فیزیک بدنشان شناخته شود، فیلترهای پیکسل‌گذاری چهره، مات کردن و بلور، ماسک گل رز، تغییر رنگ پوست (سفید، گندمی، برنز خلیجی، زیتونی، کاراملی) و تغییر متناسب اندام (ساعت شنی، لاغر، فیتنس) تعبیه شده است.",
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onNavigate(Screen.SelfModeling.route) },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ورود به استودیوی سلف‌مدلینگ خانگی", color = DeepBlack, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Privacy Policy (سیاست حریم خصوصی و امنیت چهره)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFF4ADE80))
                            Text("سیاست حریم خصوصی و امنیت کاربران (Privacy Policy)", color = Color(0xFF4ADE80), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "۱. پردازش محلی و آفلاین: کلیه عکس‌های گرفته‌شده، تغییرات بیومتریک، پرو لباس و اطلاعات مالی تنها روی حافظه محلی گوشی شما (Room Database) ذخیره شده و به هیچ سرور خارجی یا شخص ثالثی ارسال نمی‌گردد.\n" +
                                   "۲. عدم امکان بازیابی چهره: ماسک‌های پیکسل‌گذاری و بلور اعمال‌شده به‌صورت مستقیم پیکسل‌های چهره را دگرگون می‌کنند و با ابزارهای هوش مصنوعی معکوس قابل بازگشت نیستند.\n" +
                                   "۳. حقوق مدل‌ها و سالن‌ها: اطلاعات مشتریان، معرف‌ها و درصدهای مالی با بالاترین پروتکل‌های امنیتی محافظت می‌شوند و شما در هر لحظه مالکیت کامل حذف یا استخراج داده‌های خود را دارید.",
                            color = WarmIvory,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
