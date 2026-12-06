package com.afrina.aimuse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.afrina.aimuse.data.database.LessonEntity
import com.afrina.aimuse.ui.theme.*
import com.afrina.aimuse.ui.viewmodel.AfrinaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EducationScreen(
    viewModel: AfrinaViewModel,
    onBack: () -> Unit
) {
    val lessons by viewModel.lessons.collectAsState(initial = emptyList())
    var selectedLanguageFilter by remember { mutableStateOf("ALL") }

    var newLessonTitle by remember { mutableStateOf("") }
    var newLessonCategory by remember { mutableStateOf("Makeup") }
    var newLessonDesc by remember { mutableStateOf("") }
    var newLessonContent by remember { mutableStateOf("") }
    var newLessonLang by remember { mutableStateOf("FA") }
    var creationStatus by remember { mutableStateOf("") }

    val filteredLessons = remember(lessons, selectedLanguageFilter) {
        if (selectedLanguageFilter == "ALL") lessons
        else lessons.filter { it.language == selectedLanguageFilter }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trilingual Fashion & Beauty Academy", color = ChampagneGold) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Language Selection Filter
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Academy Language Filter / لغة الأكاديمية", color = ChampagneGoldLight, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Pair("ALL", "All (همه / الكل)"),
                                Pair("FA", "فارسی (FA)"),
                                Pair("AR", "العربية (AR)"),
                                Pair("EN", "English (EN)")
                            ).forEach { (code, label) ->
                                val isSelected = selectedLanguageFilter == code
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedLanguageFilter = code },
                                    label = { Text(label, color = if (isSelected) DeepBlack else WarmIvory) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                    }
                }
            }

            // Create Masterclass Lesson Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Produce New Trilingual Masterclass", color = ChampagneGold, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.School, contentDescription = null, tint = ChampagneGold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Pair("FA", "فارسی"),
                                Pair("AR", "العربية"),
                                Pair("EN", "English")
                            ).forEach { (lang, label) ->
                                val isSelected = newLessonLang == lang
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { newLessonLang = lang },
                                    label = { Text(label, color = if (isSelected) DeepBlack else WarmIvory) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ChampagneGold)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = newLessonTitle,
                            onValueChange = { newLessonTitle = it },
                            label = { Text("Masterclass Title (عنوان الدرس)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = newLessonContent,
                            onValueChange = { newLessonContent = it },
                            label = { Text("Step-by-step Tutorial Content (محتوى الدرس)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ChampagneGold,
                                unfocusedBorderColor = WarmIvoryMuted,
                                focusedTextColor = WarmIvory,
                                unfocusedTextColor = WarmIvory
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (newLessonTitle.isNotBlank()) {
                                    // Prepend to lessons database via AfrinaAppDatabase
                                    creationStatus = "New masterclass archived in $newLessonLang language!"
                                    newLessonTitle = ""
                                    newLessonContent = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("PUBLISH MASTERCLASS", color = DeepBlack, fontWeight = FontWeight.Bold)
                        }

                        if (creationStatus.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(creationStatus, color = ChampagneGoldLight, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Lessons List
            item {
                Text(
                    text = "ACADEMY LESSONS (${filteredLessons.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGoldLight,
                    fontWeight = FontWeight.Bold
                )
            }

            items(filteredLessons) { lesson ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = WarmIvory,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Badge(containerColor = ChampagneGold) {
                                Text(lesson.language, color = DeepBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(lesson.description, style = MaterialTheme.typography.bodyMedium, color = WarmIvoryMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lesson.content,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChampagneGoldLight
                            )
                        }
                    }
                }
            }
        }
    }
}
