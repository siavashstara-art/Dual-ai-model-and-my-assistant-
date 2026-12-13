package com.afrina.aimuse.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.network.UserVoiceProfile
import com.afrina.aimuse.ui.theme.CardDark
import com.afrina.aimuse.ui.theme.ChampagneGold
import com.afrina.aimuse.ui.theme.ChampagneGoldLight
import com.afrina.aimuse.ui.theme.DeepBlack
import com.afrina.aimuse.ui.theme.SurfaceDark
import com.afrina.aimuse.ui.theme.WarmIvory
import com.afrina.aimuse.ui.theme.WarmIvoryMuted

@Composable
fun VoiceObedienceCard(
    voiceProfile: UserVoiceProfile,
    onToggleObedient: (Boolean) -> Unit,
    onToggleBargeIn: (Boolean) -> Unit,
    onChangeTurnPatience: (Float) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "فرمان‌بری کامل، صبر و تشخیص قطع صحبت شما",
                color = ChampagneGold,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "چشم، گوش و زبان من (حالت کاملاً مطیع)",
                        color = WarmIvory,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "بی‌چون‌وچرا گوش به فرمان، مؤدب و همراه کامل شما",
                        color = WarmIvoryMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = voiceProfile.obedientPartnerMode,
                    onCheckedChange = onToggleObedient,
                    colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold),
                    modifier = Modifier.testTag("obedient_mode_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "تشخیص خودکار صحبت شما حین پخش صدا",
                        color = WarmIvory,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "وقتی حرف می‌زنید فوری ساکت می‌شوند، گوش می‌کنند و سپس ادامه می‌دهند",
                        color = WarmIvoryMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = voiceProfile.autoBargeInEnabled,
                    onCheckedChange = onToggleBargeIn,
                    colors = SwitchDefaults.colors(checkedThumbColor = DeepBlack, checkedTrackColor = ChampagneGold),
                    modifier = Modifier.testTag("barge_in_switch")
                )
            }

            Text(
                text = "صبر قبل از پاسخ (تا حرفتان کامل تمام نشود نپرند): ${"%.1f".format(voiceProfile.turnPatienceSeconds)} ثانیه",
                color = ChampagneGoldLight,
                style = MaterialTheme.typography.bodySmall
            )
            Slider(
                value = voiceProfile.turnPatienceSeconds,
                onValueChange = onChangeTurnPatience,
                valueRange = 1.5f..4.5f,
                colors = SliderDefaults.colors(thumbColor = ChampagneGold, activeTrackColor = ChampagneGold)
            )
        }
    }
}

@Composable
fun VoiceEnrollmentCard(
    voiceProfile: UserVoiceProfile,
    isRecordingAudio: Boolean,
    isEnrollingVoice: Boolean,
    customCallName: String,
    onCustomCallNameChange: (String) -> Unit,
    onEnrollClick: () -> Unit,
    onSelectSuggestedName: (String) -> Unit,
    onSaveCallName: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "تشخیص صدای شما (Voice ID) و لقب صدا زدن",
                color = ChampagneGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (voiceProfile.isVoiceEnrolled) {
                    "✅ نمونه صدای شما ثبت شده است (${voiceProfile.referenceSampleBytes / 1024} KB). دریا و سارا در تماس‌های بعدی صدایتان را تشخیص می‌دهند و شما را «${voiceProfile.preferredCallName}» صدا می‌زنند."
                } else {
                    "یک نمونه ۴ ثانیه‌ای از صدایت ثبت کن تا دریا و سارا صدایت را بشناسند و نام دلخواهت را انتخاب کن:"
                },
                color = if (voiceProfile.isVoiceEnrolled) Color(0xFF4ADE80) else WarmIvoryMuted,
                style = MaterialTheme.typography.bodySmall
            )

            Button(
                onClick = onEnrollClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRecordingAudio && isEnrollingVoice) Color(0xFFDC2626) else ChampagneGold
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("enroll_voice_button")
            ) {
                Icon(
                    imageVector = if (isRecordingAudio && isEnrollingVoice) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
                    contentDescription = null,
                    tint = if (isRecordingAudio && isEnrollingVoice) Color.White else DeepBlack
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isRecordingAudio && isEnrollingVoice) "توقف و ذخیره بصمه صدا" else "ثبت صدای من برای شناسایی (۴ ثانیه)",
                    color = if (isRecordingAudio && isEnrollingVoice) Color.White else DeepBlack,
                    fontWeight = FontWeight.Bold
                )
            }

            val suggestedCallNames = listOf(
                "سیاوش جان",
                "خالق و طراح عزیز",
                "آقای مهندس",
                "رئیس"
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestedCallNames) { title ->
                    val isSel = customCallName == title
                    FilterChip(
                        selected = isSel,
                        onClick = { onSelectSuggestedName(title) },
                        label = { Text(title, color = if (isSel) DeepBlack else WarmIvory, style = MaterialTheme.typography.bodySmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customCallName,
                    onValueChange = onCustomCallNameChange,
                    label = { Text("نام یا لقب دلخواه شما") },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampagneGold,
                        unfocusedBorderColor = WarmIvoryMuted,
                        focusedTextColor = WarmIvory,
                        unfocusedTextColor = WarmIvory
                    )
                )
                Button(
                    onClick = { onSaveCallName(customCallName) },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark)
                ) {
                    Text("ثبت", color = ChampagneGold)
                }
            }
        }
    }
}
