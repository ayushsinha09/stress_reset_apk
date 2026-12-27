package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.SleepStoryUiState
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MistMuted
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay

internal val HealRoseGold = Color(0xFFF2A7B5)
internal val HealWarmAmber = Color(0xFFFFCF86)

@Composable
internal fun UnsentLetterTab(
    onRelease: () -> Unit,
) {
    var letterText by remember { mutableStateOf("") }
    var releasing by remember { mutableStateOf(false) }
    var released by remember { mutableStateOf(false) }

    val contentAlpha by animateFloatAsState(
        targetValue = if (releasing) 0f else 1f,
        animationSpec = tween(durationMillis = 1200),
        label = "letterFade",
    )

    LaunchedEffect(releasing) {
        if (releasing) {
            delay(1300L)
            letterText = ""
            releasing = false
            released = true
        }
    }

    val quickPrompts = listOf(
        stringResource(R.string.heal_prompt_miss),
        stringResource(R.string.heal_prompt_hurt),
        stringResource(R.string.heal_prompt_letgo),
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.heal_letter_heading),
            style = MaterialTheme.typography.titleLarge,
            color = MistWhite,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.heal_letter_sub),
            style = MaterialTheme.typography.bodySmall,
            color = MistSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))

        if (released) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = HealRoseGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, HealRoseGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(22.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = HealWarmAmber,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.heal_letter_released),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistWhite,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { released = false }) {
                        Text(stringResource(R.string.heal_letter_write_again), color = HealWarmAmber)
                    }
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(quickPrompts) { prompt ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable {
                                letterText = if (letterText.isBlank()) prompt else "$letterText\n$prompt"
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelSmall,
                                color = MistWhite,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = letterText,
                onValueChange = { letterText = it },
                placeholder = {
                    Text(stringResource(R.string.heal_letter_placeholder), color = MistMuted)
                },
                minLines = 5,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HealRoseGold,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = MistWhite,
                    unfocusedTextColor = MistWhite,
                    cursorColor = HealWarmAmber,
                    focusedContainerColor = Color.Black.copy(alpha = 0.25f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.18f),
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(contentAlpha)
                    .testTag("heal_letter_input"),
            )

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = {
                    if (letterText.isNotBlank() && !releasing) {
                        releasing = true
                        onRelease()
                    }
                },
                enabled = letterText.isNotBlank() && !releasing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = HealRoseGold,
                    contentColor = ObsidianBg,
                    disabledContainerColor = Color.White.copy(alpha = 0.14f),
                    disabledContentColor = MistMuted,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("heal_release_letter_button"),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.heal_letter_release), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
