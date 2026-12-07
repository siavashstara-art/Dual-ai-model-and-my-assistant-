package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afrina.aimuse.R
import com.afrina.aimuse.ui.theme.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WelcomeScreen(
    onEnterStudio: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onOpenVisitorDirectory: () -> Unit = {}
) {
    var secretTapCount by remember { mutableIntStateOf(0) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepBlack, SurfaceDark, DeepBlack)
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Dual Full-Body Muse Preview
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_darya_avatar),
                        contentDescription = "دریا - مدل شرقی تمام‌قد",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(195.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(DeepBlack)
                            .border(1.5.dp, ChampagneGold, RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("دریا (Darya)", color = ChampagneGoldLight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sara_avatar),
                        contentDescription = "سارا - مدل غربی تمام‌قد",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(195.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(DeepBlack)
                            .border(1.5.dp, ChampagneGold, RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("سارا (Sara)", color = ChampagneGoldLight, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "AFRINA AI MUSE",
                style = MaterialTheme.typography.displayMedium,
                color = ChampagneGold,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .combinedClickable(
                        onClick = {
                            secretTapCount += 1
                            if (secretTapCount >= 5) {
                                secretTapCount = 0
                                onOpenVisitorDirectory()
                            }
                        },
                        onLongClick = {
                            secretTapCount = 0
                            onOpenVisitorDirectory()
                        }
                    )
                    .testTag("welcome_hidden_visitor_trigger")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "استودیوی هوشمند فشن، زیبایی، آواتار و کارگردانی محتوا با دو همیار دوزبانه و سه‌زبانه",
                style = MaterialTheme.typography.bodyLarge,
                color = WarmIvoryMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = CardDark),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "دریا و سارا آماده همکاری با شما هستند",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGoldLight,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "تماس صوتی و تصویری، طراحی لباس و تغییر بک‌گراند آواتار، فیلتر گل رز و بلر چهره، و ساخت پوسترهای تبلیغاتی.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmIvory,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onEnterStudio,
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("enter_studio_button")
            ) {
                Text(
                    text = "ورود به استودیو (ENTER STUDIO)",
                    color = DeepBlack,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onOpenGuide,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("welcome_guide_button")
            ) {
                Icon(Icons.Default.MenuBook, contentDescription = null, tint = ChampagneGold)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "راهنمای گام‌به‌گام استفاده از برنامه",
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
