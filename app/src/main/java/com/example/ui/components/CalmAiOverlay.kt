package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiFeatureTab
import com.example.ai.AiResetPlan
import com.example.ai.CalmAiUiState
import com.example.ai.CalmChatMessage
import com.example.ai.ChatRole
import com.example.data.SanctuaryScene
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistMuted
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite
import com.example.ui.theme.ObsidianBg

@Composable
fun CalmAiOverlay(
    aiState: CalmAiUiState,
    activeScene: SanctuaryScene,
    stressLevel: Int,
    accent: Color,
    onSelectTab: (AiFeatureTab) -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onSendChat: (String) -> Unit,
    onClearChat: () -> Unit,
    onGenerateResetPlan: (String) -> Unit,
    onApplyResetPlan: (AiResetPlan) -> Unit,
    onGenerateSleepStory: (String) -> Unit,
    onDismiss: () -> Unit,
    isVoiceSpeaking: Boolean = false,
    onSpeakText: (String) -> Unit = {},
    onStopVoice: () -> Unit = {},
) {
    BackHandler(onBack = onDismiss)

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = GlassSurfaceElevated,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 36.dp)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .imePadding()
                .navigationBarsPadding()
                .clickable(enabled = false) {},
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.ai_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = MistWhite,
                            )
                            Text(
                                text = stringResource(R.string.ai_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MistMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (aiState.activeTab == AiFeatureTab.COACH && aiState.chatMessages.isNotEmpty()) {
                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier.testTag("ai_clear_chat_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.ai_clear_chat),
                                    tint = MistSecondary,
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_calm_ai_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MistSecondary,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Feature Tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AiTabPill(
                        label = stringResource(R.string.ai_tab_coach),
                        icon = Icons.Rounded.Psychology,
                        selected = aiState.activeTab == AiFeatureTab.COACH,
                        accent = accent,
                        onClick = { onSelectTab(AiFeatureTab.COACH) },
                        testTag = "ai_tab_coach",
                        modifier = Modifier.weight(1f),
                    )
                    AiTabPill(
                        label = stringResource(R.string.ai_tab_reset),
                        icon = Icons.Rounded.SelfImprovement,
                        selected = aiState.activeTab == AiFeatureTab.RESET_PLAN,
                        accent = accent,
                        onClick = { onSelectTab(AiFeatureTab.RESET_PLAN) },
                        testTag = "ai_tab_reset",
                        modifier = Modifier.weight(1f),
                    )
                    AiTabPill(
                        label = stringResource(R.string.ai_tab_story),
                        icon = Icons.Rounded.Bedtime,
                        selected = aiState.activeTab == AiFeatureTab.SLEEP_STORY,
                        accent = accent,
                        onClick = { onSelectTab(AiFeatureTab.SLEEP_STORY) },
                        testTag = "ai_tab_story",
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(12.dp))

                when (aiState.activeTab) {
                    AiFeatureTab.COACH -> CoachChatTab(
                        messages = aiState.chatMessages,
                        isStreaming = aiState.isChatStreaming,
                        errorMessage = aiState.chatError,
                        accent = accent,
                        isVoiceSpeaking = isVoiceSpeaking,
                        onSpeakText = onSpeakText,
                        onStopVoice = onStopVoice,
                        onSend = onSendChat,
                        modifier = Modifier.weight(1f),
                    )
                    AiFeatureTab.RESET_PLAN -> ResetPlanTab(
                        planState = aiState.resetPlanState,
                        stressLevel = stressLevel,
                        preferHinglish = aiState.preferHinglish,
                        accent = accent,
                        onToggleLanguage = onToggleLanguage,
                        onGenerate = onGenerateResetPlan,
                        onApplyPlan = onApplyResetPlan,
                        modifier = Modifier.weight(1f),
                    )
                    AiFeatureTab.SLEEP_STORY -> SleepStoryTab(
                        storyState = aiState.sleepStoryState,
                        activeScene = activeScene,
                        preferHinglish = aiState.preferHinglish,
                        accent = accent,
                        isVoiceSpeaking = isVoiceSpeaking,
                        onSpeakText = onSpeakText,
                        onStopVoice = onStopVoice,
                        onToggleLanguage = onToggleLanguage,
                        onGenerate = onGenerateSleepStory,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AiTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
        border = BorderStroke(1.dp, if (selected) accent else GlassBorder),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else MistSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MistWhite else MistSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CoachChatTab(
    messages: List<CalmChatMessage>,
    isStreaming: Boolean,
    errorMessage: String?,
    accent: Color,
    isVoiceSpeaking: Boolean,
    onSpeakText: (String) -> Unit,
    onStopVoice: () -> Unit,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var draft by remember { mutableStateOf("") }
    var lastFailedPrompt by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val starters = listOf(
        stringResource(R.string.ai_prompt_overthink),
        stringResource(R.string.ai_prompt_sleep),
        stringResource(R.string.ai_prompt_quick),
        stringResource(R.string.ai_prompt_work),
    )

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun submit(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty() || isStreaming) return
        lastFailedPrompt = cleaned
        draft = ""
        onSend(cleaned)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            // Welcome message always shown at top
            item(key = "welcome") {
                ChatBubble(
                    text = stringResource(R.string.ai_coach_welcome),
                    isUser = false,
                    isStreaming = false,
                    accent = accent,
                    isVoiceSpeaking = isVoiceSpeaking,
                    onSpeak = onSpeakText,
                    onStopVoice = onStopVoice,
                )
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    text = msg.text,
                    isUser = msg.role == ChatRole.USER,
                    isStreaming = msg.isStreaming,
                    accent = accent,
                    isVoiceSpeaking = isVoiceSpeaking,
                    onSpeak = onSpeakText,
                    onStopVoice = onStopVoice,
                )
            }

            if (errorMessage != null) {
                item(key = "chat_error") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x33FF6B6B),
                        border = BorderStroke(1.dp, Color(0x88FF8E8E)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MistWhite,
                            )
                            val retryText = lastFailedPrompt
                            if (retryText != null) {
                                TextButton(
                                    onClick = { submit(retryText) },
                                    modifier = Modifier.testTag("ai_chat_retry_button"),
                                ) {
                                    Text(stringResource(R.string.ai_retry), color = accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (messages.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(starters) { prompt ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(enabled = !isStreaming) { submit(prompt) },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelMedium,
                                color = MistWhite,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 400) draft = it },
                placeholder = {
                    Text(stringResource(R.string.ai_coach_input_hint), color = MistMuted)
                },
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit(draft) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = MistWhite,
                    unfocusedTextColor = MistWhite,
                    cursorColor = accent,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input"),
            )

            Surface(
                shape = CircleShape,
                color = if (draft.isNotBlank() && !isStreaming) accent else accent.copy(alpha = 0.28f),
                modifier = Modifier.size(50.dp),
            ) {
                IconButton(
                    onClick = { submit(draft) },
                    enabled = draft.isNotBlank() && !isStreaming,
                    modifier = Modifier.testTag("ai_chat_send_button"),
                ) {
                    if (isStreaming) {
                        CircularProgressIndicator(
                            color = ObsidianBg,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.ai_send),
                            tint = ObsidianBg,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    text: String,
    isUser: Boolean,
    isStreaming: Boolean,
    accent: Color,
    isVoiceSpeaking: Boolean,
    onSpeak: (String) -> Unit,
    onStopVoice: () -> Unit,
) {
    Row(
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 18.dp,
            ),
            color = if (isUser) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.07f),
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) accent.copy(alpha = 0.55f) else GlassBorder,
            ),
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                if (isStreaming && text.isBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ai_thinking),
                            style = MaterialTheme.typography.bodySmall,
                            color = MistSecondary,
                        )
                    }
                } else {
                    Column {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistWhite,
                        )
                        if (!isUser && !isStreaming && text.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Row(
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                IconButton(
                                    onClick = { if (isVoiceSpeaking) onStopVoice() else onSpeak(text) },
                                    modifier = Modifier.testTag("ai_bubble_voice_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isVoiceSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                        contentDescription = stringResource(
                                            if (isVoiceSpeaking) R.string.ai_voice_stop else R.string.ai_voice_listen
                                        ),
                                        tint = accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