internal fun UrgeRescueTab() {
    var running by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableIntStateOf(60) }
    var completed by remember { mutableStateOf(false) }

    val messages = remember {
        listOf(
            "Abhi unko message karna zaroori nahi hai.",
            "Ye tadap bas ek wave hai — dheere guzar jayegi.",
            "Apni neend, dignity aur sukoon pehle rakho.",
            "Ek gehri saans andar lo… aur kandhe dheele chhodo.",
            "Purani yaad ka matlab wapas jaana nahi hota.",
            "Tum akele nahi ho — waqt ke saath ye dard halka hoga.",
        )
    }

    LaunchedEffect(running) {
        if (running) {
            while (remainingSec > 0) {
                delay(1000L)
                remainingSec--
            }
            running = false
            completed = true
        }
    }

    val progress = (60 - remainingSec) / 60f
    val messageIndex = ((60 - remainingSec) / 10).coerceIn(0, messages.lastIndex)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.heal_urge_heading),
            style = MaterialTheme.typography.titleLarge,
            color = MistWhite,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.heal_urge_sub),
            style = MaterialTheme.typography.bodySmall,
            color = MistSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(22.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(168.dp),
        ) {
            CircularProgressIndicator(
                progress = { 1f },
                strokeWidth = 8.dp,
                color = Color.White.copy(alpha = 0.12f),
                modifier = Modifier.size(168.dp),
            )
            CircularProgressIndicator(
                progress = { progress },
                strokeWidth = 8.dp,
                strokeCap = StrokeCap.Round,
                color = if (completed) HealWarmAmber else HealRoseGold,
                modifier = Modifier.size(168.dp),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${remainingSec}s",
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = MistWhite,
                )
                Text(
                    text = if (running) "Breathe slow" else if (completed) "Peace chosen" else "Ready",
                    style = MaterialTheme.typography.labelSmall,
                    color = HealWarmAmber,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = if (completed) stringResource(R.string.heal_urge_done) else messages[messageIndex],
            style = MaterialTheme.typography.bodyMedium,
            color = MistWhite,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                if (running) {
                    running = false
                    remainingSec = 60
                } else {
                    completed = false
                    remainingSec = 60
                    running = true
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = HealRoseGold,
                contentColor = ObsidianBg,
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("heal_urge_button"),
        ) {
            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (running) stringResource(R.string.heal_urge_reset) else stringResource(R.string.heal_urge_start),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
internal fun ClosureRitualTab() {
    val steps = remember {
        listOf(
            Triple("01 • Acknowledge", "Jo tha, woh sach tha", "Apni feelings ko chhupao mat. Rona ya dukhi hona kamzori nahi, balki dil ke saaf hone ki nishani hai."),
            Triple("02 • Accept", "Kuch safar yahin tak hote hain", "Kuch log zindagi mein hamesha rehne ke liye nahi, humein khud ki ahmiyat sikhane ke liye aate hain."),
            Triple("03 • Reclaim", "Apna pyaar khud ko wapas do", "Aaj se woh sab care, wait aur patience khud ke liye rakho — tum isse kahin zyada pyar ke kaabil ho."),
        )
    }
    var stepIndex by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (finished) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = HealWarmAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, HealWarmAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .background(HealRoseGold.copy(alpha = 0.22f), CircleShape),
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = HealRoseGold, modifier = Modifier.size(28.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.heal_closure_done),
                        style = MaterialTheme.typography.titleMedium,
                        color = MistWhite,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = {
                        stepIndex = 0
                        finished = false
                    }) {
                        Text("Read Again", color = HealWarmAmber)
                    }
                }
            }
        } else {
            val (badge, title, body) = steps[stepIndex]
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                steps.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .width(if (idx == stepIndex) 28.dp else 10.dp)
                            .height(6.dp)
                            .background(
                                if (idx <= stepIndex) HealRoseGold else Color.White.copy(alpha = 0.22f),
                                RoundedCornerShape(50),
                            )
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Black.copy(alpha = 0.26f),
                border = BorderStroke(1.dp, HealRoseGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = badge.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold),
                        color = HealWarmAmber,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MistWhite,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistSecondary,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (stepIndex < steps.lastIndex) stepIndex++ else finished = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = HealRoseGold, contentColor = ObsidianBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("heal_closure_next_button"),
            ) {
                Text(
                    text = if (stepIndex < steps.lastIndex) {
                        stringResource(R.string.heal_closure_next)
                    } else {
                        stringResource(R.string.heal_closure_finish)
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
internal fun HeartComfortAiTab(
    state: SleepStoryUiState,
    preferHinglish: Boolean,
    isVoiceSpeaking: Boolean,
    onToggleLanguage: (Boolean) -> Unit,
    onGenerate: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopVoice: () -> Unit,
) {
    var feeling by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.heal_ai_heading),
                style = MaterialTheme.typography.titleMedium,
                color = MistWhite,
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .height(48.dp)
                    .clickable { onToggleLanguage(!preferHinglish) },
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        text = stringResource(if (preferHinglish) R.string.ai_lang_hinglish else R.string.ai_lang_english),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = HealWarmAmber,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.heal_ai_sub),
            style = MaterialTheme.typography.bodySmall,
            color = MistSecondary,
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = feeling,
            onValueChange = { feeling = it },
            placeholder = { Text(stringResource(R.string.heal_ai_hint), color = MistMuted) },
            minLines = 2,
            maxLines = 4,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = HealRoseGold,
                unfocusedBorderColor = GlassBorder,
                focusedTextColor = MistWhite,
                unfocusedTextColor = MistWhite,
                cursorColor = HealWarmAmber,
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("heal_ai_input"),
        )
        Spacer(Modifier.height(10.dp))

        Button(
            onClick = { onGenerate(feeling) },
            enabled = state !is SleepStoryUiState.Loading,
            colors = ButtonDefaults.buttonColors(containerColor = HealRoseGold, contentColor = ObsidianBg),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("heal_ai_generate_button"),
        ) {
            Text(stringResource(R.string.heal_ai_generate), style = MaterialTheme.typography.labelLarge)
        }

        Spacer(Modifier.height(12.dp))

        when (state) {
            SleepStoryUiState.Idle -> Unit
            SleepStoryUiState.Loading -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = HealRoseGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.ai_thinking), style = MaterialTheme.typography.bodySmall, color = MistSecondary)
                }
            }
            is SleepStoryUiState.Streaming, is SleepStoryUiState.Success -> {
                val text = if (state is SleepStoryUiState.Streaming) state.text else (state as SleepStoryUiState.Success).text
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.28f),
                    border = BorderStroke(1.dp, HealRoseGold.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MistWhite)
                        if (state is SleepStoryUiState.Success) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isVoiceSpeaking) HealWarmAmber.copy(alpha = 0.24f) else HealRoseGold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, if (isVoiceSpeaking) HealWarmAmber else HealRoseGold),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable { if (isVoiceSpeaking) onStopVoice() else onSpeak(text) }
                                    .testTag("heal_voice_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isVoiceSpeaking) Icons.Rounded.Stop else Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = if (isVoiceSpeaking) HealWarmAmber else HealRoseGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(if (isVoiceSpeaking) R.string.ai_voice_stop else R.string.ai_voice_listen),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MistWhite,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            is SleepStoryUiState.Error -> {
                Text(
                    text = state.message.ifBlank { stringResource(R.string.heal_ai_empty_error) },
                    style = MaterialTheme.typography.bodySmall,
                    color = HealWarmAmber,
                )
            }
        }
    }
}
