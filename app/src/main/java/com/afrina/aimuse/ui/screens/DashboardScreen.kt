package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.platform.LocalContext
import com.afrina.aimuse.R
import com.afrina.aimuse.model.AppEditionConfig
import com.afrina.aimuse.model.AppEditionMode
import com.afrina.aimuse.navigation.Screen
import com.afrina.aimuse.ui.components.PrivacyConsentDialog
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import com.afrina.aimuse.ui.viewmodel.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: AfrinaViewModel,
    onNavigate: (String) -> Unit
) {
    val characters by viewModel.characters.collectAsState(initial = emptyList())
    val selectedCharId by viewModel.selectedCharacterId.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()
    val editionConfig by viewModel.editionConfig.collectAsState(initial = AppEditionConfig())
    val privacyAcceptedState by viewModel.privacyConsentAccepted.collectAsState(initial = null)
    var inspectedCharId by remember { mutableStateOf<String?>(null) }
    var inspectCloseUpFace by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableIntStateOf(0) } // 0=All, 1=AI & Chat, 2=Beauty & Model, 3=Story & Academy, 4=Business & Code

    if (privacyAcceptedState == false) {
        PrivacyConsentDialog(
            onAccept = { viewModel.setPrivacyConsentAccepted(true) },
            requireExplicitDecision = true
        )
    }

    if (inspectedCharId != null) {
        val inspectIsDarya = inspectedCharId == "eastern_muse"
        val fullImg = if (inspectIsDarya) R.drawable.img_darya_avatar else R.drawable.img_sara_avatar
        val faceImg = if (inspectIsDarya) R.drawable.img_darya_portrait else R.drawable.img_sara_portrait
        val inspectName = if (inspectIsDarya) "دریا (Darya) — مدل شرقی" else "سارا (Sara) — مدل غربی"
        Dialog(onDismissRequest = { inspectedCharId = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, ChampagneGold),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(inspectName, color = ChampagneGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Image(
                        painter = painterResource(id = if (inspectCloseUpFace) faceImg else fullImg),
                        contentDescription = inspectName,
                        contentScale = if (inspectCloseUpFace) ContentScale.Crop else ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(DeepBlack)
                            .border(1.dp, ChampagneGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !inspectCloseUpFace,
                            onClick = { inspectCloseUpFace = false },
                            label = { Text("نمای تمام‌قد", color = if (!inspectCloseUpFace) DeepBlack else WarmIvory) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = inspectCloseUpFace,
                            onClick = { inspectCloseUpFace = true },
                            label = { Text("کلوزآپ چهره", color = if (inspectCloseUpFace) DeepBlack else WarmIvory) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                inspectedCharId?.let { viewModel.selectCharacter(it) }
                                inspectedCharId = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("پسندیدم • انتخاب مدل", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { inspectedCharId = null }) {
                            Text("بستن", color = ChampagneGold)
                        }
                    }
                }
            }
        }
    }

    val context = LocalContext.current
    var ttsEngine by remember { mutableStateOf<android.speech.tts.TextToSpeech?>(null) }

    DisposableEffect(context) {
        val tts = android.speech.tts.TextToSpeech(context) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS && viewModel.consumeDashboardGreetingIfNeeded()) {
                ttsEngine?.setLanguage(java.util.Locale.forLanguageTag("fa-IR"))
                ttsEngine?.speak("با سلام! من دریا هستم. به استودیوی هوشمند آفرینا خوش آمدید. آماده‌ام تا اوامر شما را اجرا کنم.", android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "welcome_tts")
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
                        Text(
                            text = if (editionConfig.editionMode == AppEditionMode.CLIENT_CUSTOM) editionConfig.clientStudioTitle else "استودیو آفرینا (Afrina)",
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (editionConfig.editionMode == AppEditionMode.CLIENT_CUSTOM) {
                                "نسخه سفارشی مشتری • قفل خودتغییری AI فعال"
                            } else {
                                "نسخه مادر (Master Edition)"
                            },
                            color = WarmIvoryMuted,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceDark),
                actions = {
                    IconButton(
                        onClick = { onNavigate(Screen.Guide.route) },
                        modifier = Modifier.testTag("dashboard_help_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "راهنما", tint = ChampagneGold)
                    }
                    TextButton(
                        onClick = {
                            val next = when (currentLanguage) {
                                AppLanguage.FA -> AppLanguage.AR
                                AppLanguage.AR -> AppLanguage.EN
                                AppLanguage.EN -> AppLanguage.FA
                            }
                            viewModel.setLanguage(next)
                        }
                    ) {
                        Text(currentLanguage.code, color = ChampagneGold, fontWeight = FontWeight.Bold)
                    }
                    IconButton(onClick = { onNavigate(Screen.Settings.route) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = ChampagneGold)
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onNavigate(Screen.Voice.route) },
                containerColor = ChampagneGold,
                contentColor = DeepBlack,
                modifier = Modifier.testTag("fab_instant_call")
            ) {
                Icon(Icons.Default.VideoCall, contentDescription = "تماس زنده")
                Spacer(modifier = Modifier.width(6.dp))
                Text("تماس زنده با دریا و سارا", fontWeight = FontWeight.Bold)
            }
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
            // Immediate Greeting & Video Call Avatar Invitation Banner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.5.dp, ChampagneGold),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("welcome_voice_call_banner")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_darya_portrait),
                                contentDescription = "دریا",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, ChampagneGold, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "دریا: «سلام! آماده‌ام تا اوامر شما را اجرا کنم»",
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "همین حالا مستقیم با من یا سارا صحبت کن:",
                                    color = WarmIvory,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    viewModel.selectCharacter("eastern_muse")
                                    onNavigate(Screen.Voice.route)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.VideoCall, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تماس زنده با دریا 👗", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.selectCharacter("western_muse")
                                    onNavigate(Screen.Voice.route)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.VideoCall, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تماس با سارا 💻", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Full-Body Showcase of Both Models (Darya & Sara) right below
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "نمای تمام‌قد مدل‌ها (برای دیدن چهره لمس کنید)",
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Icon(Icons.Default.ZoomIn, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                Triple("eastern_muse", "دریا (Darya)", R.drawable.img_darya_avatar),
                                Triple("western_muse", "سارا (Sara)", R.drawable.img_sara_avatar)
                            ).forEach { (id, title, imgRes) ->
                                val active = selectedCharId == id
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(245.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DeepBlack)
                                        .border(
                                            width = if (active) 2.dp else 1.dp,
                                            color = if (active) ChampagneGold else WarmIvoryMuted.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            inspectCloseUpFace = false
                                            inspectedCharId = id
                                        }
                                        .testTag("home_fullbody_$id")
                                ) {
                                    Image(
                                        painter = painterResource(id = imgRes),
                                        contentDescription = title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color.Transparent, DeepBlack.copy(alpha = 0.9f))
                                                )
                                            )
                                            .padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (active) "$title • فعال ✓" else title,
                                            color = if (active) ChampagneGold else WarmIvory,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Prominent Step-by-Step Guide Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(Screen.Guide.route) }
                        .testTag("dashboard_guide_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تازه‌واردی؟ راهنمای گام‌به‌گام اینجاست!",
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "آموزش سریع ۶ مرحله‌ای کار با تماس، آواتار، بک‌گراند، گل رز و چت",
                                color = WarmIvoryMuted,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ChampagneGold)
                    }
                }
            }

            item {
                Text(
                    text = "۱. انتخاب هوش مصنوعی فعال",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
            }

            items(characters) { character ->
                val isSelected = character.id == selectedCharId
                val portraitRes = if (character.avatarType == "Eastern") {
                    R.drawable.img_darya_portrait
                } else {
                    R.drawable.img_sara_portrait
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) SurfaceDark else CardDark
                    ),
                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, ChampagneGold) else null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.selectCharacter(character.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = portraitRes),
                            contentDescription = character.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, ChampagneGold, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = character.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = character.role,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmIvoryMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Badge(containerColor = ChampagneGold) {
                                Text("فعال", color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "۲. بخش‌های تخصصی برنامه (انتخاب سریع)",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                val categories = listOf(
                    0 to "همه امکانات",
                    1 to "گفت‌وگو و هوش AI",
                    2 to "زیبایی، مدل و عروس",
                    3 to "داستان، زبان و کنکور",
                    4 to "سالن، مالی و کدنویسی"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { (idx, label) ->
                        val active = selectedCategory == idx
                        FilterChip(
                            selected = active,
                            onClick = { selectedCategory = idx },
                            label = { Text(label, color = if (active) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold),
                            modifier = Modifier.testTag("dashboard_category_$idx")
                        )
                    }
                }
            }

            if (selectedCategory == 0 || selectedCategory == 1) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleButton(
                            title = "تماس صوتی و تصویری",
                            subtitle = "صحبت زنده با آواتار",
                            icon = Icons.Default.VideoCall,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.Voice.route) }

                        ModuleButton(
                            title = "چت هوشمند",
                            subtitle = "گفت‌وگو فارسی/عربی/انگلیسی",
                            icon = Icons.AutoMirrored.Filled.Chat,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.AiChat.route) }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleButton(
                            title = "کارخانه دستیار و AI جدید",
                            subtitle = "ساخت دستیار متخصص",
                            icon = Icons.Default.SmartToy,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.AgentFactory.route) }

                        ModuleButton(
                            title = "حافظه سه‌لایه و پروفایل",
                            subtitle = "کوتاه، میان و بلندمدت",
                            icon = Icons.Default.Memory,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.History.route) }
                    }
                }
            }

            if (selectedCategory == 0 || selectedCategory == 2) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleButton(
                            title = "استودیو عروس و داماد",
                            subtitle = "ست عکس عروس و داماد AI",
                            icon = Icons.Default.Favorite,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.BridalVirtualStudio.route) }

                        ModuleButton(
                            title = "زیبایی و گل رز",
                            subtitle = "میکاپ، بلر، پیکسل، گل رز",
                            icon = Icons.Default.Face,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.BeautyStudio.route) }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleButton(
                            title = "آواتار و تغییر مکان",
                            subtitle = "لباس، کلاه‌گیس، استخر/تخت",
                            icon = Icons.Default.Person,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.AvatarStudio.route) }

                        ModuleButton(
                            title = "سلف‌مدلینگ و کمد لباس",
                            subtitle = "پیکسل، بلور و ۱۷ کلکسیون",
                            icon = Icons.Default.Checkroom,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.SelfModeling.route) }
                    }
                }
            }

            if (selectedCategory == 0 || selectedCategory == 3) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleButton(
                            title = "داستان، فیلم‌نامه و پوستر",
                            subtitle = "کارگردانی، تبلیغ و استوری ۹:۱۶",
                            icon = Icons.Default.Theaters,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.ContentCreation.route) }

                        ModuleButton(
                            title = "استاد زبان و کنکور",
                            subtitle = "انگلیسی/عربی/فارسی + ریاضی/فیزیک",
                            icon = Icons.Default.School,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.Education.route) }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleButton(
                            title = "هماهنگی تیمی دریا و سارا",
                            subtitle = "اجرای مشترک پروژه‌ها",
                            icon = Icons.Default.Task,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.TaskCoordinator.route) }

                        ModuleButton(
                            title = "کمد لباس و بازارچه مد",
                            subtitle = "۱۷ کلکسیون + دوخت سفارشی",
                            icon = Icons.Default.DesignServices,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.Wardrobe.route) }
                    }
                }
            }

            if (selectedCategory == 0 || selectedCategory == 4) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleButton(
                            title = "کد، شبکه عصبی و گیت‌هاب",
                            subtitle = if (editionConfig.editionMode == AppEditionMode.MASTER) "خودتغییری، AI Studio و شبکه عاطفی" else "کدنویسی، شبکه عاطفی و شبکه‌ها",
                            icon = Icons.Default.Code,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.Integrations.route) }

                        ModuleButton(
                            title = "مشتری‌برگردان و سالن‌ها",
                            subtitle = "باشگاه مشتریان و یادآوری VIP",
                            icon = Icons.Default.CardMembership,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.SalonCrm.route) }
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ModuleButton(
                            title = "دفتر مالی و محاسبه ROI",
                            subtitle = "درآمد، پورسانت و سود سالن",
                            icon = Icons.Default.AccountBalanceWallet,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.SalonLedger.route) }

                        ModuleButton(
                            title = "منشی اجرایی VIP",
                            subtitle = "پیگیری قرارداد، دعوت‌نامه و تماس",
                            icon = Icons.Default.SupportAgent,
                            modifier = Modifier.weight(1f)
                        ) { onNavigate(Screen.ExecutiveSecretary.route) }
                    }
                }
            }
        }
    }
}

@Composable
fun ModuleButton(
    title: String,
    subtitle: String = "",
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(104.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmIvory,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmIvoryMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
