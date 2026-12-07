package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.R
import com.afrina.aimuse.model.PersonalityCatalog
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterProfileScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val characters by viewModel.characters.collectAsState(initial = emptyList())
    val selectedId by viewModel.selectedCharacterId.collectAsState()
    val voiceProfile by viewModel.voiceProfile.collectAsState(initial = UserVoiceProfile())
    val character = characters.find { it.id == selectedId } ?: characters.firstOrNull()

    val activeArchetypes = remember(selectedId) { PersonalityCatalog.archetypesFor(selectedId) }
    val activeArchetypeId = if (selectedId == "eastern_muse") voiceProfile.daryaPersonalityId else voiceProfile.saraPersonalityId

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(character?.name ?: "پروفایل شخصیت", color = ChampagneGold) },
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
        if (character == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("شخصیتی یافت نشد", color = WarmIvory)
            }
        } else {
            val avatarRes = if (character.avatarType == "Eastern") R.drawable.img_darya_avatar else R.drawable.img_sara_avatar
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.selectCharacter("eastern_muse") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedId == "eastern_muse") ChampagneGold else CardDark
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("دریا (Darya)", color = if (selectedId == "eastern_muse") DeepBlack else WarmIvory, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { viewModel.selectCharacter("western_muse") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedId == "western_muse") ChampagneGold else CardDark
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("سارا (Sara)", color = if (selectedId == "western_muse") DeepBlack else WarmIvory, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    Image(
                        painter = painterResource(id = avatarRes),
                        contentDescription = character.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, ChampagneGold, RoundedCornerShape(16.dp))
                    )
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        border = androidx.compose.foundation.BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("انتخاب تیپ شخصیتی (برای تنوع و نشاط تعامل)", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            activeArchetypes.forEach { archetype ->
                                val isSelected = archetype.id == activeArchetypeId
                                Surface(
                                    onClick = { viewModel.setCharacterPersonality(selectedId, archetype.id) },
                                    color = if (isSelected) ChampagneGold.copy(alpha = 0.16f) else SurfaceDark,
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isSelected) ChampagneGold else WarmIvoryMuted.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_personality_${archetype.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "${archetype.titleFa} • ${archetype.badgeFa}",
                                                color = if (isSelected) ChampagneGold else WarmIvory,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                archetype.descriptionFa,
                                                color = WarmIvoryMuted,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { viewModel.setCharacterPersonality(selectedId, archetype.id) },
                                            colors = RadioButtonDefaults.colors(selectedColor = ChampagneGold)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = WarmIvoryMuted.copy(alpha = 0.2f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("چشم، گوش و زبان من (حالت کاملاً مطیع)", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                                    Text("همیشه مطیع، حرف‌گوش‌کن و گوش‌به‌فرمان شما بماند", color = WarmIvoryMuted, style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(
                                    checked = voiceProfile.obedientPartnerMode,
                                    onCheckedChange = { viewModel.setObedientPartnerMode(it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold)
                                )
                            }
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("نقش و تخصص (Role)", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(character.role, color = WarmIvory)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("شخصیت پایه (Personality)", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(character.personality, color = WarmIvory)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("سبک گفت‌وگو (Communication)", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(character.communicationStyle, color = WarmIvory)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("پروفایل صدا (Voice)", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(character.voiceConfig, color = WarmIvory)
                        }
                    }
                }
            }
        }
    }
}
