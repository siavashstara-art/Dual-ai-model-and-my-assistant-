package com.afrina.aimuse.ui.components

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.data.repository.StoryDirectorGenre
import com.afrina.aimuse.ui.theme.CardDark
import com.afrina.aimuse.ui.theme.ChampagneGold
import com.afrina.aimuse.ui.theme.ChampagneGoldLight
import com.afrina.aimuse.ui.theme.DeepBlack
import com.afrina.aimuse.ui.theme.SurfaceDark
import com.afrina.aimuse.ui.theme.WarmIvory
import com.afrina.aimuse.ui.theme.WarmIvoryMuted
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel
import kotlinx.coroutines.launch

@Composable
fun StoryDirectorCard(
    viewModel: AfrinaViewModel,
    selectedLanguageCode: String,
    onSpeakScript: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedGenre by remember { mutableStateOf(StoryDirectorGenre.CINEMATIC_SHORT) }
    var storyTitle by remember { mutableStateOf("") }
    var premiseInput by remember { mutableStateOf("") }
    var visualMood by remember { mutableStateOf("نورپردازی طلایی سینمایی، لنز ۳۵ میلی‌متری، قاب ۹:۱۶") }
    var generatedScript by remember { mutableStateOf("") }
    var storyboardBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var statusText by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.75f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Theaters, contentDescription = null, tint = ChampagneGold)
                Text(
                    "استودیو داستان‌نویسی، سناریو و کارگردانی سینمایی AI",
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                "دریا و سارا ایده شما را به فیلم‌نامه کامل ۳ سکانسی، دیالوگ‌های احساسی، دکوپاژ دوربین/نور/موسیقی و استوری‌بورد تصویری تبدیل می‌کنند.",
                color = WarmIvoryMuted,
                style = MaterialTheme.typography.bodySmall
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StoryDirectorGenre.entries) { genre ->
                    val selected = selectedGenre == genre
                    FilterChip(
                        selected = selected,
                        onClick = { selectedGenre = genre },
                        label = { Text(genre.titleFa, color = if (selected) DeepBlack else WarmIvory, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                    )
                }
            }

            OutlinedTextField(
                value = storyTitle,
                onValueChange = { storyTitle = it },
                label = { Text("عنوان داستان یا فیلم کوتاه") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
            )
            OutlinedTextField(
                value = premiseInput,
                onValueChange = { premiseInput = it },
                label = { Text("خلاصه داستان یا موضوع فیلم‌نامه (مثلاً: روایت یک شب بارانی یا معرفی برند)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
            )
            OutlinedTextField(
                value = visualMood,
                onValueChange = { visualMood = it },
                label = { Text("سبک کارگردانی، دوربین و نورپردازی") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ChampagneGold, unfocusedBorderColor = WarmIvoryMuted, focusedTextColor = WarmIvory, unfocusedTextColor = WarmIvory)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        isBusy = true
                        statusText = "در حال نگارش فیلم‌نامه، دیالوگ‌ها و دکوپاژ کارگردانی..."
                        scope.launch {
                            val (script, _) = viewModel.generateDirectedStoryAndScreenplay(
                                title = storyTitle,
                                genre = selectedGenre,
                                targetFormat = if (selectedGenre == StoryDirectorGenre.REELS_MINI_SERIES) "9:16 Reels Series" else "16:9 / 9:16 Cinematic",
                                premise = premiseInput,
                                visualMood = visualMood,
                                languageCode = selectedLanguageCode
                            )
                            generatedScript = script
                            statusText = "فیلم‌نامه و دفترچه کارگردانی آماده و در آرشیو سناریوها ذخیره شد ✅"
                            isBusy = false
                        }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                    modifier = Modifier.weight(1.3f).testTag("director_write_screenplay_button")
                ) {
                    Icon(Icons.Default.MovieCreation, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نگارش فیلم‌نامه و کارگردانی", color = DeepBlack, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = {
                        isBusy = true
                        statusText = "در حال ساخت استوری‌بورد تصویری صحنه..."
                        scope.launch {
                            val prompt = "${storyTitle.ifBlank { selectedGenre.titleFa }}: ${premiseInput.ifBlank { "dramatic cinematic scene" }}, $visualMood"
                            val res = viewModel.generateShortFilmKeyframe(prompt)
                            isBusy = false
                            res.onSuccess { (bmp, _) ->
                                storyboardBitmap = bmp
                                statusText = "فریم استوری‌بورد صحنه رندر شد ✅"
                            }.onFailure { err ->
                                statusText = err.message ?: "خطا در رندر استوری‌بورد"
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f).testTag("director_render_storyboard_button")
                ) {
                    Text("استوری‌بورد تصویری", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                }
            }

            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = ChampagneGold)
            }
            if (statusText.isNotEmpty()) {
                Text(statusText, color = Color(0xFF4ADE80), style = MaterialTheme.typography.bodySmall)
            }

            storyboardBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "استوری‌بورد صحنه فیلم‌نامه",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DeepBlack)
                        .border(1.dp, ChampagneGold, RoundedCornerShape(12.dp))
                )
            }

            if (generatedScript.isNotBlank()) {
                Surface(color = SurfaceDark, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("فیلم‌نامه و دکوپاژ کارگردان:", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(generatedScript))
                                statusText = "فیلم‌نامه کپی شد!"
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("کپی", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(generatedScript, color = WarmIvory, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = { onSpeakScript(generatedScript) }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = ChampagneGold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("روخوانی دراماتیک", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, generatedScript)
                                    }
                                    context.startActivity(Intent.createChooser(share, "اشتراک‌گذاری فیلم‌نامه"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = WarmIvory)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("اشتراک‌گذاری", color = WarmIvory, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
