package com.focusly.app.ui.screens.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focusly.app.ui.components.AuroraBackground
import com.focusly.app.ui.components.FocuslyPrimaryButton
import com.focusly.app.ui.components.FocuslyTextField
import com.focusly.app.ui.components.GlassCard
import com.focusly.app.ui.components.VirtualPlantView
import com.focusly.app.ui.icons.FocuslyIcons
import com.focusly.app.ui.theme.BlueAccent
import com.focusly.app.ui.theme.ElectricPurple
import com.focusly.app.ui.theme.Lavender
import com.focusly.app.ui.theme.MintAccent
import com.focusly.app.ui.theme.PinkAccent
import com.focusly.app.ui.theme.PrimaryPurple
import kotlinx.coroutines.launch

data class OnboardingPreferences(
    val studentName: String,
    val academicLevel: String,
    val subjectsCsv: String,
    val studyGoals: String,
    val preferredLanguage: String,
    val dailyTargetMinutes: Int
)

private data class SlideSpec(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onFinished: (OnboardingPreferences) -> Unit
) {
    val slides = remember {
        listOf(
            SlideSpec(
                "Personalize Your Experience.",
                "Build a calm, intelligent study routine that fits your subjects, pace, and goals.",
                FocuslyIcons.Sparkles,
                ElectricPurple
            ),
            SlideSpec(
                "Track Your Progress.",
                "Stay motivated with real study insights, streaks, achievements, and your growing virtual plant.",
                FocuslyIcons.Analytics,
                MintAccent
            ),
            SlideSpec(
                "Achieve Your Goals.",
                "Break big exams into tiny achievable steps and celebrate every focused win.",
                FocuslyIcons.Trophy,
                PinkAccent
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("University") }
    var selectedSubjects by remember { mutableStateOf(setOf("Mathematics", "Science")) }
    var goal by remember { mutableStateOf("Ace upcoming exams with calm focus") }
    var language by remember { mutableStateOf("English") }
    var dailyMinutes by remember { mutableFloatStateOf(120f) }

    val levels = listOf("School", "A/L · O/L", "University", "Self-Study")
    val subjects = listOf("Mathematics", "Physics", "Chemistry", "Biology", "ICT", "English", "History", "Economics")
    val languages = listOf("English", "සිංහල")

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        onFinished(
                            OnboardingPreferences(
                                studentName = name.trim(),
                                academicLevel = level,
                                subjectsCsv = selectedSubjects.joinToString(", "),
                                studyGoals = goal.trim(),
                                preferredLanguage = language,
                                dailyTargetMinutes = dailyMinutes.toInt()
                            )
                        )
                    }
                ) {
                    Text("Skip", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                val spec = slides[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Hero dreamy illustration zone
                    Box(
                        modifier = Modifier
                            .size(176.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(spec.accent.copy(alpha = 0.34f), Lavender.copy(alpha = 0.16f), Color.Transparent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when (page) {
                            1 -> VirtualPlantView(stage = 4, size = 148.dp)
                            else -> Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(Brush.linearGradient(listOf(PrimaryPurple, spec.accent))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = spec.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.displayMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = spec.description,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // Personalization cards integrated cleanly per step
                    GlassCard {
                        when (page) {
                            0 -> {
                                Text("Tell us about you", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                FocuslyTextField(
                                    value = name,
                                    onValueChange = { name = it },
                                    label = "Your name (e.g. Anna)"
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Academic level", style = MaterialTheme.typography.labelLarge)
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    levels.forEach { lvl ->
                                        FilterChip(
                                            selected = level == lvl,
                                            onClick = { level = lvl },
                                            label = { Text(lvl) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PrimaryPurple,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }

                            1 -> {
                                Text("Pick your main subjects", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    subjects.forEach { subj ->
                                        val isSelected = subj in selectedSubjects
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedSubjects = if (isSelected && selectedSubjects.size > 1) {
                                                    selectedSubjects - subj
                                                } else selectedSubjects + subj
                                            },
                                            label = { Text(subj) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PrimaryPurple,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Preferred language", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    languages.forEach { lang ->
                                        FilterChip(
                                            selected = language == lang,
                                            onClick = { language = lang },
                                            label = { Text(lang) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = PrimaryPurple,
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }
                            }

                            else -> {
                                Text("Set your daily rhythm", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                FocuslyTextField(
                                    value = goal,
                                    onValueChange = { goal = it },
                                    label = "Primary study goal"
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Daily study target", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        "${dailyMinutes.toInt()} min / day",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PrimaryPurple
                                    )
                                }
                                Slider(
                                    value = dailyMinutes,
                                    onValueChange = { dailyMinutes = it },
                                    valueRange = 30f..360f,
                                    steps = 10,
                                    colors = SliderDefaults.colors(
                                        thumbColor = PrimaryPurple,
                                        activeTrackColor = PrimaryPurple
                                    )
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Indicators + action button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(slides.size) { index ->
                        val isActive = pagerState.currentPage == index
                        val dotColor by animateColorAsState(
                            targetValue = if (isActive) PrimaryPurple else Lavender.copy(alpha = 0.5f),
                            label = "dotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (isActive) 28.dp else 8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                }
                        )
                    }
                }

                val isLast = pagerState.currentPage == slides.lastIndex
                FocuslyPrimaryButton(
                    text = if (isLast) "Get Started" else "Next",
                    onClick = {
                        if (isLast) {
                            onFinished(
                                OnboardingPreferences(
                                    studentName = name.trim(),
                                    academicLevel = level,
                                    subjectsCsv = selectedSubjects.joinToString(", "),
                                    studyGoals = goal.trim(),
                                    preferredLanguage = language,
                                    dailyTargetMinutes = dailyMinutes.toInt()
                                )
                            )
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    }
                )
            }
        }
    }
}
