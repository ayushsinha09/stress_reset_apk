package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BreathingPattern
import com.example.data.BreathingUiState
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MistSecondary
import com.example.ui.theme.MistWhite

@Composable
fun BreathingOverlay(
    state: BreathingUiState,
    pulse: Float,
    accent: Color,
    zenMode: Boolean,
    onSelectPattern: (BreathingPattern) -> Unit,
    onToggleHaptics: () -> Unit,
    onClose: () -> Unit,
    voiceCueEnabled: Boolean = false,
    onToggleVoiceCue: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = state.isActive,
        enter = fadeIn() + scaleIn(initialScale = 0.88f),
        exit = fadeOut() + scaleOut(targetScale = 0.88f),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(210.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f - 8.dp.toPx()
                    val innerR = maxR * (0.48f + 0.34f * pulse)

                    // Soft radial breath aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = 0.28f + 0.22f * pulse),
                                accent.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = maxR,
                        ),
                        radius = maxR,
                        center = center,
                    )

                    // Outer progress track
                    drawCircle(
                        color = MistWhite.copy(alpha = 0.16f),
                        radius = maxR * 0.88f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )

                    // Phase arc indicator
                    drawArc(
                        color = accent,
                        startAngle = -90f,
                        sweepAngle = 360f * state.phaseProgress,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(
                            center.x - maxR * 0.88f,
                            center.y - maxR * 0.88f,
                        ),
                        size = androidx.compose.ui.geometry.Size(
                            maxR * 0.88f * 2f,
                            maxR * 0.88f * 2f,
                        ),
                    )

                    // Inner organic expanding ring
                    drawCircle(
                        color = accent.copy(alpha = 0.52f + 0.35f * pulse),
                        radius = innerR,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.16f + 0.12f * pulse),
                        radius = innerR,
                        center = center,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(state.phase.labelRes),
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp),
                        color = MistWhite,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${state.secondsLeftInPhase}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = accent,
                    )
                }
            }

            if (!zenMode) {
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BreathingPattern.entries.forEach { pattern ->
                        val selected = pattern == state.pattern
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) accent.copy(alpha = 0.25f) else GlassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) accent else GlassBorder,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectPattern(pattern) }
                                .testTag("breath_pattern_${pattern.name.lowercase()}"),
                        ) {
                            Text(
                                text = stringResource(pattern.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MistWhite else MistSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (state.hapticsEnabled) accent.copy(alpha = 0.22f) else GlassSurface,
                        border = BorderStroke(1.dp, if (state.hapticsEnabled) accent else GlassBorder),
                    ) {
                        IconButton(
                            onClick = onToggleHaptics,
                            modifier = Modifier.testTag("toggle_breath_haptics"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = stringResource(R.string.breath_haptics),
                                tint = if (state.hapticsEnabled) accent else MistSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (voiceCueEnabled) accent.copy(alpha = 0.22f) else GlassSurface,
                        border = BorderStroke(1.dp, if (voiceCueEnabled) accent else GlassBorder),
                    ) {
                        IconButton(
                            onClick = onToggleVoiceCue,
                            modifier = Modifier.testTag("toggle_breath_voice"),
                        ) {
                            Icon(
                                imageVector = if (voiceCueEnabled) Icons.Rounded.RecordVoiceOver else Icons.Rounded.VoiceOverOff,
                                contentDescription = stringResource(R.string.breath_voice_cue),
                                tint = if (voiceCueEnabled) accent else MistSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = GlassSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                    ) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("close_breathing_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MistWhite,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
