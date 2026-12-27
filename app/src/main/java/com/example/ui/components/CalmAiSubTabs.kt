package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiResetPlan
import com.example.ai.ResetPlanUiState
import com.example.ai.SleepStoryUiState
import com.example.data.SanctuaryScene
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MistMuted
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import com.example.ui.theme.ObsidianBg

@Composable
internal fun ResetPlanTab(
    planState: ResetPlanUiState,
    stressLevel: Int,
    preferHinglish: Boolean,
    accent: Color,
    onToggleLanguage: (Boolean) -> Unit,
    onGenerate: (String) -> Unit,
    onApplyPlan: (AiResetPlan) -> Unit,
    modifier: Modifier = Modifier,
) {
    var moodInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = stringResource(R.string.ai_reset_heading),
            style = MaterialTheme.typography.titleMedium,
            color = MistWhite,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.ai_reset_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MistSecondary,
        )
        Spacer(Modifier.height(10.dp))

        LanguageToggleRow(
            preferHinglish = preferHinglish,
            accent = accent,
            onToggleLanguage = onToggleLanguage,
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = moodInput,
            onValueChange = { if (it.length <= 200) moodInput = it },
            placeholder = {
                Text(stringResource(R.string.ai_reset_hint), color = MistMuted)
            },
            maxLines = 3,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = MistWhite,
                unfocusedTextColor = MistWhite,
                cursorColor = accent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_reset_mood_input"),
        )

        Spacer(Modifier.height(12.dp))

        val isLoading = planState is ResetPlanUiState.Loading
        Button(
            onClick = { onGenerate(moodInput) },
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = ObsidianBg,
                disabledContainerColor = accent.copy(alpha = 0.35f),
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_reset_generate_button"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = ObsidianBg,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ai_thinking), style = MaterialTheme.typography.labelLarge)
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.ai_reset_generate)} ($stressLevel/10)",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        when (planState) {
            is ResetPlanUiState.Error -> {
                AiErrorCard(message = planState.message, accent = accent, onRetry = { onGenerate(moodInput) })
            }
            is ResetPlanUiState.Success -> {
                val plan = planState.plan
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = plan.scene.accentColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, plan.scene.accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_reset_plan_card"),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = plan.calmTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MistWhite,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = plan.calmMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistSecondary,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            PlanBadge(
                                icon = Icons.Rounded.Landscape,
                                label = stringResource(R.string.ai_reset_label_scene),
                                value = stringResource(plan.scene.nameRes),
                                accent = plan.scene.accentColor,
                                modifier = Modifier.weight(1f),
                            )
                            PlanBadge(
                                icon = Icons.Rounded.Air,
                                label = stringResource(R.string.ai_reset_label_breath),
                                value = stringResource(plan.breathingPattern.labelRes),
                                accent = plan.scene.accentColor,
                                modifier = Modifier.weight(1f),
                            )
                            PlanBadge(
                                icon = Icons.Rounded.Timer,
                                label = stringResource(R.string.ai_reset_label_timer),
                                value = "${plan.suggestedMinutes} min",
                                accent = plan.scene.accentColor,
                                modifier = Modifier.weight(0.7f),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "\"${plan.microAffirmation}\"",
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = MistWhite,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { onApplyPlan(plan) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = plan.scene.accentColor,
                                contentColor = ObsidianBg,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("ai_apply_reset_button"),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ai_reset_start),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
            else -> Unit
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
internal fun SleepStoryTab(
    storyState: SleepStoryUiState,
    activeScene: SanctuaryScene,
    preferHinglish: Boolean,
    accent: Color,
    isVoiceSpeaking: Boolean,
    onSpeakText: (String) -> Unit,
    onStopVoice: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onGenerate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val themes = listOf(
        "Morning Village Birds",
        "Himalayan Sunrise",
        stringResource(R.string.ai_story_theme_rain),
        stringResource(R.string.ai_story_theme_ocean),
        stringResource(R.string.ai_story_theme_cabin),
        stringResource(R.string.ai_story_theme_cosmos),
    )
    var selectedTheme by remember { mutableStateOf(themes.first()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = stringResource(R.string.ai_story_heading),
            style = MaterialTheme.typography.titleMedium,
            color = MistWhite,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${stringResource(R.string.ai_story_desc)} (${stringResource(activeScene.nameRes)})",
            style = MaterialTheme.typography.bodySmall,
            color = MistSecondary,
        )
        Spacer(Modifier.height(10.dp))

        LanguageToggleRow(
            preferHinglish = preferHinglish,
            accent = accent,
            onToggleLanguage = onToggleLanguage,
        )

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(themes) { theme ->
                val selected = theme == selectedTheme
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, if (selected) accent else GlassBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { selectedTheme = theme },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        Text(
                            text = theme,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MistWhite else MistSecondary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        val isLoading = storyState is SleepStoryUiState.Loading || storyState is SleepStoryUiState.Streaming
        Button(
            onClick = { onGenerate(selectedTheme) },
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = ObsidianBg,
                disabledContainerColor = accent.copy(alpha = 0.35f),
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("ai_story_generate_button"),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = ObsidianBg,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ai_thinking), style = MaterialTheme.typography.labelLarge)
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.ai_story_generate), style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(Modifier.height(14.dp))

        when (storyState) {
            is SleepStoryUiState.Error -> {
                AiErrorCard(message = storyState.message, accent = accent, onRetry = { onGenerate(selectedTheme) })
            }
            is SleepStoryUiState.Streaming -> {
                StoryCard(
                    text = storyState.text,
                    accent = accent,
                    showVoiceButton = false,
                    isVoiceSpeaking = isVoiceSpeaking,
                    onSpeak = onSpeakText,
                    onStopVoice = onStopVoice,
                )
            }
            is SleepStoryUiState.Success -> {
                StoryCard(
                    text = storyState.text,
                    accent = accent,
                    showVoiceButton = true,
                    isVoiceSpeaking = isVoiceSpeaking,
                    onSpeak = onSpeakText,
                    onStopVoice = onStopVoice,
                )
            }
            else -> Unit
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun LanguageToggleRow(
    preferHinglish: Boolean,
    accent: Color,
    onToggleLanguage: (Boolean) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            true to stringResource(R.string.ai_lang_hinglish),
            false to stringResource(R.string.ai_lang_english),
        ).forEach { (isHinglish, label) ->
            val selected = preferHinglish == isHinglish
            Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, if (selected) accent else GlassBorder),
                modifier = Modifier
                    .height(48.dp)
                    .clickable { onToggleLanguage(isHinglish) }
                    .testTag(if (isHinglish) "ai_lang_hinglish_chip" else "ai_lang_english_chip"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) MistWhite else MistSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = MistMuted)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MistWhite,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StoryCard(
    text: String,
    accent: Color,
    showVoiceButton: Boolean,
    isVoiceSpeaking: Boolean,
    onSpeak: (String) -> Unit,
    onStopVoice: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_story_content_card"),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            if (showVoiceButton) {
                Button(
                    onClick = { if (isVoiceSpeaking) onStopVoice() else onSpeak(text) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent.copy(alpha = 0.22f),
                        contentColor = MistWhite,
                    ),
                    border = BorderStroke(1.dp, accent),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_story_voice_button"),
                ) {
                    Icon(
                        imageVector = if (isVoiceSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (isVoiceSpeaking) R.string.ai_voice_stop else R.string.ai_voice_listen
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(Modifier.height(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MistWhite,
            )
        }
    }
}

@Composable
private fun AiErrorCard(message: String, accent: Color, onRetry: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0x33FF6B6B),
        border = BorderStroke(1.dp, Color(0x88FF8E8E)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = MistWhite)
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = accent.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, accent),
                modifier = Modifier
                    .height(48.dp)
                    .clickable(onClick = onRetry),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(stringResource(R.string.ai_retry), style = MaterialTheme.typography.labelMedium, color = MistWhite)
                }
            }
        }
    }
}
